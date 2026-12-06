package com.enaboapps.switchify.service.gestures.patterns.store

import com.enaboapps.switchify.service.gestures.data.GestureType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StoredGestureTypeTest {
    private val unknownTypeName = "GESTURE_FROM_A_NEWER_VERSION"

    @Test
    fun fromNameReadsEveryKnownGestureType() {
        GestureType.entries.forEach { type ->
            assertEquals(type, GestureType.fromName(type.name))
        }
    }

    @Test
    fun fromNameReturnsNullForUnknownName() {
        assertNull(GestureType.fromName(unknownTypeName))
    }

    @Test
    fun gestureWithUnknownTypeIsNotRead() {
        assertNull(storedGesture(unknownTypeName).toGestureData())
    }

    @Test
    fun patternWithUnknownGestureTypeIsSkippedInsteadOfThrowing() {
        val pattern = GesturePatternWithGestures(
            pattern = GesturePatternEntity(id = "pattern", name = "Pattern"),
            gestures = listOf(storedGesture(unknownTypeName))
        )

        assertNull(pattern.toGesturePattern())
    }

    private fun storedGesture(gestureTypeName: String) = GestureDataEntity(
        patternId = "pattern",
        gestureType = gestureTypeName,
        startX = 10f,
        startY = 20f,
        endX = null,
        endY = null
    )
}
