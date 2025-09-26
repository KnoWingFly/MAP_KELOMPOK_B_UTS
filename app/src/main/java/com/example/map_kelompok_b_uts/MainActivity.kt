package com.example.map_kelompok_b_uts

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.map_kelompok_b_uts.repo.AuthRepository
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.ui.theme.SuccessGreen
import com.example.map_kelompok_b_uts.viewmodel.AuthState
import com.example.map_kelompok_b_uts.viewmodel.AuthViewModel
import com.example.map_kelompok_b_uts.viewmodel.PasswordValidation
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

class AuthViewModelFactory(private val repository: AuthRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MAPUTSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val authRepository = AuthRepository(this)
                    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModelFactory(authRepository))
                    AuthScreen(viewModel = authViewModel)
                }
            }
        }
    }
}

@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val passwordValidation by viewModel.passwordValidation.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val credentialManager = remember { CredentialManager.create(context) }


    LaunchedEffect(authState.isSignedIn, authState.isEmailVerified) {
        if (authState.isSignedIn && authState.isEmailVerified) {
            val intent = Intent(context, MainMenuActivity::class.java)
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

    AuthScreenContent(
        authState = authState,
        passwordValidation = passwordValidation,
        onSignIn = viewModel::signInWithEmail,
        onSignUp = viewModel::signUpWithEmail,
        onGoogleSignIn = {
            coroutineScope.launch {
                try {
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(context.getString(R.string.web_client_id))
                        .build()

                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()

                    val result = credentialManager.getCredential(context as Activity, request)
                    val credential = result.credential

                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {

                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        val idToken = googleIdTokenCredential.idToken
                        viewModel.signInWithGoogle(idToken, authState.rememberMe)
                    } else {
                        Log.e("AuthScreen", "Unexpected credential type: ${credential.type}")
                        Toast.makeText(context, "Google Sign-In error.", Toast.LENGTH_SHORT).show()
                    }

                } catch (e: GetCredentialException) {
                    Log.e("AuthScreen", "Google Sign-In failed", e)
                    if (e is GetCredentialCancellationException) {
                        Log.d("AuthScreen", "User cancelled the sign-in flow.")
                    } else {
                        Toast.makeText(context, "Google Sign-In failed.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        },
        onValidatePassword = viewModel::validatePassword,
        onSendVerification = viewModel::sendEmailVerification,
        onReloadUser = viewModel::reloadUser
    )
}

@Composable
fun AuthScreenContent(
    authState: AuthState,
    passwordValidation: PasswordValidation,
    onSignIn: (String, String, Boolean) -> Unit,
    onSignUp: (String, String, Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onValidatePassword: (String) -> Unit,
    onSendVerification: () -> Unit,
    onReloadUser: () -> Unit,
    initialTab: Int = 0
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    val isSignUp = selectedTab == 1

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(false) }

    val isFormValid = email.isNotEmpty() && password.isNotEmpty() &&
            (!isSignUp || (password == confirmPassword && passwordValidation.isLengthValid))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AuthHeader()
        Spacer(modifier = Modifier.height(32.dp))

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                AuthTabs(selectedTab = selectedTab, onTabSelected = { selectedTab = it })
                Spacer(modifier = Modifier.height(24.dp))

                EmailField(
                    email = email,
                    onEmailChange = { email = it },
                    isEnabled = !authState.isLoading
                )
                Spacer(modifier = Modifier.height(16.dp))

                PasswordField(
                    password = password,
                    onPasswordChange = {
                        password = it
                        if (isSignUp) onValidatePassword(it)
                    },
                    label = "Password",
                    isEnabled = !authState.isLoading
                )

                if (isSignUp) {
                    PasswordValidationInfo(passwordValidation)
                    Spacer(modifier = Modifier.height(16.dp))
                    PasswordField(
                        password = confirmPassword,
                        onPasswordChange = { confirmPassword = it },
                        label = "Confirm Password",
                        isEnabled = !authState.isLoading,
                        isError = confirmPassword.isNotEmpty() && password != confirmPassword,
                        errorMessage = "Passwords do not match"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                RememberMeCheckbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    isEnabled = !authState.isLoading
                )
                Spacer(modifier = Modifier.height(24.dp))

                AuthButton(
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
                Spacer(modifier = Modifier.height(16.dp))
                SocialSignInDivider()
                Spacer(modifier = Modifier.height(16.dp))
                GoogleSignInButton(
                    onClick = onGoogleSignIn,
                    isEnabled = !authState.isLoading
                )

                if (authState.isSignedIn && !authState.isEmailVerified) {
                    Spacer(modifier = Modifier.height(24.dp))
                    EmailVerificationCard(
                        onResend = onSendVerification,
                        onReload = onReloadUser
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthHeader() {
    Text(
        text = "Welcome",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Sign in to your account",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun AuthTabs(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    PrimaryTabRow(selectedTabIndex = selectedTab) {
        Tab(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            text = { Text("Login") }
        )
        Tab(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            text = { Text("Sign Up") }
        )
    }
}

@Composable
private fun EmailField(email: String, onEmailChange: (String) -> Unit, isEnabled: Boolean) {
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text("Email") },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth(),
        enabled = isEnabled,
        singleLine = true
    )
}

@Composable
private fun PasswordField(
    password: String,
    onPasswordChange: (String) -> Unit,
    label: String,
    isEnabled: Boolean,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    var showPassword by remember { mutableStateOf(false) }
    Column {
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(label) },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle password visibility"
                    )
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            enabled = isEnabled,
            singleLine = true,
            isError = isError
        )
        if (isError && errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

@Composable
private fun PasswordValidationInfo(validation: PasswordValidation) {
    if (validation.password.isNotEmpty()){
        Spacer(modifier = Modifier.height(8.dp))
        val textColor = if (validation.isLengthValid) SuccessGreen else MaterialTheme.colorScheme.error
        val icon = if (validation.isLengthValid) Icons.Default.CheckCircle else Icons.Default.Error
        Row(verticalAlignment = Alignment.CenterVertically) {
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isEnabled) { onCheckedChange(!checked) }
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange, enabled = isEnabled)
        Text(text = "Remember me", modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun AuthButton(
    text: String,
    isLoading: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = isEnabled,
        shape = RoundedCornerShape(8.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text(text)
        }
    }
}

@Composable
private fun SocialSignInDivider() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = "OR",
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun GoogleSignInButton(onClick: () -> Unit, isEnabled: Boolean) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = isEnabled,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text("Continue with Google")
    }
}

@Composable
private fun EmailVerificationCard(onResend: () -> Unit, onReload: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Email,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(32.dp).padding(bottom = 8.dp)
            )
            Text(
                text = "Email Verification Required",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Please check your email and click the verification link to complete your account setup.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onResend) { Text("Resend Email") }
                Spacer(modifier = Modifier.width(16.dp))
                TextButton(onClick = onReload) { Text("I've Verified") }
            }
        }
    }
}

@Composable
private fun AuthScreenPreview(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MAPUTSTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            content()
        }
    }
}

@Preview(name = "Login Screen Light", showBackground = true, group = "Light")
@Composable
private fun AuthScreenContentPreviewLight() {
    AuthScreenPreview {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {}
        )
    }
}

@Preview(name = "Sign Up Screen Light", showBackground = true, group = "Light")
@Composable
private fun AuthScreenContentSignUpPreviewLight() {
    AuthScreenPreview {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(password = "123456", isLengthValid = true),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {},
            initialTab = 1
        )
    }
}

