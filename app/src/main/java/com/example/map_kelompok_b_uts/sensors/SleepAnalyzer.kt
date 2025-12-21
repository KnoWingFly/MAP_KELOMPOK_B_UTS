package com.example.map_kelompok_b_uts.sensors

import android.util.Log
import kotlin.math.roundToInt

/*================================== Sleep Analysis Result ==================================*/

/** Final result of sleep analysis including stages, efficiency, and quality score */
data class SleepAnalysisResult(
    val totalMinutes: Long,
    val remMinutes: Int,
    val deepSleepMinutes: Int,
    val lightSleepMinutes: Int,
    val awakeMinutes: Int,
    val efficiency: Float,         // Percentage of time spent actually sleeping
    val disturbances: Int,         // Number of significant wake-up events
    val sleepCycles: Int,          // Approximate number of 90-minute sleep cycles
    val score: Int,                // Overall quality score (0-100)
    val category: String           // Quality label: Excellent, Good, Fair, or Poor
)

/*================================== Sleep Analyzer ==================================*/

/**
 * Analyzes sensor snapshots to calculate sleep quality metrics.
 * Classifies sleep stages (Awake, Light, Deep, REM) based on movement and sound.
 */
object SleepAnalyzer {

    private const val CYCLE_DURATION_MINUTES = 90  // Average sleep cycle length

    fun analyze(
        totalMinutes: Long,
        snapshots: List<SensorSnapshot>,
        calibrationData: CalibrationData? = null,
        userAverageSleepHours: Float = 7.5f
    ): SleepAnalysisResult {

        if (totalMinutes <= 0) {
            return generateFallbackResult(1)
        }

        if (snapshots.isEmpty() || snapshots.size < 2) {
            Log.w("SleepAnalyzer", "Insufficient snapshots (${snapshots.size}), using fallback")
            return generateFallbackResult(totalMinutes)
        }

        val stages = classifySleepStages(snapshots, calibrationData)

        val awakeCount = stages.count { it == SleepStage.AWAKE }
        val remCount = stages.count { it == SleepStage.REM }
        val deepCount = stages.count { it == SleepStage.DEEP }
        val lightCount = stages.count { it == SleepStage.LIGHT }

        val minutesPerSnapshot = totalMinutes.toFloat() / snapshots.size

        val awakeMinutes = (awakeCount * minutesPerSnapshot).roundToInt().coerceAtLeast(0)
        val remMinutes = (remCount * minutesPerSnapshot).roundToInt().coerceAtLeast(0)
        val deepSleepMinutes = (deepCount * minutesPerSnapshot).roundToInt().coerceAtLeast(0)
        val lightSleepMinutes = (lightCount * minutesPerSnapshot).roundToInt().coerceAtLeast(0)

        val actualSleepMinutes = (totalMinutes - awakeMinutes).coerceAtLeast(0)
        val efficiency = if (totalMinutes > 0) {
            (actualSleepMinutes.toFloat() / totalMinutes * 100).coerceIn(0f, 100f)
        } else {
            0f
        }

        val disturbances = countDisturbances(snapshots).coerceAtLeast(0)

        val sleepCycles = (actualSleepMinutes / CYCLE_DURATION_MINUTES).toInt().coerceAtLeast(0)

        val score = calculateScore(
            totalMinutes = totalMinutes,
            efficiency = efficiency,
            deepSleepMinutes = deepSleepMinutes,
            disturbances = disturbances,
            userAverageSleepHours = userAverageSleepHours
        )

        val category = when {
            score >= 85 -> "Excellent"
            score >= 70 -> "Good"
            score >= 50 -> "Fair"
            else -> "Poor"
        }

       /* Log.d("SleepAnalyzer", "Analysis: total=${totalMinutes}m, awake=${awakeMinutes}m, " +
                "rem=${remMinutes}m, deep=${deepSleepMinutes}m, light=${lightSleepMinutes}m, " +
                "efficiency=${efficiency}%, disturbances=${disturbances}, cycles=${sleepCycles}, score=${score}")*/

        return SleepAnalysisResult(
            totalMinutes = totalMinutes,
            remMinutes = remMinutes,
            deepSleepMinutes = deepSleepMinutes,
            lightSleepMinutes = lightSleepMinutes,
            awakeMinutes = awakeMinutes,
            efficiency = efficiency,
            disturbances = disturbances,
            sleepCycles = sleepCycles,
            score = score,
            category = category
        )
    }

