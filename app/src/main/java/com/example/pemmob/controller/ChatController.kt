package com.example.pemmob.controller

import com.google.firebase.database.*

/**
 * Controller untuk mengelola fitur perpesanan/chatting antara pelanggan dan teknisi
 * agar sinkron dengan file View ChatActivity (pengiriman pesan realtime, pemantauan status teknisi online).
 */
class ChatController {

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    @IgnoreExtraProperties
    data class ChatMessage(
        var messageId: String = "",
        var senderId: String = "",
        var senderName: String = "",
        var message: String = "",
        var timestamp: Long = 0L,
        var isRead: Boolean = false
    )

    @IgnoreExtraProperties
    data class ChatRoom(
        var roomId: String = "",
        var title: String = "Andi Teknisi",
        var statusSubtitle: String = "Online · Menuju lokasi Anda",
        var participants: Map<String, Boolean> = emptyMap(),
        var lastMessage: String = "",
        var lastTime: Long = 0L,
        var unreadCount: Int = 0,
        var category: String = "Teknisi",
        var isOnline: Boolean = true
    )

    // NOTE: Menghasilkan format ID room konsisten dari perbandingan dua ID pengguna (misal: 'U002_U003')
    fun generateRoomId(user1: String, user2: String): String {
        return if (user1 < user2) "${user1}_${user2}" else "${user2}_${user1}"
    }

    // NOTE: Memeriksa dan membuat room chat baru di Firebase jika belum tersedia
    fun createRoomIfNotExists(
        roomId: String,
        user1: String,
        user2: String,
        title: String = "Andi Teknisi",
        subtitle: String = "Online · Menuju lokasi Anda",
        onComplete: (() -> Unit)? = null
    ) {
        val roomRef = database.getReference("chatRooms").child(roomId)

        roomRef.get().addOnSuccessListener { snap ->
            if (!snap.exists()) {
                val room = ChatRoom(
                    roomId = roomId,
                    title = title,
                    statusSubtitle = subtitle,
                    participants = mapOf(
                        user1 to true,
                        user2 to true
                    ),
                    lastMessage = "Mulai percakapan dengan teknisi",
                    lastTime = System.currentTimeMillis()
                )
                roomRef.setValue(room).addOnCompleteListener {
                    onComplete?.invoke()
                }
            } else {
                onComplete?.invoke()
            }
        }.addOnFailureListener {
            onComplete?.invoke()
        }
    }

