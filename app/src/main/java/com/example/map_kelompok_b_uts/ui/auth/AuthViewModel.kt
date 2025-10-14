package com.example.map_kelompok_b_uts.ui.auth

import androidx.lifecycle.*
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/*================================== Data Class Definitions ================================== */
// Represents the auth state of user
data class AuthState(
    val isLoading: Boolean = false, // if auth operation on progress
    val isSignedIn: Boolean = false, // if user signed in
    val user: FirebaseUser? = null, // Current authenticated user (kalo ada gw gk tau bahasa engnya)
    val errorMessage: String? = null, //Error msg if fail auth
    val isEmailVerified: Boolean = false, // if email verified
    val rememberMe: Boolean = false, // stores "remember me" preference
)

// Represents the password validation state
data class PasswordValidation(
    val password: String = "", // The password input by the user
    val isLengthValid: Boolean = false // Whether the password length is valid
)

/*================================== View Model ================================== */
// view model for manage auth related logic and state
open class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {
    // Manage auth state updates
    private val _authState = MutableStateFlow(AuthState())

    // StateFlow for UI to observe auth state changes
    open val authState: StateFlow<AuthState> = _authState.asStateFlow()

    // Manage password validation state
    private val _passwordValidation = MutableStateFlow(PasswordValidation())

    // StateFlow for UI to observe password validation changes
    open val passwordValidation: StateFlow<PasswordValidation> = _passwordValidation.asStateFlow()

    // Initializes viewmodel by check curr user + observe "remember me" preference
    init {
        checkCurrentUser()
        observeRememberMe()
    }

    // Function: to check current authenticated user
    private fun checkCurrentUser() {
        val currentUser = authRepository.currentUser
        if (currentUser != null) {
            _authState.value = _authState.value.copy(
                isSignedIn = true,
                user = currentUser,
                isEmailVerified = currentUser.isEmailVerified
            )
        }
    }

    // Function: to observe "remember me" preference
    private fun observeRememberMe() {
        viewModelScope.launch {
            authRepository.isRememberMeEnabled.collect { rememberMe ->
                _authState.value = _authState.value.copy(rememberMe = rememberMe)

                // Auto sign in if remember me is enabled and user exists
                if (rememberMe && authRepository.currentUser != null) {
                    _authState.value = _authState.value.copy(
                        isSignedIn = true,
                        user = authRepository.currentUser,
                        isEmailVerified = authRepository.currentUser?.isEmailVerified ?: false
                    )
                }
            }
        }
    }

    // Function: to sign in with email and password
    fun signInWithEmail(email: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.signInWithEmail(email, password)
            result.fold(
                onSuccess = { user ->
                    authRepository.setRememberMe(rememberMe)
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        isSignedIn = true,
                        user = user,
                        isEmailVerified = user.isEmailVerified
                    )
                },
                onFailure = { exception ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        errorMessage = exception.message
                    )
                }
            )
        }
    }

    // Function: to sign up with email and password
    fun signUpWithEmail(email: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.signUpWithEmail(email, password)
            result.fold(
                onSuccess = { user ->
                    authRepository.setRememberMe(rememberMe)
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        isSignedIn = true,
                        user = user,
                        isEmailVerified = false
                    )
                },
                onFailure = { exception ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        errorMessage = exception.message
                    )
                }
            )
        }
    }

    // Function: to sign in with Google
    fun signInWithGoogle(idToken: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, errorMessage = null)

            authRepository.setRememberMe(rememberMe)

            val result = authRepository.signInWithGoogle(idToken)
            result.fold(
                onSuccess = { user ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        isSignedIn = true,
                        user = user,
                        isEmailVerified = user.isEmailVerified,
                        rememberMe = rememberMe
                    )
                },
                onFailure = { e ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage
                    )
                }
            )
        }
    }

    // Function: to sign out
    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            authRepository.setRememberMe(false)
            _authState.value = AuthState()
        }
    }

    // Function: to send verification email
    fun sendEmailVerification() {
        viewModelScope.launch {
            authRepository.sendEmailVerification()
        }
    }

    // Function: to reload user
    fun reloadUser() {
        authRepository.reloadUser { success ->
            if (success) {
                val currentUser = authRepository.currentUser
                _authState.value = _authState.value.copy(
                    user = currentUser,
                    isEmailVerified = currentUser?.isEmailVerified ?: false
                )
            }
        }
    }

    // Function: to validate password
    fun validatePassword(password: String) {
        val isLengthValid = password.length >= 6
        _passwordValidation.value = PasswordValidation(
            isLengthValid = isLengthValid,
            password = password
        )
    }

    // Function: to clear error message
    fun clearError() {
        _authState.value = _authState.value.copy(errorMessage = null)
    }
}

/*================================== More Explanation ================================== */
/*
* 1. Open keyword: allow class/function to be extended (inherited or overridden) by other classes [OOP Concept]
* 2. StateFlow: reactive stream for holding and emitting a state value, or up to date value
* 3. MutableStateFlow: Mutable version of stateflow. that's allow update the state by setting new value, whill keep same reactive or observable
* 4. Difference _auth and auth (same for password): _auth for updates internally in function, auth for ready only interface exposed to UI
*
* in Indonesia (2-4 karena agak susah dijelasin):
* 2. Stateflow = buat aliran data yang dimana dia simpen dan kirim nilai terbaru (state) ke UI secara otomatis (DAN CMN READ-only). Contohnya: status login
* 3. MutableStateFlow = stateflow yg bisa diubah. cmn digunain buat memperbarui state aja sih (kek lagi is loading atau ada error msg)
* 4. Perbedaanya: kalo ada "_" itu private jadi digunain buat ngatur state aja. kalo gk ada "_" itu dibuat publik + read only, cmn buat kasih tau ke UI
*/