package com.enaboapps.switchify.service.llm

import android.graphics.Bitmap
import com.enaboapps.switchify.R
import com.enaboapps.switchify.screens.replydrafter.ReplyDrafterActivity
import com.enaboapps.switchify.service.core.SwitchifyAccessibilityService

object ReplyDrafterManager {
    private val launcher = AiScreenCaptureLauncher(
        tag = "ReplyDrafterManager",
        activityClass = ReplyDrafterActivity::class.java,
        unsupportedOsMessage = R.string.reply_drafter_unsupported_os,
        startingMessage = R.string.reply_drafter_starting,
        screenshotFailedMessage = R.string.reply_drafter_screenshot_failed
    )

    fun startDrafting(service: SwitchifyAccessibilityService) = launcher.start(service)

    fun consumeScreenshot(): Bitmap? = launcher.consumeScreenshot()
}
