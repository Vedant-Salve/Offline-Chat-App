package com.meshlink.model

object DeviceStore {

    private val devices = linkedMapOf<String, Device>()

    fun upsert(device: Device) {
        devices[device.endpointId] = device
    }

    fun setConnected(endpointId: String, connected: Boolean) {
        devices[endpointId]?.isConnected = connected
    }

    fun remove(endpointId: String) {
        devices.remove(endpointId)
    }

    fun getAll(): List<Device> = devices.values.toList()

    fun get(endpointId: String): Device? = devices[endpointId]
}