    // NOTE: Mendapatkan daftar room chat spesifik milik suatu user secara realtime (untuk Pelanggan/Teknisi)
    fun getChatRooms(
        userId: String,
        onUpdate: (List<ChatRoom>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "chatRooms_$userId"
        val ref = database.getReference("chatRooms")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull {
                    it.getValue(ChatRoom::class.java)
                }.filter {
                    it.participants.containsKey(userId)
                }.sortedByDescending {
                    it.lastTime
                }
                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Mengambil seluruh daftar room chat secara realtime (untuk Teknisi/Admin memantau percakapan)
    fun getAllChatRooms(
        onUpdate: (List<ChatRoom>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "all_chatRooms"
        val ref = database.getReference("chatRooms")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val rooms = snapshot.children.mapNotNull {
                    it.getValue(ChatRoom::class.java)
                }.sortedByDescending {
                    it.lastTime
                }
                onUpdate(rooms)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Mendengarkan riwayat pesan secara realtime pada room chat tertentu yang sedang dibuka di ChatActivity
    fun getMessages(
        roomId: String,
        onUpdate: (List<ChatMessage>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "messages_$roomId"
        val ref = database.getReference("chatRooms")
            .child(roomId)
            .child("messages")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                android.util.Log.d("ChatController", "onDataChange: snapshot.childrenCount = ${snapshot.childrenCount}")
                val messages = snapshot.children.mapNotNull {
                    try {
                        it.getValue(ChatMessage::class.java)
                    } catch (e: Exception) {
                        android.util.Log.e("ChatController", "Gagal parse message: ${e.message}", e)
                        null
                    }
                }.sortedBy {
                    it.timestamp
                }
                onUpdate(messages)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Mengirim pesan baru ke room chat dan memperbarui pesan terakhir beserta waktu pengiriman
    fun sendMessage(
        roomId: String,
        senderId: String,
        message: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val senderName = if (senderId == "U003") "Andi Teknisi" else SessionManager.userName.ifBlank { "Pelanggan" }
        sendMessage(roomId, senderId, senderName, message, onSuccess, onFailure)
    }

    // NOTE: Mengirim pesan baru lengkap dengan identitas nama pengirim
    fun sendMessage(
        roomId: String,
        senderId: String,
        senderName: String,
        message: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cleanMessage = message.trim()

        if (cleanMessage.isEmpty()) {
            onFailure(Exception("Pesan tidak boleh kosong"))
            return
        }

        val roomRef = database.getReference("chatRooms").child(roomId)
        val now = System.currentTimeMillis()
        val msgRef = roomRef.child("messages").push()
        val msgId = msgRef.key ?: "MSG_${now}"

        val msg = ChatMessage(
            messageId = msgId,
            senderId = senderId,
            senderName = senderName,
            message = cleanMessage,
            timestamp = now,
            isRead = false
        )

        msgRef.setValue(msg)
            .addOnSuccessListener {
                roomRef.child("lastMessage").setValue(cleanMessage)
                roomRef.child("lastTime").setValue(now)
                onSuccess()
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    // NOTE: Helper untuk mengirim pesan langsung ke Teknisi default (U003) dengan pembuatan room otomatis bila belum ada
    fun sendMessageToTeknisi(
        senderId: String,
        message: String,
        senderName: String = "",
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val teknisiId = UserController.DEFAULT_TEKNISI_ID
        val roomId = generateRoomId(senderId, teknisiId)

        createRoomIfNotExists(roomId, senderId, teknisiId) {
            val name = if (senderName.isNotBlank()) senderName else SessionManager.userName.ifBlank { "Pelanggan" }
            sendMessage(roomId, senderId, name, message, onSuccess, onFailure)
        }
    }

    // NOTE: Menghapus listener realtime pada key tertentu untuk mencegah kebocoran memori
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    // NOTE: Membersihkan seluruh listener chat realtime yang aktif saat activity di-destroy
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }

    // NOTE: Inisialisasi data seeder room chat dan riwayat percakapan antara pelanggan (U002) dan teknisi (U003)
    fun seedChatRooms(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ref = database.getReference("chatRooms")

        ref.get().addOnSuccessListener { snap ->
            val room2Id = generateRoomId("U002", "U003")

            if (snap.child(room2Id).exists()) {
                // NOTE: Update title jika sudah ada tapi masih menggunakan nama lama
                ref.child(room2Id).child("title").setValue("Andi Teknisi")
                onFailure("Data seeder chat rooms sudah ada di database.")
                return@addOnSuccessListener
            }

            val currentTime = System.currentTimeMillis()
            val roomRef = ref.child(room2Id)

            val roomData = ChatRoom(
                roomId = room2Id,
                title = "Andi Teknisi",
                statusSubtitle = "Online · Menuju lokasi Anda",
                participants = mapOf(
                    "U002" to true,
                    "U003" to true
                ),
                lastMessage = "Siap, perkiraan sampai dalam 10 menit.",
                lastTime = currentTime,
                unreadCount = 0,
                category = "Teknisi",
                isOnline = true
            )

            roomRef.setValue(roomData).addOnSuccessListener {
                val messagesRef = roomRef.child("messages")
                val msg1 = ChatMessage(
                    messageId = "MSG001",
                    senderId = "U003",
                    senderName = "Andi Teknisi",
                    message = "Halo! Saya sedang menuju ke lokasi Anda untuk perbaikan laptop.",
                    timestamp = currentTime - 300000,
                    isRead = true
                )
                val msg2 = ChatMessage(
                    messageId = "MSG002",
                    senderId = "U002",
                    senderName = "Budi Santoso",
                    message = "Baik pak teknisi, saya tunggu di lobi apartemen ya.",
                    timestamp = currentTime - 180000,
                    isRead = true
                )
                val msg3 = ChatMessage(
                    messageId = "MSG003",
                    senderId = "U003",
                    senderName = "Andi Teknisi",
                    message = "Siap, perkiraan sampai dalam 10 menit.",
                    timestamp = currentTime - 60000,
                    isRead = true
                )

                messagesRef.child("MSG001").setValue(msg1)
                messagesRef.child("MSG002").setValue(msg2)
                messagesRef.child("MSG003").setValue(msg3)

                onSuccess()
            }.addOnFailureListener {
                onFailure(it.message ?: "Gagal membuat data awal room chat")
            }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengakses Firebase database")
        }
    }

    // TODO: Tambahkan dukungan kirim attachment gambar screenshot kendala perangkat pada ChatActivity
}
