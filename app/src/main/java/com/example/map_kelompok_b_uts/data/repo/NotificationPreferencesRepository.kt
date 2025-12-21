package com.example.map_kelompok_b_uts.data.repo

import android.util.Log
import com.example.map_kelompok_b_uts.data.model.NotificationPreferences
import com.example.map_kelompok_b_uts.data.model.TimeUnit
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/*================================== Notification Preferences Repository ==================================*/

/**
 * Handles reading and updating notification settings stored in Firestore.
 * Settings control how far in advance the user is reminded of sleep schedules.
 */
class NotificationPreferencesRepository {

    private val db = Firebase.firestore
    private val auth = FirebaseAuth.getInstance()

    private fun getUserId(): String? = auth.currentUser?.uid

    private fun getNotificationPreferencesRef() =
        getUserId()?.let { db.collection("users").document(it).collection("settings").document("notificationPreferences") }

    fun getNotificationPreferences(): Flow<Result<NotificationPreferences>> = callbackFlow {
        val userId = getUserId()
        if (userId == null) {
            trySend(Result.failure(Exception("User not authenticated")))
            close()
            return@callbackFlow
        }

        val listener = getNotificationPreferencesRef()?.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Result.failure(error))
                return@addSnapshotListener
            }

            val data = snapshot?.data
            val preferences = if (data != null) {
                try {
                    NotificationPreferences(
                        isEnabled = data["isEnabled"] as? Boolean ?: true,
                        reminderValue = (data["reminderValue"] as? Long)?.toInt() ?: 15,
                        reminderUnit = TimeUnit.valueOf(data["reminderUnit"] as? String ?: "MINUTES")
                    )
                } catch (e: Exception) {
                    Log.e("NotificationPreferencesRepository", "Error parsing preferences", e)
                    NotificationPreferences()
                }
            } else {
                NotificationPreferences()
            }

            trySend(Result.success(preferences))
        }

        awaitClose { listener?.remove() }
    }

    suspend fun updateNotificationPreferences(preferences: NotificationPreferences): Result<Unit> {
        return try {
            val userId = getUserId() ?: return Result.failure(Exception("User not authenticated"))

            val data = hashMapOf(
                "isEnabled" to preferences.isEnabled,
                "reminderValue" to preferences.reminderValue,
                "reminderUnit" to preferences.reminderUnit.name
            )

            getNotificationPreferencesRef()?.set(data)?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NotificationPreferencesRepository", "Error updating preferences", e)
            Result.failure(e)
        }
    }
}