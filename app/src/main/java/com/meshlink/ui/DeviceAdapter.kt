package com.meshlink.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.meshlink.R
import com.meshlink.databinding.ItemDeviceBinding
import com.meshlink.model.Device

class DeviceAdapter(
    private val devices: MutableList<Device> = mutableListOf(),
    private val onClick: (Device) -> Unit
) : RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder>() {

    fun submitList(newList: List<Device>) {
        devices.clear()
        devices.addAll(newList)
        notifyDataSetChanged()
    }

    inner class DeviceViewHolder(val binding: ItemDeviceBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding = ItemDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DeviceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        val device = devices[position]
        holder.binding.tvDeviceItemName.text = device.name

        if (device.isConnected) {
            holder.binding.tvDeviceStatus.text = "Connected"
            holder.binding.statusDot.setBackgroundResource(R.drawable.bg_dot_connected)
        } else {
            holder.binding.tvDeviceStatus.text = "Tap to connect"
            holder.binding.statusDot.setBackgroundResource(R.drawable.bg_dot_disconnected)
        }

        holder.binding.root.setOnClickListener { onClick(device) }
    }

    override fun getItemCount() = devices.size
}