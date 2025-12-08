package com.example.map_kelompok_b_uts.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.R
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme

/*================================== Profile Screen UI ================================== */
/**
 * Main UI for the Profile Screen.
 */
@Composable
fun ProfileScreen(
    username: String,
    email: String,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onEditProfile: () -> Unit = {}
) {
    val userInitials = remember(username) {
        if (username.isNotEmpty()) username.take(2).uppercase() else "UN"
    }

    // LazyColumn makes the screen scrollable and is efficient for long lists.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // --- Screen Title ---
        item {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 48.dp, bottom = 8.dp)
            )
        }

        // --- Profile Header ---
        item {
            ProfileHeader(
                name = username.ifEmpty { "User" },
                email = email,
                userInitials = userInitials
            )
        }

        // --- Settings Section ---
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DarkModeToggle(
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange
                )
                SettingsActionsCard(
                    onSettingsClick = onNavigateToSettings,
                    onAboutClick = onNavigateToAbout,
                    onEditProfileClick = onEditProfile
                )
                LogoutCard(onSignOut = onSignOut)
            }
        }
    }
}

/*================================== UI Components ================================== */
/**
 * Displays the profile header with an overlapping user card effect.
 */
@Composable
fun ProfileHeader(name: String, email: String, userInitials: String) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Background image
        Image(
            painter = painterResource(id = R.drawable.profile_land),
            contentDescription = "Profile background illustration",
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                // Padding at the bottom of the IMAGE creates space for the card.
                .padding(bottom = 56.dp),
            contentScale = ContentScale.Crop
        )

        // User info card, sits on top of the image
        UserInfoCard(
            name = name,
            email = email,
            userInitials = userInitials,
            modifier = Modifier
                // Align to the bottom of the Box, into the padded area.
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
        )
    }
}

/**
 * Card showing user avatar (initials), name, and email.
 */
@Composable
fun UserInfoCard(name: String, email: String, userInitials: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )

    ) {

        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // User avatar made from their initials
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userInitials,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * A simple row with a toggle switch for dark mode.
 */
@Composable
fun DarkModeToggle(
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Nightlight,
            contentDescription = "Dark Mode",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(24.dp)
                .rotate(-25f) // Slight rotation for style
        )
        Text(
            text = "Dark Mode",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f) // Fills remaining horizontal space
                .padding(start = 16.dp)
        )
        Switch(
            checked = isDarkMode,
            onCheckedChange = onDarkModeChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        )
    }
}

/**
 * Groups general settings actions like "Settings" and "About App".
 */
@Composable
fun SettingsActionsCard(
    modifier: Modifier = Modifier,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onEditProfileClick: () -> Unit = {}
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            SettingsItem(
                icon = Icons.Default.Edit,
                text = "Edit Profile",
                onClick = onEditProfileClick
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = DividerDefaults.Thickness,
                color = DividerDefaults.color
            )
            SettingsItem(
                icon = Icons.Default.Settings,
                text = "Settings",
                onClick = onSettingsClick
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = DividerDefaults.Thickness,
                color = DividerDefaults.color
            )
            SettingsItem(
                icon = Icons.Default.Info,
                text = "About App",
                onClick = onAboutClick
            )
        }
    }
}

/**
 * A separate card for the "Log Out" action.
 */
@Composable
fun LogoutCard(
    modifier: Modifier = Modifier,
    onSignOut: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        SettingsItem(
            icon = Icons.AutoMirrored.Filled.Logout,
            text = "Log Out",
            tint = MaterialTheme.colorScheme.error, // Use error color for destructive actions
            onClick = onSignOut // Trigger the provided sign-out function.
        )
    }
}

/**
 * Reusable row for a single clickable settings item (icon + text).
 */
@Composable
fun SettingsItem(
    icon: ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color = LocalContentColor.current,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = tint
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            fontSize = 17.sp,
        )
    }
}

/*================================== Previews ================================== */
// Previews for testing the UI in light and dark modes.
@Preview(showBackground = true, name = "Light Mode")
@Composable
fun ProfileScreenPreview() {
    MAPUTSTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            // Provide empty lambdas for actions in the preview.
            ProfileScreen(
                username = "benarief29",
                email = "benarief29@gmail.com",
                isDarkMode = false,
                onDarkModeChange = {},
                onSignOut = {},
                onNavigateToSettings = {},
                onNavigateToAbout = {},
                onEditProfile = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Dark Mode")
@Composable
fun ProfileScreenPreviewDark() {
    MAPUTSTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            // Provide empty lambdas for actions in the preview.
            ProfileScreen(
                username = "fernando",
                email = "fernando@facewell.com",
                isDarkMode = true,
                onDarkModeChange = {},
                onSignOut = {},
                onNavigateToSettings = {},
                onNavigateToAbout = {},
                onEditProfile = {}
            )
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. @Composable: Marks a function as a reusable Jetpack Compose UI component.
 *
 * 2. remember: Stores a value during initial composition and keeps it across recompositions.
 *
 * 3. LazyColumn: Efficiently renders only the items visible on screen, ideal for long lists.
 *
 * 4. () -> Unit: A function type for a lambda. It takes no parameters and returns nothing (Unit). Used for event callbacks like onClick.
 *
 * * 5. @Preview: Annotation to show a preview of a Composable in the Android Studio IDE without running on a device.
 *
 * 6. Modifier: An ordered, immutable collection of elements that decorate or add behavior (e.g., padding, size, click listeners) to Composables.

 *
 * 7. State Hoisting: A pattern of moving state up to a common ancestor to make a component stateless. The state is passed down, and events are passed up.
 */