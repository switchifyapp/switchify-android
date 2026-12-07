package com.enaboapps.switchify.pc.connection

import android.content.Context
import android.location.LocationManager
import android.os.Build
import androidx.core.location.LocationManagerCompat
import com.enaboapps.switchify.auth.repository.AuthRepository
import com.enaboapps.switchify.backend.supabase.SupabaseManager
import com.enaboapps.switchify.pc.control.PcControlStorage
import com.enaboapps.switchify.pc.control.SharedPreferencesPcStorage
import com.enaboapps.switchify.pc.storage.DeviceProtectedPcKeyValueStore
import com.enaboapps.switchify.pc.storage.PcPairingStore
import com.enaboapps.switchify.pc.storage.keystorePcSecretStore
import com.enaboapps.switchify.pc.transport.AndroidPcGattAdapter
import com.enaboapps.switchify.pc.transport.PcBleTransport
import com.enaboapps.switchify.pc.transport.PcBluetoothPermissions
import com.enaboapps.switchify.pc.widget.PcWidgetProvider
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

class PcConnectionGraph private constructor(context: Context) {
    private val appContext = context.applicationContext

    val diagnostics = PcDiagnosticLog()

    val remoteNames = PcRemoteNameStore(SharedPreferencesPcStorage(appContext, PcControlStorage.FILE_NAME), Build.MODEL)

    val permissions = PcPermissionRequester { PcBluetoothPermissions.hasAll(appContext) }

    val pairings = PcPairingStore(
        publicStore = DeviceProtectedPcKeyValueStore(appContext),
        secretStore = keystorePcSecretStore(appContext)
    )

    val manager = PcConnectionManager(
        transport = PcBleTransport(AndroidPcGattAdapter(appContext), stageObserver = diagnostics),
        storage = pairings,
        diagnostics = diagnostics,
        requestPermission = permissions::request,
        remoteName = { remoteNames.resolvedName() },
        locationServicesOff = ::locationServicesOff,
        pairingIntents = AccountPcPairingIntentPublisher(
            isSignedIn = { AuthRepository.instance.awaitUserSignedIn() },
            createIntent = { desktopId, deviceId, nonce ->
                SupabaseManager.getInstance().createPairingIntent(desktopId, deviceId, nonce)
            }
        ),
        onUnexpectedError = ::reportPcUnexpectedError
    )

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        widgetScope.launch {
            manager.state
                .mapNotNull { it.savedPcs }
                .distinctUntilChanged()
                .drop(1)
                .collect { PcWidgetProvider.refresh(appContext) }
        }
    }

    private fun locationServicesOff(): Boolean {
        if (!PcBluetoothScanRequirements.requiresLocationServices(Build.VERSION.SDK_INT)) return false
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return !LocationManagerCompat.isLocationEnabled(locationManager)
    }

    companion object {
        @Volatile
        private var instance: PcConnectionGraph? = null

        fun getInstance(context: Context): PcConnectionGraph =
            instance ?: synchronized(this) {
                instance ?: PcConnectionGraph(context).also { instance = it }
            }
    }
}

object PcBluetoothScanRequirements {
    fun requiresLocationServices(sdkInt: Int): Boolean = sdkInt < Build.VERSION_CODES.S
}

fun reportPcUnexpectedError(error: Throwable) {
    Logger.log(LogEvent.PcConnectionUnexpectedError, throwable = PcSanitizedError.from(error))
}

class PcSanitizedError private constructor(type: String) : Exception(type) {
    companion object {
        private const val MAX_CAUSE_DEPTH = 8

        fun from(error: Throwable): PcSanitizedError = from(error, 0)

        private fun from(error: Throwable, depth: Int): PcSanitizedError =
            PcSanitizedError(error.javaClass.name).also { sanitized ->
                sanitized.stackTrace = error.stackTrace
                val cause = error.cause
                if (cause != null && cause !== error && depth < MAX_CAUSE_DEPTH) sanitized.initCause(from(cause, depth + 1))
            }
    }
}
