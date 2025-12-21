package com.example.map_kelompok_b_uts.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.map_kelompok_b_uts.services.StepCounterService

/*================================== Boot Receiver ==================================*/

/**
 * Broadcast receiver to restart step counter service after device reboot.
 * Checks if tracking was enabled before shutdown and auto-starts if so.
 */
class BootReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Device boot completed, checking if service should restart")
            
            // Check if user had the service running before reboot
            // You can use SharedPreferences to store this state
            val prefs = context.getSharedPreferences("wellness_prefs", Context.MODE_PRIVATE)
            val wasTrackingEnabled = prefs.getBoolean("step_tracking_enabled", false)
            
            if (wasTrackingEnabled) {
                Log.d("BootReceiver", "Auto-starting StepCounterService")
                StepCounterService.startService(context)
            } else {
                Log.d("BootReceiver", "Step tracking was disabled, not auto-starting")
            }
        }
    }
}
