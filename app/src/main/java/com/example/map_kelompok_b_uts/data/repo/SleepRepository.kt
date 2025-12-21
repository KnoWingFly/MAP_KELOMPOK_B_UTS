package com.example.map_kelompok_b_uts.data.repo

import android.util.Log
import com.example.map_kelompok_b_uts.data.model.SleepHistory
import com.example.map_kelompok_b_uts.data.model.SleepQuality
import com.example.map_kelompok_b_uts.data.model.SleepSchedule
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import org.threeten.bp.LocalTime
import org.threeten.bp.format.DateTimeFormatter

/*================================== Sleep Repository ==================================*/

/**
 * Manages sleep schedules, quality metrics, and history records.
 * All data is synced with Firestore for cross-device access.
 */
class SleepRepository {

    private val db = Firebase.firestore
    private val auth = FirebaseAuth.getInstance()

    private fun getUserId(): String? = auth.currentUser?.uid

    private fun getUserSleepSchedulesRef() =
        getUserId()?.let { db.collection("users").document(it).collection("sleepSchedules") }

    private fun getUserSleepQualityRef() =
        getUserId()?.let { db.collection("users").document(it).collection("sleepQuality").document("current") }

    private fun getUserSleepHistoryRef() =
        getUserId()?.let { db.collection("users").document(it).collection("sleepHistory") }

