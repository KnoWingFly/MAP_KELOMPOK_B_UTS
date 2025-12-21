package com.example.map_kelompok_b_uts.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.map_kelompok_b_uts.R
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.map_kelompok_b_uts.data.repo.SettingsRepository
import com.example.map_kelompok_b_uts.ui.auth.AuthActivity
import com.example.map_kelompok_b_uts.ui.main.MainMenuActivity
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import com.google.firebase.auth.FirebaseAuth
import com.example.map_kelompok_b_uts.data.local.SessionPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.math.cos
import kotlin.math.sin

/*================================== Splash Activity ==================================*/

/** Animated entry point showing logo and loading animation before navigation */
@SuppressLint("CustomSplashScreen")
class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsRepository = remember { SettingsRepository.getInstance(this) }
            val settings by settingsRepository.settings.collectAsStateWithLifecycle()
            val systemDarkTheme = isSystemInDarkTheme()
            val isDarkMode = settings.isDarkMode ?: systemDarkTheme

            MAPUTSTheme(darkTheme = isDarkMode) {
                SplashScreen(
                    isDarkMode = isDarkMode,
                    onSplashComplete = {
                        navigateToNextScreen()
                    }
                )
            }
        }
    }

    private fun navigateToNextScreen() {
        val sessionPrefs = SessionPreferences(this)
        val rememberMe = runBlocking { sessionPrefs.getRememberMeSync() }
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser

        if (currentUser != null && currentUser.isEmailVerified) {
            if (rememberMe) {
                startActivity(Intent(this, MainMenuActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            } else {
                auth.signOut()
                runBlocking { sessionPrefs.clearSession() }
                startActivity(Intent(this, AuthActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            }
        } else {
            startActivity(Intent(this, AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
        }
        finish()
    }
}

@Composable
private fun SplashScreen(
    isDarkMode: Boolean,
    onSplashComplete: () -> Unit
) {
    val primaryColor = Color(0xFF4CAF93)
    val backgroundColor = if (isDarkMode) Color(0xFF0F1419) else Color(0xFFF8FAFB)
    val textColor = if (isDarkMode) Color(0xFFE4E6EB) else Color(0xFF2C3E50)
    val subtleColor = if (isDarkMode) Color(0xFF3F484E) else Color(0xFFDBE5E1)

    var isVisible by remember { mutableStateOf(true) }
    var showLoading by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "logoScale"
    )

    val logoAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(600, easing = EaseOutCubic),
        label = "logoAlpha"
    )

    val titleOffset by animateFloatAsState(
        targetValue = 0f,
        animationSpec = tween(800, delayMillis = 200, easing = EaseOutCubic),
        label = "titleOffset"
    )

    val titleAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(600, delayMillis = 200, easing = EaseOutCubic),
        label = "titleAlpha"
    )

    val loadingAlpha by animateFloatAsState(
        targetValue = if (showLoading) 1f else 0f,
        animationSpec = tween(400),
        label = "loadingAlpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    LaunchedEffect(Unit) {
        delay(600)
        showLoading = true
        delay(1800)
        onSplashComplete()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = backgroundColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (isDarkMode) 0.08f else 0.06f),
                            backgroundColor
                        ),
                        center = Offset(0.5f, 0.4f),
                        radius = 1200f
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            FloatingParticles(
                particleColor = primaryColor.copy(alpha = if (isDarkMode) 0.15f else 0.1f),
                modifier = Modifier.fillMaxSize()
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .scale(logoScale * pulseScale)
                        .alpha(logoAlpha)
                ) {
                    // Outer glow
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .alpha(glowAlpha * 0.4f)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.4f),
                                        Color.Transparent
                                    )
                                ),
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                    )

                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "FaceWell Logo",
                        modifier = Modifier.size(120.dp)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset(y = titleOffset.dp)
                        .alpha(titleAlpha)
                ) {
                    Text(
                        text = "FaceWell",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Your Wellness Companion",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor.copy(alpha = 0.6f),
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(60.dp))

                Box(
                    modifier = Modifier
                        .alpha(loadingAlpha)
                        .height(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingDots(
                        color = primaryColor,
                        dotSize = 10.dp
                    )
                }
            }

            Text(
                text = "v1.0.0",
                fontSize = 12.sp,
                color = textColor.copy(alpha = 0.4f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
                    .alpha(titleAlpha)
            )
        }
    }
}

@Composable
private fun LoadingDots(
    color: Color,
    dotSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")

    val dot1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )

    val dot2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, delayMillis = 150),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2"
    )

    val dot3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, delayMillis = 300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .alpha(dot1Alpha)
                .background(color, androidx.compose.foundation.shape.CircleShape)
        )
        Box(
            modifier = Modifier
                .size(dotSize)
                .alpha(dot2Alpha)
                .background(color, androidx.compose.foundation.shape.CircleShape)
        )
        Box(
            modifier = Modifier
                .size(dotSize)
                .alpha(dot3Alpha)
                .background(color, androidx.compose.foundation.shape.CircleShape)
        )
    }
}

@Composable
private fun FloatingParticles(
    particleColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "particles")

    val offset1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing)
        ),
        label = "offset1"
    )

    val offset2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing)
        ),
        label = "offset2"
    )

    Canvas(modifier = modifier) {
        val centerX = size.width / 2
        val centerY = size.height / 2

        for (i in 0 until 6) {
            val angle = (offset1 + i * 60) * (Math.PI / 180).toFloat()
            val radius = 150f + i * 40
            val x = centerX + cos(angle) * radius
            val y = centerY + sin(angle) * radius * 0.6f

            drawCircle(
                color = particleColor,
                radius = 4f + i * 2,
                center = Offset(x, y)
            )
        }

        for (i in 0 until 4) {
            val angle = (offset2 + i * 90 + 45) * (Math.PI / 180).toFloat()
            val radius = 200f + i * 50
            val x = centerX + cos(angle) * radius
            val y = centerY + sin(angle) * radius * 0.5f

            drawCircle(
                color = particleColor.copy(alpha = 0.5f),
                radius = 3f + i,
                center = Offset(x, y)
            )
        }
    }
}
