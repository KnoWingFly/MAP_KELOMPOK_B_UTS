package com.example.map_kelompok_b_uts.data.repo

import android.util.Log
import com.example.map_kelompok_b_uts.data.model.EnergyHistory
import com.example.map_kelompok_b_uts.data.model.EnergyMetrics
import com.example.map_kelompok_b_uts.services.StepCounterService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*================================== Energy Repository ==================================*/

/**
 * Handles step counting, calories, distance, and activity tracking.
 * Combines real-time data from StepCounterService with Firestore history.
 */
class EnergyRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Merges real-time step data from the service with stored Firestore records
    fun getCurrentMetrics(): Flow<EnergyMetrics> = channelFlow {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            send(EnergyMetrics(0, 8000, 0, 0, 0f, 0, System.currentTimeMillis()))
            return@channelFlow
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        // This variable holds the latest data from Firestore
        var currentFirestoreMetrics = EnergyMetrics(
            stepsCount = 0,
            stepsGoal = 8000,
            durationMinutes = 0,
            durationSeconds = 0,
            distanceKm = 0f,
            caloriesKcal = 0,
            timestamp = System.currentTimeMillis()
        )

        // 1. Launch a collector for LIVE Service updates (Instant Sync)
        val liveJob = launch {
            StepCounterService.liveSteps.collectLatest { liveSteps ->
                if (StepCounterService.isServiceRunning() && liveSteps > currentFirestoreMetrics.stepsCount) {
                    // If live steps are higher than database, use live data
                    val updatedMetrics = currentFirestoreMetrics.copy(
                        stepsCount = liveSteps,
                        distanceKm = StepCounterService.liveDistance.value,
                        caloriesKcal = StepCounterService.liveCalories.value
                    )
                    send(updatedMetrics)
                }
            }
        }

        // 2. Launch the standard Firestore Listener
        val firestoreListener = firestore.collection("users").document(userId)
            .collection("energyTracking").document(today)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener

                if (snapshot != null && snapshot.exists()) {
                    val stepsCount = snapshot.getLong("stepsCount")?.toInt() ?: 0
                    val durationSeconds = snapshot.getLong("durationSeconds")?.toInt() ?: 0
                    val distanceKm = snapshot.getDouble("distanceKm")?.toFloat() ?: 0f
                    val caloriesKcal = snapshot.getLong("caloriesKcal")?.toInt() ?: 0

                    currentFirestoreMetrics = EnergyMetrics(
                        stepsCount = stepsCount,
                        stepsGoal = 8000,
                        durationMinutes = durationSeconds / 60,
                        durationSeconds = durationSeconds % 60,
                        distanceKm = distanceKm,
                        caloriesKcal = caloriesKcal,
                        timestamp = snapshot.getLong("timestamp") ?: System.currentTimeMillis()
                    )

                    // If the service is running and has higher data, don't overwrite with old Firestore data
                    val liveSteps = StepCounterService.liveSteps.value
                    if (StepCounterService.isServiceRunning() && liveSteps > stepsCount) {
                        // Do nothing, let the live collector handle it
                    } else {
                        trySend(currentFirestoreMetrics)
                    }
                } else {
                    // No data for today yet
                    trySend(currentFirestoreMetrics)
                }
            }

        awaitClose {
            firestoreListener.remove()
            liveJob.cancel()
        }
    }

    fun getEnergyHistory(): Flow<List<EnergyHistory>> = callbackFlow {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("users").document(userId)
            .collection("energyTracking")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener

                val historyList = mutableListOf<EnergyHistory>()

                snapshot?.documents?.forEach { doc ->
                    val durationSeconds = doc.getLong("durationSeconds")?.toInt() ?: 0

                    val metrics = EnergyMetrics(
                        stepsCount = doc.getLong("stepsCount")?.toInt() ?: 0,
                        stepsGoal = 8000,
                        durationMinutes = durationSeconds / 60,
                        durationSeconds = durationSeconds % 60,
                        distanceKm = doc.getDouble("distanceKm")?.toFloat() ?: 0f,
                        caloriesKcal = doc.getLong("caloriesKcal")?.toInt() ?: 0,
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )

                    val history = EnergyHistory(
                        id = doc.id,
                        date = formatDate(doc.getString("date") ?: doc.id),
                        metrics = metrics
                    )

                    historyList.add(history)
                }
                trySend(historyList)
            }

        awaitClose { listener.remove() }
    }

    suspend fun updateStepsGoal(goal: Int) {
        val userId = auth.currentUser?.uid ?: return

        firestore.collection("users").document(userId)
            .collection("settings").document("energyTracking")
            .set(mapOf("stepsGoal" to goal), com.google.firebase.firestore.SetOptions.merge())
            .await()
    }

    suspend fun getStepsGoal(): Int {
        val userId = auth.currentUser?.uid ?: return 8000

        val doc = firestore.collection("users").document(userId)
            .collection("settings").document("energyTracking")
            .get()
            .await()

        return doc.getLong("stepsGoal")?.toInt() ?: 8000
    }

    suspend fun setNotificationPreference(enabled: Boolean) {
        val userId = auth.currentUser?.uid ?: return

        firestore.collection("users").document(userId)
            .collection("settings").document("energyTracking")
            .set(mapOf("showNotification" to enabled), com.google.firebase.firestore.SetOptions.merge())
            .await()
    }

    suspend fun getNotificationPreference(): Boolean {
        val userId = auth.currentUser?.uid ?: return true

        val doc = firestore.collection("users").document(userId)
            .collection("settings").document("energyTracking")
            .get()
            .await()

        return doc.getBoolean("showNotification") ?: true
    }

    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            outputFormat.format(date ?: Date())
        } catch (e: Exception) {
            dateString
        }
    }
}