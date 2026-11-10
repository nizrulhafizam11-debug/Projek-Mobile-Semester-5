package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*

/**
 * Controller untuk mengelola pemesanan paket WiFi baru, upgrade paket, jadwal teknisi,
 * serta sistem penagihan dan pembayaran WiFi agar sinkron dengan file View
 * (PasangBaruWifiActivity, UpgradePaketWifiActivity, InternetWifiActivity, TagihanWifiActivity, BayarWifiActivity).
 */
class WifiController {

    companion object {
        private const val TAG = "WifiController"
        private const val NODE_ORDER_WIFI = "order_wifi"
        private const val COUNTER_ORDER_WIFI = "order_wifi"
        private const val ADMIN_FEE = 0
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    data class WifiOrder(
        var idOrder: String = "",
        var idTagihan: String = "#WF-99214",
        var userId: String = "",
        var namaPelanggan: String = "",
        var nomorHp: String = "",
        var alamat: String = "",
        var jenisLayanan: String = "Pemasangan Baru",
        var paketWifi: String = "",
        var totalTagihan: Int = 325000,
        var statusPembayaran: String = "Menunggu Pembayaran",
        var statusPemasangan: String = "Menunggu Konfirmasi Jadwal",
        var metodeBayar: String = "QRIS",
        var kodeVa: String = "",
        var periode: String = "Juni 2026",
        var trxId: String = "",
        var tanggalPemasangan: String = "",
        var waktuPemasangan: String = "",
        var jatuhTempo: String = "13 Okt 2026",
        var waktuDaftar: Long = 0L,
        var waktuBayar: Long = 0L,
        var waktuTempo: Long = 0L
    )

    // NOTE: Menghitung nominal tarif dasar langganan WiFi berdasarkan paket yang dipilih di View (Starter, Fast, Ultra)
    fun calculatePrice(paketWifi: String): Int {
        val lower = paketWifi.lowercase()
        return when {
            lower.contains("starter") || lower.contains("30 mbps") -> 225000
            lower.contains("fast") || lower.contains("50 mbps") -> 325000
            lower.contains("ultra") || lower.contains("100 mbps") -> 525000
            lower.contains("10 mbps") -> 150000
            lower.contains("20 mbps") -> 250000
            else -> 325000
        }
    }

    /*
    // NOTE: Membuat order baru pemasangan WiFi dengan parameter nama paket sederhana (kompatibilitas lama)
    fun createOrder(
        paketWifi: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val currentName = if (SessionManager.userName.isNotBlank()) SessionManager.userName else "Pengguna Baru"
        val currentPhone = if (SessionManager.userPhone.isNotBlank()) SessionManager.userPhone else "0822000002"
        val currentAlamat = if (SessionManager.userAlamat.isNotBlank()) SessionManager.userAlamat else "Jl. Merdeka No. 45, Blok B, Jakarta"

        createOrder(
            nama = currentName,
            noHp = currentPhone,
            alamat = currentAlamat,
            paketWifi = paketWifi,
            tanggal = "Kamis, 16 Oktober 2026",
            waktu = "Pagi (09:00 - 12:00 WIB)",
            jenisLayanan = "Pemasangan Baru ($paketWifi)",
            onSuccess = onSuccess,
            onFailure = onFailure
        )
    }
     */

    // NOTE: Membuat order baru atau upgrade paket WiFi dengan parameter lengkap dari form input View (PasangBaru / Upgrade)
    fun createOrder(
        nama: String,
        noHp: String,
        alamat: String,
        paketWifi: String,
        tanggal: String,
        waktu: String,
        jenisLayanan: String = "Pemasangan Baru",
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_ORDER_WIFI,
            prefix = "OW",
            digits = 3,
            onSuccess = { idOrder ->
                val basePrice = calculatePrice(paketWifi)
                val totalTagihan = basePrice + ADMIN_FEE
                val waktuDaftar = System.currentTimeMillis()
                val waktuTempo = waktuDaftar + (30L * 24 * 60 * 60 * 1000)
                val tagihanId = "#WF-${(90000..99999).random()}"
                val kodeVa = "8806${idOrder}${System.currentTimeMillis()}"

                val order = WifiOrder(
                    idOrder = idOrder,
                    idTagihan = tagihanId,
                    userId = targetUserId,
                    namaPelanggan = nama,
                    nomorHp = noHp,
                    alamat = alamat,
                    jenisLayanan = jenisLayanan,
                    paketWifi = paketWifi,
                    totalTagihan = totalTagihan,
                    statusPembayaran = "Menunggu Pembayaran",
                    statusPemasangan = "Menunggu Konfirmasi Jadwal",
                    metodeBayar = "QRIS",
                    kodeVa = kodeVa,
                    periode = "Juni 2026",
                    tanggalPemasangan = tanggal,
                    waktuPemasangan = waktu,
                    jatuhTempo = "13 Okt 2026",
                    waktuDaftar = waktuDaftar,
                    waktuTempo = waktuTempo
                )

                database.getReference(NODE_ORDER_WIFI)
                    .child(idOrder)
                    .setValue(order)
                    .addOnSuccessListener {
                        Log.d(TAG, "createOrder success id=$idOrder, tagihan=$tagihanId")
                        onSuccess(idOrder)
                    }
                    .addOnFailureListener(onFailure)
            },
            onFailure = { error ->
                Log.e(TAG, "Gagal membuat ID order wifi: ${error.message}")
                onFailure(error)
            }
        )
    }

