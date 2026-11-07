package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*

/**
 * Controller untuk mengelola pemesanan paket WiFi baru oleh pelanggan
 * serta pemantauan pemasangan jaringan oleh teknisi.
 */
class WifiController {

    companion object {
        private const val TAG = "WifiController"
        private const val NODE_ORDER_WIFI = "order_wifi"
        private const val COUNTER_ORDER_WIFI = "order_wifi"
        private const val ADMIN_FEE = 2500
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    private val listenerManager = FirebaseHelper.ListenerManager()

    data class WifiOrder(
        var idOrder: String = "",
        var userId: String = "",
        var paketWifi: String = "",
        var totalTagihan: Int = 0,
        var statusPembayaran: String = "Belum Lunas",
        var statusPemasangan: String = "Menunggu Instalasi",
        var metodeBayar: String = "Transfer",
        var kodeVa: String = "",
        var waktuDaftar: Long = 0L,
        var waktuBayar: Long = 0L,
        var waktuTempo: Long = 0L
    )

    // NOTE: Membuat order baru pemasangan WiFi oleh pelanggan dengan ID otomatis (OW001, dst)
    fun createOrder(
        paketWifi: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn || SessionManager.userId.isBlank()) {
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId

        FirebaseHelper.generateIncrementalId(
            database = database,
            counterKey = COUNTER_ORDER_WIFI,
            prefix = "OW",
            digits = 3,
            onSuccess = { idOrder ->
                val basePrice = when (paketWifi) {
                    "Paket 10 Mbps" -> 150000
                    "Paket 20 Mbps" -> 250000
                    else -> {
                        onFailure(Exception("Paket WiFi tidak valid"))
                        return@generateIncrementalId
                    }
                }

                val totalTagihan = basePrice + ADMIN_FEE
                val waktuDaftar = System.currentTimeMillis()
                val waktuTempo = waktuDaftar + (30L * 24 * 60 * 60 * 1000) // 30 hari jatuh tempo
                val kodeVa = "8806${idOrder}${System.currentTimeMillis()}"

                val order = WifiOrder(
                    idOrder = idOrder,
                    userId = userId,
                    paketWifi = paketWifi,
                    totalTagihan = totalTagihan,
                    statusPembayaran = "Belum Lunas",
                    statusPemasangan = "Menunggu Instalasi",
                    waktuDaftar = waktuDaftar,
                    waktuTempo = waktuTempo,
                    metodeBayar = "Transfer",
                    kodeVa = kodeVa
                )

                database.getReference(NODE_ORDER_WIFI)
                    .child(idOrder)
                    .setValue(order)
                    .addOnSuccessListener {
                        Log.d(TAG, "createOrder success id=$idOrder")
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

    // NOTE: Memperbarui metode pembayaran (Transfer / Lainnya) dan kode Virtual Account (VA)
    fun updatePaymentMethod(
        idOrder: String,
        metodeBayar: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val ref = database.getReference(NODE_ORDER_WIFI).child(idOrder)

        val kodeVa = if (metodeBayar.equals("Transfer", true)) {
            "8806${idOrder}${System.currentTimeMillis()}"
        } else {
            "08${System.currentTimeMillis()}"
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

    // NOTE: Menyelesaikan pembayaran order WiFi (mengubah status menjadi 'Lunas' beserta catatan waktu bayar)
    fun payOrder(
        idOrder: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val ref = database.getReference(NODE_ORDER_WIFI).child(idOrder)

        val updates = mapOf(
            "statusPembayaran" to "Lunas",
            "waktuBayar" to System.currentTimeMillis()
        )

        ref.updateChildren(updates)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Mengambil data order WiFi paling mutakhir milik pelanggan yang sedang login
    fun getLatestOrder(
        onSuccess: (WifiOrder?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (!SessionManager.isLoggedIn || SessionManager.userId.isBlank()) {
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId

        database.getReference(NODE_ORDER_WIFI)
            .orderByChild("userId")
            .equalTo(userId)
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
        if (!SessionManager.isLoggedIn || SessionManager.userId.isBlank()) {
            onFailure(Exception("User belum login"))
            return
        }

        val userId = SessionManager.userId

        database.getReference(NODE_ORDER_WIFI)
            .orderByChild("userId")
            .equalTo(userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.children
                    .mapNotNull { it.getValue(WifiOrder::class.java) }
                    .sortedByDescending { it.waktuDaftar }

                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    // NOTE: Memantau seluruh pemesanan WiFi yang masuk secara realtime (khusus teknisi)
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

    // NOTE: Memperbarui status proses pemasangan WiFi oleh teknisi (contoh: 'Menunggu Instalasi', 'Sedang Dipasang', 'Selesai')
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
}
