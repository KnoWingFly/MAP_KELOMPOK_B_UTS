package com.example.map_kelompok_b_uts.data.repository

import com.example.map_kelompok_b_uts.data.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

/*================================== Hydration Repository ==================================*/

/**
 * Manages water intake tracking, daily goals, and weekly statistics.
 * Data is stored in Firestore under user's hydrationSessions collection.
 */
class HydrationRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun getCurrentUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User not authenticated")
    }

    private fun getUserDocument() = firestore.collection("users").document(getCurrentUserId())

    // Formats date for consistent Firestore document IDs
    private fun getDateString(date: Date = Date()): String {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return format.format(date)
    }

    suspend fun getGender(): String {
        return try {
            val snapshot = getUserDocument()
                .collection("health_data")
                .document("profile")
                .get()
                .await()
            snapshot.getString("gender") ?: "MALE"
        } catch (e: Exception) {
            "MALE"
        }
    }

    suspend fun getOrCreateHydrationSettings(): HydrationSettings {
        val settingsDoc = getUserDocument()
            .collection("settings")
            .document("hydration")

        return try {
            val snapshot = settingsDoc.get().await()
            if (snapshot.exists()) {
                HydrationSettings(
                    targetCups = snapshot.getDouble("targetCups")?.toFloat() ?: 15.5f,
                    lastUpdated = snapshot.getLong("lastUpdated") ?: System.currentTimeMillis()
                )
            } else {
                val gender = getGender()
                val defaultTarget = if (gender == "MALE") 15.5f else 11.5f
                val settings = HydrationSettings(
                    targetCups = defaultTarget,
                    lastUpdated = System.currentTimeMillis()
                )
                settingsDoc.set(mapOf(
                    "targetCups" to settings.targetCups,
                    "lastUpdated" to settings.lastUpdated
                )).await()
                settings
            }
        } catch (e: Exception) {
            HydrationSettings(targetCups = 15.5f, lastUpdated = System.currentTimeMillis())
        }
    }

    suspend fun addHydrationSession(session: HydrationSession) {
        val dateString = getDateString(Date(session.timestamp))
        val sessionDoc = getUserDocument()
            .collection("hydrationSessions")
            .document(dateString)

        try {
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(sessionDoc)
                val sessions = if (snapshot.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    (snapshot.get("sessions") as? List<Map<String, Any>>) ?: emptyList()
                } else {
                    emptyList()
                }

                val newSession = mapOf(
                    "timestamp" to session.timestamp,
                    "cupsAdded" to session.cupsAdded,
                    "hour" to session.hour
                )

                val updatedSessions = sessions + newSession
                val totalCups = updatedSessions.sumOf {
                    (it["cupsAdded"] as? Number)?.toDouble() ?: 0.0
                }.toFloat()

                transaction.set(sessionDoc, mapOf(
                    "date" to dateString,
                    "sessions" to updatedSessions,
                    "totalCups" to totalCups
                ))
            }.await()
        } catch (e: Exception) {
            throw e
        }
    }

    fun observeTodaySessions(): Flow<List<HydrationSession>> = callbackFlow {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val dateString = getDateString()
        val sessionDoc = firestore.collection("users").document(userId)
            .collection("hydrationSessions")
            .document(dateString)

        val listener = sessionDoc.addSnapshotListener { snapshot, error ->
            if (error != null) {
                // Don't throw on permission errors (e.g., user logged out)
                trySend(emptyList())
                return@addSnapshotListener
            }

            if (snapshot != null && snapshot.exists()) {
                @Suppress("UNCHECKED_CAST")
                val sessionsData = (snapshot.get("sessions") as? List<Map<String, Any>>) ?: emptyList()
                val sessions = sessionsData.mapNotNull { data ->
                    try {
                        HydrationSession(
                            timestamp = (data["timestamp"] as? Number)?.toLong() ?: 0L,
                            cupsAdded = (data["cupsAdded"] as? Number)?.toFloat() ?: 0f,
                            hour = (data["hour"] as? Number)?.toInt() ?: 0
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                trySend(sessions)
            } else {
                trySend(emptyList())
            }
        }

        awaitClose { listener.remove() }
    }

    suspend fun getSessionsForDateRange(startDate: Date, endDate: Date): List<Pair<String, List<HydrationSession>>> {
        val calendar = Calendar.getInstance()
        calendar.time = startDate
        val dates = mutableListOf<String>()

        while (calendar.time <= endDate) {
            dates.add(getDateString(calendar.time))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return try {
            dates.mapNotNull { dateString ->
                val snapshot = getUserDocument()
                    .collection("hydrationSessions")
                    .document(dateString)
                    .get()
                    .await()

                if (snapshot.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    val sessionsData = (snapshot.get("sessions") as? List<Map<String, Any>>) ?: emptyList()
                    val sessions = sessionsData.mapNotNull { data ->
                        try {
                            HydrationSession(
                                timestamp = (data["timestamp"] as? Number)?.toLong() ?: 0L,
                                cupsAdded = (data["cupsAdded"] as? Number)?.toFloat() ?: 0f,
                                hour = (data["hour"] as? Number)?.toInt() ?: 0
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    dateString to sessions
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getTotalCupsForWeek(startDate: Date, endDate: Date): Float {
        val sessionsMap = getSessionsForDateRange(startDate, endDate)
        return sessionsMap.sumOf { (_, sessions) ->
            sessions.sumOf { it.cupsAdded.toDouble() }
        }.toFloat()
    }

    suspend fun getHydrationReminderPreferences(): HydrationReminderPreferences {
        val prefsDoc = getUserDocument()
            .collection("settings")
            .document("hydrationReminders")

        return try {
            val snapshot = prefsDoc.get().await()
            if (snapshot.exists()) {
                HydrationReminderPreferences(
                    isEnabled = snapshot.getBoolean("isEnabled") ?: true,
                    intervalMinutes = snapshot.getLong("intervalMinutes")?.toInt() ?: 60,
                    startHour = snapshot.getLong("startHour")?.toInt() ?: 8,
                    endHour = snapshot.getLong("endHour")?.toInt() ?: 22,
                    pauseWhenGoalReached = snapshot.getBoolean("pauseWhenGoalReached") ?: true,
                    continueAfterGoal = snapshot.getBoolean("continueAfterGoal") ?: false
                )
            } else {
                HydrationReminderPreferences()
            }
        } catch (e: Exception) {
            HydrationReminderPreferences()
        }
    }

    suspend fun saveHydrationReminderPreferences(preferences: HydrationReminderPreferences) {
        val prefsDoc = getUserDocument()
            .collection("settings")
            .document("hydrationReminders")

        try {
            prefsDoc.set(mapOf(
                "isEnabled" to preferences.isEnabled,
                "intervalMinutes" to preferences.intervalMinutes,
                "startHour" to preferences.startHour,
                "endHour" to preferences.endHour,
                "pauseWhenGoalReached" to preferences.pauseWhenGoalReached,
                "continueAfterGoal" to preferences.continueAfterGoal
            )).await()
        } catch (e: Exception) {
            throw e
        }
    }
}