package com.enaboapps.switchify.service.llm

import android.graphics.Bitmap
import com.enaboapps.switchify.R
import com.enaboapps.switchify.screens.screenhighlights.ScreenHighlightsActivity
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService

object ScreenHighlightsManager {
    private val launcher = AiScreenCaptureLauncher(
        tag = "ScreenHighlightsManager",
        activityClass = ScreenHighlightsActivity::class.java,
        unsupportedOsMessage = R.string.screen_highlights_unsupported_os,
        startingMessage = R.string.screen_highlights_starting,
        screenshotFailedMessage = R.string.screen_highlights_screenshot_failed
    )

    fun startExtracting(service: SwitchifyAccessibilityService) = launcher.start(service)

    fun consumeScreenshot(): Bitmap? = launcher.consumeScreenshot()
}
