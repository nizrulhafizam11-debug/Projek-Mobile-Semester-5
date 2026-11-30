package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*

/**
 * Controller untuk mengelola keluhan jaringan/WiFi dan masalah komputer yang dilaporkan oleh pelanggan
 * dari alur Cek Bantuan & Diagnosis Mandiri (CekBantuanActivity, HasilDiagnosisActivity, BantuanTeknisiActivity).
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
    private val notifikasiController by lazy { NotifikasiController() }

    data class KeluhanWifi(
        var idKeluhan: String = "",
        var diagId: String = "#TC-DIAG-9941",
        var userId: String = "",
        var namaPelanggan: String = "",
        var nomorHp: String = "",
        var kategori: String = "WIFI",
        var jenisKeluhan: String = "",
        var deskripsiKeluhan: String = "",
        var ringkasanJawaban: String = "",
        var tipeBantuan: String = "Chat",
        var status: String = "Diproses",
        var tanggalKeluhan: Long = 0L
    )

    // NOTE: Mengirim dan menyimpan data keluhan baru ke Firebase dengan penomoran otomatis K001, K002 (kompatibilitas lama)

    /*
    fun insertAduan(
        aduan: KeluhanWifi,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        insertAduan(aduan, { onSuccess() }, onFailure)
    }

    */

    // NOTE: Menyimpan data keluhan aduan dengan mengembalikan ID keluhan baru pada callback onSuccess
    fun insertAduan(
        aduan: KeluhanWifi,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId =
            if (aduan.userId.isNotBlank()) aduan.userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val currentName =
            if (aduan.namaPelanggan.isNotBlank()) aduan.namaPelanggan else if (SessionManager.userName.isNotBlank()) SessionManager.userName else "Budi Santoso"
        val currentPhone =
            if (aduan.nomorHp.isNotBlank()) aduan.nomorHp else if (SessionManager.userPhone.isNotBlank()) SessionManager.userPhone else "0822000002"

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_KELUHAN,
            prefix = "K",
            digits = 3,
            onSuccess = { keluhanId ->
                val data = aduan.copy(
                    idKeluhan = keluhanId,
                    userId = currentUserId,
                    namaPelanggan = currentName,
                    nomorHp = currentPhone,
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
                        notifikasiController.kirimNotifikasi(
                            judul = "Laporan Kendala Diterima",
                            isi = "Laporan kendala $keluhanId (${data.kategori}) sedang diproses tim teknis.",
                            kategori = "WiFi",
                            userId = currentUserId
                        )
                        onSuccess(keluhanId)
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

    // NOTE: Merekam pengajuan tiket bantuan teknisi setelah alur diagnosis mandiri selesai (BantuanTeknisiActivity)
    fun insertKeluhanDiagnosis(
        diagId: String,
        kategori: String,
        masalah: String,
        ringkasan: String,
        tipeBantuan: String,
        onSuccess: (String) -> Unit = {},
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val targetName =
            if (SessionManager.userName.isNotBlank()) SessionManager.userName else "Budi Santoso"
        val targetPhone =
            if (SessionManager.userPhone.isNotBlank()) SessionManager.userPhone else "0822000002"

        val aduan = KeluhanWifi(
            diagId = diagId,
            userId = targetUserId,
            namaPelanggan = targetName,
            nomorHp = targetPhone,
            kategori = kategori,
            jenisKeluhan = masalah,
            deskripsiKeluhan = masalah,
            ringkasanJawaban = ringkasan,
            tipeBantuan = tipeBantuan,
            status = "Diproses",
            tanggalKeluhan = System.currentTimeMillis()
        )

        insertAduan(aduan, onSuccess, onFailure)
    }

    // NOTE: Mengambil riwayat keluhan WiFi milik pelanggan yang saat ini sedang login
    fun getRiwayatAduan(
        onSuccess: (List<KeluhanWifi>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_KELUHAN)
            .orderByChild("userId")
            .equalTo(targetUserId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(KeluhanWifi::class.java) }
                    .sortedByDescending { it.tanggalKeluhan }

                onSuccess(list)
            }
            .addOnFailureListener {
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
            .addOnSuccessListener {
                database.getReference(NODE_KELUHAN).child(idKeluhan).child("userId")
                    .get().addOnSuccessListener { snap ->
                        val uid = snap.getValue(String::class.java).orEmpty()
                        notifikasiController.kirimNotifikasi(
                            judul = "Update Laporan Kendala",
                            isi = "Status laporan kendala $idKeluhan diperbarui menjadi: $status.",
                            kategori = "WiFi",
                            userId = uid
                        )
                    }
                onSuccess()
            }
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

    // NOTE: Inisialisasi data seeder awal aduan keluhan untuk pengujian di View
    fun seedKeluhan(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ref = database.getReference(NODE_KELUHAN)
        val counterRef = database.getReference("counters").child(COUNTER_KELUHAN)

        ref.get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                onFailure("Seeder keluhan sudah ada di database")
                return@addOnSuccessListener
            }

            val now = System.currentTimeMillis()
            val data = mapOf(
                "K001" to KeluhanWifi(
                    idKeluhan = "K001",
                    diagId = "#TC-DIAG-9941",
                    userId = "U002",
                    namaPelanggan = "Budi Santoso",
                    nomorHp = "0822000002",
                    kategori = "WIFI",
                    jenisKeluhan = "Internet lambat",
                    deskripsiKeluhan = "Speed drop / Buffering di malam hari",
                    ringkasanJawaban = "• P1: Semua Perangkat Lemot\n• P2: 4-7 Perangkat Aktif\n• P3: Jauh di Lantai Berbeda",
                    tipeBantuan = "Remote Assistance",
                    status = "Sedang Dikerjakan",
                    tanggalKeluhan = now - 1800000
                )
            )

            ref.updateChildren(data)
                .addOnSuccessListener {
                    counterRef.setValue(1L)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            onFailure(it.message ?: "Gagal mengatur counter keluhan")
                        }
                }
                .addOnFailureListener {
                    onFailure(it.message ?: "Gagal menyimpan seeder keluhan")
                }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengakses Firebase database")
        }
    }

    // TODO: Tambahkan integrasi auto-dispatch teknisi terdekat berdasarkan radius GPS pelanggan
}
