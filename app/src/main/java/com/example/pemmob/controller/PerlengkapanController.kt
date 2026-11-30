package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*

/**
 * Controller untuk mengelola katalog produk perlengkapan/komponen komputer
 * serta transaksi pembelian oleh pelanggan.
 */
class PerlengkapanController {

    companion object {
        private const val TAG = "PerlengkapanController"
        private const val NODE_TRANSAKSI = "transaksi"
        private const val NODE_PRODUK = "produk"
        private const val COUNTER_TRANSAKSI = "transaksi"
        private const val COUNTER_PRODUK = "produk"
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()
    private val notifikasiController by lazy { NotifikasiController() }

    data class Transaksi(
        var userId: String = "",
        var idTransaksi: String = "",
        var produk: List<Produk> = emptyList(),
        var metodeBayar: String = "",
        var totalBayar: Int = 0,
        var alamat: String = "",
        var timestamp: Long = 0L,
        var status: String = "Diproses"
    )

    data class Produk(
        var idProduk: String = "",
        var jenisProduk: String = "",
        var namaProduk: String = "",
        var stock: Int = 0,
        var harga: Int = 0
    )

    // NOTE: Menyimpan riwayat transaksi pembelian produk baru dari pelanggan ke database
    fun insertLogTransaksi(
        produk: List<Produk>,
        metodeBayar: String,
        totalBayar: Int,
        alamat: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_TRANSAKSI,
            prefix = "TR",
            digits = 3,
            onSuccess = { transaksiId ->
                val transaksiBaru = Transaksi(
                    userId = currentUserId,
                    idTransaksi = transaksiId,
                    produk = produk,
                    metodeBayar = metodeBayar,
                    totalBayar = totalBayar,
                    alamat = alamat,
                    timestamp = System.currentTimeMillis(),
                    status = "Diproses"
                )

                database.getReference(NODE_TRANSAKSI)
                    .child(transaksiId)
                    .setValue(transaksiBaru)
                    .addOnSuccessListener {
                        Log.d(TAG, "insertLogTransaksi success id=$transaksiId")
                        notifikasiController.kirimNotifikasi(
                            judul = "Pesanan Perlengkapan Dibuat",
                            isi = "Transaksi $transaksiId (${produk.size} item) berhasil dibuat dan sedang diproses.",
                            kategori = "Tagihan",
                            userId = currentUserId
                        )
                        onSuccess()
                    }
                    .addOnFailureListener {
                        onFailure(it)
                    }
            },
            onFailure = { error ->
                Log.e(TAG, "Gagal membuat ID transaksi: ${error.message}")
                onFailure(error)
            }
        )
    }

