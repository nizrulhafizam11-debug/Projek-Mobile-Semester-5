package com.example.pemmob

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pemmob.controller.ChatController
import com.example.pemmob.databinding.ItemChatReceivedBinding
import com.example.pemmob.databinding.ItemChatSentBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatMessageAdapter(
    private val currentUserId: String,
    private val defaultPartnerName: String = "Andi Teknisi"
) : ListAdapter<ChatController.ChatMessage, RecyclerView.ViewHolder>(DiffCallback) {

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2

        private val DiffCallback = object : DiffUtil.ItemCallback<ChatController.ChatMessage>() {
            override fun areItemsTheSame(
                oldItem: ChatController.ChatMessage,
                newItem: ChatController.ChatMessage
            ): Boolean {
                return if (oldItem.messageId.isNotBlank() && newItem.messageId.isNotBlank()) {
                    oldItem.messageId == newItem.messageId
                } else {
                    oldItem.timestamp == newItem.timestamp && oldItem.message == newItem.message
                }
            }

            override fun areContentsTheSame(
                oldItem: ChatController.ChatMessage,
                newItem: ChatController.ChatMessage
            ): Boolean {
                return oldItem == newItem
            }
        }

        private fun formatTime(timestamp: Long): String {
            if (timestamp <= 0L) return ""
            val formatter = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))
            return formatter.format(Date(timestamp))
        }
    }

    override fun getItemViewType(position: Int): Int {
        val msg = getItem(position)
        return if (msg.senderId == currentUserId) VIEW_TYPE_SENT else VIEW_TYPE_RECEIVED
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_SENT) {
            val binding = ItemChatSentBinding.inflate(inflater, parent, false)
            SentViewHolder(binding)
        } else {
            val binding = ItemChatReceivedBinding.inflate(inflater, parent, false)
            ReceivedViewHolder(binding, defaultPartnerName)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = getItem(position)
        when (holder) {
            is SentViewHolder -> holder.bind(msg)
            is ReceivedViewHolder -> holder.bind(msg)
        }
    }

    class SentViewHolder(
        private val binding: ItemChatSentBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(msg: ChatController.ChatMessage) {
            binding.tvMessageSent.text = msg.message
            binding.tvTimeSent.text = formatTime(msg.timestamp)
        }
    }

    class ReceivedViewHolder(
        private val binding: ItemChatReceivedBinding,
        private val defaultName: String
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(msg: ChatController.ChatMessage) {
            binding.tvMessageReceived.text = msg.message
            binding.tvSenderName.text = if (msg.senderName.isNotBlank()) msg.senderName else defaultName
            binding.tvTimeReceived.text = formatTime(msg.timestamp)
        }
    }
}
