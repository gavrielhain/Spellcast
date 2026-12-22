package com.spellcast.duel.net

import com.spellcast.duel.R
import com.spellcast.duel.tr
import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy

/**
 * Local duels over Google Nearby Connections (Bluetooth + Wi-Fi, no internet),
 * Strategy.P2P_POINT_TO_POINT. All callbacks arrive on the main thread.
 */
class NearbyDuel(context: Context) : DuelLink() {
    private val client: ConnectionsClient = Nearby.getConnectionsClient(context.applicationContext)

    override fun stopSearch() {
        client.stopAdvertising()
        client.stopDiscovery()
    }

    override fun closeLinks() = client.stopAllEndpoints()

    override fun transmit(bytes: ByteArray) {
        val id = endpointId ?: return
        client.sendPayload(id, Payload.fromBytes(bytes))
    }

    override fun openArena() {
        val options = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        setState(LinkState.Advertising)
        client.startAdvertising(myName, SERVICE_ID, lifecycle, options)
            .addOnFailureListener { e -> setState(LinkState.Failed(describe(e))) }
    }

    override fun findArena() {
        _endpoints.value = emptyList()
        val options = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()
        setState(LinkState.Discovering)
        client.startDiscovery(SERVICE_ID, discovery, options)
            .addOnFailureListener { e -> setState(LinkState.Failed(describe(e))) }
    }

    override fun connectTo(endpoint: Endpoint) {
        client.requestConnection(myName, endpoint.id, lifecycle)
            .addOnFailureListener { e ->
                if (_state.value !is LinkState.Connected) setState(LinkState.Failed(describe(e)))
            }
    }

    override fun acceptAuth() {
        val s = _state.value as? LinkState.Authenticating ?: return
        client.acceptConnection(s.endpointId, payloads)
        setState(s.copy(accepted = true))
    }

    override fun rejectAuth() {
        val s = _state.value as? LinkState.Authenticating ?: return
        client.rejectConnection(s.endpointId)
        if (isHost) setState(LinkState.Advertising) else findArena()
    }

    private val discovery = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(id: String, info: DiscoveredEndpointInfo) {
            val ep = Endpoint(id, info.endpointName)
            _endpoints.value = _endpoints.value.filter { it.id != id } + ep
            if (reconnecting && info.endpointName == lastPeerName) connectTo(ep)
        }

        override fun onEndpointLost(id: String) {
            _endpoints.value = _endpoints.value.filter { it.id != id }
        }
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(id: String, info: ConnectionInfo) {
            if (reconnecting && info.endpointName == lastPeerName) {
                // Same opponent coming back: no need to confirm the code again.
                client.acceptConnection(id, payloads)
                setState(LinkState.Authenticating(id, info.endpointName, info.authenticationDigits, accepted = true))
                return
            }
            setState(LinkState.Authenticating(id, info.endpointName, info.authenticationDigits, accepted = false))
        }

        override fun onConnectionResult(id: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                val name = (_state.value as? LinkState.Authenticating)?.peerName ?: lastPeerName ?: "?"
                linkUp(id, name)
            } else {
                linkFailed("${result.status.statusCode}")
            }
        }

        override fun onDisconnected(id: String) = linkDown(id)
    }

    private val payloads = object : PayloadCallback() {
        override fun onPayloadReceived(id: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val bytes = payload.asBytes() ?: return
            onBytes(bytes)
        }

        override fun onPayloadTransferUpdate(id: String, update: PayloadTransferUpdate) = Unit
    }

    private fun describe(e: Exception): String {
        val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode
        NetLog.log("error", "${e.javaClass.simpleName} code=$code ${e.message ?: ""}")
        return when (code) {
            ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING, ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING ->
                tr(R.string.nearbyduel_already_searching_try_again_in_a_mom)
            ConnectionsStatusCodes.MISSING_PERMISSION_ACCESS_FINE_LOCATION, ConnectionsStatusCodes.MISSING_PERMISSION_BLUETOOTH_SCAN,
            ConnectionsStatusCodes.MISSING_PERMISSION_BLUETOOTH_ADVERTISE, ConnectionsStatusCodes.MISSING_PERMISSION_BLUETOOTH_CONNECT,
            ConnectionsStatusCodes.MISSING_PERMISSION_NEARBY_WIFI_DEVICES ->
                tr(R.string.nearbyduel_a_permission_is_missing_allow_the_pe)
            ConnectionsStatusCodes.STATUS_BLUETOOTH_ERROR -> tr(R.string.nearbyduel_bluetooth_error_make_sure_bluetooth)
            ConnectionsStatusCodes.STATUS_RADIO_ERROR -> tr(R.string.nearbyduel_bluetooth_or_wi_fi_is_off_turn_them)
            else -> tr(R.string.nearbyduel_connection_failed_x_make_sure_blueto, code ?: e.javaClass.simpleName)
        }
    }

    companion object {
        const val SERVICE_ID = "com.spellcast.duel.arena"
        val STRATEGY: Strategy = Strategy.P2P_POINT_TO_POINT
        const val PROTOCOL_VERSION = DuelLink.PROTOCOL_VERSION
    }
}
