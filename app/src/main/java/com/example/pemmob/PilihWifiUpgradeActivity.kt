package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.button.MaterialButton
import java.text.NumberFormat
import java.util.Locale

class PilihWifiUpgradeActivity : AppCompatActivity() {

    private val wifiController = WifiController()

    private lateinit var layoutLoading: FrameLayout
    private lateinit var layoutEmpty: LinearLayout
    private lateinit var layoutContent: LinearLayout
    private lateinit var layoutRiwayat: LinearLayout
    private lateinit var rvWifiAktif: RecyclerView
    private lateinit var rvRiwayatUpgrade: RecyclerView

    private val activeWifiList = mutableListOf<WifiController.WifiOrder>()
    private val pendingMap = mutableMapOf<String, Boolean>()
    private val upgradeHistory = mutableListOf<WifiController.UpgradeWifiRequest>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pilih_wifi_upgrade)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        initViews()
        loadActiveWifi()
        loadUpgradeHistory()
    }

    private fun initViews() {
        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        layoutLoading = findViewById(R.id.layoutLoading)
        layoutEmpty = findViewById(R.id.layoutEmpty)
        layoutContent = findViewById(R.id.layoutContent)
        layoutRiwayat = findViewById(R.id.layoutRiwayat)
        rvWifiAktif = findViewById(R.id.rvWifiAktif)
        rvRiwayatUpgrade = findViewById(R.id.rvRiwayatUpgrade)

        rvWifiAktif.layoutManager = LinearLayoutManager(this)
        rvRiwayatUpgrade.layoutManager = LinearLayoutManager(this)

        findViewById<MaterialButton>(R.id.btnPasangBaru)?.setOnClickListener {
            startActivity(Intent(this, PasangBaruWifiActivity::class.java))
            finish()
        }
    }

    private fun loadActiveWifi() {
        layoutLoading.visibility = View.VISIBLE
        layoutEmpty.visibility = View.GONE
        layoutContent.visibility = View.GONE

        val userId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        wifiController.getAllActiveWifiOrders(
            userId = userId,
            onResult = { orders ->
                activeWifiList.clear()
                activeWifiList.addAll(orders)

                if (orders.isEmpty()) {
                    layoutLoading.visibility = View.GONE
                    layoutEmpty.visibility = View.VISIBLE
                    layoutContent.visibility = View.GONE
                } else {
                    // Cek pending upgrade untuk setiap layanan
                    var checkedCount = 0
                    for (order in orders) {
                        wifiController.hasPendingUpgrade(
                            wifiServiceId = order.idOrder,
                            onResult = { hasPending, _ ->
                                pendingMap[order.idOrder] = hasPending
                                checkedCount++
                                if (checkedCount >= orders.size) {
                                    showActiveWifi()
                                }
                            },
                            onError = {
                                pendingMap[order.idOrder] = false
                                checkedCount++
                                if (checkedCount >= orders.size) {
                                    showActiveWifi()
                                }
                            }
                        )
                    }
                }
            },
            onError = { error ->
                layoutLoading.visibility = View.GONE
                Toast.makeText(this, "Gagal memuat data: ${error.message}", Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun showActiveWifi() {
        layoutLoading.visibility = View.GONE
        layoutEmpty.visibility = View.GONE
        layoutContent.visibility = View.VISIBLE

        rvWifiAktif.adapter = ActiveWifiAdapter(
            activeWifiList,
            pendingMap,
            wifiController,
            onUpgradeClick = { order ->
                val intent = Intent(this, UpgradePaketWifiActivity::class.java).apply {
                    putExtra("EXTRA_ORDER_ID", order.idOrder)
                    putExtra("EXTRA_PAKET_SAAT_INI", order.paketWifi)
                    putExtra(
                        "EXTRA_KECEPATAN_SAAT_INI",
                        if (order.kecepatan.isNotBlank()) order.kecepatan else wifiController.getSpeed(order.paketWifi)
                    )
                    putExtra(
                        "EXTRA_HARGA_SAAT_INI",
                        if (order.totalTagihan > 0) order.totalTagihan else wifiController.calculatePrice(order.paketWifi)
                    )
                    putExtra("EXTRA_ID_TAGIHAN", order.idTagihan)
                    putExtra("EXTRA_ALAMAT", order.alamat)
                    putExtra("EXTRA_NAMA", order.namaPelanggan)
                    putExtra("EXTRA_NO_HP", order.nomorHp)
                }
                startActivity(intent)
            }
        )
    }

    private fun loadUpgradeHistory() {
        val userId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        wifiController.getUpgradeRequestsByUserRealtime(
            userId = userId,
            onUpdate = { requests ->
                upgradeHistory.clear()
                upgradeHistory.addAll(requests)

                if (requests.isNotEmpty()) {
                    layoutRiwayat.visibility = View.VISIBLE
                    rvRiwayatUpgrade.adapter = UpgradeHistoryAdapter(upgradeHistory)
                } else {
                    layoutRiwayat.visibility = View.GONE
                }
            },
            onError = {
                layoutRiwayat.visibility = View.GONE
            }
        )
    }

    override fun onResume() {
        super.onResume()
        loadActiveWifi()
    }

    override fun onDestroy() {
        super.onDestroy()
        wifiController.removeAllListeners()
    }

    // ===== Adapter untuk daftar WiFi aktif =====
    class ActiveWifiAdapter(
        private val items: List<WifiController.WifiOrder>,
        private val pendingMap: Map<String, Boolean>,
        private val wifiController: WifiController,
        private val onUpgradeClick: (WifiController.WifiOrder) -> Unit
    ) : RecyclerView.Adapter<ActiveWifiAdapter.VH>() {

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val tvPaketNama: TextView = view.findViewById(R.id.tvPaketNama)
            val tvKecepatan: TextView = view.findViewById(R.id.tvKecepatan)
            val tvHarga: TextView = view.findViewById(R.id.tvHarga)
            val tvAlamat: TextView = view.findViewById(R.id.tvAlamat)
            val tvIdLayanan: TextView = view.findViewById(R.id.tvIdLayanan)
            val tvPendingBadge: TextView = view.findViewById(R.id.tvPendingBadge)
            val btnUpgradePaket: MaterialButton = view.findViewById(R.id.btnUpgradePaket)
            val tvBadgeStatus: TextView = view.findViewById(R.id.tvBadgeStatus)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_pilih_wifi_upgrade, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val order = items[position]
            val speed = if (order.kecepatan.isNotBlank()) order.kecepatan else wifiController.getSpeed(order.paketWifi)
            val price = if (order.totalTagihan > 0) order.totalTagihan else wifiController.calculatePrice(order.paketWifi)
            val hasPending = pendingMap[order.idOrder] == true
            val isMaxPackage = wifiController.getSpeedMbps(order.paketWifi) >= 100

            holder.tvPaketNama.text = order.paketWifi
            holder.tvKecepatan.text = speed
            holder.tvHarga.text = "Rp ${formatRupiah(price)} /bln"
            holder.tvAlamat.text = order.alamat.ifBlank { "Alamat tidak tersedia" }
            holder.tvIdLayanan.text = "ID Layanan: ${order.idOrder}"
            holder.tvBadgeStatus.text = "AKTIF"

            when {
                hasPending -> {
                    holder.tvPendingBadge.visibility = View.VISIBLE
                    holder.btnUpgradePaket.isEnabled = false
                    holder.btnUpgradePaket.text = "Menunggu Konfirmasi"
                    holder.btnUpgradePaket.alpha = 0.6f
                }
                isMaxPackage -> {
                    holder.tvPendingBadge.visibility = View.GONE
                    holder.btnUpgradePaket.isEnabled = false
                    holder.btnUpgradePaket.text = "Sudah Paket Tertinggi"
                    holder.btnUpgradePaket.alpha = 0.6f
                }
                else -> {
                    holder.tvPendingBadge.visibility = View.GONE
                    holder.btnUpgradePaket.isEnabled = true
                    holder.btnUpgradePaket.text = "Upgrade Paket"
                    holder.btnUpgradePaket.alpha = 1f
                    holder.btnUpgradePaket.setOnClickListener {
                        onUpgradeClick(order)
                    }
                }
            }
        }

        override fun getItemCount() = items.size

        private fun formatRupiah(amount: Int): String {
            return NumberFormat.getNumberInstance(Locale("id", "ID")).format(amount)
        }
    }

    // ===== Adapter untuk riwayat pengajuan upgrade =====
    class UpgradeHistoryAdapter(
        private val items: List<WifiController.UpgradeWifiRequest>
    ) : RecyclerView.Adapter<UpgradeHistoryAdapter.VH>() {

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val tvUpgradeId: TextView = view.findViewById(R.id.tvUpgradeId)
            val tvStatusUpgrade: TextView = view.findViewById(R.id.tvStatusUpgrade)
            val tvUpgradeDetail: TextView = view.findViewById(R.id.tvUpgradeDetail)
            val tvUpgradeDate: TextView = view.findViewById(R.id.tvUpgradeDate)
            val tvRejectionReason: TextView = view.findViewById(R.id.tvRejectionReason)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_riwayat_upgrade, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val req = items[position]
            holder.tvUpgradeId.text = req.upgradeId
            holder.tvUpgradeDetail.text = "${req.oldPackageName} → ${req.newPackageName} (${req.newSpeed})"
            holder.tvUpgradeDate.text = req.requestDate

            when (req.requestStatus.uppercase()) {
                "MENUNGGU KONFIRMASI" -> {
                    holder.tvStatusUpgrade.text = "MENUNGGU KONFIRMASI"
                    holder.tvStatusUpgrade.setTextColor(0xFFA16207.toInt())
                    holder.tvStatusUpgrade.setBackgroundResource(R.drawable.bg_badge_baru)
                    holder.tvStatusUpgrade.backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFFEF9C3.toInt())
                    holder.tvRejectionReason.visibility = View.GONE
                }
                "DISETUJUI" -> {
                    holder.tvStatusUpgrade.text = "DISETUJUI"
                    holder.tvStatusUpgrade.setTextColor(0xFF059669.toInt())
                    holder.tvStatusUpgrade.setBackgroundResource(R.drawable.bg_badge_baru)
                    holder.tvStatusUpgrade.backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFDCFCE7.toInt())
                    holder.tvRejectionReason.visibility = View.GONE
                }
                "DITOLAK" -> {
                    holder.tvStatusUpgrade.text = "DITOLAK"
                    holder.tvStatusUpgrade.setTextColor(0xFFB91C1C.toInt())
                    holder.tvStatusUpgrade.setBackgroundResource(R.drawable.bg_badge_baru)
                    holder.tvStatusUpgrade.backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFFEE2E2.toInt())
                    if (req.rejectionReason.isNotBlank()) {
                        holder.tvRejectionReason.visibility = View.VISIBLE
                        holder.tvRejectionReason.text = "Alasan: ${req.rejectionReason}"
                    } else {
                        holder.tvRejectionReason.visibility = View.GONE
                    }
                }
            }
        }

        override fun getItemCount() = items.size
    }
}
