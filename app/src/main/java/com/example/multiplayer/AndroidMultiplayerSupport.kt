package com.example.multiplayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.AppState
import com.example.data.CalculatorMode
import com.example.data.StateStorage
import com.example.data.StationConfig
import com.example.data.WeightUnit
import org.json.JSONArray
import org.json.JSONObject

fun defaultLifterName(): String {
    val raw = Build.MODEL?.trim().orEmpty()
    return if (raw.isNotBlank() && raw.length <= 18) raw else "Lifter"
}

/**
 * Runtime permissions required ONLY for offline Bluetooth / Wi-Fi Direct fallback via Nearby Connections.
 * Wi-Fi LAN / Hotspot NSD & TCP sockets require no runtime prompt on Android 8–16.
 */
fun requiredNearbyPermissions(): List<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> listOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.NEARBY_WIFI_DEVICES
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> listOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.ACCESS_FINE_LOCATION
    )
    else -> listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION
    )
}

fun hasNearbyPermissions(context: Context): Boolean =
    requiredNearbyPermissions().all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

/**
 * Structured JSON wire messages exchanged directly between devices over LAN TCP or Nearby Connections.
 */
sealed interface WireMessage {
    data class Hello(
        val peerId: String,
        val displayName: String,
        val preferredStationId: String? = null
    ) : WireMessage

    data class Welcome(
        val peerId: String,
        val sessionId: String,
        val sessionTitle: String,
        val hostPeerId: String,
        val hostName: String,
        val assignedStationId: String?,
        val revision: Long,
        val state: AppState,
        val peers: List<PeerInfo>,
        val stationOwners: Map<String, PeerInfo>
    ) : WireMessage

    data class StateSnapshot(
        val sessionId: String,
        val revision: Long,
        val state: AppState,
        val peers: List<PeerInfo>,
        val stationOwners: Map<String, PeerInfo>
    ) : WireMessage

    data class ClaimStation(
        val peerId: String,
        val displayName: String,
        val stationId: String?
    ) : WireMessage

    data class ReleaseStation(
        val peerId: String,
        val stationId: String
    ) : WireMessage

    data class UpdateStation(
        val peerId: String,
        val station: StationConfig
    ) : WireMessage

    data class StepStation(
        val peerId: String,
        val stationId: String,
        val direction: Int
    ) : WireMessage

    data class ChangeStationMode(
        val peerId: String,
        val stationId: String,
        val mode: CalculatorMode,
        val preferredPresetId: String? = null
    ) : WireMessage

    data class Ping(val sentAtMs: Long) : WireMessage
    data class Pong(val sentAtMs: Long) : WireMessage
    data class RejectIntent(val reason: String) : WireMessage
    data class HostEnded(val reason: String) : WireMessage
}

object MultiplayerWire {
    fun encode(msg: WireMessage, storage: StateStorage): String {
        val root = JSONObject()
        when (msg) {
            is WireMessage.Hello -> {
                root.put("t", "hello")
                root.put("peerId", msg.peerId)
                root.put("name", msg.displayName)
                if (!msg.preferredStationId.isNullOrBlank()) {
                    root.put("stationId", msg.preferredStationId)
                }
            }
            is WireMessage.Welcome -> {
                root.put("t", "welcome")
                root.put("peerId", msg.peerId)
                root.put("sessionId", msg.sessionId)
                root.put("sessionTitle", msg.sessionTitle)
                root.put("hostPeerId", msg.hostPeerId)
                root.put("hostName", msg.hostName)
                if (msg.assignedStationId != null) root.put("assignedStationId", msg.assignedStationId)
                root.put("rev", msg.revision)
                root.put("state", JSONObject(storage.toJson(msg.state)))
                root.put("peers", encodePeers(msg.peers))
                root.put("owners", encodeOwners(msg.stationOwners))
            }
            is WireMessage.StateSnapshot -> {
                root.put("t", "snapshot")
                root.put("sessionId", msg.sessionId)
                root.put("rev", msg.revision)
                root.put("state", JSONObject(storage.toJson(msg.state)))
                root.put("peers", encodePeers(msg.peers))
                root.put("owners", encodeOwners(msg.stationOwners))
            }
            is WireMessage.ClaimStation -> {
                root.put("t", "claim")
                root.put("peerId", msg.peerId)
                root.put("name", msg.displayName)
                if (msg.stationId != null) root.put("stationId", msg.stationId)
            }
            is WireMessage.ReleaseStation -> {
                root.put("t", "release")
                root.put("peerId", msg.peerId)
                root.put("stationId", msg.stationId)
            }
            is WireMessage.UpdateStation -> {
                root.put("t", "update_station")
                root.put("peerId", msg.peerId)
                root.put("station", storage.stationToJson(msg.station))
            }
            is WireMessage.StepStation -> {
                root.put("t", "step_station")
                root.put("peerId", msg.peerId)
                root.put("stationId", msg.stationId)
                root.put("dir", msg.direction)
            }
            is WireMessage.ChangeStationMode -> {
                root.put("t", "change_mode")
                root.put("peerId", msg.peerId)
                root.put("stationId", msg.stationId)
                root.put("mode", msg.mode.wire)
                if (!msg.preferredPresetId.isNullOrBlank()) {
                    root.put("presetId", msg.preferredPresetId)
                }
            }
            is WireMessage.Ping -> {
                root.put("t", "ping")
                root.put("ts", msg.sentAtMs)
            }
            is WireMessage.Pong -> {
                root.put("t", "pong")
                root.put("ts", msg.sentAtMs)
            }
            is WireMessage.RejectIntent -> {
                root.put("t", "reject")
                root.put("reason", msg.reason)
            }
            is WireMessage.HostEnded -> {
                root.put("t", "host_ended")
                root.put("reason", msg.reason)
            }
        }
        return root.toString()
    }

