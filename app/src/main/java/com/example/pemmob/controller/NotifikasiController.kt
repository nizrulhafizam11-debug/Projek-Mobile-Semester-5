package com.example.pemmob.controller

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pemmob.NotifikasiActivity
import com.example.pemmob.R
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
        const val CHANNEL_ID = "komnet_notif_channel"
        private const val CHANNEL_NAME = "Notifikasi Komnet"
        private val shownPushIds = mutableSetOf<String>()
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    @IgnoreExtraProperties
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
    )

    // NOTE: Helper ringkas untuk mengirim notifikasi baru dari controller fitur lain
    fun kirimNotifikasi(
        judul: String,
        isi: String,
        kategori: String = "Sistem",
        userId: String = "",
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val notif = Notifikasi(
            userId = userId,
            judul = judul,
            isi = isi,
            kategori = kategori,
            isRead = false
        )
        insertNotifikasi(notif, onSuccess, onFailure)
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
                    .mapNotNull { child ->
                        child.getValue(Notifikasi::class.java)?.apply {
                            if (idNotif.isBlank()) idNotif = child.key ?: ""
                        }
                    }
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
        context: Context? = null,
        onUpdate: (List<Notifikasi>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val key = "notif_$targetUserId"
        val ref = database.getReference(NODE_NOTIFIKASI)
        val appContext = context?.applicationContext
        val knownIds = mutableSetOf<String>()
        var isInitialLoad = true

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { child ->
                        child.getValue(Notifikasi::class.java)?.apply {
                            if (idNotif.isBlank()) idNotif = child.key ?: ""
                        }
                    }
                    .filter { it.userId == targetUserId }
                    .sortedByDescending { it.timestamp }

                if (isInitialLoad) {
                    // Catat seluruh ID awal agar riwayat lama tidak memicu push notifikasi saat app dibuka
                    list.forEach { if (it.idNotif.isNotBlank()) knownIds.add(it.idNotif) }
                    isInitialLoad = false
                } else if (appContext != null) {
                    list.forEach { notif ->
                        val id = notif.idNotif
                        if (id.isNotBlank() && knownIds.add(id) && !notif.isRead && shownPushIds.add(id)) {
                            showLocalNotification(appContext, notif)
                        }
                    }
                }

                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Membuat NotificationChannel dengan importance tinggi untuk heads-up notification di Android 8+
    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Pemberitahuan layanan servis komputer dan jaringan WiFi Komnet"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    // NOTE: Memeriksa perubahan status layanan/pesanan secara anti-spam dan mengirim notifikasi jika status benar-benar berubah
    fun checkAndNotifyStatusChange(
        context: Context,
        userId: String,
        itemId: String,
        newStatus: String,
        judul: String,
        isi: String,
        kategori: String
    ) {
        val cleanStatus = newStatus.trim()
        if (userId.isBlank() || itemId.isBlank() || cleanStatus.isBlank()) return

        val sp = context.applicationContext.getSharedPreferences("komnet_status_cache", Context.MODE_PRIVATE)
        val cacheKey = "${userId}_${kategori}_$itemId"
        val previousStatus = sp.getString(cacheKey, null)

        if (previousStatus == null) {
            // Simpan status awal saat pertama kali dimuat tanpa memicu notifikasi
            sp.edit().putString(cacheKey, cleanStatus).apply()
            return
        }

        if (!previousStatus.equals(cleanStatus, ignoreCase = true)) {
            sp.edit().putString(cacheKey, cleanStatus).apply()
            kirimNotifikasi(
                judul = judul,
                isi = isi,
                kategori = kategori,
                userId = userId
            )
        }
    }

    // NOTE: Menampilkan push notifikasi lokal di status bar HP saat ada notifikasi baru masuk
    fun showLocalNotification(context: Context, notifikasi: Notifikasi) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel(context)

        val intent = Intent(context, NotifikasiActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notifIdInt = if (notifikasi.idNotif.isNotBlank()) {
            notifikasi.idNotif.hashCode()
        } else {
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifIdInt,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = notifikasi.judul.ifBlank { "Komnet" }
        val message = notifikasi.isi

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        NotificationManagerCompat.from(context).notify(notifIdInt, builder.build())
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

        database.getReference(NODE_NOTIFIKASI)
            .child(idNotif)
            .child("isRead")
            .setValue(true)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Menghapus satu notifikasi spesifik dari Firebase Realtime Database
    fun deleteNotifikasi(
        idNotif: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        if (idNotif.isBlank()) {
            onFailure(Exception("ID notifikasi tidak valid"))
            return
        }

        database.getReference(NODE_NOTIFIKASI)
            .child(idNotif)
            .removeValue()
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

    // NOTE: Mengisi data awal (seeder) notifikasi agar sinkron dengan item notifikasi yang ditampilkan pada NotifikasiActivity
    fun seedNotifikasi(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val notifRef = database.getReference(NODE_NOTIFIKASI)
        val counterRef = database.getReference("counters").child(COUNTER_NOTIFIKASI)

        notifRef.get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                onFailure("Seeder notifikasi sudah dijalankan sebelumnya")
                return@addOnSuccessListener
            }

            val now = System.currentTimeMillis()

            val data = mapOf(
                // === NOTIFIKASI UNTUK USER/PELANGGAN (U002) ===
                "N001" to Notifikasi(
                    idNotif = "N001",
                    userId = "U002",
                    judul = "Teknisi Menuju Lokasi",
                    isi = "Andi Teknisi sedang menuju ke lokasi Anda untuk pengecekan komputer.",
                    timestamp = now - 1800000,
                    isRead = false,
                    kategori = "Servis",
                    waktuFormat = "10:30 WIB"
                ),
                "N002" to Notifikasi(
                    idNotif = "N002",
                    userId = "U002",
                    judul = "Tagihan Servis Selesai",
                    isi = "Proses servis komputer selesai. Silakan lakukan pembayaran sesuai invoice.",
                    timestamp = now - 7200000,
                    isRead = true,
                    kategori = "Tagihan",
                    waktuFormat = "08:15 WIB"
                ),
                "N003" to Notifikasi(
                    idNotif = "N003",
                    userId = "U002",
                    judul = "Tagihan WiFi Bulan Juni",
                    isi = "Tagihan langganan internet WiFi periode Juni 2026 sebesar Rp 325.000 telah terbit.",
                    timestamp = now - 86400000,
                    isRead = true,
                    kategori = "WiFi",
                    waktuFormat = "Kemarin"
                ),

                // === NOTIFIKASI UNTUK TEKNISI (U003) ===
                "N004" to Notifikasi(
                    idNotif = "N004",
                    userId = "U003",
                    judul = "Pemesanan WiFi Baru",
                    isi = "Ada pesanan instalasi WiFi baru di Jl. Merdeka No. 45. Segera konfirmasi jadwal.",
                    timestamp = now - 1200000,
                    isRead = false,
                    kategori = "WiFi",
                    waktuFormat = "11:20 WIB"
                ),
                "N005" to Notifikasi(
                    idNotif = "N005",
                    userId = "U003",
                    judul = "Servis Komputer Baru",
                    isi = "Tugas Baru: Laptop Asus ROG Strix G15 kendala overheat menunggu penjemputan.",
                    timestamp = now - 900000,
                    isRead = true,
                    kategori = "Servis",
                    waktuFormat = "10:00 WIB"
                ),

                // === NOTIFIKASI UNTUK ADMIN (U001) ===
                "N006" to Notifikasi(
                    idNotif = "N006",
                    userId = "U001",
                    judul = "Laporan Keuangan",
                    isi = "Rekapitulasi pendapatan mingguan periode ini telah siap diunduh.",
                    timestamp = now - 3600000,
                    isRead = false,
                    kategori = "Sistem",
                    waktuFormat = "09:00 WIB"
                )
            )

            notifRef.updateChildren(data)
                .addOnSuccessListener {
                    counterRef.setValue(6L)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            onFailure(it.message ?: "Gagal mengatur nilai counter notifikasi")
                        }
                }
                .addOnFailureListener {
                    onFailure(it.message ?: "Seeder notifikasi gagal dieksekusi")
                }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengakses Firebase database")
        }
    }

    // TODO: Tambahkan pengiriman push notification berbasis FCM (Firebase Cloud Messaging) ke perangkat target
}
