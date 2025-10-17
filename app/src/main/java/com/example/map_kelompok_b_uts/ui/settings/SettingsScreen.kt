package com.example.map_kelompok_b_uts.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme

/*================================== Settings Screen ================================== */
/**
 * Settings screen that displays various app configuration options.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    notificationsEnabled: Boolean = true,
    onNotificationsChange: (Boolean) -> Unit = {}
) {
    // State for various settings toggles and selections. `remember` keeps state across recompositions.
    var pushNotifications by remember { mutableStateOf(notificationsEnabled) }
    var emailNotifications by remember { mutableStateOf(false) }
    var autoBackup by remember { mutableStateOf(true) }
    var biometricAuth by remember { mutableStateOf(false) }
    var analyticsConsent by remember { mutableStateOf(true) }

    // State to control the visibility of dialogs.
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("English") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- Notifications Section ---
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(text = "Notifications")
            }
            item {
                SettingsCard {
                    SettingsSwitchItem(
                        icon = Icons.Default.Notifications,
                        title = "Push Notifications",
                        description = "Receive app notifications",
                        checked = pushNotifications,
                        onCheckedChange = {
                            pushNotifications = it
                            onNotificationsChange(it) // Hoist state change up
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchItem(
                        icon = Icons.Default.Email,
                        title = "Email Notifications",
                        description = "Receive updates via email",
                        checked = emailNotifications,
                        onCheckedChange = { emailNotifications = it }
                    )
                }
            }

            // --- Preferences Section ---
            item {
                SectionHeader(text = "Preferences")
            }
            item {
                SettingsCard {
                    SettingsClickableItem(
                        icon = Icons.Default.Language,
                        title = "Language",
                        description = selectedLanguage,
                        onClick = { showLanguageDialog = true } // Trigger dialog
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchItem(
                        icon = Icons.Default.Cloud,
                        title = "Auto Backup",
                        description = "Automatically backup your data",
                        checked = autoBackup,
                        onCheckedChange = { autoBackup = it }
                    )
                }
            }

            // --- Privacy & Security Section ---
            item {
                SectionHeader(text = "Privacy & Security")
            }
            item {
                SettingsCard {
                    SettingsSwitchItem(
                        icon = Icons.Default.Fingerprint,
                        title = "Biometric Authentication",
                        description = "Use fingerprint or face ID",
                        checked = biometricAuth,
                        onCheckedChange = { biometricAuth = it }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsClickableItem(
                        icon = Icons.Default.Lock,
                        title = "Privacy Policy",
                        description = "View our privacy policy",
                        onClick = { /* TODO: Navigate to Privacy Policy screen/URL */ }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchItem(
                        icon = Icons.Default.Analytics,
                        title = "Analytics & Diagnostics",
                        description = "Help improve the app",
                        checked = analyticsConsent,
                        onCheckedChange = { analyticsConsent = it }
                    )
                }
            }

            // --- Data Management Section ---
            item {
                SectionHeader(text = "Data Management")
            }
            item {
                SettingsCard {
                    SettingsClickableItem(
                        icon = Icons.Default.Storage,
                        title = "Clear Cache",
                        description = "Free up storage space",
                        onClick = { showClearCacheDialog = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsClickableItem(
                        icon = Icons.Default.CloudDownload,
                        title = "Download Data",
                        description = "Export your personal data",
                        onClick = { /* TODO: Handle data export logic */ }
                    )
                }
            }

            // Add bottom spacing for scroll padding
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // --- Dialogs (Conditionally rendered based on state) ---
    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = selectedLanguage,
            onLanguageSelected = { language ->
                selectedLanguage = language
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            icon = { Icon(Icons.Default.Storage, contentDescription = null) },
            title = { Text("Clear Cache?") },
            text = { Text("This will delete temporary files and free up storage space. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        // TODO: Implement actual cache clearing logic here
                        showClearCacheDialog = false
                    }
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) { Text("Cancel") }
            }
        )
    }
}

/*================================== UI Components (Private) ================================== */
/**
 * A simple text header to group related settings.
 */
@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
    )
}

/**
 * A styled Card container for grouping settings items.
 * @param content The composable content to display inside the card.
 */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        content = { Column(content = content) }
    )
}

/**
 * A reusable settings row with an icon, text, and a Switch control.
 */
@Composable
private fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
            )
        )
    }
}

/**
 * A reusable, clickable settings row that implies navigation or an action.
 */
@Composable
private fun SettingsClickableItem(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, "Navigate", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * A dialog for selecting the application language.
 */
@Composable
private fun LanguageSelectionDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf("English", "Bahasa Indonesia")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Language", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn {
                items(languages.size) { index ->
                    val language = languages[index]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected(language) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (language == currentLanguage),
                            onClick = { onLanguageSelected(language) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(language, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/*================================== Previews ================================== */
// Previews help visualize the component in light and dark modes without running the app.
@Preview(showBackground = true, name = "Settings Light Mode")
@Composable
private fun SettingsScreenPreview() {
    MAPUTSTheme(darkTheme = false) {
        Surface {
            SettingsScreen(onBackClick = {}, onNotificationsChange = {})
        }
    }
}

@Preview(showBackground = true, name = "Settings Dark Mode")
@Composable
private fun SettingsScreenPreviewDark() {
    MAPUTSTheme(darkTheme = true) {
        Surface {
            SettingsScreen(onBackClick = {}, onNotificationsChange = {})
        }
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. mutableStateOf: A Compose function that creates an observable state holder. When its value changes, any Composable reading it will be recomposed.
 *
 * 2. AlertDialog: A standard Material Design dialog for important prompts that require user action.
 *
 * 3. ColumnScope: A receiver scope that provides modifiers and properties specific to a Column, like `weight`. It's used here in the SettingsCard lambda.
 *
 * 4. Arrangement.spacedBy: A convenient way to add uniform spacing between all items in a Row or Column.
 */