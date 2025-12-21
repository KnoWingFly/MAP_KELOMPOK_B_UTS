package com.example.map_kelompok_b_uts.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.map_kelompok_b_uts.services.StepCounterService
import kotlinx.coroutines.delay

/*================================== Activity Tracking Worker ==================================*/

/**
 * WorkManager worker for periodic activity tracking data sync
 * This provides a fallback mechanism when the foreground service is killed
 */
class ActivityTrackingWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            Log.d("ActivityTrackingWorker", "Starting periodic sync check")

            // Check if the step counter service is still running
            if (!StepCounterService.isServiceRunning()) {
                Log.w("ActivityTrackingWorker", "Step counter service is not running")
                
                // Check if tracking should be enabled
                val prefs = applicationContext.getSharedPreferences("wellness_prefs", Context.MODE_PRIVATE)
                val shouldBeTracking = prefs.getBoolean("step_tracking_enabled", false)
                
                if (shouldBeTracking) {
                    Log.d("ActivityTrackingWorker", "Attempting to restart step counter service")
                    StepCounterService.startService(applicationContext)
                    
                    // Give it a moment to start
                    delay(1000)
                    
                    if (StepCounterService.isServiceRunning()) {
                        Log.d("ActivityTrackingWorker", "Service restarted successfully")
                    } else {
                        Log.e("ActivityTrackingWorker", "Failed to restart service")
                    }
                }
            } else {
                Log.d("ActivityTrackingWorker", "Step counter service is running normally")
            }

            // Additional sync operations can be added here
            // For example, syncing cached data to Firestore

            Result.success()
        } catch (e: Exception) {
            Log.e("ActivityTrackingWorker", "Error in activity tracking worker", e)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "ActivityTrackingWork"
    }
}
