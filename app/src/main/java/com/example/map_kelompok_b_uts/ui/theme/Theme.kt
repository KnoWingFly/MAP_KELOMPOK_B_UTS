package com.example.map_kelompok_b_uts.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/*================================== Color Scheme Definitions ================================== */
// Defines the dark color scheme for Material 3 theming with custom primary, secondary, and tertiary colors
private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

// Defines the Light color scheme for Material 3 theming with custom primary, secondary, and tertiary colors
private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

/*================================== Theme Composable ================================== */
@Composable
fun MAPUTSTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), // Defaults to system theme (dark/light)
    dynamicColor: Boolean = true, // Enables dynamic theme for supported device (from what i know its only for android 12 up)
    content: @Composable () -> Unit // The content to be themed
) {
    // Selects the Material 3 color scheme based on dynamic color support and dark/light theme preference
    val colorScheme = when {
        // Uses dynamic color scheme if available and enabled
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        // Back to dark or light if dynamic colors not used
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Property: Updates the status bar appearance
    val view = LocalView.current

    if (!view.isInEditMode) { // If not in edit mode, update the status bar
        SideEffect {
            val window = (view.context as Activity).window
            // Adjusts status bar icon colors for visibility based on dark theme
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkTheme
        }
    }

    // Applies Material 3 theme with the selected color scheme, typography, and content
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}