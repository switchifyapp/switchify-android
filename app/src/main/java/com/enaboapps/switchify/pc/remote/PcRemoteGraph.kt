package com.enaboapps.switchify.pc.remote

import android.content.Context
import com.enaboapps.switchify.pc.connection.PcConnectionGraph
import com.enaboapps.switchify.pc.connection.PcSanitizedError
import com.enaboapps.switchify.pc.remote.layouts.PcLayoutStore
import com.enaboapps.switchify.pc.remote.layouts.PersistentPcLayoutStore
import com.enaboapps.switchify.pc.storage.DeviceProtectedPcKeyValueStore
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PcRemoteGraph private constructor(context: Context) {
    val connection = PcConnectionGraph.getInstance(context)

    val preferences: PcRemotePreferences = PersistedPcRemotePreferences(context)

    val layouts: PcLayoutStore = PersistentPcLayoutStore(
        DeviceProtectedPcKeyValueStore(context, PersistentPcLayoutStore.FILE_NAME, PersistentPcLayoutStore.DIRECTORY)
    )

    val switchStop: PcRepeatSwitchStop = PcSwitchRepeatStop.hook

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        PcSwitchRepeatStop.bindToSwitchBridge()
        scope.launch { loadLayouts() }
    }

    private suspend fun loadLayouts() {
        try {
            layouts.load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            reportPcLayoutsLoadFailure(error)
        }
    }

    companion object {
        @Volatile
        private var instance: PcRemoteGraph? = null

        fun getInstance(context: Context): PcRemoteGraph =
            instance ?: synchronized(this) {
                instance ?: PcRemoteGraph(context.applicationContext).also { instance = it }
            }
    }
}

fun reportPcLayoutsLoadFailure(error: Throwable) {
    Logger.log(LogEvent.PcLayoutsLoadFailed, throwable = PcSanitizedError.from(error))
}
