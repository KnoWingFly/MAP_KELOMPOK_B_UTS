package com.example.map_kelompok_b_uts.ui.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface


/**
 * Profile screen placeholder showing only the title text in the center.
 */
@Composable

fun ProfileScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "profile screen fheufe")
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    MAPUTSTheme (darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreviewDark() {
    MAPUTSTheme (darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreen()
        }
    }
}


