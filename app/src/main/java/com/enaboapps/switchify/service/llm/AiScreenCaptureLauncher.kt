package com.enaboapps.switchify.service.llm

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.StringRes
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService
import com.enaboapps.switchify.service.screenshot.ScreenshotManager
import com.enaboapps.switchify.service.window.MessageSeverity
import com.enaboapps.switchify.service.window.ServiceMessageHUD

/**
 * Captures the screen, then opens [activityClass] to run an on-device AI task
 * on it. The activity is a visible, foreground screen — AICore (Gemini Nano)
 * only runs inference while the app is the top foreground app.
 *
 * The bitmap is far larger than the Intent transaction limit, so it is held
 * here and consumed once by the activity.
 */
class AiScreenCaptureLauncher(
    private val tag: String,
    private val activityClass: Class<out Activity>,
    @StringRes private val unsupportedOsMessage: Int,
    @StringRes private val startingMessage: Int,
    @StringRes private val screenshotFailedMessage: Int
) {
    private var screenshot: Bitmap? = null

    fun start(service: SwitchifyAccessibilityService) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            ServiceMessageHUD.instance.showMessage(
                unsupportedOsMessage,
                ServiceMessageHUD.MessageType.DISAPPEARING,
                ServiceMessageHUD.Time.MEDIUM,
                severity = MessageSeverity.Error
            )
            return
        }

        ServiceMessageHUD.instance.showMessage(
            startingMessage,
            ServiceMessageHUD.MessageType.DISAPPEARING,
            ServiceMessageHUD.Time.SHORT,
            severity = MessageSeverity.Info
        )

        ScreenshotManager.takeScreenshotWithDelay(
            accessibilityService = service,
            context = service.applicationContext,
            delayMs = SCREENSHOT_DELAY_MS,
            saveToGallery = false,
            callback = object : ScreenshotManager.ScreenshotCallback {
                override fun onScreenshotTaken(bitmap: Bitmap, timestamp: Long) {
                    // Copy off the hardware bitmap before its HardwareBuffer is
                    // released, into ARGB_8888 as the LLM backends require.
                    screenshot = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
                    service.startActivity(
                        Intent(service, activityClass).addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        )
                    )
                }

                override fun onScreenshotSaved(uri: Uri?) {}

                override fun onScreenshotFailed(error: String) {
                    Log.e(tag, "Screenshot failed: $error")
                    ServiceMessageHUD.instance.showMessage(
                        screenshotFailedMessage,
                        ServiceMessageHUD.MessageType.DISAPPEARING,
                        ServiceMessageHUD.Time.MEDIUM,
                        severity = MessageSeverity.Error
                    )
                }
            }
        )
    }

    fun consumeScreenshot(): Bitmap? {
        val held = screenshot
        screenshot = null
        return held
    }

    private companion object {
        const val SCREENSHOT_DELAY_MS = 1000L
    }
}
