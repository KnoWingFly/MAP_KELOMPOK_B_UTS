package com.example.map_kelompok_b_uts.sensors

import android.util.Log
import kotlin.math.roundToInt

data class SleepAnalysisResult(
    val totalMinutes: Long,
    val remMinutes: Int,
    val deepSleepMinutes: Int,
    val lightSleepMinutes: Int,
    val awakeMinutes: Int,
    val efficiency: Float,
    val disturbances: Int,
    val sleepCycles: Int,
    val score: Int,
    val category: String
)

object SleepAnalyzer {

    private const val MOVEMENT_THRESHOLD_AWAKE = 3.0f
    private const val MOVEMENT_THRESHOLD_LIGHT = 1.5f
    private const val SOUND_THRESHOLD_AWAKE = 30f
    private const val SOUND_THRESHOLD_ACTIVE = 15f

    private const val CYCLE_DURATION_MINUTES = 90

    fun analyze(
        totalMinutes: Long,
        snapshots: List<SensorSnapshot>,
        userAverageSleepHours: Float = 7.5f
    ): SleepAnalysisResult {

        if (totalMinutes <= 0) {
            return generateFallbackResult(1)
        }

        if (snapshots.isEmpty() || snapshots.size < 2) {
            Log.w("SleepAnalyzer", "Insufficient snapshots (${snapshots.size}), using fallback")
            return generateFallbackResult(totalMinutes)
        }

        val stages = classifySleepStages(snapshots)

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

        Log.d("SleepAnalyzer", "Analysis: total=${totalMinutes}m, awake=${awakeMinutes}m, " +
                "rem=${remMinutes}m, deep=${deepSleepMinutes}m, light=${lightSleepMinutes}m, " +
                "efficiency=${efficiency}%, disturbances=${disturbances}, cycles=${sleepCycles}, score=${score}")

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

    private fun classifySleepStages(snapshots: List<SensorSnapshot>): List<SleepStage> {
        return snapshots.map { snapshot ->
            when {
                snapshot.movementIntensity > MOVEMENT_THRESHOLD_AWAKE ||
                        snapshot.soundLevel > SOUND_THRESHOLD_AWAKE -> {
                    SleepStage.AWAKE
                }

                snapshot.movementIntensity < 0.3f && snapshot.soundLevel < 5f -> {
                    SleepStage.DEEP
                }

                snapshot.movementIntensity < MOVEMENT_THRESHOLD_LIGHT &&
                        snapshot.soundLevel > SOUND_THRESHOLD_ACTIVE &&
                        snapshot.soundLevel < SOUND_THRESHOLD_AWAKE -> {
                    SleepStage.REM
                }

                else -> {
                    SleepStage.LIGHT
                }
            }
        }
    }

    private fun countDisturbances(snapshots: List<SensorSnapshot>): Int {
        var count = 0
        for (i in 1 until snapshots.size) {
            val prev = snapshots[i - 1]
            val curr = snapshots[i]

            val movementSpike = curr.movementIntensity > prev.movementIntensity + 2.0f
            val soundSpike = curr.soundLevel > prev.soundLevel + 20f

            if (movementSpike || soundSpike) {
                count++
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