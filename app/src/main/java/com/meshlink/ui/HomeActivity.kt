package com.meshlink.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.meshlink.databinding.ActivityHomeBinding
import com.meshlink.model.Device
import com.meshlink.model.DeviceStore
import com.meshlink.nearby.NearbyController
import com.meshlink.service.MeshLinkService
import com.meshlink.utils.PermissionsHelper
import com.meshlink.utils.Prefs

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var adapter: DeviceAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        refreshDeviceNameLabel()

        adapter = DeviceAdapter(onClick = { device -> onDeviceClicked(device) })
        binding.rvDevices.layoutManager = LinearLayoutManager(this)
        binding.rvDevices.adapter = adapter

        binding.btnToggleDiscovery.setOnClickListener { onToggleDiscoveryClicked() }
        binding.btnRename.setOnClickListener { showRenameDialog() }
        binding.btnBroadcast.setOnClickListener { showBroadcastDialog() }
        binding.btnRefresh.setOnClickListener { onRefreshClicked() }

        NearbyController.onDeviceListChanged = { runOnUiThread { refreshList() } }

        updateToggleButtonLabel()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PermissionsHelper.REQUEST_CODE && PermissionsHelper.hasAllPermissions(this)) {
            startDiscoveryService()
        }
    }

    private var discoveryIntendedOn = false

    private fun onToggleDiscoveryClicked() {
        if (discoveryIntendedOn) {
            stopDiscoveryService()
        } else {
            if (PermissionsHelper.hasAllPermissions(this)) {
                startDiscoveryService()
            } else {
                PermissionsHelper.requestPermissions(this)
            }
        }
    }

    private fun onRefreshClicked() {
        if (!NearbyController.isActive) {
            Toast.makeText(this, "Start discovery first", Toast.LENGTH_SHORT).show()
            return
        }
        NearbyController.refreshDiscovery()
        Toast.makeText(this, "Refreshing nearby devices…", Toast.LENGTH_SHORT).show()
    }

    private fun startDiscoveryService() {
        val intent = Intent(this, MeshLinkService::class.java).apply {
            action = MeshLinkService.ACTION_START
        }
        ContextCompat.startForegroundService(this, intent)
        discoveryIntendedOn = true
        binding.btnToggleDiscovery.text = "Stop Discovery"
    }

    private fun stopDiscoveryService() {
        val intent = Intent(this, MeshLinkService::class.java).apply {
            action = MeshLinkService.ACTION_STOP
        }
        startService(intent)
        discoveryIntendedOn = false
        binding.btnToggleDiscovery.text = "Start Discovery"
        refreshList()
    }

    private fun updateToggleButtonLabel() {
        // Sync local intent flag with actual controller state
        // (handles activity recreation, e.g. rotation or returning from background)
        discoveryIntendedOn = NearbyController.isActive
        binding.btnToggleDiscovery.text =
            if (discoveryIntendedOn) "Stop Discovery" else "Start Discovery"
    }

    private fun showRenameDialog() {
        val input = EditText(this).apply {
            setText(Prefs.getDeviceName(this@HomeActivity))
        }
        AlertDialog.Builder(this)
            .setTitle("Rename Device")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    Prefs.setDeviceName(this, newName)
                    refreshDeviceNameLabel()
                    if (discoveryIntendedOn) {
                        stopDiscoveryService()
                        startDiscoveryService()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showBroadcastDialog() {
        if (NearbyController.activeConnections.isEmpty()) {
            Toast.makeText(this, "No connected devices to broadcast to", Toast.LENGTH_SHORT).show()
            return
        }
        val input = EditText(this).apply { hint = "Message to all connected peers" }
        AlertDialog.Builder(this)
            .setTitle("Broadcast Message")
            .setView(input)
            .setPositiveButton("Send") { _, _ ->
                val text = input.text.toString().trim()
                if (text.isNotEmpty()) {
                    val recipients = NearbyController.broadcastMessage(text)
                    Toast.makeText(this, "Sent to ${recipients.size} device(s)", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun refreshDeviceNameLabel() {
        binding.tvDeviceName.text = "My Device: ${Prefs.getDeviceName(this)}"
    }

    private fun onDeviceClicked(device: Device) {
        if (device.isConnected) {
            val intent = Intent(this, ChatActivity::class.java).apply {
                putExtra("endpointId", device.endpointId)
                putExtra("peerName", device.name)
            }
            startActivity(intent)
        } else {
            NearbyController.requestConnection(device.endpointId)
        }
    }

    private fun refreshList() {
        val list = DeviceStore.getAll()
        adapter.submitList(list)
        binding.tvEmptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        refreshList()
        updateToggleButtonLabel()
    }
}