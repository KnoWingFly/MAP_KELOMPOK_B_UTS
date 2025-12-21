package com.example.map_kelompok_b_uts.data.repo

import android.content.Context
import android.util.Log
import com.google.firebase.auth.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/*================================== Authentication Repository ==================================*/

/**
 * Handles all Firebase Authentication operations including sign in, sign up,
 * email verification, password reset, and profile checks.
 */
class AuthRepository(private val context: Context) {

    private val firebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    // Exposes the currently logged-in user
    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    suspend fun signInWithEmailOrUsername(emailOrUsername: String, password: String): Result<FirebaseUser> {
        return try {
            val email = if (emailOrUsername.contains("@")) {
                emailOrUsername
            } else {
                // Query usernames collection (allows public read for login)
                val usernameDoc = firestore.collection("usernames")
                    .document(emailOrUsername.lowercase())
                    .get()
                    .await()

                if (!usernameDoc.exists()) {
                    return Result.failure(Exception("Username not found"))
                }

                // Try to get email directly from usernames doc
                var foundEmail = usernameDoc.getString("email")
                
                // Fallback: if email not in usernames doc, look up from users collection
                if (foundEmail.isNullOrEmpty()) {
                    val userId = usernameDoc.getString("userId")
                    if (userId != null) {
                        // Query users collection by username field (requires auth after login)
                        // Use the old method as fallback
                        val usersQuery = firestore.collection("users")
                            .whereEqualTo("username", emailOrUsername.lowercase())
                            .limit(1)
                            .get()
                            .await()
                        
                        if (!usersQuery.isEmpty) {
                            foundEmail = usersQuery.documents[0].getString("email")
                        }
                    }
                }
                
                foundEmail ?: return Result.failure(Exception("Email not found for this username"))
            }

            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            result.user?.let {
                Result.success(it)
            } ?: Result.failure(Exception("Sign in failed: User is null"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            result.user?.let {
                Result.success(it)
            } ?: Result.failure(Exception("Sign in failed: User is null"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUpWithEmail(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            result.user?.let { user ->
                user.sendEmailVerification().await()
                Result.success(user)
            } ?: Result.failure(Exception("Sign up failed: User is null"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).await()
            result.user?.let {
                Result.success(it)
            } ?: Result.failure(Exception("Google sign in failed: User is null"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        firebaseAuth.signOut()
    }

    suspend fun sendEmailVerification(): Result<Unit> {
        return try {
            currentUser?.sendEmailVerification()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            firebaseAuth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reloadUser(): Result<Boolean> {
        return try {
            currentUser?.reload()?.await()
            val isVerified = currentUser?.isEmailVerified ?: false
            Result.success(isVerified)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkUserProfileExists(userId: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Checking if user profile exists for: $userId")
            val document = firestore.collection("users")
                .document(userId)
                .get()
                .await()
            val exists = document.exists()
            Log.d("AuthRepository", "User profile exists: $exists")
            Result.success(exists)
        } catch (e: Exception) {
            Log.e("AuthRepository", "Error checking user profile", e)
            Result.failure(e)
        }
    }

    suspend fun isProfileCompleted(userId: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Checking if profile is completed for: $userId")

            // First check the profileCompleted field in main user document
            val userDocument = firestore.collection("users")
                .document(userId)
                .get()
                .await()

            val profileCompletedFlag = userDocument.getBoolean("profileCompleted") ?: false
            Log.d("AuthRepository", "profileCompleted flag: $profileCompletedFlag")

            // Also check if health_data exists (backup check)
            val healthDocument = firestore.collection("users")
                .document(userId)
                .collection("health_data")
                .document("profile")
                .get()
                .await()

            val healthDataExists = healthDocument.exists()
            Log.d("AuthRepository", "Health data exists: $healthDataExists")

            val isCompleted = profileCompletedFlag || healthDataExists
            Log.d("AuthRepository", "Final profile completed status: $isCompleted")

            Result.success(isCompleted)
        } catch (e: Exception) {
            Log.e("AuthRepository", "Error checking profile completion", e)
            Result.failure(e)
        }
    }
}