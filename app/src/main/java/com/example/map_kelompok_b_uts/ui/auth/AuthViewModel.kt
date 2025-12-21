package com.example.map_kelompok_b_uts.ui.auth

import androidx.lifecycle.*
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/*================================== Auth State Models ==================================*/

/** UI state for authentication screens */
data class AuthState(
    val isLoading: Boolean = false,
    val isSignedIn: Boolean = false,
    val user: FirebaseUser? = null,
    val errorMessage: String? = null,
    val isEmailVerified: Boolean = false,
    val rememberMe: Boolean = false,
    val verificationMessage: String? = null,
    val needsUsername: Boolean = false,
    val needsHealthProfile: Boolean = false,
    val navigationDestination: NavigationDestination? = null,
    val resendCooldownSeconds: Int = 0,
    val passwordResetSent: Boolean = false
)

/** Possible navigation destinations after successful authentication */
enum class NavigationDestination {
    USERNAME_SETUP,
    HEALTH_PROFILE,
    MAIN_MENU
}

/** Password validation state for sign-up form */
data class PasswordValidation(
    val password: String = "",
    val isLengthValid: Boolean = false
)

/*================================== Auth ViewModel ==================================*/

/**
 * Manages authentication state including sign-in, sign-up, and email verification.
 * Handles navigation to appropriate screens based on user profile completion.
 */
