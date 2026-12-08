package com.example.pemmob

import android.os.Bundle
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pemmob.controller.ChatController
import com.example.pemmob.controller.SessionManager

class ChatActivity : BaseActivity() {

    override fun activeNavTab() = 2

    private val chatController by lazy { ChatController() }
    private lateinit var messageAdapter: ChatMessageAdapter
    private lateinit var rvMessages: RecyclerView

    private var chatTitle: String = "Andi Teknisi"
    private var roomId: String = ""
    private var currentUserId: String = "U002"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)
        setupBaseUI(R.id.rootCoordinator)

        currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        roomId = intent.getStringExtra("EXTRA_ROOM_ID") ?: ""

        setupChatHeader()
        setupRecyclerView()
        setupClickListeners()
        initRoomAndObserve()
    }

    private fun setupChatHeader() {
        chatTitle = intent.getStringExtra("EXTRA_TITLE") ?: "Andi Teknisi"
        val prefilled = intent.getStringExtra("EXTRA_PREFILLED_MESSAGE")

        findViewById<TextView>(R.id.tvChatTitle)?.text = chatTitle

        if (!prefilled.isNullOrBlank()) {
            findViewById<EditText>(R.id.etChatInput)?.setText(prefilled)
        }
    }

    private fun setupRecyclerView() {
        rvMessages = findViewById(R.id.rvChatMessages)
        messageAdapter = ChatMessageAdapter(currentUserId, chatTitle)
        rvMessages.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        rvMessages.adapter = messageAdapter
    }

    private fun initRoomAndObserve() {
        android.util.Log.d("ChatActivity", "initRoomAndObserve: roomId awal = '$roomId', currentUserId = '$currentUserId'")
        if (roomId.isBlank()) {
            val partnerId = if (currentUserId == "U003") "U002" else "U003"
            roomId = chatController.generateRoomId(currentUserId, partnerId)
            chatController.createRoomIfNotExists(
                roomId = roomId,
                user1 = currentUserId,
                user2 = partnerId,
                title = chatTitle,
                subtitle = "Teknisi KOMNET"
            )
        }
        android.util.Log.d("ChatActivity", "initRoomAndObserve: roomId akhir = '$roomId'")
        observeMessages()
    }

    private fun observeMessages() {
        android.util.Log.d("ChatActivity", "observeMessages dipanggil untuk roomId: $roomId")
        chatController.getMessages(
            roomId = roomId,
            onUpdate = { messages ->
                android.util.Log.d("ChatActivity", "Pesan diterima dari Firebase: jumlah = ${messages.size}")
                if (messages.any { it.senderId.isNotBlank() && it.senderId != currentUserId && !it.isRead }) {
                    chatController.markRoomMessagesAsRead(roomId, currentUserId)
                }
                messageAdapter.submitList(messages.toList()) {
                    if (messages.isNotEmpty()) {
                        rvMessages.post {
                            rvMessages.smoothScrollToPosition(messages.size - 1)
                        }
                    }
                }
            },
            onError = { err ->
                android.util.Log.e("ChatActivity", "Error observeMessages: ${err.message}", err)
                showToast("Gagal memuat pesan realtime: ${err.message}")
            }
        )
    }

    private fun setupClickListeners() {
        // Tombol kembali ke daftar chat
        findViewById<FrameLayout>(R.id.btnBackChat)?.setOnClickListener {
            finish()
        }

        // Tombol kirim pesan
        val etInput = findViewById<EditText>(R.id.etChatInput)
        findViewById<FrameLayout>(R.id.btnSendChat)?.setOnClickListener {
            val pesan = etInput?.text?.toString()?.trim() ?: ""
            if (pesan.isNotEmpty()) {
                val currentUserName = if (SessionManager.userName.isNotBlank()) SessionManager.userName else "Budi Santoso"

                chatController.sendMessage(
                    roomId = roomId,
                    senderId = currentUserId,
                    senderName = currentUserName,
                    message = pesan,
                    onSuccess = {
                        etInput?.setText("")
                    },
                    onFailure = { err ->
                        showToast("Gagal mengirim pesan: ${err.message}")
                    }
                )
            } else {
                showToast("Tulis pesan terlebih dahulu")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (roomId.isNotBlank()) {
            chatController.removeListener("messages_$roomId")
        }
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
