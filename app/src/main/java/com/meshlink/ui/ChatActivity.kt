package com.meshlink.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.meshlink.databinding.ActivityChatBinding
import com.meshlink.model.ChatHistory
import com.meshlink.model.Message
import com.meshlink.nearby.NearbyController

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var adapter: MessageAdapter
    private lateinit var endpointId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        endpointId = intent.getStringExtra("endpointId") ?: run { finish(); return }
        val peerName = intent.getStringExtra("peerName") ?: "Unknown"

        binding.toolbar.title = peerName
        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = MessageAdapter()
        binding.rvMessages.layoutManager = LinearLayoutManager(this)
        binding.rvMessages.adapter = adapter

        adapter.submitList(ChatHistory.getMessages(endpointId))
        binding.rvMessages.scrollToPosition(maxOf(0, adapter.itemCount - 1))

        binding.btnSend.setOnClickListener { sendMessage() }
    }

    override fun onResume() {
        super.onResume()
        // Mark this chat as "open" so the service skips notifications for it
        NearbyController.currentOpenChatEndpointId = endpointId

        NearbyController.chatListener = { fromEndpointId, message ->
            if (fromEndpointId == endpointId) {
                runOnUiThread {
                    adapter.addMessage(message)
                    binding.rvMessages.scrollToPosition(adapter.itemCount - 1)
                }
            }
        }

        // In case messages arrived while this screen was paused
        adapter.submitList(ChatHistory.getMessages(endpointId))
        binding.rvMessages.scrollToPosition(maxOf(0, adapter.itemCount - 1))
    }

    override fun onPause() {
        super.onPause()
        NearbyController.currentOpenChatEndpointId = null
        NearbyController.chatListener = null
    }

    private fun sendMessage() {
        val text = binding.etMessage.text?.toString()?.trim()
        if (text.isNullOrEmpty()) return

        NearbyController.sendMessage(endpointId, text)

        val message = Message(text = text, isMine = true)
        ChatHistory.addMessage(endpointId, message)
        adapter.addMessage(message)
        binding.rvMessages.scrollToPosition(adapter.itemCount - 1)
        binding.etMessage.text?.clear()
    }
}