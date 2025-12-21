@file:Suppress("DEPRECATION")

package com.example.map_kelompok_b_uts.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.ui.main.MainMenuActivity
import com.example.map_kelompok_b_uts.ui.onboarding.OnboardingScreen
import com.example.map_kelompok_b_uts.R
import com.example.map_kelompok_b_uts.data.repo.AuthRepository
import com.example.map_kelompok_b_uts.data.local.OnboardingPreferences
import com.example.map_kelompok_b_uts.data.local.SessionPreferences
import com.example.map_kelompok_b_uts.ui.profile.HealthProfileActivity
import com.example.map_kelompok_b_uts.ui.profile.UsernameSetupActivity
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

/*================================== Auth Activity ==================================*/

/** Factory for creating AuthViewModel with repository dependency */
class AuthViewModelFactory(private val repository: AuthRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class AuthActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MAPUTSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val onboardingPrefs = remember { OnboardingPreferences(this) }
                    val sessionPrefs = remember { SessionPreferences(this) }
                    val authRepository = remember { AuthRepository(this) }
                    val isOnboardingCompleted by onboardingPrefs.isOnboardingCompleted.collectAsState(initial = false)
                    val scope = rememberCoroutineScope()

                    if (isOnboardingCompleted) {
                        val authViewModel: AuthViewModel = viewModel(
                            factory = AuthViewModelFactory(authRepository)
                        )
                        AuthScreen(
                            viewModel = authViewModel,
                            sessionPrefs = sessionPrefs,
                            onResetOnboarding = {
                                scope.launch {
                                    onboardingPrefs.resetOnboarding()
                                }
                            }
                        )
                    } else {
                        OnboardingScreen(
                            onFinish = {
                                scope.launch {
                                    onboardingPrefs.setOnboardingCompleted()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    sessionPrefs: SessionPreferences,
    onResetOnboarding: () -> Unit
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val passwordValidation by viewModel.passwordValidation.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val credentialManager = remember { CredentialManager.create(context) }

    LaunchedEffect(authState.navigationDestination) {
        authState.navigationDestination?.let { destination ->
            val shouldRemember = authState.rememberMe
            sessionPrefs.setRememberMe(shouldRemember)

            val intent = when (destination) {
                NavigationDestination.USERNAME_SETUP -> Intent(context, UsernameSetupActivity::class.java)
                NavigationDestination.HEALTH_PROFILE -> Intent(context, HealthProfileActivity::class.java)
                NavigationDestination.MAIN_MENU -> Intent(context, MainMenuActivity::class.java)
            }

            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            context.startActivity(intent)
            (context as? ComponentActivity)?.finish()
        }
    }

    LaunchedEffect(authState.errorMessage) {
        authState.errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    LaunchedEffect(authState.verificationMessage) {
        authState.verificationMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearVerificationMessage()
        }
    }

    // Store rememberMe value during Google sign-in async flow
    var rememberMeForGoogle by remember { mutableStateOf(true) }

    // Legacy Google Sign-In using GoogleSignInClient
    val googleSignInClient = remember {
        val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
            com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
        )
            .requestIdToken(context.getString(R.string.web_client_id))
            .requestEmail()
            .build()
        com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(context, gso)
    }

    val googleSignInLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
                val idToken = account?.idToken
                if (idToken != null) {
                    Log.d("AuthScreen", "Google sign-in successful, got ID token, rememberMe=$rememberMeForGoogle")
                    viewModel.signInWithGoogle(idToken, rememberMeForGoogle)
                } else {
                    Log.e("AuthScreen", "Google sign-in failed: ID token is null")
                    Toast.makeText(context, "Google Sign-In failed: No ID token received", Toast.LENGTH_LONG).show()
                }
            } catch (e: com.google.android.gms.common.api.ApiException) {
                Log.e("AuthScreen", "Google sign-in failed", e)
                val errorMessage = when (e.statusCode) {
                    com.google.android.gms.common.api.CommonStatusCodes.CANCELED -> "Sign-In cancelled"
                    com.google.android.gms.common.api.CommonStatusCodes.NETWORK_ERROR -> "Network error. Please check your connection."
                    12501 -> "Sign-In cancelled"
                    else -> "Google Sign-In failed (code: ${e.statusCode})"
                }
                if (e.statusCode != 12501 && e.statusCode != com.google.android.gms.common.api.CommonStatusCodes.CANCELED) {
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
        } else if (result.resultCode == Activity.RESULT_CANCELED) {
            Log.d("AuthScreen", "Google sign-in cancelled by user")
        }
    }

    AuthScreenContent(
        authState = authState,
        passwordValidation = passwordValidation,
        onSignIn = viewModel::signInWithEmail,
        onSignUp = viewModel::signUpWithEmail,
        onGoogleSignIn = { rememberMe ->
            Log.d("AuthScreen", "Starting Google Sign-In flow (legacy), rememberMe=$rememberMe")
            rememberMeForGoogle = rememberMe
            googleSignInClient.signOut().addOnCompleteListener {
                val signInIntent = googleSignInClient.signInIntent
                googleSignInLauncher.launch(signInIntent)
            }
        },
        onValidatePassword = viewModel::validatePassword,
        onSendVerification = viewModel::sendEmailVerification,
        onReloadUser = viewModel::reloadUser,
        onResetOnboarding = onResetOnboarding,
        onPasswordReset = viewModel::sendPasswordReset,
        onSignOut = {
            coroutineScope.launch {
                sessionPrefs.clearSession()
                viewModel.signOut()
            }
        }
    )
}

@Composable
fun AuthScreenContent(
    authState: AuthState,
    passwordValidation: PasswordValidation,
    onSignIn: (String, String, Boolean) -> Unit,
    onSignUp: (String, String, Boolean) -> Unit,
    onGoogleSignIn: (Boolean) -> Unit,
    onValidatePassword: (String) -> Unit,
    onSendVerification: () -> Unit,
    onReloadUser: () -> Unit,
    onResetOnboarding: () -> Unit,
    onPasswordReset: (String) -> Unit,
    onSignOut: () -> Unit,
    initialTab: Int = 0
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    val isSignUp = selectedTab == 1

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    val isFormValid = email.isNotEmpty() && password.isNotEmpty() &&
            (!isSignUp || (password == confirmPassword && passwordValidation.isLengthValid))

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 24.dp)
                    .padding(top = 48.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "FaceWell App Logo",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "FaceWell",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Welcome to FaceWell",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Log in or sign up to access your personal wellness dashboard and start your journey.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                SegmentedTabControl(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(top = 24.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = if (isSignUp) "Enter your email" else "Email or Username",
                    leadingIcon = if (isSignUp) Icons.Default.Email else Icons.Default.Person,
                    keyboardType = KeyboardType.Email,
                    isEnabled = !authState.isLoading
                )

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedPasswordField(
                    password = password,
                    onPasswordChange = {
                        password = it
                        if (isSignUp) onValidatePassword(it)
                    },
                    label = "Enter your password",
                    isEnabled = !authState.isLoading
                )

                AnimatedVisibility(
                    visible = isSignUp,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        PasswordValidationInfo(passwordValidation)
                        Spacer(modifier = Modifier.height(16.dp))
                        AnimatedPasswordField(
                            password = confirmPassword,
                            onPasswordChange = { confirmPassword = it },
                            label = "Confirm your password",
                            isEnabled = !authState.isLoading,
                            isError = confirmPassword.isNotEmpty() && password != confirmPassword,
                            errorMessage = "Passwords do not match"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RememberMeCheckbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        isEnabled = !authState.isLoading
                    )

                    TextButton(
                        onClick = { showForgotPasswordDialog = true },
                        enabled = !authState.isLoading
                    ) {
                        Text(
                            text = "Forgot Password?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                AnimatedAuthButton(
                    text = if (isSignUp) "Sign Up" else "Login",
                    isLoading = authState.isLoading,
                    isEnabled = !authState.isLoading && isFormValid,
                    onClick = {
                        if (isSignUp) {
                            onSignUp(email, password, rememberMe)
                        } else {
                            onSignIn(email, password, rememberMe)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                SocialSignInDivider()

                Spacer(modifier = Modifier.height(24.dp))

                GoogleSignInButton(
                    onClick = { onGoogleSignIn(rememberMe) },
                    isEnabled = !authState.isLoading
                )

                Spacer(modifier = Modifier.height(24.dp))

                /*TextButton(onClick = onResetOnboarding) {
                    Text(
                        text = "Reset Onboarding (Debug)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }*/
            }
        }

        if (authState.isSignedIn && !authState.isEmailVerified) {
            EmailVerificationDialog(
                isLoading = authState.isLoading,
                cooldownSeconds = authState.resendCooldownSeconds,
                onResend = onSendVerification,
                onReload = onReloadUser,
                onSignOut = onSignOut
            )
        }

        if (showForgotPasswordDialog) {
            ForgotPasswordDialog(
                isLoading = authState.isLoading,
                onDismiss = { showForgotPasswordDialog = false },
                onSubmit = { resetEmail ->
                    onPasswordReset(resetEmail)
                    showForgotPasswordDialog = false
                }
            )
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.LockReset,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Reset Password",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Enter your email address and we'll send you a link to reset your password.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    leadingIcon = {
                        Icon(Icons.Default.Email, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                
                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isLoading
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSubmit(email) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isLoading && email.isNotEmpty() && email.contains("@")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Send")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedTabControl(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(4.dp)
    ) {
        val indicatorWidth = this.maxWidth / 2
        val animatedOffset by animateDpAsState(
            targetValue = if (selectedTab == 0) 0.dp else indicatorWidth,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "tab_indicator_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = animatedOffset)
                .width(indicatorWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SegmentedTab(
                text = "Login",
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) },
                modifier = Modifier.weight(1f)
            )
            SegmentedTab(
                text = "Sign Up",
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedTab(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(300),
        label = "text_color"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun AnimatedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    isEnabled: Boolean
) {
    var isFocused by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = if (isFocused) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        enabled = isEnabled,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        )
    )
}

@Composable
private fun AnimatedPasswordField(
    password: String,
    onPasswordChange: (String) -> Unit,
    label: String,
    isEnabled: Boolean,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    var showPassword by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    Column {
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(label) },
            leadingIcon = {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isFocused) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle password visibility",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            enabled = isEnabled,
            singleLine = true,
            isError = isError,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
        )
        AnimatedVisibility(
            visible = isError && errorMessage != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = errorMessage ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

@Composable
private fun PasswordValidationInfo(validation: PasswordValidation) {
    AnimatedVisibility(
        visible = validation.password.isNotEmpty(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val textColor = if (validation.isLengthValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        val icon = if (validation.isLengthValid) Icons.Default.CheckCircle else Icons.Default.Error

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "At least 6 characters",
                style = MaterialTheme.typography.bodySmall,
                color = textColor
            )
        }
    }
}

@Composable
private fun RememberMeCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, isEnabled: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable(enabled = isEnabled) { onCheckedChange(!checked) }
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = isEnabled,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary
            )
        )
        Text(
            text = "Remember me",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
private fun AnimatedAuthButton(
    text: String,
    isLoading: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isEnabled) 1f else 0.95f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "button_scale"
    )

    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = isEnabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SocialSignInDivider() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        )
        Text(
            text = "OR",
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        )
    }
}

@Composable
private fun GoogleSignInButton(onClick: () -> Unit, isEnabled: Boolean) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = isEnabled,
        shape = RoundedCornerShape(12.dp),
        border = ButtonDefaults.outlinedButtonBorder.copy(
            width = 1.dp,
            brush = SolidColor(
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
        )
    ) {
        Text(
            "Continue with Google",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EmailVerificationDialog(
    isLoading: Boolean,
    cooldownSeconds: Int,
    onResend: () -> Unit,
    onReload: () -> Unit,
    onSignOut: () -> Unit
) {
    Dialog(onDismissRequest = { }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Email Verification Required",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Please check your email and click the verification link to complete your account setup.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(24.dp))

                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onResend,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                enabled = cooldownSeconds == 0
                            ) {
                                if (cooldownSeconds > 0) {
                                    Text("${cooldownSeconds}s")
                                } else {
                                    Text("Resend")
                                }
                            }
                            Button(
                                onClick = onReload,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("I've Verified")
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        TextButton(onClick = onSignOut) {
                            Text(
                                text = "Sign Out",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthScreenPreview(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MAPUTSTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            content()
        }
    }
}

@Preview(name = "Login Screen Light", showBackground = true)
@Composable
private fun AuthScreenContentPreviewLight() {
    AuthScreenPreview {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {_->},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {},
            onResetOnboarding = {},
            onPasswordReset = {},
            onSignOut = {}
        )
    }
}

@Preview(name = "Sign Up Screen Light", showBackground = true)
@Composable
private fun AuthScreenContentSignUpPreviewLight() {
    AuthScreenPreview {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(password = "123456", isLengthValid = true),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {_->},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {},
            initialTab = 1,
            onResetOnboarding = {},
            onPasswordReset = {},
            onSignOut = {}
        )
    }
}

@Preview(name = "Login Screen Dark", showBackground = true)
@Composable
private fun AuthScreenContentPreviewDark() {
    AuthScreenPreview(darkTheme = true) {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {_->},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {},
            onResetOnboarding = {},
            onPasswordReset = {},
            onSignOut = {}
        )
    }
}

@Preview(name = "Sign Up Screen Dark", showBackground = true)
@Composable
private fun AuthScreenContentSignUpPreviewDark() {
    AuthScreenPreview(darkTheme = true) {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(password = "123456", isLengthValid = true),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {_->},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {},
            initialTab = 1,
            onResetOnboarding = {},
            onPasswordReset = {},
            onSignOut = {}
        )
    }
}