@Preview(name = "Email Verification Light", showBackground = true, group = "Light")
@Composable
private fun AuthScreenEmailVerificationPreviewLight() {
    AuthScreenPreview {
        AuthScreenContent(
            authState = AuthState(isSignedIn = true, isEmailVerified = false),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {}
        )
    }
}

@Preview(name = "Loading State Light", showBackground = true, group = "Light")
@Composable
private fun AuthScreenLoadingPreviewLight() {
    AuthScreenPreview {
        AuthScreenContent(
            authState = AuthState(isLoading = true),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {}
        )
    }
}

@Preview(name = "Login Screen Dark", showBackground = true, group = "Dark")
@Composable
private fun AuthScreenContentPreviewDark() {
    AuthScreenPreview(darkTheme = true) {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {}
        )
    }
}

@Preview(name = "Sign Up Screen Dark", showBackground = true, group = "Dark")
@Composable
private fun AuthScreenContentSignUpPreviewDark() {
    AuthScreenPreview(darkTheme = true) {
        AuthScreenContent(
            authState = AuthState(),
            passwordValidation = PasswordValidation(password = "12345", isLengthValid = false),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {},
            initialTab = 1
        )
    }
}

@Preview(name = "Email Verification Light", showBackground = true, group = "Dark")
@Composable
private fun AuthScreenEmailVerificationPreviewDark() {
    AuthScreenPreview(darkTheme = true) {
        AuthScreenContent(
            authState = AuthState(isSignedIn = true, isEmailVerified = false),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {}
        )
    }
}

@Preview(name = "Loading State Light", showBackground = true, group = "Dark")
@Composable
private fun AuthScreenLoadingPreviewDark() {
    AuthScreenPreview(darkTheme = true) {
        AuthScreenContent(
            authState = AuthState(isLoading = true),
            passwordValidation = PasswordValidation(),
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = {},
            onValidatePassword = {},
            onSendVerification = {},
            onReloadUser = {}
        )
    }
}