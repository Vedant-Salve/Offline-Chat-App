package com.meshlink.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.meshlink.databinding.ItemMessageBinding
import com.meshlink.model.Message
import com.meshlink.utils.TimeUtils

class MessageAdapter(
    private val messages: MutableList<Message> = mutableListOf()
) : RecyclerView.Adapter<MessageAdapter.MessageViewHolder>() {

    fun addMessage(message: Message) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    fun submitList(newList: List<Message>) {
        messages.clear()
        messages.addAll(newList)
        notifyDataSetChanged()
    }

    inner class MessageViewHolder(val binding: ItemMessageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val message = messages[position]
        val timeText = TimeUtils.format(message.timestamp)

        if (message.isMine) {
            holder.binding.containerMine.visibility = View.VISIBLE
            holder.binding.containerPeer.visibility = View.GONE
            holder.binding.tvBubbleMine.text = message.text
            holder.binding.tvTimeMine.text = timeText
        } else {
            holder.binding.containerPeer.visibility = View.VISIBLE
            holder.binding.containerMine.visibility = View.GONE
            holder.binding.tvBubblePeer.text = message.text
            holder.binding.tvTimePeer.text = timeText
        }
    }

    override fun getItemCount() = messages.size
}