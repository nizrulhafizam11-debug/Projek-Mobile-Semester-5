package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*

/**
 * Controller untuk mengelola keluhan jaringan/WiFi yang dilaporkan oleh pelanggan
 * dan ditangani oleh teknisi.
 */
class KeluhanController {

    companion object {
        private const val TAG = "KeluhanController"
        private const val NODE_KELUHAN = "keluhan"
        private const val COUNTER_KELUHAN = "keluhan"
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    data class KeluhanWifi(
        var idKeluhan: String = "",
        var userId: String = "",
        var jenisKeluhan: String = "",
        var deskripsiKeluhan: String = "",
        var status: String = "Diproses",
        var tanggalKeluhan: Long = 0L
    )

    // NOTE: Mengirim dan menyimpan data keluhan baru dari pelanggan ke Firebase dengan penomoran ID otomatis (K001, dst)
    fun insertAduan(
        aduan: KeluhanWifi,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn) {
            Log.e(TAG, "insertAduan failed: user not logged in")
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId

        // Menggunakan FirebaseHelper untuk generate ID secara atomik (DRY Principle)
        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_KELUHAN,
            prefix = "K",
            digits = 3,
            onSuccess = { keluhanId ->
                val data = aduan.copy(
                    idKeluhan = keluhanId,
                    userId = userId,
                    tanggalKeluhan = if (aduan.tanggalKeluhan <= 0L)
                        System.currentTimeMillis()
                    else
                        aduan.tanggalKeluhan
                )

                database.getReference(NODE_KELUHAN)
                    .child(keluhanId)
                    .setValue(data)
                    .addOnSuccessListener {
                        Log.d(TAG, "insert keluhan success id=$keluhanId")
                        onSuccess()
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "insert keluhan failed: ${it.message}")
                        onFailure(it)
                    }
            },
            onFailure = { error ->
                Log.e(TAG, "Gagal membuat ID keluhan: ${error.message}")
                onFailure(error)
            }
        )
    }

    // NOTE: Mengambil riwayat keluhan WiFi milik pelanggan yang saat ini sedang login
    fun getRiwayatAduan(
        onSuccess: (List<KeluhanWifi>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn) {
            Log.e(TAG, "getRiwayatAduan: user not logged in")
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId

        database.getReference(NODE_KELUHAN)
            .orderByChild("userId")
            .equalTo(userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(KeluhanWifi::class.java) }
                    .sortedByDescending { it.tanggalKeluhan }

                Log.d(TAG, "getRiwayatAduan size=${list.size}")
                onSuccess(list)
            }
            .addOnFailureListener {
                Log.e(TAG, "getRiwayatAduan failed: ${it.message}")
                onFailure(it)
            }
    }

    // NOTE: Mengambil dan memantau seluruh daftar aduan/keluhan pelanggan secara realtime (khusus teknisi)
    fun getSemuaKeluhanRealtime(
        onUpdate: (List<KeluhanWifi>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "all_keluhan"
        val ref = database.getReference(NODE_KELUHAN)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { it.getValue(KeluhanWifi::class.java) }
                    .sortedByDescending { it.tanggalKeluhan }

                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Memperbarui status penanganan keluhan oleh teknisi (contoh: 'Diproses', 'Sedang Dikerjakan', 'Selesai')
    fun updateStatusKeluhan(
        idKeluhan: String,
        status: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (idKeluhan.isBlank()) {
            onFailure(Exception("ID Keluhan tidak valid"))
            return
        }

        database.getReference(NODE_KELUHAN)
            .child(idKeluhan)
            .child("status")
            .setValue(status)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Menghapus listener realtime pada key tertentu untuk mencegah kebocoran memori
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    // NOTE: Membersihkan seluruh listener keluhan realtime yang aktif
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }
}
