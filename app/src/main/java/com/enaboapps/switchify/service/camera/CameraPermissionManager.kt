package com.enaboapps.switchify.service.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Centralized camera permission checking for all camera-related components.
 */
class CameraPermissionManager(private val context: Context) {

    companion object {
        // Safe: Uses applicationContext to avoid memory leaks
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: CameraPermissionManager? = null

        fun getInstance(context: Context): CameraPermissionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: CameraPermissionManager(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }

    /**
     * Check if camera permission is currently granted.
     */
    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
}
