package com.example.map_kelompok_b_uts.ui.main.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map_kelompok_b_uts.ui.navigation.Screen
import com.example.map_kelompok_b_uts.ui.navigation.bottomNavItems
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme

/*================================== Bottom Navigation Bar ================================== */
/**
 * App's main bottom navigation bar using Material 3 components.
 */
@Composable
fun BottomNavigationBar(
    selectedRoute: String,
    onRouteSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        // Adds a subtle shadow matching Material 3 guidelines.
        tonalElevation = 8.dp
    ) {
        // Loop through our predefined list of nav items to create each button.
        bottomNavItems.forEach { screen ->
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title
                    )
                },
                label = {
                    Text(
                        text = screen.title,
                        fontSize = 12.sp
                    )
                },
                // This boolean determines if the item is visually highlighted.
                selected = selectedRoute == screen.route,
                onClick = { onRouteSelected(screen.route) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

/*================================== Preview Composables ================================== */

@Preview(name = "Bottom Navigation Light", showBackground = true)
@Composable
private fun BottomNavigationBarPreviewLight() {
    MAPUTSTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            BottomNavigationBar(
                selectedRoute = Screen.Dashboard.route,
                onRouteSelected = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            )
        }
    }
}

@Preview(name = "Bottom Navigation Dark", showBackground = true)
@Composable
private fun BottomNavigationBarPreviewDark() {
    MAPUTSTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            BottomNavigationBar(
                selectedRoute = Screen.FaceDetection.route,
                onRouteSelected = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            )
        }
    }
}


/*================================== More Explanation ================================== */
/*
 * 1. NavigationBar: The Material 3 container for bottom navigation items.
 *
 * 2. NavigationBarItem: Represents a single destination (icon + label) in the NavigationBar.
 *
 * 3. tonalElevation: Adds a subtle tint and shadow to a surface based on its elevation.
 *
 * 4. forEach: A standard Kotlin function to iterate over items in a list or collection.
 */