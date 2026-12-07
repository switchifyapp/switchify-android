package com.enaboapps.switchify.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PreferenceStateTest {
    @Test
    fun startsWithTheStoredValueWithoutWriting() {
        val writes = mutableListOf<Long>()
        val state = PreferenceState(1500L) { writes += it }

        assertEquals(1500L, state.value)
        assertEquals(emptyList<Long>(), writes)
    }

    @Test
    fun updateShowsTheNewValueAndWritesItOnce() {
        val writes = mutableListOf<Boolean>()
        val state = PreferenceState(false) { writes += it }

        state.update(true)

        assertEquals(true, state.value)
        assertEquals(listOf(true), writes)
    }
}
