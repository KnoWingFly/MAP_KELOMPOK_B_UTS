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
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.threeten.bp.LocalDateTime
import kotlin.math.abs
import kotlin.math.sqrt

data class SensorSnapshot(
    val timestamp: LocalDateTime,
    val movementIntensity: Float,
    val soundLevel: Float
)

class SensorTracker(context: Context) : SensorEventListener {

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

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    private var ambientSoundBaseline = 0f
    private val calibrationReadings = mutableListOf<Float>()
    private val CALIBRATION_DURATION_MS = 60000L
    private val CALIBRATION_INTERVAL_MS = 5000L

    private var lastAccelX = 0f
    private var lastAccelY = 0f
    private var lastAccelZ = 0f
    private var currentMovementIntensity = 0f

    private val movementThreshold = 0.5f

    fun startTracking(coroutineScope: CoroutineScope) {
        if (isTracking) return

        isTracking = true
        snapshots.clear()
        _snapshotsFlow.value = emptyList()
        calibrationReadings.clear()
        ambientSoundBaseline = 0f
        _isCalibrating.value = true

        sensorManager.registerListener(
            this,
            accelerometer,
            SensorManager.SENSOR_DELAY_NORMAL
        )

        startAudioRecording()

        calibrationJob = coroutineScope.launch {
            val endTime = System.currentTimeMillis() + CALIBRATION_DURATION_MS
            Log.d("SensorTracker", "Starting ambient sound calibration for 1 minute...")

            while (System.currentTimeMillis() < endTime && isTracking) {
                val soundLevel = getCurrentSoundLevel(isCalibrating = true)
                if (soundLevel > 0) {
                    calibrationReadings.add(soundLevel)
                }
                delay(CALIBRATION_INTERVAL_MS)
            }

            if (calibrationReadings.isNotEmpty()) {
                ambientSoundBaseline = calibrationReadings.average().toFloat()
            } else {
                ambientSoundBaseline = 0f
            }

            _isCalibrating.value = false
            Log.d("SensorTracker", "Calibration complete. Ambient baseline set to: $ambientSoundBaseline")

            if (isTracking) {
                startSnapshotCapture(coroutineScope)
            }
        }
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
            } else {
                Log.e("SensorTracker", "AudioRecord not initialized properly")
                audioRecord?.release()
                audioRecord = null
            }
        } catch (e: SecurityException) {
            Log.e("SensorTracker", "No audio permission", e)
            audioRecord = null
        } catch (e: Exception) {
            Log.e("SensorTracker", "Failed to start audio recording", e)
            audioRecord?.release()
            audioRecord = null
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
        val relativeSoundLevel = (rawSoundLevel - ambientSoundBaseline).coerceAtLeast(0f)

        val snapshot = SensorSnapshot(
            timestamp = LocalDateTime.now(),
            movementIntensity = currentMovementIntensity,
            soundLevel = relativeSoundLevel
        )
        snapshots.add(snapshot)
        _snapshotsFlow.value = snapshots.toList()

        Log.d("SensorTracker", "Snapshot: movement=${currentMovementIntensity}, " +
                "raw_sound=${rawSoundLevel}, " +
                "baseline=${ambientSoundBaseline}, " +
                "rel_sound=${relativeSoundLevel}")
    }

    private fun getCurrentSoundLevel(isCalibrating: Boolean): Float {
        val audioRecord = this.audioRecord ?: return 0f

        return try {
            val buffer = ShortArray(bufferSize)
            val readSize = audioRecord.read(buffer, 0, bufferSize)

            if (readSize > 0) {
                var maxAmplitude = 0
                for (i in 0 until readSize) {
                    val amplitude = abs(buffer[i].toInt())
                    if (amplitude > maxAmplitude) {
                        maxAmplitude = amplitude
                    }
                }

                val normalizedAmplitude = maxAmplitude.toFloat() / 32768.0f

                val db = if (normalizedAmplitude > 0) {
                    20 * kotlin.math.log10(normalizedAmplitude)
                } else {
                    -96f
                }

                val scaledDb = ((db + 96) / 96 * 100).coerceIn(0f, 100f)

                if (!isCalibrating) {
                    Log.d("SensorTracker", "Audio: maxAmp=$maxAmplitude, normalized=$normalizedAmplitude, db=$db, scaled=$scaledDb")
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

            currentMovementIntensity = if (movement > movementThreshold) {
                movement.coerceIn(0f, 10f)
            } else {
                currentMovementIntensity * 0.9f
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
}