    // NOTE: Mengambil riwayat transaksi pembelian produk milik pelanggan yang sedang login
    fun getLogTransaksi(
        onSuccess: (List<Transaksi>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_TRANSAKSI)
            .orderByChild("userId")
            .equalTo(currentUserId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(Transaksi::class.java) }
                    .sortedByDescending { it.timestamp }

                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Mengambil seluruh riwayat transaksi produk dari semua pengguna sekali baca (untuk Teknisi/Admin)
    fun getSemuaTransaksi(
        onSuccess: (List<Transaksi>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        database.getReference(NODE_TRANSAKSI)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(Transaksi::class.java) }
                    .sortedByDescending { it.timestamp }

                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Memantau seluruh transaksi produk yang masuk secara realtime (untuk Teknisi/Admin)
    fun getSemuaTransaksiRealtime(
        onUpdate: (List<Transaksi>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "all_transaksi"
        val ref = database.getReference(NODE_TRANSAKSI)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { it.getValue(Transaksi::class.java) }
                    .sortedByDescending { it.timestamp }

                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Memperbarui status pesanan transaksi produk oleh teknisi/admin (misal: 'Diproses', 'Dikirim', 'Selesai')
    fun updateStatusTransaksi(
        idTransaksi: String,
        statusBaru: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (idTransaksi.isBlank()) {
            onFailure(Exception("ID Transaksi tidak valid"))
            return
        }

        database.getReference(NODE_TRANSAKSI)
            .child(idTransaksi)
            .child("status")
            .setValue(statusBaru)
            .addOnSuccessListener {
                database.getReference(NODE_TRANSAKSI).child(idTransaksi).child("userId")
                    .get().addOnSuccessListener { snap ->
                        val uid = snap.getValue(String::class.java).orEmpty()
                        notifikasiController.kirimNotifikasi(
                            judul = "Update Pesanan Perlengkapan",
                            isi = "Status pesanan $idTransaksi diperbarui menjadi: $statusBaru.",
                            kategori = "Tagihan",
                            userId = uid
                        )
                    }
                onSuccess()
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Menambahkan produk perlengkapan komputer baru ke dalam database dengan ID berurutan (PR001, dst)
    fun insertProduk(
        produk: Produk,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_PRODUK,
            prefix = "PR",
            digits = 3,
            onSuccess = { produkId ->
                val produkBaru = produk.copy(idProduk = produkId)

                database.getReference(NODE_PRODUK)
                    .child(produkId)
                    .setValue(produkBaru)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener(onFailure)
            },
            onFailure = { error ->
                Log.e(TAG, "Gagal membuat ID produk: ${error.message}")
                onFailure(error)
            }
        )
    }

    // NOTE: Mengambil daftar seluruh produk perlengkapan yang tersedia di katalog toko
    fun getProduk(
        onSuccess: (List<Produk>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        database.getReference(NODE_PRODUK)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children.mapNotNull {
                    it.getValue(Produk::class.java)
                }
                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Mengambil daftar produk berdasarkan kategori spesifik (RAM, Storage, Charger, Aksesoris)
    fun getProdukByKategori(
        kategori: String,
        onSuccess: (List<Produk>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        database.getReference(NODE_PRODUK)
            .orderByChild("jenisProduk")
            .equalTo(kategori)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children.mapNotNull {
                    it.getValue(Produk::class.java)
                }
                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Mencari produk perlengkapan berdasarkan kata kunci nama produk
    fun cariProduk(
        keyword: String,
        onSuccess: (List<Produk>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val cleanKeyword = keyword.trim().lowercase()

        getProduk(
            onSuccess = { allProduk ->
                val filtered = allProduk.filter {
                    it.namaProduk.lowercase().contains(cleanKeyword) ||
                    it.jenisProduk.lowercase().contains(cleanKeyword)
                }
                onSuccess(filtered)
            },
            onFailure = onFailure
        )
    }

    // NOTE: Menghapus listener realtime pada key tertentu untuk mencegah kebocoran memori
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    // NOTE: Membersihkan semua listener transaksi yang sedang aktif
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }

    // NOTE: Mengisi data awal (seeder) katalog produk RAM, Storage, Charger, dan Aksesoris
    fun seedProduk(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val produkRef = database.getReference(NODE_PRODUK)
        val counterRef = database.getReference("counters").child(COUNTER_PRODUK)

        produkRef.get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                onFailure("Seeder produk sudah dijalankan sebelumnya")
                return@addOnSuccessListener
            }

            val data = mapOf(
                // ================= RAM =================
                "PR001" to Produk("PR001", "RAM", "RAM Kingston 8GB", 10, 350000),
                "PR002" to Produk("PR002", "RAM", "RAM Corsair 16GB", 8, 650000),
                "PR003" to Produk("PR003", "RAM", "RAM Team Elite 8GB", 12, 320000),
                "PR009" to Produk("PR009", "RAM", "RAM Kingston 16GB", 6, 750000),
                "PR010" to Produk("PR010", "RAM", "RAM V-Gen 8GB", 14, 300000),

                // ================= STORAGE =================
                "PR004" to Produk("PR004", "Storage", "SSD Kingston 256GB", 15, 400000),
                "PR005" to Produk("PR005", "Storage", "SSD Samsung 500GB", 10, 700000),
                "PR011" to Produk("PR011", "Storage", "SSD WD Blue 1TB", 7, 950000),
                "PR012" to Produk("PR012", "Storage", "HDD Seagate 1TB", 9, 550000),

                // ================= CHARGER =================
                "PR006" to Produk("PR006", "Charger", "Charger Fast Charging 65W", 20, 180000),
                "PR013" to Produk("PR013", "Charger", "Charger 45W Universal", 18, 120000),
                "PR014" to Produk("PR014", "Charger", "Adaptor Laptop ASUS 90W", 10, 250000),

                // ================= AKSESORIS =================
                "PR007" to Produk("PR007", "Aksesoris", "Keyboard Gaming RGB", 5, 450000),
                "PR008" to Produk("PR008", "Aksesoris", "Mouse Logitech G102", 10, 250000),
                "PR015" to Produk("PR015", "Aksesoris", "Headset Gaming Stereo", 8, 300000),
                "PR016" to Produk("PR016", "Aksesoris", "Mousepad XL Gaming", 15, 80000)
            )

            produkRef.updateChildren(data)
                .addOnSuccessListener {
                    counterRef.setValue(16L)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            onFailure(it.message ?: "Gagal mengatur counter produk")
                        }
                }
                .addOnFailureListener {
                    onFailure(it.message ?: "Seeder produk gagal")
                }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengakses database Firebase")
        }
    }

    // TODO: Tambahkan fitur pengurangan stok (inventory reservation) secara otomatis saat transaksi dibuat
}
