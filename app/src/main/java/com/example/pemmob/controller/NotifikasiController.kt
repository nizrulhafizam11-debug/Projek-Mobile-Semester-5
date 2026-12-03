package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Controller untuk mengelola notifikasi sistem bagi pelanggan, teknisi, maupun admin
 * agar sinkron dengan file View NotifikasiActivity (Pusat Pemberitahuan, status dibaca, dan tandai semua dibaca).
 */
class NotifikasiController {

    companion object {
        private const val TAG = "NotifikasiController"
        private const val NODE_NOTIFIKASI = "notifikasi"
        private const val COUNTER_NOTIFIKASI = "notifikasi"
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    data class Notifikasi(
        var idNotif: String = "",
        var userId: String = "",
        var judul: String = "",
        var isi: String = "",
        var timestamp: Long = 0L,
        @get:PropertyName("isRead")
        @set:PropertyName("isRead")
        var isRead: Boolean = false,
        var kategori: String = "Servis",
        var waktuFormat: String = ""
    ) {
        @Exclude
        fun isItemRead(): Boolean = isRead
    }

    // NOTE: Menyimpan notifikasi baru ke Firebase dengan penomoran otomatis (N001, dst) dan waktu terformat
    fun insertNotifikasi(
        notifikasi: Notifikasi,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (notifikasi.userId.isNotBlank()) notifikasi.userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_NOTIFIKASI,
            prefix = "N",
            digits = 3,
            onSuccess = { notifId ->
                val now = if (notifikasi.timestamp == 0L) System.currentTimeMillis() else notifikasi.timestamp
                val timeFormat = SimpleDateFormat("HH:mm 'WIB'", Locale.forLanguageTag("id-ID"))
                val formattedTime = if (notifikasi.waktuFormat.isNotBlank()) notifikasi.waktuFormat else timeFormat.format(Date(now))

                val data = notifikasi.copy(
                    idNotif = notifId,
                    userId = targetUserId,
                    timestamp = now,
                    waktuFormat = formattedTime
                )

                database.getReference(NODE_NOTIFIKASI)
                    .child(notifId)
                    .setValue(data)
                    .addOnSuccessListener {
                        Log.d(TAG, "insert notifikasi success id=$notifId")
                        onSuccess()
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "insert notifikasi failed: ${it.message}")
                        onFailure(it)
                    }
            },
            onFailure = { error ->
                Log.e(TAG, "Gagal membuat ID notifikasi: ${error.message}")
                onFailure(error)
            }
        )
    }

    // NOTE: Mengambil riwayat notifikasi untuk pengguna yang sedang aktif (fallback ke U002 bila belum login)
    fun getNotifikasi(
        onSuccess: (List<Notifikasi>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        getNotifikasiByUserId(targetUserId, onSuccess, onFailure)
    }

    // NOTE: Mengambil riwayat notifikasi berdasarkan userId spesifik
    fun getNotifikasiByUserId(
        userId: String,
        onSuccess: (List<Notifikasi>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (userId.isBlank()) {
            onFailure(Exception("UserId tidak boleh kosong"))
            return
        }

        database.getReference(NODE_NOTIFIKASI)
            .orderByChild("userId")
            .equalTo(userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(Notifikasi::class.java) }
                    .sortedByDescending { it.timestamp }

                onSuccess(list)
            }
            .addOnFailureListener {
                Log.e(TAG, "getNotifikasi failed: ${it.message}")
                onFailure(it)
            }
    }

    // NOTE: Mendengarkan perubahan notifikasi pengguna secara realtime untuk memperbarui badge pada NotifikasiActivity & MainActivity
    fun getNotifikasiRealtime(
        userId: String = "",
        onUpdate: (List<Notifikasi>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val key = "notif_$targetUserId"
        val ref = database.getReference(NODE_NOTIFIKASI)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Notifikasi>()
                for (child in snapshot.children) {
                    try {
                        val notif = child.getValue(Notifikasi::class.java)
                        Log.d("NotifikasiDebug", "Child ${child.key}: notifId=${notif?.idNotif}, userId=${notif?.userId}, judul=${notif?.judul}")
                        if (notif != null && notif.userId == targetUserId) {
                            list.add(notif)
                        }
                    } catch (e: Exception) {
                        Log.e("NotifikasiDebug", "Error deserializing ${child.key}: ${e.message}")
                    }
                }
                list.sortByDescending { it.timestamp }
                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Menandai seluruh notifikasi milik pengguna sebagai terbaca saat tombol 'Tandai Semua Dibaca' ditekan di View
    fun markAllAsRead(
        userId: String = "",
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_NOTIFIKASI)
            .orderByChild("userId")
            .equalTo(targetUserId)
            .get()
            .addOnSuccessListener { snapshot ->
                val updates = mutableMapOf<String, Any>()
                for (child in snapshot.children) {
                    val key = child.key ?: continue
                    updates["$key/isRead"] = true
                    updates["$key/read"] = true
                }

                if (updates.isNotEmpty()) {
                    database.getReference(NODE_NOTIFIKASI)
                        .updateChildren(updates)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener(onFailure)
                } else {
                    onSuccess()
                }
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Mengubah status satu notifikasi spesifik menjadi sudah dibaca
    fun markAsRead(
        idNotif: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        if (idNotif.isBlank()) return

        val updates = mapOf<String, Any>(
            "isRead" to true,
            "read" to true
        )
        database.getReference(NODE_NOTIFIKASI)
            .child(idNotif)
            .updateChildren(updates)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Menghapus listener realtime pada key tertentu
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    // NOTE: Membersihkan seluruh listener notifikasi aktif
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }

    // NOTE: Seeder notifikasi dinonaktifkan agar tidak memasukkan data dummy
    fun seedNotifikasi(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        onSuccess()
    }

    // TODO: Tambahkan pengiriman push notification berbasis FCM (Firebase Cloud Messaging) ke perangkat target
}
