package com.example.map_kelompok_b_uts.viewmodel

import androidx.annotation.DrawableRes
import com.example.map_kelompok_b_uts.R

// Data class that defines the structure for a single onboarding screen.
data class OnboardingPage(
    // The main title
    val title: String,

    // The Description
    val description: String,

    // The drawable resource ID for the image displayed on the page.
    @DrawableRes val image: Int
)

// Singleton object that provides the data source for the onboarding screens.
object OnboardingData {

    // Function to get the predefined list of onboarding pages.
    fun getPages(): List<OnboardingPage> {
        return listOf(
            OnboardingPage(
                title = "Welcome to FaceWell",
                description = "Your application everyday life. Lorem ipsum dolor sit amet, consectetur adipiscing dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip.",
                image = R.drawable.onboard_1
            ),
            OnboardingPage(
                title = "Your Application Everyday life",
                description = "Lorem ipsum dolor sit amet, consectetur adipiscing dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip.",
                image = R.drawable.onboard_2
            ),
            OnboardingPage(
                title = "Your Application Everyday life",
                description = "Lorem ipsum dolor sit amet, consectetur adipiscing dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip.",
                image = R.drawable.onboard_3
            )
        )
    }
}