package com.example.pemmob.controller

import com.google.firebase.database.*

/**
 * Controller untuk mengelola fitur perpesanan/chatting antara pelanggan dan teknisi.
 */
class ChatController {

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    data class ChatMessage(
        var senderId: String = "",
        var message: String = "",
        var timestamp: Long = 0L
    )

    data class ChatRoom(
        var roomId: String = "",
        var participants: Map<String, Boolean> = emptyMap(),
        var lastMessage: String = "",
        var lastTime: Long = 0L
    )

    // NOTE: Menghasilkan format ID room konsisten dari perbandingan dua ID pengguna (misal: "U002_U003")
    fun generateRoomId(user1: String, user2: String): String {
        return if (user1 < user2) "${user1}_${user2}" else "${user2}_${user1}"
    }

    // NOTE: Memeriksa dan membuat room chat baru di Firebase jika belum ada
    fun createRoomIfNotExists(roomId: String, user1: String, user2: String, onComplete: (() -> Unit)? = null) {
        val roomRef = database.getReference("chatRooms").child(roomId)

        roomRef.get().addOnSuccessListener { snap ->
            if (!snap.exists()) {
                val room = ChatRoom(
                    roomId = roomId,
                    participants = mapOf(
                        user1 to true,
                        user2 to true
                    ),
                    lastMessage = "",
                    lastTime = 0L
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

    // NOTE: Mendengarkan riwayat pesan secara realtime pada room chat tertentu yang sedang dibuka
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
                val messages = snapshot.children.mapNotNull {
                    it.getValue(ChatMessage::class.java)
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
        val cleanMessage = message.trim()

        if (cleanMessage.isEmpty()) {
            onFailure(Exception("Pesan tidak boleh kosong"))
            return
        }

        val roomRef = database.getReference("chatRooms").child(roomId)
        val now = System.currentTimeMillis()

        val msg = ChatMessage(
            senderId = senderId,
            message = cleanMessage,
            timestamp = now
        )

        val msgRef = roomRef.child("messages").push()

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

    // NOTE: Menghapus listener realtime pada key tertentu untuk mencegah kebocoran memori
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    // NOTE: Membersihkan seluruh listener chat realtime yang aktif saat activity/fragment di-destroy
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }

    // NOTE: Inisialisasi data seeder awal room chat untuk pengujian sistem
    fun seedChatRooms(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ref = database.getReference("chatRooms")

        ref.get().addOnSuccessListener { snap ->
            val room2Id = generateRoomId("U002", "U003")

            if (snap.child(room2Id).exists()) {
                onFailure("Data seeder chat rooms sudah ada di database.")
                return@addOnSuccessListener
            }

            val currentTime = System.currentTimeMillis()
            val rooms = mutableMapOf<String, Any>()

            rooms[room2Id] = ChatRoom(
                roomId = room2Id,
                participants = mapOf(
                    "U002" to true,
                    "U003" to true
                ),
                lastMessage = "Chat teknisi sudah aktif",
                lastTime = currentTime
            )

            ref.updateChildren(rooms)
                .addOnSuccessListener { onSuccess() }
                .addOnFailureListener {
                    onFailure(it.message ?: "Gagal menjalankan seeder chat")
                }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengambil data dari Firebase")
        }
    }
}
