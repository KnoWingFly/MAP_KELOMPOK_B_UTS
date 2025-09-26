package com.example.map_kelompok_b_uts.viewmodel

import androidx.lifecycle.*
import com.example.map_kelompok_b_uts.repo.AuthRepository
// 🛑 REMOVED: Unused import for the old, deprecated Google Sign In
// import com.google.android.gms.auth.api.signin.*
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AuthState(
    val isLoading: Boolean = false,
    val isSignedIn: Boolean = false,
    val user: FirebaseUser? = null,
    val errorMessage: String? = null,
    val isEmailVerified: Boolean = false,
    val rememberMe: Boolean = false,
)

data class PasswordValidation(
    val password: String = "",
    val isLengthValid: Boolean = false
)

open class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _authState = MutableStateFlow(AuthState())
    open val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _passwordValidation = MutableStateFlow(PasswordValidation())
    open val passwordValidation: StateFlow<PasswordValidation> = _passwordValidation.asStateFlow()

    init {
        checkCurrentUser()
        observeRememberMe()
    }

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

    fun signInWithGoogle(idToken: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, errorMessage = null)

            authRepository.setRememberMe(rememberMe)

            val result = authRepository.signInWithGoogle(idToken)
            result.fold(
                onSuccess = { user ->
                    // ✅ IMPROVED: Used .copy() to update state instead of replacing it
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

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            authRepository.setRememberMe(false)
            _authState.value = AuthState()
        }
    }

    fun sendEmailVerification() {
        viewModelScope.launch {
            authRepository.sendEmailVerification()
        }
    }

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

    fun validatePassword(password: String) {
        val isLengthValid = password.length >= 6
        _passwordValidation.value = PasswordValidation(
            isLengthValid = isLengthValid,
            password = password
        )
    }

    fun clearError() {
        _authState.value = _authState.value.copy(errorMessage = null)
    }
}