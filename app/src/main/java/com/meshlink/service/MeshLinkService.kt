package com.meshlink.service

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.meshlink.nearby.NearbyController
import com.meshlink.ui.ChatActivity

class MeshLinkService : Service() {

    companion object {
        const val ACTION_START = "com.meshlink.action.START"
        const val ACTION_STOP = "com.meshlink.action.STOP"

        private const val SERVICE_CHANNEL_ID = "meshlink_service_channel"
        private const val MESSAGE_CHANNEL_ID = "meshlink_message_channel"
        private const val SERVICE_NOTIFICATION_ID = 1
    }

    override fun onCreate() {
        super.onCreate()
        NearbyController.init(applicationContext)
        com.meshlink.model.ChatHistory.init(applicationContext)
        createNotificationChannels()

        // Show a notification whenever a message arrives for a chat NOT currently open
        NearbyController.globalListener = { endpointId, senderName, message ->
            if (NearbyController.currentOpenChatEndpointId != endpointId) {
                showMessageNotification(endpointId, senderName, message.text)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                NearbyController.stopAdvertisingAndDiscovery()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                startForegroundWithNotification()
                NearbyController.startAdvertisingAndDiscovery()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithNotification() {
        val notification = NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setContentTitle("MeshLink Active")
            .setContentText("Discovering nearby devices…")
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(SERVICE_NOTIFICATION_ID, notification)
        }
    }

    private fun showMessageNotification(endpointId: String, senderName: String, text: String) {
        val intent = Intent(this, ChatActivity::class.java).apply {
            putExtra("endpointId", endpointId)
            putExtra("peerName", senderName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            this, endpointId.hashCode(), intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, MESSAGE_CHANNEL_ID)
            .setContentTitle(senderName)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(endpointId.hashCode(), notification)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(
                NotificationChannel(
                    SERVICE_CHANNEL_ID, "MeshLink Service", NotificationManager.IMPORTANCE_LOW
                )
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    MESSAGE_CHANNEL_ID, "MeshLink Messages", NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        NearbyController.globalListener = null
        NearbyController.stopAll()
    }
}