    // NOTE: Menyimpan objek WifiOrder secara langsung ke Firebase Realtime Database
    fun createOrder(
        order: WifiOrder,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId =
            if (order.userId.isNotBlank()) order.userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        if (order.idOrder.isNotBlank()) {
            val toSave = order.copy(userId = targetUserId)
            database.getReference(NODE_ORDER_WIFI)
                .child(order.idOrder)
                .setValue(toSave)
                .addOnSuccessListener { onSuccess(order.idOrder) }
                .addOnFailureListener(onFailure)
            return
        }

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_ORDER_WIFI,
            prefix = "OW",
            digits = 3,
            onSuccess = { idOrder ->
                val tagihanId =
                    if (order.idTagihan.isNotBlank()) order.idTagihan else "#WF-${(90000..99999).random()}"
                val toSave = order.copy(
                    idOrder = idOrder,
                    idTagihan = tagihanId,
                    userId = targetUserId,
                    waktuDaftar = if (order.waktuDaftar == 0L) System.currentTimeMillis() else order.waktuDaftar
                )

                database.getReference(NODE_ORDER_WIFI)
                    .child(idOrder)
                    .setValue(toSave)
                    .addOnSuccessListener { onSuccess(idOrder) }
                    .addOnFailureListener(onFailure)
            },
            onFailure = onFailure
        )
    }

    // NOTE: Memperbarui metode pembayaran (QRIS / Virtual Account / E-Wallet) dan menghasilkan nomor referensi/VA yang sesuai
    fun updatePaymentMethod(
        idOrder: String,
        metodeBayar: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val ref = database.getReference(NODE_ORDER_WIFI).child(idOrder)

        val kodeVa = when {
            metodeBayar.contains("va", ignoreCase = true) || metodeBayar.contains(
                "virtual",
                ignoreCase = true
            ) ->
                "8806${idOrder}${System.currentTimeMillis()}"

            metodeBayar.contains("wallet", ignoreCase = true) || metodeBayar.contains(
                "gopay",
                ignoreCase = true
            ) ->
                "08${System.currentTimeMillis()}"

            else ->
                "QRIS-${System.currentTimeMillis()}"
        }

        val updates = mapOf(
            "metodeBayar" to metodeBayar,
            "kodeVa" to kodeVa
        )

        ref.updateChildren(updates)
            .addOnSuccessListener {
                onSuccess(kodeVa)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Menyelesaikan transaksi pembayaran WiFi, memperbarui status menjadi 'Lunas', dan menghasilkan ID transaksi
    fun payOrder(
        idOrder: String,
        metodeBayar: String = "QRIS",
        onSuccess: (trxId: String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val ref = database.getReference(NODE_ORDER_WIFI).child(idOrder)
        val trxId = "TRX-20260620-${(1000..9999).random()}"

        val updates = mapOf(
            "statusPembayaran" to "Lunas",
            "metodeBayar" to metodeBayar,
            "trxId" to trxId,
            "waktuBayar" to System.currentTimeMillis()
        )

        ref.updateChildren(updates)
            .addOnSuccessListener { onSuccess(trxId) }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Overload konfirmasi bayar tanpa parameter metode (kompatibilitas signature lama)
    fun payOrder(
        idOrder: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        payOrder(idOrder, "QRIS", { onSuccess() }, onFailure)
    }

    // NOTE: Mengambil data tagihan WiFi aktif yang belum dibayar untuk ditampilkan pada TagihanWifiActivity
    fun getTagihanAktif(
        onSuccess: (WifiOrder?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_ORDER_WIFI)
            .orderByChild("userId")
            .equalTo(targetUserId)
            .get()
            .addOnSuccessListener { snapshot ->
                val orders = snapshot.children.mapNotNull { it.getValue(WifiOrder::class.java) }
                val unpaid = orders.firstOrNull {
                    it.statusPembayaran.equals(
                        "Menunggu Pembayaran",
                        ignoreCase = true
                    ) || it.statusPembayaran.equals("Belum Lunas", ignoreCase = true)
                }
                    ?: orders.firstOrNull()
                    ?: WifiOrder(
                        idOrder = "OW001",
                        idTagihan = "#WF-99214",
                        userId = targetUserId,
                        namaPelanggan = SessionManager.userName.ifBlank { "Pengguna Baru" },
                        periode = "Juni 2026",
                        totalTagihan = 325000,
                        statusPembayaran = "Menunggu Pembayaran",
                        jatuhTempo = "13 Okt 2026"
                    )

                onSuccess(unpaid)
            }
            .addOnFailureListener {
                // Fallback default mockup jika offline agar View tidak kosong
                onSuccess(
                    WifiOrder(
                        idOrder = "OW001",
                        idTagihan = "#WF-99214",
                        userId = targetUserId,
                        namaPelanggan = SessionManager.userName.ifBlank { "Pengguna Baru" },
                        periode = "Juni 2026",
                        totalTagihan = 325000,
                        statusPembayaran = "Menunggu Pembayaran",
                        jatuhTempo = "13 Okt 2026"
                    )
                )
            }
    }

    // NOTE: Mengambil riwayat jadwal pemasangan atau perbaikan teknisi untuk ditampilkan pada InternetWifiActivity
    fun getJadwalKunjungan(
        onSuccess: (WifiOrder?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_ORDER_WIFI)
            .orderByChild("userId")
            .equalTo(targetUserId)
            .limitToLast(1)
            .get()
            .addOnSuccessListener { snapshot ->
                val latest = snapshot.children.mapNotNull { it.getValue(WifiOrder::class.java) }
                    .firstOrNull()
                    ?: WifiOrder(
                        idOrder = "OW001",
                        userId = targetUserId,
                        jenisLayanan = "Upgrade Router & Jalur Fiber",
                        tanggalPemasangan = "Rabu, 15 Oktober 2026",
                        waktuPemasangan = "13:00 - 15:00 WIB",
                        alamat = "Jl. Merdeka No. 45, Blok B, Jakarta",
                        statusPemasangan = "Menunggu Konfirmasi Jadwal"
                    )
                onSuccess(latest)
            }
            .addOnFailureListener {
                onSuccess(
                    WifiOrder(
                        idOrder = "OW001",
                        userId = targetUserId,
                        jenisLayanan = "Upgrade Router & Jalur Fiber",
                        tanggalPemasangan = "Rabu, 15 Oktober 2026",
                        waktuPemasangan = "13:00 - 15:00 WIB",
                        alamat = "Jl. Merdeka No. 45, Blok B, Jakarta",
                        statusPemasangan = "Menunggu Konfirmasi Jadwal"
                    )
                )
            }
    }

    // NOTE: Mengambil data order WiFi paling mutakhir milik pelanggan yang sedang login
    fun getLatestOrder(
        onSuccess: (WifiOrder?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_ORDER_WIFI)
            .orderByChild("userId")
            .equalTo(targetUserId)
            .limitToLast(1)
            .get()
            .addOnSuccessListener { snapshot ->
                val latest = snapshot.children
                    .mapNotNull { it.getValue(WifiOrder::class.java) }
                    .firstOrNull()

                onSuccess(latest)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Mengambil riwayat seluruh order WiFi milik pelanggan yang sedang login
    fun getRiwayatOrder(
        onSuccess: (List<WifiOrder>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_ORDER_WIFI)
            .orderByChild("userId")
            .equalTo(targetUserId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(WifiOrder::class.java) }
                    .sortedByDescending { it.waktuDaftar }

                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Memantau seluruh pemesanan WiFi yang masuk secara realtime (khusus teknisi / monitoring)
    fun getSemuaOrderWifiRealtime(
        onUpdate: (List<WifiOrder>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val key = "all_wifi_order"
        val ref = database.getReference(NODE_ORDER_WIFI)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { it.getValue(WifiOrder::class.java) }
                    .sortedByDescending { it.waktuDaftar }

                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Memperbarui status proses pemasangan WiFi oleh teknisi (contoh: 'Menunggu Konfirmasi Jadwal', 'Jadwal Dikonfirmasi', 'Teknisi Menuju Lokasi', 'Pengerjaan Selesai')
    fun updateStatusPemasangan(
        idOrder: String,
        statusPemasanganBaru: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (idOrder.isBlank()) {
            onFailure(Exception("ID Order tidak valid"))
            return
        }

        database.getReference(NODE_ORDER_WIFI)
            .child(idOrder)
            .child("statusPemasangan")
            .setValue(statusPemasanganBaru)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Menghapus listener realtime pada key tertentu untuk mencegah kebocoran memori
    fun removeListener(key: String) {
        listenerManager.removeListener(key)
    }

    // NOTE: Membersihkan seluruh listener order wifi realtime yang aktif
    fun removeAllListeners() {
        listenerManager.removeAllListeners()
    }

    // NOTE: Mengisi data awal (seeder) pemesanan WiFi dan tagihan bulanan agar sesuai dengan mockup TagihanWifiActivity & InternetWifiActivity
    fun seedWifiOrders(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val orderRef = database.getReference(NODE_ORDER_WIFI)
        val counterRef = database.getReference("counters").child(COUNTER_ORDER_WIFI)

        orderRef.get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                onFailure("Seeder order WiFi sudah dijalankan sebelumnya")
                return@addOnSuccessListener
            }

            val now = System.currentTimeMillis()
            val data = mapOf(
                "OW001" to WifiOrder(
                    idOrder = "OW001",
                    idTagihan = "#WF-99214",
                    userId = "U002",
                    namaPelanggan = "Budi Santoso",
                    nomorHp = "0822000002",
                    alamat = "Jl. Merdeka No. 45, Blok B, Jakarta",
                    jenisLayanan = "Upgrade Router & Jalur Fiber",
                    paketWifi = "Paket Fast (50 Mbps)",
                    totalTagihan = 325000,
                    statusPembayaran = "Menunggu Pembayaran",
                    statusPemasangan = "Menunggu Konfirmasi Jadwal",
                    metodeBayar = "QRIS",
                    kodeVa = "8806OW001${now}",
                    periode = "Juni 2026",
                    tanggalPemasangan = "Rabu, 15 Oktober 2026",
                    waktuPemasangan = "13:00 - 15:00 WIB",
                    jatuhTempo = "13 Okt 2026",
                    waktuDaftar = now - 86400000
                ),
                "OW002" to WifiOrder(
                    idOrder = "OW002",
                    idTagihan = "#WF-98711",
                    userId = "U002",
                    namaPelanggan = "Budi Santoso",
                    nomorHp = "0822000002",
                    alamat = "Jl. Merdeka No. 45, Blok B, Jakarta",
                    jenisLayanan = "Langganan Bulanan",
                    paketWifi = "Paket Fast (50 Mbps)",
                    totalTagihan = 325000,
                    statusPembayaran = "Lunas",
                    statusPemasangan = "Pengerjaan Selesai",
                    metodeBayar = "Virtual Account (BCA)",
                    kodeVa = "8806OW002${now}",
                    periode = "Mei 2026",
                    trxId = "TRX-20260515-4421",
                    tanggalPemasangan = "15 Mei 2026",
                    waktuDaftar = now - (30L * 86400000),
                    waktuBayar = now - (29L * 86400000)
                ),
                "OW003" to WifiOrder(
                    idOrder = "OW003",
                    idTagihan = "#WF-97210",
                    userId = "U002",
                    namaPelanggan = "Budi Santoso",
                    nomorHp = "0822000002",
                    alamat = "Jl. Merdeka No. 45, Blok B, Jakarta",
                    jenisLayanan = "Langganan Bulanan",
                    paketWifi = "Paket Fast (50 Mbps)",
                    totalTagihan = 325000,
                    statusPembayaran = "Lunas",
                    statusPemasangan = "Pengerjaan Selesai",
                    metodeBayar = "QRIS",
                    kodeVa = "QRIS-20260414",
                    periode = "April 2026",
                    trxId = "TRX-20260414-9912",
                    tanggalPemasangan = "14 April 2026",
                    waktuDaftar = now - (60L * 86400000),
                    waktuBayar = now - (59L * 86400000)
                )
            )

            orderRef.updateChildren(data)
                .addOnSuccessListener {
                    counterRef.setValue(3L)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            onFailure(it.message ?: "Gagal mengatur counter order wifi")
                        }
                }
                .addOnFailureListener {
                    onFailure(it.message ?: "Gagal menyimpan seeder order wifi")
                }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengakses database Firebase")
        }
    }

    // TODO: Tambahkan integrasi webhook payment gateway resmi (Midtrans/Xendit) untuk verifikasi otomatis
}
