package com.meshlink

import android.app.Application
import com.meshlink.model.ChatHistory
import com.meshlink.nearby.NearbyController

class MeshLinkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NearbyController.init(this)
        ChatHistory.init(this)
    }
}