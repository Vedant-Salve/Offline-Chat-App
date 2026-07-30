package com.meshlink.model

data class Device(
    val endpointId: String,
    val name: String,
    var isConnected: Boolean = false
)