package com.example.map_kelompok_b_uts.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/*================================== Permission Handler ==================================*/

/** Handles runtime permission checks and requests for sleep tracking and notifications */
object PermissionHandler {

    const val ACTIVITY_RECOGNITION_REQUEST_CODE = 100
    const val POST_NOTIFICATIONS_REQUEST_CODE = 101
    const val SLEEP_TRACKING_REQUEST_CODE = 1001
    const val ALL_PERMISSIONS_REQUEST_CODE = 1002

    val SLEEP_TRACKING_PERMISSIONS: Array<String>
        get() {
            val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            return permissions.toTypedArray()
        }

    fun checkSleepTrackingPermissions(context: Context): Boolean {
        return SLEEP_TRACKING_PERMISSIONS.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasActivityRecognitionPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun requestSleepTrackingPermissions(activity: Activity) {
        ActivityCompat.requestPermissions(
            activity,
            SLEEP_TRACKING_PERMISSIONS,
            SLEEP_TRACKING_REQUEST_CODE
        )
    }

    fun requestActivityRecognitionPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.ACTIVITY_RECOGNITION),
                ACTIVITY_RECOGNITION_REQUEST_CODE
            )
        }
    }

    fun requestNotificationPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                POST_NOTIFICATIONS_REQUEST_CODE
            )
        }
    }

    fun requestActivityAndNotificationPermissions(activity: Activity) {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (!hasActivityRecognitionPermission(activity)) {
                permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!hasNotificationPermission(activity)) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                activity,
                permissions.toTypedArray(),
                ALL_PERMISSIONS_REQUEST_CODE // Use a combined code
            )
        }
    }

    fun handlePermissionResult(
        requestCode: Int,
        grantResults: IntArray,
        onSleepTrackingGranted: () -> Unit = {},
        onSleepTrackingDenied: () -> Unit = {},
        onActivityRecognitionGranted: () -> Unit = {},
        onActivityRecognitionDenied: () -> Unit = {},
        onNotificationGranted: () -> Unit = {},
        onNotificationDenied: () -> Unit = {},
        onAllPermissionsGranted: () -> Unit = {},
        onAllPermissionsDenied: () -> Unit = {}
    ) {
        val allGranted = grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }

        when (requestCode) {
            SLEEP_TRACKING_REQUEST_CODE -> {
                if (allGranted) onSleepTrackingGranted() else onSleepTrackingDenied()
            }
            ACTIVITY_RECOGNITION_REQUEST_CODE -> {
                if (allGranted) onActivityRecognitionGranted() else onActivityRecognitionDenied()
            }
            POST_NOTIFICATIONS_REQUEST_CODE -> {
                if (allGranted) onNotificationGranted() else onNotificationDenied()
            }
            ALL_PERMISSIONS_REQUEST_CODE -> {
                if (allGranted) onAllPermissionsGranted() else onAllPermissionsDenied()
            }
        }
    }
}