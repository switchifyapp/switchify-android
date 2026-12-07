package com.enaboapps.switchify.service.face.processing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MediaPipeManagerTest {

    @Test
    fun aFailedModelLoadIsNotRetriedOnLaterFrames() {
        var loadAttempts = 0
        val failures = mutableListOf<Exception>()
        val manager = MediaPipeManager(
            createFaceLandmarker = {
                loadAttempts++
                throw IllegalStateException("model asset missing")
            },
            onLoadFailed = { failures += it }
        )

        repeat(3) { assertFalse(manager.ensureFaceLandmarker()) }

        assertEquals(1, loadAttempts)
        assertEquals(1, failures.size)
    }
}
