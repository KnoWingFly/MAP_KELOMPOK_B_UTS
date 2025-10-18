package com.example.map_kelompok_b_uts.ui.onboarding

import androidx.annotation.DrawableRes
import com.example.map_kelompok_b_uts.R

/*================================== Onboarding Data Model ================================== */
/**
 * Defines the structure for a single onboarding page.
 * A data class is just for holding data.
 */
data class OnboardingPage(
    val title: String,
    val description: String,
    @DrawableRes val image: Int
)

/**
 * A singleton object that acts as a static data source for the onboarding pages.
 */
object OnboardingData {

    /**
     * Returns the complete, hardcoded list of onboarding pages.
     */
    fun getPages(): List<OnboardingPage> {
        return listOf(
            OnboardingPage(
                title = "Welcome to FaceWell",
                description = "Your application for everyday life. Start your journey to a healthier, happier you by tracking your daily habits and understanding your well-being.",
                image = R.drawable.onboard_1
            ),
            OnboardingPage(
                title = "Your Application Everyday life",
                description = "Easily monitor your key wellness metrics, from hydration and sleep to mood and energy levels. FaceWell helps you build consistent, positive routines..",
                image = R.drawable.onboard_2
            ),
            OnboardingPage(
                title = "Your Application Everyday life",
                description = "Gain valuable insights into your lifestyle patterns and receive personalized tips to feel your best. Let's get started on your path to wellness!",
                image = R.drawable.onboard_3
            )
        )
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. data class: A concise Kotlin class for holding data; auto-generates boilerplate like equals() and toString().
 *
 * 2. @DrawableRes: An annotation that tells Android Studio this Int must be a valid drawable resource reference (e.g., R.drawable.image).
 *
 * 3. object: A keyword in Kotlin to create a singleton instance of a class, ensuring only one exists.
 */