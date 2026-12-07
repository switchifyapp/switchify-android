package com.enaboapps.switchify.service.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class TeardownLaunchTest {

    @Test
    fun teardownWorkFinishesWhenTheScopeChildrenAreCancelledStraightAfter() = runTest {
        val serviceScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        var cleanedUp = false

        serviceScope.launchTeardown {
            delay(100)
            cleanedUp = true
        }
        serviceScope.coroutineContext.cancelChildren()
        advanceUntilIdle()

        assertTrue(cleanedUp)
    }
}