    fun decode(raw: String, storage: StateStorage, fallbackUnit: WeightUnit): WireMessage? {
        return try {
            val o = JSONObject(raw)
            when (o.optString("t")) {
                "hello" -> WireMessage.Hello(
                    peerId = o.getString("peerId"),
                    displayName = o.optString("name", "Lifter"),
                    preferredStationId = o.optString("stationId", "").takeIf { it.isNotBlank() }
                )
                "welcome" -> {
                    val stObj = o.getJSONObject("state")
                    val appState = storage.mergeValidJson(stObj.toString())
                    WireMessage.Welcome(
                        peerId = o.getString("peerId"),
                        sessionId = o.getString("sessionId"),
                        sessionTitle = o.optString("sessionTitle", "Gym Session"),
                        hostPeerId = o.optString("hostPeerId", ""),
                        hostName = o.optString("hostName", "Host"),
                        assignedStationId = o.optString("assignedStationId", "").takeIf { it.isNotBlank() },
                        revision = o.optLong("rev", 0L),
                        state = appState,
                        peers = decodePeers(o.optJSONArray("peers")),
                        stationOwners = decodeOwners(o.optJSONObject("owners"))
                    )
                }
                "snapshot" -> {
                    val stObj = o.getJSONObject("state")
                    val appState = storage.mergeValidJson(stObj.toString())
                    WireMessage.StateSnapshot(
                        sessionId = o.getString("sessionId"),
                        revision = o.optLong("rev", 0L),
                        state = appState,
                        peers = decodePeers(o.optJSONArray("peers")),
                        stationOwners = decodeOwners(o.optJSONObject("owners"))
                    )
                }
                "claim" -> WireMessage.ClaimStation(
                    peerId = o.getString("peerId"),
                    displayName = o.optString("name", "Lifter"),
                    stationId = o.optString("stationId", "").takeIf { it.isNotBlank() }
                )
                "release" -> WireMessage.ReleaseStation(
                    peerId = o.getString("peerId"),
                    stationId = o.getString("stationId")
                )
                "update_station" -> {
                    val stJson = o.getJSONObject("station")
                    val station = storage.jsonToStation(stJson, fallbackUnit) ?: return null
                    WireMessage.UpdateStation(
                        peerId = o.getString("peerId"),
                        station = station
                    )
                }
                "step_station" -> WireMessage.StepStation(
                    peerId = o.getString("peerId"),
                    stationId = o.getString("stationId"),
                    direction = o.optInt("dir", 1).coerceIn(-1, 1)
                )
                "change_mode" -> {
                    val mode = CalculatorMode.fromWire(o.optString("mode")) ?: return null
                    WireMessage.ChangeStationMode(
                        peerId = o.getString("peerId"),
                        stationId = o.getString("stationId"),
                        mode = mode,
                        preferredPresetId = o.optString("presetId", "").takeIf { it.isNotBlank() }
                    )
                }
                "ping" -> WireMessage.Ping(sentAtMs = o.optLong("ts", 0L))
                "pong" -> WireMessage.Pong(sentAtMs = o.optLong("ts", 0L))
                "reject" -> WireMessage.RejectIntent(reason = o.optString("reason", "Action rejected"))
                "host_ended" -> WireMessage.HostEnded(reason = o.optString("reason", "Host ended session"))
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodePeers(peers: List<PeerInfo>): JSONArray = JSONArray().apply {
        for (p in peers) {
            put(
                JSONObject().apply {
                    put("id", p.peerId)
                    put("name", p.displayName)
                    put("host", p.isHost)
                    if (p.transport != null) put("tr", p.transport.name)
                }
            )
        }
    }

    private fun decodePeers(arr: JSONArray?): List<PeerInfo> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                val tr = o.optString("tr", "").takeIf { it.isNotBlank() }?.let { raw ->
                    TransportKind.entries.firstOrNull { it.name == raw }
                }
                add(
                    PeerInfo(
                        peerId = id,
                        displayName = o.optString("name", "Lifter"),
                        isHost = o.optBoolean("host", false),
                        transport = tr
                    )
                )
            }
        }
    }

    private fun encodeOwners(owners: Map<String, PeerInfo>): JSONObject = JSONObject().apply {
        for ((stationId, owner) in owners) {
            put(
                stationId,
                JSONObject().apply {
                    put("id", owner.peerId)
                    put("name", owner.displayName)
                    put("host", owner.isHost)
                    if (owner.transport != null) put("tr", owner.transport.name)
                }
            )
        }
    }

    private fun decodeOwners(obj: JSONObject?): Map<String, PeerInfo> {
        if (obj == null) return emptyMap()
        val out = linkedMapOf<String, PeerInfo>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val stationId = keys.next()
            val o = obj.optJSONObject(stationId) ?: continue
            val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
            val tr = o.optString("tr", "").takeIf { it.isNotBlank() }?.let { raw ->
                TransportKind.entries.firstOrNull { it.name == raw }
            }
            out[stationId] = PeerInfo(
                peerId = id,
                displayName = o.optString("name", "Lifter"),
                isHost = o.optBoolean("host", false),
                transport = tr
            )
        }
        return out
    }
}
