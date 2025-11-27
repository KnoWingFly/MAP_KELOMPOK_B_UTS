package com.example.map_kelompok_b_uts.data.repo

import android.util.Log
import com.example.map_kelompok_b_uts.data.model.EnergyHistory
import com.example.map_kelompok_b_uts.data.model.EnergyMetrics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EnergyRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun getCurrentMetrics(): Flow<EnergyMetrics> = callbackFlow {
        val userId = auth.currentUser?.uid

        Log.d("EnergyRepository", "getCurrentMetrics - userId: $userId")

        if (userId == null) {
            Log.e("EnergyRepository", "User not logged in!")
            val emptyMetrics = EnergyMetrics(
                stepsCount = 0,
                stepsGoal = 8000,
                durationMinutes = 0,
                durationSeconds = 0,
                distanceKm = 0f,
                caloriesKcal = 0,
                timestamp = System.currentTimeMillis()
            )
            trySend(emptyMetrics)
            close()
            return@callbackFlow
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        Log.d("EnergyRepository", "Listening to document: users/$userId/energyTracking/$today")

        val listener = firestore.collection("users").document(userId)
            .collection("energyTracking").document(today)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("EnergyRepository", "Error listening to metrics", error)
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    Log.d("EnergyRepository", "Document exists: ${snapshot.data}")

                    val stepsCount = snapshot.getLong("stepsCount")?.toInt() ?: 0
                    val durationSeconds = snapshot.getLong("durationSeconds")?.toInt() ?: 0
                    val distanceKm = snapshot.getDouble("distanceKm")?.toFloat() ?: 0f
                    val caloriesKcal = snapshot.getLong("caloriesKcal")?.toInt() ?: 0

                    Log.d("EnergyRepository", "Parsed - steps: $stepsCount, duration: $durationSeconds, distance: $distanceKm, calories: $caloriesKcal")

                    val metrics = EnergyMetrics(
                        stepsCount = stepsCount,
                        stepsGoal = 8000,
                        durationMinutes = durationSeconds / 60,
                        durationSeconds = durationSeconds % 60,
                        distanceKm = distanceKm,
                        caloriesKcal = caloriesKcal,
                        timestamp = snapshot.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                    trySend(metrics)
                } else {
                    Log.d("EnergyRepository", "Document does not exist for today")
                    val emptyMetrics = EnergyMetrics(
                        stepsCount = 0,
                        stepsGoal = 8000,
                        durationMinutes = 0,
                        durationSeconds = 0,
                        distanceKm = 0f,
                        caloriesKcal = 0,
                        timestamp = System.currentTimeMillis()
                    )
                    trySend(emptyMetrics)
                }
            }

        awaitClose {
            Log.d("EnergyRepository", "Removing listener")
            listener.remove()
        }
    }

    fun getEnergyHistory(): Flow<List<EnergyHistory>> = callbackFlow {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            Log.e("EnergyRepository", "User not logged in for history!")
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("users").document(userId)
            .collection("energyTracking")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("EnergyRepository", "Error listening to history", error)
                    return@addSnapshotListener
                }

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

                Log.d("EnergyRepository", "History loaded: ${historyList.size} items")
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