    fun getSleepSchedules(): Flow<Result<List<SleepSchedule>>> = callbackFlow {
        val userId = getUserId()
        if (userId == null) {
            trySend(Result.failure(Exception("User not authenticated")))
            close()
            return@callbackFlow
        }

        val listener = getUserSleepSchedulesRef()?.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Result.failure(error))
                return@addSnapshotListener
            }

            val schedules = snapshot?.documents?.mapNotNull { doc ->
                try {
                    val data = doc.data ?: return@mapNotNull null
                    SleepSchedule(
                        id = doc.id,
                        sleepFrom = LocalTime.parse(data["sleepFrom"] as String, DateTimeFormatter.ISO_LOCAL_TIME),
                        sleepTo = LocalTime.parse(data["sleepTo"] as String, DateTimeFormatter.ISO_LOCAL_TIME),
                        isEnabled = data["isEnabled"] as? Boolean ?: true,
                        isRecurring = data["isRecurring"] as? Boolean ?: true,
                        recurringDays = (data["recurringDays"] as? List<Long>)?.map { it.toInt() }?.toSet() ?: emptySet(),
                        specificDate = (data["specificDate"] as? String)?.let {
                            LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE)
                        }
                    )
                } catch (e: Exception) {
                    Log.e("SleepRepository", "Error parsing schedule", e)
                    null
                }
            } ?: emptyList()

            trySend(Result.success(schedules))
        }

        awaitClose { listener?.remove() }
    }

    suspend fun addSleepSchedule(schedule: SleepSchedule): Result<Unit> {
        return try {
            val userId = getUserId() ?: return Result.failure(Exception("User not authenticated"))

            val data = hashMapOf(
                "sleepFrom" to schedule.sleepFrom.format(DateTimeFormatter.ISO_LOCAL_TIME),
                "sleepTo" to schedule.sleepTo.format(DateTimeFormatter.ISO_LOCAL_TIME),
                "isEnabled" to schedule.isEnabled,
                "isRecurring" to schedule.isRecurring,
                "recurringDays" to schedule.recurringDays.toList(),
                "specificDate" to schedule.specificDate?.format(DateTimeFormatter.ISO_LOCAL_DATE)
            )

            getUserSleepSchedulesRef()?.document(schedule.id)?.set(data)?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SleepRepository", "Error adding schedule", e)
            Result.failure(e)
        }
    }

    suspend fun updateSleepSchedule(schedule: SleepSchedule): Result<Unit> {
        return try {
            val userId = getUserId() ?: return Result.failure(Exception("User not authenticated"))

            val data = hashMapOf(
                "sleepFrom" to schedule.sleepFrom.format(DateTimeFormatter.ISO_LOCAL_TIME),
                "sleepTo" to schedule.sleepTo.format(DateTimeFormatter.ISO_LOCAL_TIME),
                "isEnabled" to schedule.isEnabled,
                "isRecurring" to schedule.isRecurring,
                "recurringDays" to schedule.recurringDays.toList(),
                "specificDate" to schedule.specificDate?.format(DateTimeFormatter.ISO_LOCAL_DATE)
            )

            getUserSleepSchedulesRef()?.document(schedule.id)?.set(data)?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SleepRepository", "Error updating schedule", e)
            Result.failure(e)
        }
    }

    suspend fun deleteSleepSchedule(scheduleId: String): Result<Unit> {
        return try {
            val userId = getUserId() ?: return Result.failure(Exception("User not authenticated"))

            getUserSleepSchedulesRef()?.document(scheduleId)?.delete()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SleepRepository", "Error deleting schedule", e)
            Result.failure(e)
        }
    }

    fun getSleepQuality(): Flow<Result<SleepQuality>> = callbackFlow {
        val userId = getUserId()
        if (userId == null) {
            trySend(Result.failure(Exception("User not authenticated")))
            close()
            return@callbackFlow
        }

        val listener = getUserSleepQualityRef()?.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Result.failure(error))
                return@addSnapshotListener
            }

            val data = snapshot?.data
            val quality = if (data != null) {
                try {
                    SleepQuality(
                        score = (data["score"] as? Long)?.toInt() ?: 0,
                        averageDuration = data["averageDuration"] as? String ?: "No Data",
                        sleepStatus = data["sleepStatus"] as? String ?: "No Data",
                        lastNightHours = (data["lastNightHours"] as? Double)?.toFloat() ?: 0f
                    )
                } catch (e: Exception) {
                    Log.e("SleepRepository", "Error parsing sleep quality", e)
                    SleepQuality()
                }
            } else {
                SleepQuality()
            }

            trySend(Result.success(quality))
        }

        awaitClose { listener?.remove() }
    }

    suspend fun updateSleepQuality(quality: SleepQuality): Result<Unit> {
        return try {
            val userId = getUserId() ?: return Result.failure(Exception("User not authenticated"))

            val data = hashMapOf(
                "score" to quality.score,
                "averageDuration" to quality.averageDuration,
                "sleepStatus" to quality.sleepStatus,
                "lastNightHours" to quality.lastNightHours
            )

            getUserSleepQualityRef()?.set(data)?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SleepRepository", "Error updating sleep quality", e)
            Result.failure(e)
        }
    }

    suspend fun saveSleepHistory(history: SleepHistory): Result<Unit> {
        return try {
            val userId = getUserId() ?: return Result.failure(Exception("User not authenticated"))

            val data = hashMapOf(
                "scheduleId" to history.scheduleId,
                "startTime" to history.startTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "endTime" to history.endTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "durationMinutes" to history.durationMinutes,
                "remMinutes" to history.remMinutes,
                "deepSleepMinutes" to history.deepSleepMinutes,
                "lightSleepMinutes" to history.lightSleepMinutes,
                "awakeMinutes" to history.awakeMinutes,
                "efficiency" to history.efficiency,
                "disturbances" to history.disturbances,
                "sleepCycles" to history.sleepCycles,
                "score" to history.score,
                "category" to history.category,
                "timestamp" to history.timestamp.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                "status" to history.status
            )

            getUserSleepHistoryRef()?.document(history.id)?.set(data)?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SleepRepository", "Error saving sleep history", e)
            Result.failure(e)
        }
    }

    fun getSleepHistory(limit: Int = 30): Flow<Result<List<SleepHistory>>> = callbackFlow {
        val userId = getUserId()
        if (userId == null) {
            trySend(Result.failure(Exception("User not authenticated")))
            close()
            return@callbackFlow
        }

        val listener = getUserSleepHistoryRef()
            ?.orderBy("timestamp", Query.Direction.DESCENDING)
            ?.limit(limit.toLong())
            ?.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                val history = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val data = doc.data ?: return@mapNotNull null
                        SleepHistory(
                            id = doc.id,
                            scheduleId = data["scheduleId"] as? String,
                            startTime = LocalDateTime.parse(data["startTime"] as String, DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                            endTime = LocalDateTime.parse(data["endTime"] as String, DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                            durationMinutes = (data["durationMinutes"] as Long),
                            remMinutes = (data["remMinutes"] as Long).toInt(),
                            deepSleepMinutes = (data["deepSleepMinutes"] as Long).toInt(),
                            lightSleepMinutes = (data["lightSleepMinutes"] as Long).toInt(),
                            awakeMinutes = (data["awakeMinutes"] as Long).toInt(),
                            efficiency = (data["efficiency"] as? Double)?.toFloat() ?: 0f,
                            disturbances = (data["disturbances"] as Long).toInt(),
                            sleepCycles = (data["sleepCycles"] as Long).toInt(),
                            score = (data["score"] as Long).toInt(),
                            category = data["category"] as String,
                            timestamp = LocalDateTime.parse(data["timestamp"] as String, DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                            status = data["status"] as? String ?: "COMPLETED"
                        )
                    } catch (e: Exception) {
                        Log.e("SleepRepository", "Error parsing sleep history", e)
                        null
                    }
                } ?: emptyList()

                trySend(Result.success(history))
            }

        awaitClose { listener?.remove() }
    }
}