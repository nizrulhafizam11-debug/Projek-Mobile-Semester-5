package com.example.pemmob.controller

import com.google.firebase.database.*

/**
 * Controller untuk mengelola fitur perpesanan/chatting antara pelanggan dan teknisi
 * agar sinkron dengan file View ChatActivity (pengiriman pesan realtime, pemantauan status pesan terbaca).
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
        @get:PropertyName("isRead")
        @set:PropertyName("isRead")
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
                val list = snapshot.children.mapNotNull { roomSnap ->
                    val room = roomSnap.getValue(ChatRoom::class.java) ?: return@mapNotNull null
                    if (!room.participants.containsKey(userId)) return@mapNotNull null
                    room.unreadCount = countUnreadMessages(roomSnap, userId)
                    room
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

    // NOTE: Menghitung jumlah pesan belum terbaca dari lawan bicara pada suatu room
    private fun countUnreadMessages(roomSnap: DataSnapshot, currentUserId: String): Int {
        var unread = 0
        for (msgSnap in roomSnap.child("messages").children) {
            val senderId = msgSnap.child("senderId").getValue(String::class.java) ?: ""
            val isReadVal = msgSnap.child("isRead").getValue(Boolean::class.java)
                ?: msgSnap.child("read").getValue(Boolean::class.java)
                ?: false
            if (senderId.isNotBlank() && senderId != currentUserId && !isReadVal) {
                unread++
            }
        }
        return unread
    }

    // NOTE: Memantau total pesan chat yang belum terbaca milik user secara realtime untuk badge navigasi
    fun observeTotalUnreadCount(
        userId: String,
        listenerKey: String,
        onUpdate: (Int) -> Unit
    ) {
        val ref = database.getReference("chatRooms")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var totalUnread = 0
                for (roomSnap in snapshot.children) {
                    val room = roomSnap.getValue(ChatRoom::class.java) ?: continue
                    if (!room.participants.containsKey(userId)) continue
                    val isCs = room.category.equals("Layanan CS", ignoreCase = true) ||
                        room.title.contains("Customer Service", ignoreCase = true) ||
                        room.category.contains("CS", ignoreCase = true)
                    if (isCs) continue
                    totalUnread += countUnreadMessages(roomSnap, userId)
                }
                onUpdate(totalUnread)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        listenerManager.registerListener(listenerKey, ref, listener)
    }

    // NOTE: Menandai seluruh pesan dari lawan bicara di dalam room sebagai sudah terbaca
    fun markRoomMessagesAsRead(roomId: String, currentUserId: String) {
        if (roomId.isBlank() || currentUserId.isBlank()) return
        val messagesRef = database.getReference("chatRooms").child(roomId).child("messages")
        messagesRef.get().addOnSuccessListener { snapshot ->
            val updates = mutableMapOf<String, Any?>()
            for (msgSnap in snapshot.children) {
                val msgKey = msgSnap.key ?: continue
                val senderId = msgSnap.child("senderId").getValue(String::class.java) ?: ""
                val isReadVal = msgSnap.child("isRead").getValue(Boolean::class.java)
                    ?: msgSnap.child("read").getValue(Boolean::class.java)
                    ?: false
                if (senderId.isNotBlank() && senderId != currentUserId && !isReadVal) {
                    updates["$msgKey/isRead"] = true
                }
            }
            if (updates.isNotEmpty()) {
                messagesRef.updateChildren(updates)
            }
        }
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

    // NOTE: Inisialisasi data seeder room chat (dikosongkan untuk menghindari inject data dummy)
    fun seedChatRooms(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        onSuccess()
    }

    // TODO: Tambahkan dukungan kirim attachment gambar screenshot kendala perangkat pada ChatActivity
}
