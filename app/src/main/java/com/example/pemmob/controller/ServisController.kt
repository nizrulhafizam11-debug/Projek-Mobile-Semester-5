package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*

/**
 * Controller untuk mengelola pengajuan perbaikan/servis komputer oleh pelanggan
 * dan pemrosesan antrean servis oleh teknisi.
 */
class ServisController {

    companion object {
        private const val TAG = "ServisController"
        private const val NODE_SERVIS = "servis_komputer"
        private const val COUNTER_SERVIS = "servis_komputer"
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    data class ServisKomputer(
        var idServis: String = "",
        var userId: String = "",
        var jenisPerangkat: String = "",
        var merekModel: String = "",
        var keluhanKerusakan: String = "",
        var jenisLayanan: String = "",
        var lokasiPenjemputan: String = "",
        var statusServis: String = "Menunggu Antrean",
        var tanggalMasuk: Long = 0L
    )

    // NOTE: Menyimpan permohonan servis baru dari pelanggan dengan penomoran otomatis (SV001, dst)
    fun insertServis(
        jenisPerangkat: String,
        merekModel: String,
        keluhan: String,
        jenisLayanan: String,
        alamat: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn) {
            Log.e(TAG, "insertServis failed: user not logged in")
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_SERVIS,
            prefix = "SV",
            digits = 3,
            onSuccess = { idServis ->
                val data = ServisKomputer(
                    idServis = idServis,
                    userId = userId,
                    jenisPerangkat = jenisPerangkat,
                    merekModel = merekModel,
                    keluhanKerusakan = keluhan,
                    jenisLayanan = jenisLayanan,
                    lokasiPenjemputan = alamat,
                    tanggalMasuk = System.currentTimeMillis(),
                    statusServis = "Menunggu Antrean"
                )

                database.getReference(NODE_SERVIS)
                    .child(idServis)
                    .setValue(data)
                    .addOnSuccessListener {
                        Log.d(TAG, "insert servis success id=$idServis")
                        onSuccess()
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "insert servis failed: ${e.message}")
                        onFailure(e)
                    }
            },
            onFailure = { error ->
                Log.e(TAG, "Gagal membuat ID servis: ${error.message}")
                onFailure(error)
            }
        )
    }

    // NOTE: Mengambil riwayat pengajuan servis komputer milik pelanggan yang sedang login
    fun getRiwayatServis(
        onSuccess: (List<ServisKomputer>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn) {
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId

        database.getReference(NODE_SERVIS)
            .orderByChild("userId")
            .equalTo(userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(ServisKomputer::class.java) }
                    .sortedByDescending { it.tanggalMasuk }

                Log.d(TAG, "getRiwayatServis size=${list.size}")
                onSuccess(list)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "getRiwayatServis error: ${e.message}")
                onFailure(e)
            }
    }

    // NOTE: Mengambil daftar seluruh permintaan servis komputer sekali baca (untuk Teknisi/Admin)
    fun getSemuaServis(
        onSuccess: (List<ServisKomputer>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        database.getReference(NODE_SERVIS)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(ServisKomputer::class.java) }
                    .sortedByDescending { it.tanggalMasuk }

                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Memantau seluruh antrean permintaan servis komputer secara realtime (khusus teknisi)
    fun getSemuaServisRealtime(
        onUpdate: (List<ServisKomputer>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "all_servis"
        val ref = database.getReference(NODE_SERVIS)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { it.getValue(ServisKomputer::class.java) }
                    .sortedByDescending { it.tanggalMasuk }

                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Memperbarui status pengerjaan servis oleh teknisi (contoh: 'Menunggu Antrean', 'Sedang Dikerjakan', 'Selesai')
    fun updateStatusServis(
        idServis: String,
        statusBaru: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (idServis.isBlank()) {
            onFailure(Exception("ID Servis tidak valid"))
            return
        }

        database.getReference(NODE_SERVIS)
            .child(idServis)
            .child("statusServis")
            .setValue(statusBaru)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Menghapus listener realtime pada key tertentu untuk mencegah kebocoran memori
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    // NOTE: Membersihkan seluruh listener servis realtime yang aktif
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }
}
