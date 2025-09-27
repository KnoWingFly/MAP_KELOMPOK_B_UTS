package com.example.map_kelompok_b_uts.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.auth.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

// Defines datastore to save user preferences with name "settings
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

// Repo class that handling authentication (login & signup) operations with firebase authentication
class AuthRepository(private val context: Context) {

    /*================================== Property Codes ================================== */
    //Initialize: firebase auth instance (its for authentication operations)
    private val firebaseAuth = FirebaseAuth.getInstance()

    //Pref: "remember me" state
    private val rememberMeKey = booleanPreferencesKey("remember_me")

    //Property: to access the current authenticated firebase user (kalo ada gw gk tau bahasa engnya)
    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    // Flow: to observe preference of "remember me"
    val isRememberMeEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[rememberMeKey] ?: false // Default: False = not activated the remember me
        }

    /*================================== Function Codes ================================== */
    // Function: "remember me" to preference (rememberMeKey)
    suspend fun setRememberMe(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[rememberMeKey] = enabled
        }
    }

    // Function: to sign in with email and password, return result into FirebaseUser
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

    // Function: to sign up with email and password, return result into FirebaseUser
    suspend fun signUpWithEmail(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            result.user?.let { user ->
                user.sendEmailVerification().await() // Send verification email & wait completion
                Result.success(user)
            } ?: Result.failure(Exception("Sign up failed: User is null"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Function: to sign in with Google, return result into FirebaseUser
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

    // Function: sign out from authenticated user
    fun signOut() {
        firebaseAuth.signOut()
    }

    // Function: to send verification email to authenticated user
    suspend fun sendEmailVerification(): Result<Unit> {
        return try {
            currentUser?.sendEmailVerification()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Function: to reload authenticated user
    fun reloadUser(callback: (Boolean) -> Unit) {
        currentUser?.reload()?.addOnCompleteListener { task ->
            callback(task.isSuccessful)
        }
    }
}

/*================================== More Explanation ================================== */
/*
* 1. Suspend function: mark a function that could be paused and resumed later wihout blocking the thread it's running on
* 2. Await function: to wait for a coroutine to complete its execution
*/
