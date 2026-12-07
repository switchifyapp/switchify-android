package com.enaboapps.switchify.service.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

/**
 * Launches cleanup work that must finish even though the service teardown cancels
 * this scope's children straight after starting it. Use it only for releasing
 * resources such as the camera, never for work that should stop with the service.
 */
internal fun CoroutineScope.launchTeardown(block: suspend CoroutineScope.() -> Unit): Job =
    launch(NonCancellable, block = block)
