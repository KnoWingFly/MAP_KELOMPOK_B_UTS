package com.example.map_kelompok_b_uts.data.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.auth.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

// Defines a DataStore instance named "settings" for the whole app.
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/*================================== Auth Repository ================================== */

/**
 * Handles all authentication logic using Firebase Auth and stores user preferences in DataStore.
 */
class AuthRepository(private val context: Context) {

    // Firebase Auth instance for all auth operations
    private val firebaseAuth = FirebaseAuth.getInstance()

    // DataStore key for the "remember me" checkbox
    private val rememberMeKey = booleanPreferencesKey("remember_me")

    /**
     * Gets the currently signed-in user from Firebase, if any.
     */
    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    /**
     * A flow that emits the current "remember me" state.
     */
    val isRememberMeEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            // Default to false if the value isn't set yet
            preferences[rememberMeKey] ?: false
        }

    /**
     * Saves the user's "remember me" preference.
     */
    suspend fun setRememberMe(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[rememberMeKey] = enabled
        }
    }

    /**
     * Signs in a user with email and password. Returns a Result wrapper.
     */
    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            // Check if user is not null after successful sign-in
            result.user?.let {
                Result.success(it)
            } ?: Result.failure(Exception("Sign in failed: User is null"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Creates a new user account and sends a verification email.
     */
    suspend fun signUpWithEmail(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            result.user?.let { user ->
                // Send verification email and wait for it to complete
                user.sendEmailVerification().await()
                Result.success(user)
            } ?: Result.failure(Exception("Sign up failed: User is null"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Signs in a user with a Google ID token obtained from the Google Sign-In flow.
     */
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

    /**
     * Signs out the current user.
     */
    fun signOut() {
        firebaseAuth.signOut()
    }

    /**
     * Sends a verification email to the currently signed-in user.
     */
    suspend fun sendEmailVerification(): Result<Unit> {
        return try {
            currentUser?.sendEmailVerification()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Refreshes the current user's profile and auth token from Firebase.
     */
    fun reloadUser(callback: (Boolean) -> Unit) {
        currentUser?.reload()?.addOnCompleteListener { task ->
            callback(task.isSuccessful)
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. preferencesDataStore: A delegate to easily create a singleton DataStore instance.
 *
 * 2. await(): An extension function from `kotlinx-coroutines-play-services` that converts a Firebase Task into a suspend function.
 *
 * 3. Result<T>: A wrapper class that represents either a success (with a value) or a failure (with an exception).
 *
 * 4. FirebaseUser: Represents a user's profile information from Firebase Authentication.
 *
 * 5. callback: A function passed as an argument to another function, to be executed later.
 */