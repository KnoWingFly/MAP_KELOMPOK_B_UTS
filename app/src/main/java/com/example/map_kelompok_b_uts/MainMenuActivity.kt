package com.example.map_kelompok_b_uts

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.map_kelompok_b_uts.repo.AuthRepository
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.example.map_kelompok_b_uts.viewmodel.AuthViewModel

/*================================== Main Menu Activity ================================== */
// After success authentication -> main menu
class MainMenuActivity : ComponentActivity() {
    private lateinit var authViewModel: AuthViewModel

    // Initializes activity
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Initialize AuthRepository and AuthViewModel for authstate
        val authRepository = AuthRepository(this)
        authViewModel = ViewModelProvider(
            this,
            AuthViewModelFactory(authRepository)
        )[AuthViewModel::class.java]

        setContent {
            MAPUTSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Observes auth state with lifecycle aware state
                    val authState by authViewModel.authState.collectAsStateWithLifecycle()
                    val context = LocalContext.current

                    // Nav back to MainActivity if user not signed in
                    LaunchedEffect(authState.isSignedIn) {
                        if (!authState.isSignedIn) {
                            val intent = Intent(context, AuthActivity::class.java)
                            context.startActivity(intent)
                            (context as ComponentActivity).finish()
                        }
                    }

                    // Determines the auth provider (google,email,unknown)
                    val provider = authState.user?.providerData?.firstOrNull()?.providerId?.let { providerId ->
                        when {
                            providerId.contains("google") -> "Google"
                            providerId.contains("password") -> "Email/Password"
                            else -> "Unknown"
                        }
                    } ?: "Unknown"

                    //Renders the main menu screen with user info + sign out
                    MainMenuScreen(
                        email = authState.user?.email,
                        isEmailVerified = authState.isEmailVerified,
                        provider = provider,
                        uid = authState.user?.uid,
                        onSignOut = { authViewModel.signOut() }
                    )
                }
            }
        }
    }
}

/*================================== Main Menu Screen Composable ================================== */
// Composables for the main menu UI
@Composable
fun MainMenuScreen(
    email: String?,
    isEmailVerified: Boolean,
    provider: String,
    uid: String?,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        //Card main menu content
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(32.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                //Display Profile Icon
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))

                //Display welcome message
                Text(
                    text = "Welcome to Main Menu",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))

                //Display user email
                email?.let {
                    Text(
                        text = it,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                // Placeholder card for main menu content
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = "Hello World! 🌍\n\nThis is your main menu placeholder.\nYou have successfully logged in!",
                        modifier = Modifier.padding(20.dp),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        lineHeight = 24.sp
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                // Display account information
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Account Information",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    InfoRow(
                        label = "Email Verified:",
                        value = if (isEmailVerified) "✓ Yes" else "✗ No"
                    )
                    InfoRow(
                        label = "Provider:",
                        value = provider
                    )
                    InfoRow(
                        label = "User ID:",
                        value = uid?.let { it.take(8) + "..." } ?: "Unknown"
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))

                // Sign-out button
                Button(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Sign Out",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}
/*================================== UI Component ================================== */
// Component for display account information
@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Display label (Email verified: )
        Text(
            text = label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        //Display the value ("yes")
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/*================================== Preview Composables ================================== */
// Preview mainmenuscreen in dark mode
@Preview(name = "Main Menu Dark", showBackground = true, showSystemUi = true, group = "Dark")
@Composable
private fun DarkMainMenuScreenPreview() {
    MAPUTSTheme(darkTheme = true) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            MainMenuScreen(
                email = "Hoshi.machi@example.com",
                isEmailVerified = true,
                provider = "Google",
                uid = "22032018",
                onSignOut = {}
            )
        }
    }
}

// Preview mainmenuscreen in Light Mode
@Preview(name = "Main Menu Light", showBackground = true, showSystemUi = true, group = "Light")
@Composable
private fun LightMainMenuScreenPreview() {
    MAPUTSTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            MainMenuScreen(
                email = "Hoshi.machi@example.com",
                isEmailVerified = true,
                provider = "Google",
                uid = "22032018",
                onSignOut = {}
            )
        }
    }
}