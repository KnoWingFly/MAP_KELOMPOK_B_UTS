package com.example.map_kelompok_b_uts.data.repo

import com.example.map_kelompok_b_uts.data.model.HealthProfile
import com.example.map_kelompok_b_uts.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/*================================== User Profile Repository ==================================*/

/**
 * Handles user account data including username registration, profile creation,
 * and health data storage. Contains logic for checking username availability.
 */
class UserProfileRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val usersCollection = firestore.collection("users")

    suspend fun checkUsernameAvailability(username: String): Result<Boolean> {
        return try {
            val doc = firestore.collection("usernames").document(username.lowercase()).get().await()
            Result.success(!doc.exists())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createUserProfile(userId: String, email: String, username: String): Result<Unit> {
        return try {
            val userDoc = firestore.collection("users").document(userId)
            userDoc.set(
                mapOf(
                    "email" to email,
                    "username" to username,
                    "profileCompleted" to false,
                    "createdAt" to com.google.firebase.Timestamp.now(),
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()

            firestore.collection("usernames").document(username.lowercase()).set(
                mapOf(
                    "userId" to userId,
                    "email" to email
                )
            ).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUsername(userId: String, username: String): Result<Unit> {
        return try {
            usersCollection.document(userId)
                .update("username", username.lowercase())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // *** UPDATED: Now also marks profileCompleted = true ***
    suspend fun saveHealthProfile(userId: String, healthProfile: HealthProfile): Result<Unit> {
        return try {
            val (bmi, category) = healthProfile.calculateBMI()
            val updatedProfile = healthProfile.copy(
                bmi = bmi,
                bmiCategory = category,
                updatedAt = System.currentTimeMillis()
            )

            // Save health profile to subcollection
            usersCollection.document(userId)
                .collection("health_data")
                .document("profile")
                .set(updatedProfile)
                .await()

            // *** FIX: Mark profile as completed in main user document ***
            usersCollection.document(userId)
                .update(
                    mapOf(
                        "profileCompleted" to true,
                        "updatedAt" to com.google.firebase.Timestamp.now()
                    )
                )
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserProfile(userId: String): Result<UserProfile?> {
        return try {
            val document = usersCollection.document(userId).get().await()
            val profile = document.toObject(UserProfile::class.java)
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getHealthProfile(userId: String): Result<HealthProfile?> {
        return try {
            val document = usersCollection.document(userId)
                .collection("health_data")
                .document("profile")
                .get()
                .await()
            val profile = document.toObject(HealthProfile::class.java)
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserIdByUsername(username: String): Result<String?> {
        return try {
            val querySnapshot = usersCollection
                .whereEqualTo("username", username.lowercase())
                .limit(1)
                .get()
                .await()

            val userId = if (!querySnapshot.isEmpty) {
                querySnapshot.documents[0].id
            } else {
                null
            }
            Result.success(userId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getEmailByUserId(userId: String): Result<String?> {
        return try {
            val document = usersCollection.document(userId).get().await()
            val email = document.getString("email")
            Result.success(email)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}