package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Controller untuk mengelola pemesanan paket WiFi baru, upgrade paket, jadwal teknisi,
 * serta sistem penagihan dan pembayaran WiFi agar sinkron dengan file View
 * (PasangBaruWifiActivity, UpgradePaketWifiActivity, InternetWifiActivity, TagihanWifiActivity, BayarWifiActivity).
 */
class WifiController {

    companion object {
        private const val TAG = "WifiController"
        private const val NODE_ORDER_WIFI = "order_wifi"
        private const val NODE_TAGIHAN_WIFI = "tagihan_wifi"
        private const val NODE_UPGRADE_WIFI = "upgrade_wifi_requests"
        private const val COUNTER_ORDER_WIFI = "order_wifi"
        private const val COUNTER_UPGRADE_WIFI = "upgrade_wifi"
        private const val ADMIN_FEE = 0
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    @IgnoreExtraProperties
    data class TagihanWifi(
        var invoiceId: String = "",
        var customerId: String = "",
        var wifiServiceId: String = "",
        var packageName: String = "",
        var kecepatan: String = "",
        var billingPeriodStart: String = "",
        var billingPeriodEnd: String = "",
        var issueDate: String = "",
        var dueDate: String = "",
        var amount: Int = 0,
        var paymentStatus: String = "BELUM BAYAR", // "BELUM BAYAR", "LUNAS", "TERLAMBAT", "MENUNGGU VERIFIKASI"
        var paidAt: Long = 0L,
        var createdAt: Long = 0L,
        var dueDateTimestamp: Long = 0L,
        var metodeBayar: String = "",
        var trxId: String = ""
    )

    @IgnoreExtraProperties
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
        var waktuTempo: Long = 0L,
        var latitude: Double = 0.0,
        var longitude: Double = 0.0,
        var email: String = "",
        var catatan: String = "",
        var kecepatan: String = "",
        var tanggalSelesai: String = "",
        var waktuSelesai: Long = 0L
    )

    @IgnoreExtraProperties
    data class UpgradeWifiRequest(
        var upgradeId: String = "",
        var customerId: String = "",
        var customerName: String = "",
        var customerPhone: String = "",
        var wifiServiceId: String = "",
        var installationAddress: String = "",
        var oldPackageId: String = "",
        var newPackageId: String = "",
        var oldPackageName: String = "",
        var newPackageName: String = "",
        var oldSpeed: String = "",
        var newSpeed: String = "",
        var oldPrice: Int = 0,
        var newPrice: Int = 0,
        var priceDifference: Int = 0,
        var requestDate: String = "",
        var requestTimestamp: Long = 0L,
        var requestStatus: String = "MENUNGGU KONFIRMASI", // "MENUNGGU KONFIRMASI", "DISETUJUI", "DITOLAK"
        var technicianId: String = "U003",
        var technicianName: String = "Andi Teknisi",
        var approvalDate: String = "",
        var approvalTimestamp: Long = 0L,
        var rejectionReason: String = ""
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

    // NOTE: Mendapatkan label kecepatan internet (Mbps) dari nama paket
    fun getSpeed(paketWifi: String): String {
        val lower = paketWifi.lowercase()
        return when {
            lower.contains("starter") || lower.contains("30 mbps") -> "30 Mbps"
            lower.contains("fast") || lower.contains("50 mbps") -> "50 Mbps"
            lower.contains("ultra") || lower.contains("100 mbps") -> "100 Mbps"
            lower.contains("10 mbps") -> "10 Mbps"
            lower.contains("20 mbps") -> "20 Mbps"
            else -> "50 Mbps"
        }
    }

    // NOTE: Mendapatkan nilai numerik kecepatan (Mbps) dari nama paket untuk membandingkan tingkat paket
    fun getSpeedMbps(paketWifi: String): Int {
        val lower = paketWifi.lowercase()
        return when {
            lower.contains("starter") || lower.contains("30 mbps") -> 30
            lower.contains("fast") || lower.contains("50 mbps") -> 50
            lower.contains("ultra") || lower.contains("100 mbps") -> 100
            lower.contains("10 mbps") -> 10
            lower.contains("20 mbps") -> 20
            else -> 50
        }
    }

    // NOTE: Memeriksa status langganan WiFi pelanggan (aktif, pending/menunggu konfirmasi, atau belum ada)
    fun checkStatusLangganan(
        userId: String = "",
        onResult: (activeOrder: WifiOrder?, pendingOrder: WifiOrder?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else SessionManager.userId
        if (targetUserId.isBlank()) {
            onResult(null, null)
            return
        }

        database.getReference(NODE_ORDER_WIFI)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children.mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId == targetUserId }
                    .sortedByDescending { it.waktuDaftar }

                // Pelanggan dianggap aktif jika ada order dengan status pengerjaan selesai / aktif / selesai / terpasang
                val activeOrder = list.firstOrNull { order ->
                    val s = order.statusPemasangan.trim().lowercase()
                    s == "aktif" || s == "selesai" || s == "pengerjaan selesai" || s == "terpasang"
                }

                // Cek pesanan yang masih menunggu konfirmasi, jadwal, atau instalasi teknisi
                val pendingOrder = list.firstOrNull { order ->
                    val s = order.statusPemasangan.trim().lowercase()
                    s != "aktif" && s != "selesai" && s != "pengerjaan selesai" && s != "terpasang" &&
                            s != "dibatalkan" && s != "ditolak"
                }

                onResult(activeOrder, pendingOrder)
            }
            .addOnFailureListener(onError)
    }