    private fun classifySleepStages(
        snapshots: List<SensorSnapshot>,
        calibrationData: CalibrationData?
    ): List<SleepStage> {
        // Calculate adaptive thresholds based on calibration
        val movementBaseline = calibrationData?.movementBaseline ?: 0.5f
        val movementStdDev = calibrationData?.movementStdDev ?: 0.3f
        val soundBaseline = calibrationData?.soundBaseline ?: 5f
        val soundStdDev = calibrationData?.soundStdDev ?: 3f

        // Adaptive thresholds
        val awakeMovementThreshold = movementBaseline + (3.0f * movementStdDev)
        val lightMovementThreshold = movementBaseline + (1.5f * movementStdDev)
        val deepMovementThreshold = movementBaseline + (0.5f * movementStdDev)
        
        val awakeSoundThreshold = soundBaseline + (2.5f * soundStdDev)
        val activeSoundThreshold = soundBaseline + (1.0f * soundStdDev)
        val deepSoundThreshold = soundBaseline + (0.5f * soundStdDev)

        Log.d("SleepAnalyzer", "Using adaptive thresholds:")
        Log.d("SleepAnalyzer", "  Movement - Awake: $awakeMovementThreshold, Light: $lightMovementThreshold, Deep: $deepMovementThreshold")
        Log.d("SleepAnalyzer", "  Sound - Awake: $awakeSoundThreshold, Active: $activeSoundThreshold, Deep: $deepSoundThreshold")

        return snapshots.map { snapshot ->
            when {
                // AWAKE: high movement OR loud sound
                snapshot.movementIntensity > awakeMovementThreshold ||
                        snapshot.soundLevel > awakeSoundThreshold -> {
                    SleepStage.AWAKE
                }

                // DEEP: very low movement AND very quiet
                snapshot.movementIntensity < deepMovementThreshold && 
                        snapshot.soundLevel < deepSoundThreshold -> {
                    SleepStage.DEEP
                }

                // REM: low movement but moderate sound activity
                snapshot.movementIntensity < lightMovementThreshold &&
                        snapshot.soundLevel > activeSoundThreshold &&
                        snapshot.soundLevel < awakeSoundThreshold -> {
                    SleepStage.REM
                }

                // LIGHT: everything else
                else -> {
                    SleepStage.LIGHT
                }
            }
        }
    }

    private fun countDisturbances(snapshots: List<SensorSnapshot>): Int {
        if (snapshots.size < 3) return 0
        
        var count = 0
        var isInWakePeriod = false
        
        // Calculate moving average for comparison
        for (i in 2 until snapshots.size) {
            val recentMovement = (snapshots[i-2].movementIntensity + snapshots[i-1].movementIntensity) / 2
            val recentSound = (snapshots[i-2].soundLevel + snapshots[i-1].soundLevel) / 2
            val curr = snapshots[i]

            // Detect significant spikes relative to recent average
            val movementSpike = curr.movementIntensity > recentMovement + 2.5f
            val soundSpike = curr.soundLevel > recentSound + 12f

            val isHighActivity = movementSpike || soundSpike
            
            // Count continuous wake periods: start of new wake period increases count
            if (isHighActivity && !isInWakePeriod) {
                count++
                isInWakePeriod = true
            } else if (!isHighActivity && isInWakePeriod) {
                // End of wake period
                isInWakePeriod = false
            }
        }
        return count
    }

    private fun calculateScore(
        totalMinutes: Long,
        efficiency: Float,
        deepSleepMinutes: Int,
        disturbances: Int,
        userAverageSleepHours: Float
    ): Int {
        if (totalMinutes <= 0) {
            return 0
        }

        val totalHours = totalMinutes / 60f

        val durationScore = when {
            totalHours < 4 -> 20
            totalHours < 6 -> 40
            totalHours in 6.0..9.0 -> 100
            totalHours > 10 -> 70
            else -> 60
        } * 0.4f

        val efficiencyScore = if (efficiency.isNaN() || efficiency.isInfinite()) {
            0f
        } else {
            (efficiency / 100f * 100) * 0.3f
        }

        val deepSleepPercentage = if (totalMinutes > 0) {
            (deepSleepMinutes.toFloat() / totalMinutes * 100)
        } else {
            0f
        }

        val qualityScore = when {
            deepSleepPercentage >= 20 -> 100
            deepSleepPercentage >= 15 -> 85
            deepSleepPercentage >= 10 -> 70
            else -> 50
        } * 0.15f

        val targetHours = if (userAverageSleepHours > 0) userAverageSleepHours else 7.5f
        val deviation = kotlin.math.abs(totalHours - targetHours)
        val consistencyScore = when {
            deviation < 0.5f -> 100
            deviation < 1.0f -> 85
            deviation < 2.0f -> 70
            else -> 50
        } * 0.15f

        val disturbancePenalty = (disturbances * 2).coerceAtMost(20)

        val rawScore = durationScore + efficiencyScore + qualityScore + consistencyScore - disturbancePenalty

        val finalScore = if (rawScore.isNaN() || rawScore.isInfinite()) {
            50
        } else {
            rawScore.toInt().coerceIn(0, 100)
        }

        return finalScore
    }

    private fun generateFallbackResult(totalMinutes: Long): SleepAnalysisResult {
        val totalHours = totalMinutes / 60f

        val remMinutes = (totalMinutes * 0.23f).roundToInt()
        val deepSleepMinutes = (totalMinutes * 0.20f).roundToInt()
        val lightSleepMinutes = (totalMinutes * 0.52f).roundToInt()
        val awakeMinutes = (totalMinutes * 0.05f).roundToInt()

        val efficiency = 95f
        val disturbances = 2
        val sleepCycles = (totalMinutes / CYCLE_DURATION_MINUTES).toInt()

        val score = when {
            totalHours < 4 -> 30
            totalHours < 6 -> 50
            totalHours in 6.0..9.0 -> 85
            totalHours > 9 -> 70
            else -> 60
        }

        val category = when {
            score >= 85 -> "Excellent"
            score >= 70 -> "Good"
            score >= 50 -> "Fair"
            else -> "Poor"
        }

        return SleepAnalysisResult(
            totalMinutes = totalMinutes,
            remMinutes = remMinutes,
            deepSleepMinutes = deepSleepMinutes,
            lightSleepMinutes = lightSleepMinutes,
            awakeMinutes = awakeMinutes,
            efficiency = efficiency,
            disturbances = disturbances,
            sleepCycles = sleepCycles,
            score = score,
            category = category
        )
    }

    private enum class SleepStage {
        AWAKE, LIGHT, DEEP, REM
    }
}