open class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _authState = MutableStateFlow(AuthState())
    open val authState: StateFlow<AuthState> = _authState.asStateFlow()
    private val _passwordValidation = MutableStateFlow(PasswordValidation())
    open val passwordValidation: StateFlow<PasswordValidation> = _passwordValidation.asStateFlow()
    
    private var cooldownJob: Job? = null

    init {
        checkCurrentUser()
    }

    private fun checkCurrentUser() {
        viewModelScope.launch {
            val currentUser = authRepository.currentUser
            if (currentUser != null && currentUser.isEmailVerified) {
                _authState.value = _authState.value.copy(
                    isSignedIn = true,
                    user = currentUser,
                    isEmailVerified = true
                )
                checkUserProfileAndNavigate(currentUser.uid)

            } else if (currentUser != null && !currentUser.isEmailVerified) {
                _authState.value = _authState.value.copy(
                    isSignedIn = true,
                    user = currentUser,
                    isEmailVerified = false
                )
            }
        }
    }

    private fun checkUserProfileAndNavigate(userId: String) {
        viewModelScope.launch {
            android.util.Log.d("AuthViewModel", "checkUserProfileAndNavigate called for userId: $userId")
            val profileExistsResult = authRepository.checkUserProfileExists(userId)
            profileExistsResult.fold(
                onSuccess = { exists ->
                    android.util.Log.d("AuthViewModel", "Profile exists: $exists")
                    if (!exists) {
                        android.util.Log.d("AuthViewModel", "Navigating to USERNAME_SETUP")
                        _authState.value = _authState.value.copy(
                            needsUsername = true,
                            navigationDestination = NavigationDestination.USERNAME_SETUP
                        )
                    } else {
                        val profileCompletedResult = authRepository.isProfileCompleted(userId)
                        profileCompletedResult.fold(
                            onSuccess = { completed ->
                                android.util.Log.d("AuthViewModel", "Profile completed: $completed")
                                val destination = if (completed) {
                                    NavigationDestination.MAIN_MENU
                                } else {
                                    NavigationDestination.HEALTH_PROFILE
                                }
                                android.util.Log.d("AuthViewModel", "Setting navigationDestination to: $destination")
                                _authState.value = _authState.value.copy(
                                    needsHealthProfile = !completed,
                                    navigationDestination = destination
                                )
                            },
                            onFailure = { exception ->
                                android.util.Log.e("AuthViewModel", "Error checking profile completion", exception)
                                android.util.Log.d("AuthViewModel", "Defaulting to MAIN_MENU due to error")
                                _authState.value = _authState.value.copy(
                                    navigationDestination = NavigationDestination.MAIN_MENU
                                )
                            }
                        )
                    }
                },
                onFailure = { exception ->
                    android.util.Log.e("AuthViewModel", "Error checking profile exists", exception)
                    android.util.Log.d("AuthViewModel", "Defaulting to MAIN_MENU due to error")
                    _authState.value = _authState.value.copy(
                        errorMessage = "Failed to check profile status. Please try again.",
                        navigationDestination = NavigationDestination.MAIN_MENU
                    )
                }
            )
        }
    }

    fun refreshProfileStatus() {
        viewModelScope.launch {
            val currentUser = authRepository.currentUser
            if (currentUser != null && currentUser.isEmailVerified) {
                checkUserProfileAndNavigate(currentUser.uid)
            }
        }
    }

    fun signInWithEmail(emailOrUsername: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, errorMessage = null, rememberMe = rememberMe)
            val result = authRepository.signInWithEmailOrUsername(emailOrUsername, password)
            result.fold(
                onSuccess = { user ->
                    if (user.isEmailVerified) {
                        _authState.value = _authState.value.copy(
                            isLoading = false,
                            isSignedIn = true,
                            user = user,
                            isEmailVerified = true,
                            rememberMe = rememberMe
                        )
                        checkUserProfileAndNavigate(user.uid)
                    } else {
                        _authState.value = _authState.value.copy(
                            isLoading = false,
                            isSignedIn = true,
                            user = user,
                            isEmailVerified = false,
                            rememberMe = rememberMe,
                            verificationMessage = "Please verify your email first"
                        )
                    }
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
            _authState.value = _authState.value.copy(isLoading = true, errorMessage = null, rememberMe = rememberMe)
            val result = authRepository.signUpWithEmail(email, password)
            result.fold(
                onSuccess = { user ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        isSignedIn = true,
                        user = user,
                        isEmailVerified = false,
                        verificationMessage = "Verification email sent!",
                        needsUsername = true,
                        rememberMe = rememberMe
                    )
                    startResendCooldown()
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
            val result = authRepository.signInWithGoogle(idToken)
            result.fold(
                onSuccess = { user ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        isSignedIn = true,
                        user = user,
                        isEmailVerified = true,
                        rememberMe = rememberMe
                    )
                    checkUserProfileAndNavigate(user.uid)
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
            cooldownJob?.cancel()
            authRepository.signOut()
            _authState.value = AuthState()
        }
    }

    fun sendEmailVerification() {
        if (_authState.value.resendCooldownSeconds > 0) return
        
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true)
            val result = authRepository.sendEmailVerification()
            result.fold(
                onSuccess = {
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        verificationMessage = "Verification email sent!"
                    )
                    startResendCooldown()
                },
                onFailure = { exception ->
                    val errorMsg = exception.message ?: "Failed to send verification email"
                    val userFriendlyMsg = if (errorMsg.contains("blocked", ignoreCase = true)) {
                        "Too many requests. Please wait before trying again."
                    } else {
                        "Failed to send verification email: $errorMsg"
                    }
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        errorMessage = userFriendlyMsg
                    )
                    startResendCooldown()
                }
            )
        }
    }
    
    private fun startResendCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (i in 60 downTo 0) {
                _authState.value = _authState.value.copy(resendCooldownSeconds = i)
                if (i > 0) delay(1000)
            }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, errorMessage = null, passwordResetSent = false)
            val result = authRepository.sendPasswordResetEmail(email)
            result.fold(
                onSuccess = {
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        passwordResetSent = true,
                        verificationMessage = "Password reset email sent!"
                    )
                },
                onFailure = { exception ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        errorMessage = "Failed to send reset email: ${exception.message}"
                    )
                }
            )
        }
    }
    
    fun clearPasswordResetSent() {
        _authState.value = _authState.value.copy(passwordResetSent = false)
    }

    fun reloadUser() {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true)
            val result = authRepository.reloadUser()
            result.fold(
                onSuccess = { isVerified ->
                    val currentUser = authRepository.currentUser
                    if (isVerified && currentUser != null) {
                        _authState.value = _authState.value.copy(
                            isLoading = false,
                            user = currentUser,
                            isEmailVerified = true,
                            verificationMessage = "Email verified successfully!"
                        )
                        checkUserProfileAndNavigate(currentUser.uid)
                    } else {
                        _authState.value = _authState.value.copy(
                            isLoading = false,
                            isEmailVerified = false,
                            verificationMessage = "Email not verified yet. Please check your inbox."
                        )
                    }
                },
                onFailure = { exception ->
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        errorMessage = "Failed to check verification status: ${exception.message}"
                    )
                }
            )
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

    fun clearVerificationMessage() {
        _authState.value = _authState.value.copy(verificationMessage = null)
    }

    fun clearNavigationDestination() {
        _authState.value = _authState.value.copy(navigationDestination = null)
    }
}