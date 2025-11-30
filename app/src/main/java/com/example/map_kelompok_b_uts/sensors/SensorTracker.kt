package com.example.map_kelompok_b_uts.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.example.map_kelompok_b_uts.notifications.SleepSessionService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.threeten.bp.LocalDateTime
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class SensorSnapshot(
    val timestamp: LocalDateTime,
    val movementIntensity: Float,
    val soundLevel: Float
)

data class CalibrationData(
    val movementBaseline: Float,
    val movementStdDev: Float,
    val soundBaseline: Float,
    val soundStdDev: Float,
    val movementThreshold: Float,
    val soundThreshold: Float
)

class SensorTracker(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var audioRecord: AudioRecord? = null
    private val sampleRate = 44100
    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(8192)

    private val snapshots = mutableListOf<SensorSnapshot>()
    private val _snapshotsFlow = MutableStateFlow<List<SensorSnapshot>>(emptyList())
    private var trackingJob: Job? = null
    private var calibrationJob: Job? = null
    private var isTracking = false
    private var isSleepSessionActive = false

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    private val _audioPermissionDenied = MutableStateFlow(false)
    val audioPermissionDenied: StateFlow<Boolean> = _audioPermissionDenied.asStateFlow()

    // Calibration data storage
    private var calibrationData: CalibrationData? = null
    private val soundCalibrationReadings = mutableListOf<Float>()
    private val movementCalibrationReadings = mutableListOf<Float>()
    
    private val CALIBRATION_DURATION_MS = 60000L
    private val CALIBRATION_INTERVAL_MS = 2000L
    private val SOUND_PERCENTILE = 0.75f
    private val MOVEMENT_SENSITIVITY_MULTIPLIER = 2.5f
    private val SOUND_SENSITIVITY_MULTIPLIER = 2.0f

    // Movement tracking with smoothing
    private var lastAccelX = 0f
    private var lastAccelY = 0f
    private var lastAccelZ = 0f
    private var currentMovementIntensity = 0f
    private val movementHistory = mutableListOf<Float>()
    private val MOVEMENT_HISTORY_SIZE = 10

    /**
     * Set whether a sleep session is currently active
     * This prevents the tracker from starting during sleep sessions
     */
    fun setSleepSessionActive(active: Boolean) {
        isSleepSessionActive = active
        Log.d("SensorTracker", "Sleep session active flag set to: $active")
    }

    fun startTracking(coroutineScope: CoroutineScope) {
        // Check if sleep session is active before starting tracking
        if (isSleepSessionActive) {
            Log.w("SensorTracker", "Cannot start tracking: Sleep session is active")
            return
        }

        if (isTracking) return

        isTracking = true
        snapshots.clear()
        _snapshotsFlow.value = emptyList()
        soundCalibrationReadings.clear()
        movementCalibrationReadings.clear()
        movementHistory.clear()
        calibrationData = null
        _isCalibrating.value = true
        _audioPermissionDenied.value = false

        sensorManager.registerListener(
            this,
            accelerometer,
            SensorManager.SENSOR_DELAY_NORMAL
        )

        startAudioRecording()

        calibrationJob = coroutineScope.launch {
            val endTime = System.currentTimeMillis() + CALIBRATION_DURATION_MS
            Log.d("SensorTracker", "Starting calibration for movement and sound (1 minute)...")

            while (System.currentTimeMillis() < endTime && isTracking) {
                // Capture sound level
                val soundLevel = getCurrentSoundLevel(isCalibrating = true)
                if (soundLevel > 0) {
                    soundCalibrationReadings.add(soundLevel)
                }

                // Capture movement intensity
                if (currentMovementIntensity > 0) {
                    movementCalibrationReadings.add(currentMovementIntensity)
                }

                delay(CALIBRATION_INTERVAL_MS)
            }

            // Calculate calibration baselines and thresholds
            calibrationData = calculateCalibrationData()

            _isCalibrating.value = false
            calibrationData?.let { data ->
                Log.d("SensorTracker", "Calibration complete:")
                Log.d("SensorTracker", "  Movement: baseline=${data.movementBaseline}, stdDev=${data.movementStdDev}, threshold=${data.movementThreshold}")
                Log.d("SensorTracker", "  Sound: baseline=${data.soundBaseline}, stdDev=${data.soundStdDev}, threshold=${data.soundThreshold}")
            }

            if (isTracking) {
                startSnapshotCapture(coroutineScope)
            }
        }
    }

    private fun calculateCalibrationData(): CalibrationData {
        // Movement calibration
        val movementBaseline = if (movementCalibrationReadings.isNotEmpty()) {
            movementCalibrationReadings.average().toFloat()
        } else {
            0.2f // default baseline
        }

        val movementStdDev = if (movementCalibrationReadings.size > 1) {
            calculateStdDev(movementCalibrationReadings, movementBaseline)
        } else {
            0.3f // default std dev
        }

        val movementThreshold = movementBaseline + (MOVEMENT_SENSITIVITY_MULTIPLIER * movementStdDev)

        // Sound calibration using percentile
        val soundBaseline = if (soundCalibrationReadings.isNotEmpty()) {
            calculatePercentile(soundCalibrationReadings, SOUND_PERCENTILE)
        } else {
            5f // default baseline
        }

        val soundStdDev = if (soundCalibrationReadings.size > 1) {
            calculateStdDev(soundCalibrationReadings, soundBaseline)
        } else {
            3f // default std dev
        }

        val soundThreshold = soundBaseline + (SOUND_SENSITIVITY_MULTIPLIER * soundStdDev)

        return CalibrationData(
            movementBaseline = movementBaseline,
            movementStdDev = movementStdDev,
            soundBaseline = soundBaseline,
            soundStdDev = soundStdDev,
            movementThreshold = movementThreshold,
            soundThreshold = soundThreshold
        )
    }

    private fun calculatePercentile(values: List<Float>, percentile: Float): Float {
        if (values.isEmpty()) return 0f
        val sorted = values.sorted()
        val index = (sorted.size * percentile).toInt().coerceIn(0, sorted.size - 1)
        return sorted[index]
    }

    private fun calculateStdDev(values: List<Float>, mean: Float): Float {
        if (values.size < 2) return 0f
        val variance = values.map { (it - mean).pow(2) }.average().toFloat()
        return sqrt(variance)
    }

    private fun startSnapshotCapture(coroutineScope: CoroutineScope) {
        trackingJob = coroutineScope.launch {
            captureSnapshot()

            while (isTracking) {
                delay(20000L)
                captureSnapshot()
            }
        }
        Log.d("SensorTracker", "Started snapshot capture")
    }

    fun stopTracking(): List<SensorSnapshot> {
        if (!isTracking) return snapshots.toList()

        isTracking = false
        calibrationJob?.cancel()
        trackingJob?.cancel()

        sensorManager.unregisterListener(this)
        stopAudioRecording()

        Log.d("SensorTracker", "Stopped tracking. Total snapshots: ${snapshots.size}")
        return snapshots.toList()
    }

    private fun startAudioRecording() {
        try {
            if (bufferSize == AudioRecord.ERROR_BAD_VALUE || bufferSize == AudioRecord.ERROR) {
                Log.e("SensorTracker", "Invalid buffer size for audio recording")
                return
            }

            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            if (audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
                audioRecord?.startRecording()
                Log.d("SensorTracker", "Audio recording started")
                _audioPermissionDenied.value = false
            } else {
                Log.e("SensorTracker", "AudioRecord not initialized properly")
                audioRecord?.release()
                audioRecord = null
                _audioPermissionDenied.value = true
            }
        } catch (e: SecurityException) {
            Log.e("SensorTracker", "No audio permission", e)
            audioRecord = null
            _audioPermissionDenied.value = true
        } catch (e: Exception) {
            Log.e("SensorTracker", "Failed to start audio recording", e)
            audioRecord?.release()
            audioRecord = null
            _audioPermissionDenied.value = true
        }
    }

    private fun stopAudioRecording() {
        try {
            if (audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
                audioRecord?.stop()
            }
            audioRecord?.release()
            audioRecord = null
        } catch (e: Exception) {
            Log.e("SensorTracker", "Error stopping audio", e)
        }
    }

    private fun captureSnapshot() {
        val rawSoundLevel = getCurrentSoundLevel(isCalibrating = false)
        val calData = calibrationData

        // Use calibrated baseline for relative sound level
        val soundBaseline = calData?.soundBaseline ?: 0f
        val relativeSoundLevel = (rawSoundLevel - soundBaseline).coerceAtLeast(0f)

        // Get smoothed movement intensity
        val smoothedMovement = if (movementHistory.isNotEmpty()) {
            movementHistory.average().toFloat()
        } else {
            currentMovementIntensity
        }

        val snapshot = SensorSnapshot(
            timestamp = LocalDateTime.now(),
            movementIntensity = smoothedMovement,
            soundLevel = relativeSoundLevel
        )
        snapshots.add(snapshot)
        _snapshotsFlow.value = snapshots.toList()

        Log.d("SensorTracker", "Snapshot: movement=${smoothedMovement}, " +
                "raw_sound=${rawSoundLevel}, " +
                "baseline=${soundBaseline}, " +
                "rel_sound=${relativeSoundLevel}")
    }

    private fun getCurrentSoundLevel(isCalibrating: Boolean): Float {
        val audioRecord = this.audioRecord ?: return 0f

        return try {
            val buffer = ShortArray(bufferSize)
            val readSize = audioRecord.read(buffer, 0, bufferSize)

            if (readSize > 0) {
                // Use RMS instead of max amplitude for more stable reading
                var sumSquares = 0.0
                for (i in 0 until readSize) {
                    val sample = buffer[i].toDouble()
                    sumSquares += sample * sample
                }

                val rms = sqrt(sumSquares / readSize)
                val normalizedRms = (rms / 32768.0).toFloat()

                val db = if (normalizedRms > 0) {
                    20 * kotlin.math.log10(normalizedRms)
                } else {
                    -96f
                }

                val scaledDb = ((db + 96) / 96 * 100).coerceIn(0f, 100f)

                if (!isCalibrating) {
                    Log.d("SensorTracker", "Audio: rms=$rms, normalized=$normalizedRms, db=$db, scaled=$scaledDb")
                }

                scaledDb
            } else {
                0f
            }
        } catch (e: Exception) {
            Log.e("SensorTracker", "Error reading audio", e)
            0f
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            val deltaX = abs(x - lastAccelX)
            val deltaY = abs(y - lastAccelY)
            val deltaZ = abs(z - lastAccelZ)

            val movement = sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ)

            // Get adaptive threshold from calibration
            val threshold = calibrationData?.movementThreshold ?: 0.5f

            currentMovementIntensity = if (movement > threshold) {
                movement.coerceIn(0f, 10f)
            } else {
                currentMovementIntensity * 0.9f
            }

            // Add to moving average buffer
            movementHistory.add(currentMovementIntensity)
            if (movementHistory.size > MOVEMENT_HISTORY_SIZE) {
                movementHistory.removeAt(0)
            }

            lastAccelX = x
            lastAccelY = y
            lastAccelZ = z
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

    fun getSnapshots(): List<SensorSnapshot> = snapshots.toList()

    fun getCurrentSnapshot(): SensorSnapshot? = snapshots.lastOrNull()

    fun getSnapshotsFlow(): StateFlow<List<SensorSnapshot>> = _snapshotsFlow.asStateFlow()

    fun getCalibrationData(): CalibrationData? = calibrationData
}