package com.example.map_kelompok_b_uts.data.model

/*================================== User Profile Models ==================================*/

/** Basic user account info stored in Firestore */
data class UserProfile(
    val userId: String = "",
    val email: String = "",
    val username: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val profileCompleted: Boolean = false
)

/** User's health and fitness data used for personalized wellness goals */
data class HealthProfile(
    val age: Int? = null,
    val gender: String? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val activityLevel: String? = null,
    val bmi: Double? = null,
    val bmiCategory: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    // Calculates BMI and returns the value with a category label
    fun calculateBMI(): Pair<Double?, String?> {
        return if (height != null && weight != null && height > 0) {
            val heightInMeters = height / 100.0
            val calculatedBmi = weight / (heightInMeters * heightInMeters)
            val category = when {
                calculatedBmi < 18.5 -> "Underweight"
                calculatedBmi < 25.0 -> "Normal"
                calculatedBmi < 30.0 -> "Overweight"
                else -> "Obese"
            }
            Pair(calculatedBmi, category)
        } else {
            Pair(null, null)
        }
    }
}

/** Physical activity level options for health profile */
enum class ActivityLevel(val displayName: String) {
    SEDENTARY("Sedentary (Little or no exercise)"),
    LIGHT("Light (Exercise 1-3 days/week)"),
    MODERATE("Moderate (Exercise 3-5 days/week)"),
    ACTIVE("Active (Exercise 6-7 days/week)"),
    VERY_ACTIVE("Very Active (Physical job or 2x training)")
}

/** Gender options for health profile */
enum class Gender(val displayName: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other")
}