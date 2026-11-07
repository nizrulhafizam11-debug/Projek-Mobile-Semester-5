package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*

/**
 * Controller untuk mengelola notifikasi sistem bagi pelanggan, teknisi, maupun admin.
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

    data class Notifikasi(
        var idNotif: String = "",
        var userId: String = "",
        var judul: String = "",
        var isi: String = "",
        var timestamp: Long = 0L
    )

    // NOTE: Menyimpan notifikasi baru ke Firebase dengan penomoran otomatis (N001, dst)
    fun insertNotifikasi(
        notifikasi: Notifikasi,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn && notifikasi.userId.isBlank()) {
            Log.e(TAG, "insertNotifikasi failed: user not logged in and target userId is empty")
            onFailure(Exception("User belum login dan ID penerima tidak dispesifikasikan"))
            return
        }

        // Gunakan target userId dari objek notifikasi jika ada, atau fallback ke user yang sedang login
        val targetUserId = if (notifikasi.userId.isNotBlank()) notifikasi.userId else SessionManager.userId

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_NOTIFIKASI,
            prefix = "N",
            digits = 3,
            onSuccess = { notifId ->
                val data = notifikasi.copy(
                    idNotif = notifId,
                    userId = targetUserId,
                    timestamp = if (notifikasi.timestamp == 0L)
                        System.currentTimeMillis()
                    else
                        notifikasi.timestamp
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

    // NOTE: Mengambil riwayat notifikasi untuk pengguna yang sedang login saat ini
    fun getNotifikasi(
        onSuccess: (List<Notifikasi>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn) {
            Log.e(TAG, "getNotifikasi: user not logged in")
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId
        getNotifikasiByUserId(userId, onSuccess, onFailure)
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

    // NOTE: Mengisi data awal (seeder) notifikasi untuk pengujian peran Admin (U001), Pelanggan (U002), dan Teknisi (U003)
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
                // === NOTIFIKASI UNTUK ADMIN (U001) ===
                "N001" to Notifikasi(
                    idNotif = "N001",
                    userId = "U001",
                    judul = "Laporan Keuangan",
                    isi = "Rekapitulasi pendapatan mingguan periode ini telah siap diunduh.",
                    timestamp = now - 3600000
                ),
                "N002" to Notifikasi(
                    idNotif = "N002",
                    userId = "U001",
                    judul = "Pendaftaran Teknisi Baru",
                    isi = "Seorang teknisi baru telah mendaftar dan menunggu verifikasi berkas.",
                    timestamp = now - 3000000
                ),

                // === NOTIFIKASI UNTUK USER/PELANGGAN (U002) ===
                "N003" to Notifikasi(
                    idNotif = "N003",
                    userId = "U002",
                    judul = "Teknisi Menuju Lokasi",
                    isi = "Andi Teknisi sedang menuju ke lokasi Anda untuk pengecekan komputer.",
                    timestamp = now - 2400000
                ),
                "N004" to Notifikasi(
                    idNotif = "N004",
                    userId = "U002",
                    judul = "Tagihan Servis Selesai",
                    isi = "Proses servis komputer selesai. Silakan lakukan pembayaran sesuai invoice.",
                    timestamp = now - 1800000
                ),

                // === NOTIFIKASI UNTUK TEKNISI (U003) ===
                "N005" to Notifikasi(
                    idNotif = "N005",
                    userId = "U003",
                    judul = "Pemesanan WiFi Baru",
                    isi = "Ada pesanan instalasi WiFi baru di Jl. Merdeka No. 12. Segera cek detailnya.",
                    timestamp = now - 1200000
                ),
                "N006" to Notifikasi(
                    idNotif = "N006",
                    userId = "U003",
                    judul = "Servis Komputer Baru",
                    isi = "Tugas Baru: Perbaikan komputer mati total atas nama pelanggan Budi Santoso.",
                    timestamp = now - 900000
                ),
                "N007" to Notifikasi(
                    idNotif = "N007",
                    userId = "U003",
                    judul = "Keluhan WiFi Pelanggan",
                    isi = "Laporan Gangguan: WiFi area Sukajadi dilaporkan lambat dan sering RTO.",
                    timestamp = now - 600000
                ),
                "N008" to Notifikasi(
                    idNotif = "N008",
                    userId = "U003",
                    judul = "Pesanan Komponen",
                    isi = "Pesanan perlengkapan komputer (SSD & RAM) untuk diservis telah tiba di workshop.",
                    timestamp = now - 300000
                )
            )

            notifRef.updateChildren(data)
                .addOnSuccessListener {
                    counterRef.setValue(8L)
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
}
