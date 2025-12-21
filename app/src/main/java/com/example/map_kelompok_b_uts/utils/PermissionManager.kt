package com.example.map_kelompok_b_uts.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/*================================== Permission Manager ==================================*/

/**
 * Centralized permission manager for handling runtime permissions
 */
object PermissionManager {

    // Permission types
    object Permissions {
        const val CAMERA = Manifest.permission.CAMERA
        const val RECORD_AUDIO = Manifest.permission.RECORD_AUDIO
        const val ACTIVITY_RECOGNITION = Manifest.permission.ACTIVITY_RECOGNITION
        val POST_NOTIFICATIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else {
            null
        }
    }

    // Permission request codes
    object RequestCodes {
        const val CAMERA = 1001
        const val AUDIO = 1002
        const val ACTIVITY_RECOGNITION = 1003
        const val NOTIFICATIONS = 1004
        const val MULTIPLE_PERMISSIONS = 1005
    }

    /**
     * Check if a single permission is granted
     */
    fun isPermissionGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Check if all permissions in a list are granted
     */
    fun arePermissionsGranted(context: Context, permissions: List<String>): Boolean {
        return permissions.all { isPermissionGranted(context, it) }
    }

    /**
     * Request a single permission
     */
    fun requestPermission(
        activity: Activity,
        permission: String,
        requestCode: Int
    ) {
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(permission),
            requestCode
        )
    }

    /**
     * Request multiple permissions
     */
    fun requestPermissions(
        activity: Activity,
        permissions: List<String>,
        requestCode: Int
    ) {
        ActivityCompat.requestPermissions(
            activity,
            permissions.toTypedArray(),
            requestCode
        )
    }

    /**
     * Check if we should show permission rationale
     */
    fun shouldShowRationale(activity: Activity, permission: String): Boolean {
        return ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }

    /**
     * Open app settings page
     */
    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    /**
     * Get permission status with detailed state
     */
    fun getPermissionStatus(activity: Activity, permission: String): PermissionStatus {
        return when {
            isPermissionGranted(activity, permission) -> PermissionStatus.GRANTED
            shouldShowRationale(activity, permission) -> PermissionStatus.DENIED_SHOW_RATIONALE
            else -> PermissionStatus.DENIED_PERMANENTLY
        }
    }

    /**
     * Check camera permission with detailed status
     */
    fun checkCameraPermission(activity: Activity): PermissionStatus {
        return getPermissionStatus(activity, Permissions.CAMERA)
    }

    /**
     * Check audio permission with detailed status
     */
    fun checkAudioPermission(activity: Activity): PermissionStatus {
        return getPermissionStatus(activity, Permissions.RECORD_AUDIO)
    }

    /**
     * Check activity recognition permission with detailed status
     */
    fun checkActivityRecognitionPermission(activity: Activity): PermissionStatus {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return PermissionStatus.GRANTED // Not required on older Android versions
        }
        return getPermissionStatus(activity, Permissions.ACTIVITY_RECOGNITION)
    }

    /**
     * Check notification permission with detailed status
     */
    fun checkNotificationPermission(activity: Activity): PermissionStatus {
        val permission = Permissions.POST_NOTIFICATIONS
        if (permission == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return PermissionStatus.GRANTED // Not required on older Android versions
        }
        return getPermissionStatus(activity, permission)
    }

    /**
     * Request camera permission
     */
    fun requestCameraPermission(activity: Activity) {
        requestPermission(activity, Permissions.CAMERA, RequestCodes.CAMERA)
    }

    /**
     * Request audio permission
     */
    fun requestAudioPermission(activity: Activity) {
        requestPermission(activity, Permissions.RECORD_AUDIO, RequestCodes.AUDIO)
    }

    /**
     * Request activity recognition permission
     */
    fun requestActivityRecognitionPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            requestPermission(
                activity,
                Permissions.ACTIVITY_RECOGNITION,
                RequestCodes.ACTIVITY_RECOGNITION
            )
        }
    }

    /**
     * Request notification permission
     */
    fun requestNotificationPermission(activity: Activity) {
        val permission = Permissions.POST_NOTIFICATIONS
        if (permission != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermission(activity, permission, RequestCodes.NOTIFICATIONS)
        }
    }

    /**
     * Request all wellness app permissions
     */
    fun requestAllWellnessPermissions(activity: Activity) {
        val permissions = mutableListOf(
            Permissions.CAMERA,
            Permissions.RECORD_AUDIO
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Permissions.ACTIVITY_RECOGNITION)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Permissions.POST_NOTIFICATIONS?.let { permissions.add(it) }
        }

        requestPermissions(activity, permissions, RequestCodes.MULTIPLE_PERMISSIONS)
    }

    /**
     * Get human-readable permission name
     */
    fun getPermissionName(permission: String): String {
        return when (permission) {
            Permissions.CAMERA -> "Camera"
            Permissions.RECORD_AUDIO -> "Microphone"
            Permissions.ACTIVITY_RECOGNITION -> "Physical Activity"
            Permissions.POST_NOTIFICATIONS -> "Notifications"
            else -> "Unknown Permission"
        }
    }

    /**
     * Get permission description for rationale
     */
    fun getPermissionRationale(permission: String): String {
        return when (permission) {
            Permissions.CAMERA -> "Camera access is needed for face detection and wellness features."
            Permissions.RECORD_AUDIO -> "Microphone access is needed to detect sound levels during sleep tracking."
            Permissions.ACTIVITY_RECOGNITION -> "Activity recognition is needed to track your steps and physical activity."
            Permissions.POST_NOTIFICATIONS -> "Notification permission is needed to remind you about your wellness goals."
            else -> "This permission is needed for app functionality."
        }
    }
}

/**
 * Enum representing the status of a permission
 */
enum class PermissionStatus {
    GRANTED,
    DENIED_SHOW_RATIONALE,
    DENIED_PERMANENTLY
}