    // NOTE: Mengambil seluruh layanan WiFi milik pelanggan yang berstatus AKTIF
    fun getAllActiveWifiOrders(
        userId: String = "",
        onResult: (List<WifiOrder>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else SessionManager.userId
        if (targetUserId.isBlank()) {
            onResult(emptyList())
            return
        }

        database.getReference(NODE_ORDER_WIFI)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children.mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId == targetUserId }
                    .filter { order ->
                        val s = order.statusPemasangan.trim().lowercase()
                        s == "aktif" || s == "selesai" || s == "pengerjaan selesai" || s == "terpasang" || s == "pemasangan selesai"
                    }
                    .sortedByDescending { it.waktuDaftar }
                onResult(list)
            }
            .addOnFailureListener(onError)
    }

    // NOTE: Memeriksa apakah layanan WiFi tertentu sudah memiliki pengajuan upgrade yang sedang MENUNGGU KONFIRMASI
    fun hasPendingUpgrade(
        wifiServiceId: String,
        onResult: (Boolean, UpgradeWifiRequest?) -> Unit,
        onError: (Exception) -> Unit
    ) {
        database.getReference(NODE_UPGRADE_WIFI)
            .get()
            .addOnSuccessListener { snapshot ->
                val pending = snapshot.children.mapNotNull { it.getValue(UpgradeWifiRequest::class.java) }
                    .firstOrNull { it.wifiServiceId == wifiServiceId && it.requestStatus.equals("MENUNGGU KONFIRMASI", ignoreCase = true) }
                onResult(pending != null, pending)
            }
            .addOnFailureListener(onError)
    }

    // NOTE: Mengambil seluruh riwayat pengajuan upgrade paket WiFi milik pelanggan tertentu secara realtime
    fun getUpgradeRequestsByUserRealtime(
        userId: String = "",
        onUpdate: (List<UpgradeWifiRequest>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else SessionManager.userId
        val key = "upgrade_requests_$targetUserId"
        val ref = database.getReference(NODE_UPGRADE_WIFI)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { it.getValue(UpgradeWifiRequest::class.java) }
                    .filter { it.customerId == targetUserId }
                    .sortedByDescending { it.requestTimestamp }
                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, ref, listener)
    }

    // NOTE: Menyimpan permintaan upgrade baru dengan ID bertahap (UPG001, dst) dan notifikasi ke teknisi
    fun createUpgradeRequest(
        request: UpgradeWifiRequest,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        hasPendingUpgrade(
            wifiServiceId = request.wifiServiceId,
            onResult = { hasPending, pendingReq ->
                if (hasPending && pendingReq != null) {
                    onFailure(Exception("Layanan WiFi ${request.wifiServiceId} sudah memiliki pengajuan upgrade (${pendingReq.upgradeId}) yang sedang menunggu konfirmasi teknisi."))
                    return@hasPendingUpgrade
                }

                FirebaseHelper.generateIncrementalId(
                    database = database,
                    counterKey = COUNTER_UPGRADE_WIFI,
                    prefix = "UPG",
                    digits = 3,
                    onSuccess = { upgradeId ->
                        val now = System.currentTimeMillis()
                        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm 'WIB'", Locale("id", "ID"))
                        val dateStr = if (request.requestDate.isNotBlank()) request.requestDate else sdf.format(Date(now))

                        val finalRequest = request.copy(
                            upgradeId = upgradeId,
                            requestDate = dateStr,
                            requestTimestamp = if (request.requestTimestamp > 0L) request.requestTimestamp else now,
                            requestStatus = "MENUNGGU KONFIRMASI",
                            technicianId = "U003",
                            technicianName = "Andi Teknisi"
                        )

                        database.getReference(NODE_UPGRADE_WIFI)
                            .child(upgradeId)
                            .setValue(finalRequest)
                            .addOnSuccessListener {
                                Log.d(TAG, "createUpgradeRequest success id=$upgradeId")

                                // Kirim notifikasi sistem untuk teknisi
                                val notifTeknisi = NotifikasiController.Notifikasi(
                                    userId = "U003",
                                    judul = "Permintaan Upgrade Paket Masuk",
                                    isi = "Pelanggan ${request.customerName} mengajukan upgrade ${request.wifiServiceId} ke ${request.newPackageName} (${request.newSpeed}).",
                                    kategori = "WiFi",
                                    isRead = false
                                )
                                NotifikasiController().insertNotifikasi(notifTeknisi, onSuccess = {}, onFailure = {})

                                onSuccess(upgradeId)
                            }
                            .addOnFailureListener(onFailure)
                    },
                    onFailure = onFailure
                )
            },
            onError = onFailure
        )
    }

    // NOTE: Menyetujui permintaan upgrade WiFi, memperbarui paket dan status pembayaran di order_wifi, serta menerbitkan tagihan baru
    fun konfirmasiUpgrade(
        upgradeId: String,
        technicianId: String = "U003",
        technicianName: String = "Andi Teknisi",
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val upgradeRef = database.getReference(NODE_UPGRADE_WIFI).child(upgradeId)

        upgradeRef.get().addOnSuccessListener { snapshot ->
            val request = snapshot.getValue(UpgradeWifiRequest::class.java)
            if (request == null) {
                onFailure(Exception("Permintaan upgrade tidak ditemukan"))
                return@addOnSuccessListener
            }

            val now = System.currentTimeMillis()
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm 'WIB'", Locale("id", "ID"))
            val dateStr = sdf.format(Date(now))

            val upgradeUpdates = mapOf<String, Any>(
                "requestStatus" to "DISETUJUI",
                "technicianId" to technicianId,
                "technicianName" to technicianName,
                "approvalDate" to dateStr,
                "approvalTimestamp" to now
            )

            upgradeRef.updateChildren(upgradeUpdates).addOnSuccessListener {
                val wifiRef = database.getReference(NODE_ORDER_WIFI).child(request.wifiServiceId)
                val wifiUpdates = mapOf<String, Any>(
                    "paketWifi" to request.newPackageName,
                    "kecepatan" to request.newSpeed,
                    "totalTagihan" to request.newPrice,
                    "statusPembayaran" to "Menunggu Pembayaran"
                )

                wifiRef.updateChildren(wifiUpdates).addOnSuccessListener {
                    val dayInMillis = 30L * 24 * 60 * 60 * 1000L
                    val dueDateTimestamp = now + dayInMillis
                    val sdfDate = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                    val issueDateStr = sdfDate.format(Date(now))
                    val dueDateStr = sdfDate.format(Date(dueDateTimestamp))
                    val invoiceId = "INV-${request.wifiServiceId}-UPG"

                    val tagihanData = mapOf<String, Any>(
                        "invoiceId" to invoiceId,
                        "customerId" to request.customerId,
                        "wifiServiceId" to request.wifiServiceId,
                        "packageName" to request.newPackageName,
                        "kecepatan" to request.newSpeed,
                        "billingPeriodStart" to issueDateStr,
                        "billingPeriodEnd" to dueDateStr,
                        "issueDate" to issueDateStr,
                        "dueDate" to dueDateStr,
                        "amount" to request.newPrice,
                        "paymentStatus" to "BELUM BAYAR",
                        "paidAt" to 0L,
                        "createdAt" to now,
                        "dueDateTimestamp" to dueDateTimestamp,
                        "metodeBayar" to "",
                        "trxId" to ""
                    )

                    database.getReference(NODE_TAGIHAN_WIFI)
                        .child(invoiceId)
                        .setValue(tagihanData)

                    val historyRef = database.getReference(NODE_ORDER_WIFI)
                        .child(request.wifiServiceId)
                        .child("riwayat_paket")
                        .push()

                    val historyData = mapOf<String, Any>(
                        "upgradeId" to upgradeId,
                        "oldPackage" to request.oldPackageName,
                        "newPackage" to request.newPackageName,
                        "oldSpeed" to request.oldSpeed,
                        "newSpeed" to request.newSpeed,
                        "oldPrice" to request.oldPrice,
                        "newPrice" to request.newPrice,
                        "changedAt" to now,
                        "changedBy" to technicianName
                    )

                    historyRef.setValue(historyData)

                    val notif = NotifikasiController.Notifikasi(
                        userId = request.customerId,
                        judul = "Upgrade WiFi Disetujui ✅",
                        isi = "Permintaan upgrade ($upgradeId) ke ${request.newPackageName} (${request.newSpeed}) telah disetujui. Tagihan sebesar Rp ${request.newPrice} telah diterbitkan. Silakan bayar di menu Status atau Tagihan WiFi.",
                        kategori = "WiFi",
                        isRead = false
                    )
                    NotifikasiController().insertNotifikasi(notif, onSuccess = {}, onFailure = {})

                    Log.d(TAG, "konfirmasiUpgrade success: $upgradeId")
                    onSuccess()
                }.addOnFailureListener(onFailure)
            }.addOnFailureListener(onFailure)
        }.addOnFailureListener(onFailure)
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
            .get()
            .addOnSuccessListener { snapshot ->
                val orders = snapshot.children.mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId == targetUserId }
                val unpaid = orders.firstOrNull {
                    it.statusPembayaran.equals(
                        "Menunggu Pembayaran",
                        ignoreCase = true
                    ) || it.statusPembayaran.equals("Belum Lunas", ignoreCase = true)
                } ?: orders.firstOrNull()

                onSuccess(unpaid)
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    // NOTE: Parsing format tanggal string ke milidetik dengan berbagai variasi format
    fun parseTanggalToMillis(tanggalStr: String): Long {
        if (tanggalStr.isBlank()) return System.currentTimeMillis()
        val cleaned = tanggalStr.trim()
        val patterns = listOf(
            "dd MMMM yyyy",
            "d MMMM yyyy",
            "dd MMM yyyy",
            "d MMM yyyy",
            "yyyy-MM-dd",
            "dd/MM/yyyy",
            "EEEE, dd MMMM yyyy"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale("id", "ID"))
                sdf.isLenient = true
                val date = sdf.parse(cleaned)
                if (date != null) return date.time
            } catch (_: Exception) {}
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.isLenient = true
                val date = sdf.parse(cleaned)
                if (date != null) return date.time
            } catch (_: Exception) {}
        }
        return System.currentTimeMillis()
    }

    fun formatTanggalIndo(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        return sdf.format(Date(millis))
    }

    fun formatTanggalSingkat(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
        return sdf.format(Date(millis))
    }

    // NOTE: Mengambil dan mensinkronisasikan seluruh tagihan resmi WiFi berbasis 30 hari dari layanan aktif
    fun syncAndGetTagihan(
        userId: String = "",
        onSuccess: (activeServices: List<WifiOrder>, allInvoices: List<TagihanWifi>, hasPendingInstallation: Boolean, pendingStatus: String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else SessionManager.userId
        if (targetUserId.isBlank()) {
            onSuccess(emptyList(), emptyList(), false, "")
            return
        }

        database.getReference(NODE_ORDER_WIFI)
            .get()
            .addOnSuccessListener { orderSnapshot ->
                val allOrders = orderSnapshot.children.mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId == targetUserId }
                    .sortedByDescending { it.waktuDaftar }

                // Filter hanya layanan yang status pemasangannya sudah AKTIF / SELESAI
                val activeServices = allOrders.filter { order ->
                    val s = order.statusPemasangan.trim().lowercase()
                    s == "aktif" || s == "selesai" || s == "pengerjaan selesai" || s == "terpasang"
                }

                // Cek apakah ada layanan yang masih pending instalasi/konfirmasi
                val pendingOrder = allOrders.firstOrNull { order ->
                    val s = order.statusPemasangan.trim().lowercase()
                    s != "aktif" && s != "selesai" && s != "pengerjaan selesai" && s != "terpasang" &&
                            s != "dibatalkan" && s != "ditolak"
                }

                if (activeServices.isEmpty()) {
                    // Sesuai aturan: Jika belum ada layanan aktif, tagihan TIDAK BOLEH muncul
                    onSuccess(
                        emptyList(),
                        emptyList(),
                        pendingOrder != null,
                        pendingOrder?.statusPemasangan ?: ""
                    )
                    return@addOnSuccessListener
                }

                // Ambil seluruh data tagihan dari NODE_TAGIHAN_WIFI
                database.getReference(NODE_TAGIHAN_WIFI)
                    .get()
                    .addOnSuccessListener { invoiceSnapshot ->
                        val existingInvoices = invoiceSnapshot.children.mapNotNull { it.getValue(TagihanWifi::class.java) }
                            .filter { it.customerId == targetUserId }
                            .toMutableList()

                        val now = System.currentTimeMillis()
                        val dayInMillis = 30L * 24 * 60 * 60 * 1000L
                        val newInvoicesToSave = mutableMapOf<String, Any>()

                        for (service in activeServices) {
                            val installTime = if (service.waktuSelesai > 0) {
                                service.waktuSelesai
                            } else if (service.tanggalSelesai.isNotBlank()) {
                                parseTanggalToMillis(service.tanggalSelesai)
                            } else if (service.tanggalPemasangan.isNotBlank()) {
                                parseTanggalToMillis(service.tanggalPemasangan)
                            } else if (service.waktuDaftar > 0) {
                                service.waktuDaftar
                            } else {
                                now
                            }

                            // Cari tagihan yang sudah ada untuk layanan ini
                            val serviceInvoices = existingInvoices.filter { it.wifiServiceId == service.idOrder }

                            var cycleStart = installTime
                            var cycleIndex = 1
                            val amount = if (service.totalTagihan > 0) service.totalTagihan else calculatePrice(service.paketWifi)
                            val speed = if (service.kecepatan.isNotBlank()) service.kecepatan else getSpeed(service.paketWifi)

                            // Generate tagihan siklus 30 hari secara berkala
                            while (cycleStart <= now || cycleIndex == 1) {
                                val cycleEnd = cycleStart + dayInMillis
                                val dueDateTimestamp = cycleEnd
                                val invoiceId = "INV-${service.idOrder}-C${cycleIndex}"

                                val existingInv = serviceInvoices.firstOrNull { it.invoiceId == invoiceId }
                                if (existingInv == null) {
                                    val isOverdue = now > dueDateTimestamp
                                    val newStatus = if (isOverdue) "TERLAMBAT" else "BELUM BAYAR"

                                    val newInv = TagihanWifi(
                                        invoiceId = invoiceId,
                                        customerId = targetUserId,
                                        wifiServiceId = service.idOrder,
                                        packageName = service.paketWifi,
                                        kecepatan = speed,
                                        billingPeriodStart = formatTanggalSingkat(cycleStart),
                                        billingPeriodEnd = formatTanggalSingkat(cycleEnd),
                                        issueDate = formatTanggalSingkat(cycleStart),
                                        dueDate = formatTanggalSingkat(cycleEnd),
                                        amount = amount,
                                        paymentStatus = newStatus,
                                        paidAt = 0L,
                                        createdAt = cycleStart,
                                        dueDateTimestamp = dueDateTimestamp,
                                        metodeBayar = "",
                                        trxId = ""
                                    )
                                    existingInvoices.add(newInv)
                                    newInvoicesToSave[invoiceId] = newInv
                                } else {
                                    // Update jika sudah terlambat dan belum lunas
                                    if (existingInv.paymentStatus != "LUNAS" && now > existingInv.dueDateTimestamp && existingInv.paymentStatus != "TERLAMBAT") {
                                        existingInv.paymentStatus = "TERLAMBAT"
                                        newInvoicesToSave["${existingInv.invoiceId}/paymentStatus"] = "TERLAMBAT"
                                    }
                                }

                                cycleStart = cycleEnd
                                cycleIndex++
                                if (cycleIndex > 24) break
                            }
                        }

                        // Simpan tagihan baru jika ada ke Firebase
                        if (newInvoicesToSave.isNotEmpty()) {
                            database.getReference(NODE_TAGIHAN_WIFI).updateChildren(newInvoicesToSave)
                                .addOnSuccessListener {
                                    Log.d(TAG, "Berhasil menyimpan ${newInvoicesToSave.size} data tagihan ke Firebase")
                                }
                                .addOnFailureListener { e ->
                                    Log.e(TAG, "Gagal menyimpan tagihan ke Firebase: ${e.message}")
                                }
                        }

                        val sortedInvoices = existingInvoices.sortedByDescending { it.dueDateTimestamp }
                        onSuccess(activeServices, sortedInvoices, false, "")
                    }
                    .addOnFailureListener(onFailure)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Memantau data pesanan dan tagihan WiFi secara realtime agar update langsung terlihat tanpa perlu refresh
    fun listenTagihanRealtime(
        userId: String = "",
        onUpdate: (activeServices: List<WifiOrder>, allInvoices: List<TagihanWifi>, hasPendingInstallation: Boolean, pendingStatus: String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else SessionManager.userId
        if (targetUserId.isBlank()) {
            onUpdate(emptyList(), emptyList(), false, "")
            return
        }

        val key = "tagihan_realtime_$targetUserId"
        val orderRef = database.getReference(NODE_ORDER_WIFI)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // Saat ada perubahan di order_wifi, jalankan sinkronisasi tagihan
                syncAndGetTagihan(
                    userId = targetUserId,
                    onSuccess = { activeServices, allInvoices, hasPending, pendingStatus ->
                        onUpdate(activeServices, allInvoices, hasPending, pendingStatus)
                    },
                    onFailure = onError
                )
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.toException())
            }
        }

        listenerManager.registerListener(key, orderRef, listener)
    }

    // NOTE: Menyelesaikan pembayaran tagihan WiFi tertentu dan memperbarui statusnya menjadi 'LUNAS'
    fun payInvoice(
        invoiceId: String,
        metodeBayar: String = "QRIS",
        onSuccess: (trxId: String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (invoiceId.isBlank()) {
            onFailure(Exception("ID Tagihan tidak valid"))
            return
        }

        val now = System.currentTimeMillis()
        val datePrefix = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(now))
        val trxId = "TRX-$datePrefix-${(1000..9999).random()}"

        val updates = mapOf(
            "paymentStatus" to "LUNAS",
            "paidAt" to now,
            "metodeBayar" to metodeBayar,
            "trxId" to trxId
        )

        database.getReference(NODE_TAGIHAN_WIFI).child(invoiceId)
            .updateChildren(updates)
            .addOnSuccessListener {
                onSuccess(trxId)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Mengambil riwayat jadwal pemasangan atau perbaikan teknisi untuk ditampilkan pada InternetWifiActivity
    fun getJadwalKunjungan(
        onSuccess: (WifiOrder?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_ORDER_WIFI)
            .get()
            .addOnSuccessListener { snapshot ->
                val latest = snapshot.children.mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId == targetUserId }
                    .maxByOrNull { it.waktuDaftar }
                onSuccess(latest)
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    // NOTE: Mengambil data order WiFi paling mutakhir milik pelanggan yang sedang login
    fun getLatestOrder(
        onSuccess: (WifiOrder?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_ORDER_WIFI)
            .get()
            .addOnSuccessListener { snapshot ->
                val latest = snapshot.children
                    .mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId == targetUserId }
                    .maxByOrNull { it.waktuDaftar }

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
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId == targetUserId }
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

    // NOTE: Memantau seluruh pesanan WiFi milik pelanggan tertentu secara realtime untuk StatusActivity
    fun getOrderWifiRealtimeByUser(
        userId: String = "",
        onUpdate: (List<WifiOrder>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val targetUserId = if (userId.isNotBlank()) userId else SessionManager.userId
        if (targetUserId.isBlank()) {
            onUpdate(emptyList())
            return
        }

        val key = "status_wifi_$targetUserId"
        val ref = database.getReference(NODE_ORDER_WIFI)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children
                    .mapNotNull { it.getValue(WifiOrder::class.java) }
                    .filter { it.userId.equals(targetUserId, ignoreCase = true) }
                    .sortedByDescending { it.waktuDaftar }
                onUpdate(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "getOrderWifiRealtimeByUser error: ${error.message}")
                onError(error.toException())
            }
        }
        listenerManager.registerListener(key, ref, listener)
    }

    // TODO: Tambahkan integrasi webhook payment gateway resmi (Midtrans/Xendit) untuk verifikasi otomatis
}
