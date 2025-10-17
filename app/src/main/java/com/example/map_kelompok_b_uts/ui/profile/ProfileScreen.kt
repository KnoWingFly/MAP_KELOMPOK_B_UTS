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

@Composable
fun ProfileScreen(
    email: String?,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onSignOut: () -> Unit // ADDED: A function to call when logout is clicked
) {
    val username = remember(email) {
        email?.substringBefore("@") ?: "User"
    }
    val userInitials = remember(email) {
        email?.substringBefore("@")?.take(3)?.uppercase() ?: "U.N"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 48.dp, bottom = 8.dp)
            )
        }

        item {
            ProfileHeader(
                name = username,
                email = email ?: "No email provided",
                userInitials = userInitials
            )
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DarkModeToggle(
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange
                )
                SettingsActionsCard()
                // UPDATED: Pass the onSignOut function to the LogoutCard
                LogoutCard(onSignOut = onSignOut)
            }
        }
    }
}

// ... (ProfileHeader and UserInfoCard are unchanged) ...
@Composable
fun ProfileHeader(name: String, email: String, userInitials: String) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxWidth()
    ) {
        Image(
            painter = painterResource(id = R.drawable.profile_land),
            contentDescription = "Profile background illustration",
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .padding(bottom = 56.dp),
            contentScale = ContentScale.Crop
        )

        UserInfoCard(
            name = name,
            email = email,
            userInitials = userInitials,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
        )
    }
}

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
                .rotate(-25f)
        )
        Text(
            text = "Dark Mode",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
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

@Composable
fun SettingsActionsCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            SettingsItem(
                icon = Icons.Default.Settings,
                text = "Settings",
                onClick = { /* TODO: Handle settings click */ }
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = DividerDefaults.Thickness,
                color = DividerDefaults.color
            )
            SettingsItem(
                icon = Icons.Default.Info,
                text = "About App",
                onClick = { /* TODO: Handle about app click */ }
            )
        }
    }
}

/**
 * A separate card for the "Log Out" action.
 * UPDATED: Now takes an onSignOut lambda to be executed on click.
 */
@Composable
fun LogoutCard(
    modifier: Modifier = Modifier,
    onSignOut: () -> Unit // ADDED
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        SettingsItem(
            icon = Icons.AutoMirrored.Filled.Logout,
            text = "Log Out",
            tint = MaterialTheme.colorScheme.error,
            onClick = onSignOut // UPDATED: Use the passed-in function
        )
    }
}

// ... (SettingsItem is unchanged) ...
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


@Preview(showBackground = true, name = "Light Mode")
@Composable
fun ProfileScreenPreview() {
    MAPUTSTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            // UPDATED: Provide an empty lambda for the preview
            ProfileScreen(
                email = "benarief29@gmail.com",
                isDarkMode = false,
                onDarkModeChange = {},
                onSignOut = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Dark Mode")
@Composable
fun ProfileScreenPreviewDark() {
    MAPUTSTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            // UPDATED: Provide an empty lambda for the preview
            ProfileScreen(
                email = "fernando.sunarto@facewell.com",
                isDarkMode = true,
                onDarkModeChange = {},
                onSignOut = {}
            )
        }
    }
}