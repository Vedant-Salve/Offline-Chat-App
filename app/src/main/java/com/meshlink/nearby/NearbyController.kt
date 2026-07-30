package com.meshlink.nearby

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.meshlink.model.ChatHistory
import com.meshlink.model.Device
import com.meshlink.model.DeviceStore
import com.meshlink.model.Message
import com.meshlink.utils.Prefs
import java.nio.charset.StandardCharsets

object NearbyController {

    private const val SERVICE_ID = "com.meshlink.SERVICE_ID"
    private val STRATEGY = Strategy.P2P_CLUSTER

    private lateinit var connectionsClient: ConnectionsClient
    private lateinit var appContext: Context

    var isActive = false
        private set

    val activeConnections = mutableMapOf<String, String>() // endpointId -> peerName

    // Fired only for the chat screen currently open (per-endpoint filter done by caller)
    var chatListener: ((endpointId: String, message: Message) -> Unit)? = null
    // Fired for EVERY incoming message regardless of open screen — used for notifications
    var globalListener: ((endpointId: String, senderName: String, message: Message) -> Unit)? = null
    var onDeviceListChanged: (() -> Unit)? = null

    // Set by ChatActivity while visible, so the service can skip notifying for that chat
    var currentOpenChatEndpointId: String? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        connectionsClient = Nearby.getConnectionsClient(appContext)
    }

    fun startAdvertisingAndDiscovery() {
        if (isActive) return
        val localName = Prefs.getDeviceName(appContext)

        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        connectionsClient.startAdvertising(
            localName, SERVICE_ID, connectionLifecycleCallback, advertisingOptions
        )

        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()
        connectionsClient.startDiscovery(
            SERVICE_ID, endpointDiscoveryCallback, discoveryOptions
        )

        isActive = true
    }

    fun stopAdvertisingAndDiscovery() {
        connectionsClient.stopAdvertising()
        connectionsClient.stopDiscovery()
        connectionsClient.stopAllEndpoints()
        activeConnections.clear()
        DeviceStore.getAll().forEach { DeviceStore.remove(it.endpointId) }
        isActive = false
        onDeviceListChanged?.invoke()
    }

    fun requestConnection(endpointId: String) {
        val localName = Prefs.getDeviceName(appContext)
        connectionsClient.requestConnection(localName, endpointId, connectionLifecycleCallback)
    }

    fun sendMessage(endpointId: String, text: String) {
        val payload = Payload.fromBytes(text.toByteArray(StandardCharsets.UTF_8))
        connectionsClient.sendPayload(endpointId, payload)
    }

    /** Sends the same text to every currently connected peer (mesh broadcast) */
    fun broadcastMessage(text: String): List<String> {
        val recipients = activeConnections.keys.toList()
        recipients.forEach { endpointId ->
            sendMessage(endpointId, text)
            ChatHistory.addMessage(endpointId, Message(text = text, isMine = true))
        }
        return recipients
    }

    // --- Discovery Callback ---
    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            // Preserve connection state if this endpoint is already connected —
            // rediscovery (e.g. after refresh) shouldn't demote a connected peer
            val alreadyConnected = activeConnections.containsKey(endpointId)
                    || DeviceStore.get(endpointId)?.isConnected == true
            DeviceStore.upsert(Device(endpointId, info.endpointName, isConnected = alreadyConnected))
            onDeviceListChanged?.invoke()
        }

        override fun onEndpointLost(endpointId: String) {
            DeviceStore.remove(endpointId)
            activeConnections.remove(endpointId)
            onDeviceListChanged?.invoke()
        }
    }

    // --- Connection Lifecycle Callback ---
    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            DeviceStore.upsert(Device(endpointId, info.endpointName, isConnected = false))
            connectionsClient.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == com.google.android.gms.common.api.CommonStatusCodes.SUCCESS) {
                val name = DeviceStore.get(endpointId)?.name ?: endpointId
                activeConnections[endpointId] = name
                DeviceStore.setConnected(endpointId, true)
            }
            onDeviceListChanged?.invoke()
        }

        override fun onDisconnected(endpointId: String) {
            activeConnections.remove(endpointId)
            DeviceStore.setConnected(endpointId, false)
            onDeviceListChanged?.invoke()
        }
    }

    // --- Payload Callback ---
    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                val bytes = payload.asBytes() ?: return
                val text = String(bytes, StandardCharsets.UTF_8)
                val message = Message(text = text, isMine = false)
                ChatHistory.addMessage(endpointId, message)

                chatListener?.invoke(endpointId, message)

                val senderName = activeConnections[endpointId] ?: DeviceStore.get(endpointId)?.name ?: "Unknown"
                globalListener?.invoke(endpointId, senderName, message)
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            // No-op for MVP
        }
    }

    fun stopAll() {
        stopAdvertisingAndDiscovery()
    }

    /** Restarts discovery/advertising to refresh the nearby device list, without dropping active connections */
    fun refreshDiscovery() {
        if (!isActive) return

        connectionsClient.stopDiscovery()
        connectionsClient.stopAdvertising()

        // Clear only unconnected/stale entries, keep active connections intact
        DeviceStore.getAll()
            .filter { !it.isConnected }
            .forEach { DeviceStore.remove(it.endpointId) }
        onDeviceListChanged?.invoke()

        val localName = Prefs.getDeviceName(appContext)
        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        connectionsClient.startAdvertising(localName, SERVICE_ID, connectionLifecycleCallback, advertisingOptions)

        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()
        connectionsClient.startDiscovery(SERVICE_ID, endpointDiscoveryCallback, discoveryOptions)
    }
}