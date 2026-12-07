package com.enaboapps.switchify.pc.connection

import com.enaboapps.switchify.pc.protocol.PcFrameReassembler
import com.enaboapps.switchify.pc.protocol.PcFraming
import com.enaboapps.switchify.pc.protocol.PcPlatform
import com.enaboapps.switchify.pc.protocol.PcReassemblyResult
import com.enaboapps.switchify.pc.storage.PcSavedPc
import com.enaboapps.switchify.pc.transport.PcBluetoothAvailability
import com.enaboapps.switchify.pc.transport.PcBluetoothException
import com.enaboapps.switchify.pc.transport.PcDiscoveredDesktop
import com.enaboapps.switchify.pc.transport.PcTransport
import com.enaboapps.switchify.pc.transport.PcUnsubscribe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject

internal fun savedOffice(lastConnectedAt: Long = 1) =
    PcSavedPc("desktop-1", "Office", PcPlatform.Windows, "ble-1", lastConnectedAt)

internal val office = PcDiscoveredDesktop("desktop-1", "Office", PcPlatform.Windows, null, "ble-1", -45)

internal class LoopbackTransport(private val scope: CoroutineScope) : PcTransport {
    var availability = PcBluetoothAvailability.Ready
    var resolved = office
    var connectFailures = 0
    var resolveCount = 0
    var disconnectCount = 0
    var healthChecks = 0
    var healthResult = true
    var token = "fixture-secret"
    var pairingResponse: ((JSONObject) -> String)? = null
    var pingErrorCode: String? = null
    val dropCounts = mutableMapOf<String, Int>()
    val dropTypes = mutableSetOf<String>()
    val failWriteTypes = mutableSetOf<String>()
    val responseGates = mutableMapOf<String, CompletableDeferred<Unit>>()
    val messages = mutableListOf<JSONObject>()
    var onFrame: ((ByteArray) -> Unit)? = null
    var onNotificationError: ((Throwable) -> Unit)? = null
    var onDisconnect: (() -> Unit)? = null
    var onScanDesktop: ((PcDiscoveredDesktop) -> Unit)? = null
    var onScanError: ((Throwable) -> Unit)? = null
    var scanStopped = false
    private val outbound = PcFrameReassembler()

    val types: List<String> get() = messages.map { it.getString("type") }

    override suspend fun availability() = availability

    override fun scan(onDesktop: (PcDiscoveredDesktop) -> Unit, onError: (Throwable) -> Unit): PcUnsubscribe {
        scanStopped = false
        onScanDesktop = onDesktop
        onScanError = onError
        return PcUnsubscribe { scanStopped = true }
    }

    override suspend fun connect(peripheralId: String) = Unit

    override suspend fun resolveAndConnect(desktopId: String): PcDiscoveredDesktop {
        resolveCount += 1
        if (connectFailures > 0) {
            connectFailures -= 1
            throw PcBluetoothException("fixture connect failed")
        }
        return resolved
    }

    override suspend fun disconnect() {
        disconnectCount += 1
    }

    override fun maxWriteValueBytes() = 182

    override suspend fun cancelPendingWrites() = Unit

    override suspend fun verifyConnection(desktopId: String): Boolean {
        healthChecks += 1
        return healthResult
    }

    override fun subscribe(onFrame: (ByteArray) -> Unit, onError: (Throwable) -> Unit): PcUnsubscribe {
        this.onFrame = onFrame
        onNotificationError = onError
        return PcUnsubscribe {
            this.onFrame = null
            onNotificationError = null
        }
    }

    override suspend fun notificationsReady() = Unit

    override fun subscribeDisconnect(onDisconnect: () -> Unit): PcUnsubscribe {
        this.onDisconnect = onDisconnect
        return PcUnsubscribe { this.onDisconnect = null }
    }

    override suspend fun writeFrame(frame: ByteArray) {
        val decoded = PcFraming.decodeFrame(frame) ?: throw PcBluetoothException("invalid fixture frame")
        val message = (outbound.accept(decoded) as? PcReassemblyResult.Complete)?.message ?: return
        val request = JSONObject(message)
        messages += request
        val type = request.getString("type")
        val id = request.getString("id")
        if (type in failWriteTypes) throw PcBluetoothException("fixture write failed")
        val drops = dropCounts[type] ?: 0
        if (drops > 0) {
            dropCounts[type] = drops - 1
            return
        }
        if (type in dropTypes) return
        val response = when {
            type == "pairing.request" -> pairingResponse?.invoke(request) ?: pairingComplete(request)
            type == "connection.ping" && pingErrorCode != null -> error(id, pingErrorCode!!, pingErrorCode!!)
            type == "pointer.profile" -> pointerProfile(id)
            else -> ack(id)
        }
        val gate = responseGates[type]
        scope.launch {
            gate?.await()
            emit(response, id)
        }
    }

    fun emit(response: String, id: String) {
        PcFraming.createFrames(response, "response-$id").forEach { onFrame?.invoke(PcFraming.encodeFrame(it)) }
    }

    fun pairingComplete(request: JSONObject): String {
        val payload = request.getJSONObject("payload")
        return JSONObject()
            .put("version", 1)
            .put("id", request.getString("id"))
            .put("type", "pairing.complete")
            .put("ok", true)
            .put("error", JSONObject.NULL)
            .put(
                "payload",
                JSONObject()
                    .put("desktopId", payload.getString("desktopId"))
                    .put("deviceId", payload.getString("deviceId"))
                    .put("token", token)
            )
            .toString()
    }

    companion object {
        fun ack(id: String) = """{"version":1,"id":"$id","type":"ack","ok":true,"error":null}"""

        fun error(id: String, code: String, message: String) =
            """{"version":1,"id":"$id","type":"error","ok":false,"error":{"code":"$code","message":"$message"}}"""

        fun pointerProfile(id: String) = """{"version":1,"id":"$id","type":"pointer.profile","ok":true,"error":null,
            "payload":{"displayId":"display-1","scaleFactor":1.5,"bounds":{"x":0,"y":0,"width":1280,"height":720},
            "maxDelta":256,"recommendedDeltas":{"small":32,"medium":128,"large":256},
            "capabilities":{"pointerSpeed":{"supported":true,"setSupported":true,"scalePercent":100}}}}"""
    }
}
