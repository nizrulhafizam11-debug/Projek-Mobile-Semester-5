package com.example.pemmob

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class StatusActivity : BaseActivity() {

    override fun activeNavTab() = 1

    private val wifiController = WifiController()
    private val servisController = ServisController()

    private var currentTab = TAB_WIFI

    private var wifiOrders: List<WifiController.WifiOrder> = emptyList()
    private var servisOrders: List<ServisController.ServisKomputer> = emptyList()

    private var wifiLoaded = false
    private var servisLoaded = false
    private var wifiError = false
    private var servisError = false

    companion object {
        private const val TAB_WIFI = 0
        private const val TAB_SERVIS = 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_status)
        setupBaseUI(R.id.rootCoordinator)
        setupTabs()
        setupClickListeners()
        loadAllData()
    }

    private fun setupTabs() {
        findViewById<LinearLayout>(R.id.tabWifi)?.setOnClickListener { switchTab(TAB_WIFI) }
        findViewById<LinearLayout>(R.id.tabServis)?.setOnClickListener { switchTab(TAB_SERVIS) }
    }

    private fun switchTab(tab: Int) {
        currentTab = tab
        val tabWifi = findViewById<LinearLayout>(R.id.tabWifi)
        val tabServis = findViewById<LinearLayout>(R.id.tabServis)
        val tvTabWifi = findViewById<TextView>(R.id.tvTabWifi)
        val tvTabServis = findViewById<TextView>(R.id.tvTabServis)
        val icTabWifi = findViewById<android.widget.ImageView>(R.id.icTabWifi)
        val icTabServis = findViewById<android.widget.ImageView>(R.id.icTabServis)
        val badgeWifi = findViewById<TextView>(R.id.badgeCountWifi)
        val badgeServis = findViewById<TextView>(R.id.badgeCountServis)
        val sectionWifi = findViewById<LinearLayout>(R.id.sectionWifi)
        val sectionServis = findViewById<LinearLayout>(R.id.sectionServis)

        if (tab == TAB_WIFI) {
            tabWifi?.setBackgroundResource(R.drawable.bg_circle_icon_btn)
            tabWifi?.backgroundTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.primary_blue))
            tvTabWifi?.setTextColor(Color.WHITE)
            icTabWifi?.imageTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            badgeWifi?.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#26FFFFFF"))
            badgeWifi?.setTextColor(Color.WHITE)

            tabServis?.setBackgroundColor(Color.TRANSPARENT)
            tvTabServis?.setTextColor(getColor(R.color.text_subtitle))
            icTabServis?.imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.text_subtitle))
            badgeServis?.backgroundTintList = null
            badgeServis?.setTextColor(getColor(R.color.primary_blue))

            sectionWifi?.visibility = View.VISIBLE
            sectionServis?.visibility = View.GONE
        } else {
            tabServis?.setBackgroundResource(R.drawable.bg_circle_icon_btn)
            tabServis?.backgroundTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.primary_blue))
            tvTabServis?.setTextColor(Color.WHITE)
            icTabServis?.imageTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            badgeServis?.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#26FFFFFF"))
            badgeServis?.setTextColor(Color.WHITE)

            tabWifi?.setBackgroundColor(Color.TRANSPARENT)
            tvTabWifi?.setTextColor(getColor(R.color.text_subtitle))
            icTabWifi?.imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.text_subtitle))
            badgeWifi?.backgroundTintList = null
            badgeWifi?.setTextColor(getColor(R.color.primary_blue))

            sectionWifi?.visibility = View.GONE
            sectionServis?.visibility = View.VISIBLE
        }
    }

    private fun setupClickListeners() {
        findViewById<FrameLayout>(R.id.btnNotifStatus)?.setOnClickListener {
            showToast("Notifikasi dibuka")
        }

        findViewById<MaterialButton>(R.id.btnPesanWifiBaru)?.setOnClickListener {
            startActivity(Intent(this, PasangBaruWifiActivity::class.java))
        }

        findViewById<MaterialButton>(R.id.btnPesanServisBaru)?.setOnClickListener {
            startActivity(Intent(this, ServiceKomputerActivity::class.java))
        }

        findViewById<MaterialButton>(R.id.btnRetryStatus)?.setOnClickListener {
            wifiLoaded = false
            servisLoaded = false
            wifiError = false
            servisError = false
            loadAllData()
        }
    }

    private fun loadAllData() {
        showLoading(true)
        hideError()

        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        // Listener realtime pesanan WiFi
        wifiController.getOrderWifiRealtimeByUser(
            userId = currentUserId,
            onUpdate = { orders ->
                wifiOrders = orders
                wifiLoaded = true
                wifiError = false
                onDataReady()
            },
            onError = { error ->
                wifiLoaded = true
                wifiError = true
                wifiOrders = emptyList()
                onDataReady()
            }
        )

        // Listener realtime pesanan servis komputer
        servisController.getAllServisRealtimeByUser(
            userId = currentUserId,
            onUpdate = { orders ->
                servisOrders = orders
                servisLoaded = true
                servisError = false
                onDataReady()
            },
            onError = { error ->
                servisLoaded = true
                servisError = true
                servisOrders = emptyList()
                onDataReady()
            }
        )
    }

    private fun onDataReady() {
        if (!wifiLoaded || !servisLoaded) return

        showLoading(false)

        if (wifiError && servisError) {
            showError("Gagal memuat status pesanan. Periksa koneksi internet Anda.")
            return
        }

        hideError()
        updateBadgeCounts()

        val totalOrders = wifiOrders.size + servisOrders.size
        val layoutEmptyOverall = findViewById<LinearLayout>(R.id.layoutEmptyOverall)
        val containerTabs = findViewById<LinearLayout>(R.id.containerTabs)

        if (totalOrders == 0) {
            layoutEmptyOverall?.visibility = View.VISIBLE
            containerTabs?.visibility = View.GONE
            findViewById<LinearLayout>(R.id.sectionWifi)?.visibility = View.GONE
            findViewById<LinearLayout>(R.id.sectionServis)?.visibility = View.GONE
        } else {
            layoutEmptyOverall?.visibility = View.GONE
            containerTabs?.visibility = View.VISIBLE
            switchTab(currentTab)
            renderWifiOrders()
            renderServisOrders()
        }
    }

    private fun updateBadgeCounts() {
        val badgeWifi = findViewById<TextView>(R.id.badgeCountWifi)
        val badgeServis = findViewById<TextView>(R.id.badgeCountServis)

        if (wifiOrders.isNotEmpty()) {
            badgeWifi?.text = wifiOrders.size.toString()
            badgeWifi?.visibility = View.VISIBLE
        } else {
            badgeWifi?.visibility = View.GONE
        }

        if (servisOrders.isNotEmpty()) {
            badgeServis?.text = servisOrders.size.toString()
            badgeServis?.visibility = View.VISIBLE
        } else {
            badgeServis?.visibility = View.GONE
        }
    }

    // NOTE: Menampilkan daftar pesanan WiFi dari data realtime Firebase ke dalam container dynamis
    private fun renderWifiOrders() {
        val container = findViewById<LinearLayout>(R.id.containerListWifi) ?: return
        val emptyWifi = findViewById<LinearLayout>(R.id.layoutEmptyWifi)
        container.removeAllViews()

        if (wifiOrders.isEmpty()) {
            emptyWifi?.visibility = View.VISIBLE
            container.visibility = View.GONE
            return
        }

        emptyWifi?.visibility = View.GONE
        container.visibility = View.VISIBLE

        for (order in wifiOrders) {
            val card = LayoutInflater.from(this).inflate(R.layout.item_status_wifi, container, false)
            bindWifiCard(card, order)
            container.addView(card)
        }
    }

    private fun bindWifiCard(card: View, order: WifiController.WifiOrder) {
        val tvOrderNumber = card.findViewById<TextView>(R.id.tvWifiOrderNumber)
        val tvBadge = card.findViewById<TextView>(R.id.tvWifiBadgeStatus)
        val tvPackageName = card.findViewById<TextView>(R.id.tvWifiPackageName)
        val tvSpeed = card.findViewById<TextView>(R.id.tvWifiSpeed)
        val tvPrice = card.findViewById<TextView>(R.id.tvWifiPrice)
        val tvOrderDate = card.findViewById<TextView>(R.id.tvWifiOrderDate)
        val tvAddress = card.findViewById<TextView>(R.id.tvWifiAddress)
        val tvTechnician = card.findViewById<TextView>(R.id.tvWifiTechnicianName)
        val tvProgressLabel = card.findViewById<TextView>(R.id.tvWifiProgressLabel)
        val tvProgressPercent = card.findViewById<TextView>(R.id.tvWifiProgressPercent)
        val pbProgress = card.findViewById<ProgressBar>(R.id.pbWifiProgress)
        val btnDetail = card.findViewById<MaterialButton>(R.id.btnWifiDetail)
        val btnChat = card.findViewById<MaterialButton>(R.id.btnWifiChatTeknisi)

        tvOrderNumber?.text = order.idOrder
        tvPackageName?.text = order.paketWifi.ifBlank { "Paket WiFi" }

        val speed = wifiController.getSpeed(order.paketWifi)
        tvSpeed?.text = speed

        val price = if (order.totalTagihan > 0) order.totalTagihan else wifiController.calculatePrice(order.paketWifi)
        tvPrice?.text = "Rp ${formatNumber(price)} /bln"

        // Status Tagihan & Pembayaran pada Card
        val layoutPaymentStatus = card.findViewById<LinearLayout>(R.id.layoutWifiPaymentStatus)
        val tvPaymentLabel = card.findViewById<TextView>(R.id.tvWifiPaymentStatusLabel)
        val tvPaymentAmount = card.findViewById<TextView>(R.id.tvWifiPaymentAmount)
        val btnBayar = card.findViewById<MaterialButton>(R.id.btnWifiBayarTagihan)

        val isBelumBayarCard = order.statusPembayaran.contains("menunggu", ignoreCase = true) ||
                order.statusPembayaran.contains("belum", ignoreCase = true)

        if (isBelumBayarCard) {
            layoutPaymentStatus?.visibility = View.VISIBLE
            tvPaymentLabel?.text = "Tagihan: ${order.statusPembayaran}"
            tvPaymentAmount?.text = "Rp ${formatNumber(price)}"
            btnBayar?.visibility = View.VISIBLE
            btnBayar?.setOnClickListener {
                val intent = Intent(this, BayarWifiActivity::class.java).apply {
                    putExtra("EXTRA_ID_ORDER", order.idOrder)
                    putExtra("EXTRA_INVOICE_ID", "INV-${order.idOrder}-UPG")
                    putExtra("EXTRA_ID_TAGIHAN", "INV-${order.idOrder}-UPG")
                    putExtra("EXTRA_NAMA", order.namaPelanggan.ifBlank { SessionManager.userName })
                    putExtra("EXTRA_PERIODE", order.periode.ifBlank { "Bulan Ini" })
                    putExtra("EXTRA_TOTAL", "Rp ${formatNumber(price)}")
                    putExtra("EXTRA_AMOUNT", price)
                }
                startActivity(intent)
            }
        } else {
            layoutPaymentStatus?.visibility = View.GONE
            btnBayar?.visibility = View.GONE
        }

        // Tanggal pemesanan
        val tanggalText = if (order.tanggalPemasangan.isNotBlank()) {
            order.tanggalPemasangan
        } else if (order.waktuDaftar > 0) {
            wifiController.formatTanggalSingkat(order.waktuDaftar)
        } else {
            "-"
        }
        tvOrderDate?.text = tanggalText
        tvAddress?.text = order.alamat.ifBlank { "-" }
        tvTechnician?.text = "Teknisi: Andi Teknisi"

        // Status & progress
        val status = order.statusPemasangan.trim()
        val (progress, displayStatus) = getWifiStatusProgress(status)

        tvBadge?.text = displayStatus
        tvProgressPercent?.text = "${progress}%"
        pbProgress?.progress = progress

        // Warna badge sesuai status
        when {
            isWifiSelesai(status) -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_selesai)
                tvBadge?.setTextColor(Color.parseColor("#16A34A"))
                tvProgressLabel?.text = "Pemasangan Selesai"
            }
            isWifiBatal(status) -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvBadge?.setTextColor(Color.parseColor("#DC2626"))
                tvProgressLabel?.text = "Pesanan Dibatalkan"
            }
            status.contains("proses", ignoreCase = true) || status.contains("pengerjaan", ignoreCase = true) -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvBadge?.setTextColor(Color.parseColor("#EA580C"))
                tvProgressLabel?.text = "Progres Pemasangan"
            }
            else -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_status)
                tvBadge?.setTextColor(Color.parseColor("#0D5CE5"))
                tvProgressLabel?.text = "Progres Pemasangan"
            }
        }

        btnDetail?.setOnClickListener {
            showWifiDetailDialog(order)
        }

        card.setOnClickListener {
            showWifiDetailDialog(order)
        }

        btnChat?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
            overridePendingTransition(0, 0)
        }
    }

    // NOTE: Menampilkan modal dialog detail pesanan WiFi secara lengkap
    private fun showWifiDetailDialog(order: WifiController.WifiOrder) {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_detail_wifi, null)

        val tvOrderNum = view.findViewById<TextView>(R.id.tvModalOrderNumber)
        val tvBadge = view.findViewById<TextView>(R.id.tvModalBadgeStatus)
        val tvPackage = view.findViewById<TextView>(R.id.tvModalPackage)
        val tvPrice = view.findViewById<TextView>(R.id.tvModalPrice)
        val tvOrderDate = view.findViewById<TextView>(R.id.tvModalOrderDate)
        val tvPaymentStatus = view.findViewById<TextView>(R.id.tvModalPaymentStatus)
        val tvAddress = view.findViewById<TextView>(R.id.tvModalAddress)
        val tvTechnician = view.findViewById<TextView>(R.id.tvModalTechnician)
        val btnClose = view.findViewById<MaterialButton>(R.id.btnModalClose)
        val btnChat = view.findViewById<MaterialButton>(R.id.btnModalChat)

        tvOrderNum?.text = "#${order.idOrder}"
        val (_, displayStatus) = getWifiStatusProgress(order.statusPemasangan)
        tvBadge?.text = displayStatus

        if (isWifiSelesai(order.statusPemasangan)) {
            tvBadge?.setBackgroundResource(R.drawable.bg_badge_selesai)
            tvBadge?.setTextColor(Color.parseColor("#16A34A"))
        } else if (isWifiBatal(order.statusPemasangan)) {
            tvBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
            tvBadge?.setTextColor(Color.parseColor("#DC2626"))
        } else {
            tvBadge?.setBackgroundResource(R.drawable.bg_badge_status)
            tvBadge?.setTextColor(Color.parseColor("#0D5CE5"))
        }

        val speed = wifiController.getSpeed(order.paketWifi)
        val packageName = order.paketWifi.ifBlank { "Paket WiFi" }
        tvPackage?.text = if (packageName.contains(speed, ignoreCase = true)) packageName else "$packageName ($speed)"

        val price = if (order.totalTagihan > 0) order.totalTagihan else wifiController.calculatePrice(order.paketWifi)
        tvPrice?.text = "Rp ${formatNumber(price)} /bln"

        val btnModalBayar = view.findViewById<MaterialButton>(R.id.btnModalBayarTagihan)
        val isBelumBayarModal = order.statusPembayaran.contains("menunggu", ignoreCase = true) ||
                order.statusPembayaran.contains("belum", ignoreCase = true)

        if (isBelumBayarModal) {
            btnModalBayar?.visibility = View.VISIBLE
            btnModalBayar?.setOnClickListener {
                dialog.dismiss()
                val intent = Intent(this, BayarWifiActivity::class.java).apply {
                    putExtra("EXTRA_ID_ORDER", order.idOrder)
                    putExtra("EXTRA_INVOICE_ID", "INV-${order.idOrder}-UPG")
                    putExtra("EXTRA_ID_TAGIHAN", "INV-${order.idOrder}-UPG")
                    putExtra("EXTRA_NAMA", order.namaPelanggan.ifBlank { SessionManager.userName })
                    putExtra("EXTRA_PERIODE", order.periode.ifBlank { "Bulan Ini" })
                    putExtra("EXTRA_TOTAL", "Rp ${formatNumber(price)}")
                    putExtra("EXTRA_AMOUNT", price)
                }
                startActivity(intent)
            }
        } else {
            btnModalBayar?.visibility = View.GONE
        }

        val tanggalText = if (order.tanggalPemasangan.isNotBlank()) {
            order.tanggalPemasangan
        } else if (order.waktuDaftar > 0) {
            wifiController.formatTanggalSingkat(order.waktuDaftar)
        } else {
            "-"
        }
        tvOrderDate?.text = tanggalText

        tvPaymentStatus?.text = order.statusPembayaran.ifBlank { "Lunas" }
        if (order.statusPembayaran.contains("lunas", ignoreCase = true)) {
            tvPaymentStatus?.setTextColor(Color.parseColor("#16A34A"))
        } else {
            tvPaymentStatus?.setTextColor(Color.parseColor("#EA580C"))
        }

        tvAddress?.text = order.alamat.ifBlank { "-" }
        tvTechnician?.text = "Andi Teknisi (0833000003)"

        btnClose?.setOnClickListener { dialog.dismiss() }
        btnChat?.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(this, ChatActivity::class.java))
            overridePendingTransition(0, 0)
        }

        dialog.setContentView(view)
        dialog.show()
    }

    // NOTE: Menampilkan daftar pesanan servis komputer dari data realtime Firebase ke dalam container dynamis
    private fun renderServisOrders() {
        val container = findViewById<LinearLayout>(R.id.containerListServis) ?: return
        val emptyServis = findViewById<LinearLayout>(R.id.layoutEmptyServis)
        container.removeAllViews()

        if (servisOrders.isEmpty()) {
            emptyServis?.visibility = View.VISIBLE
            container.visibility = View.GONE
            return
        }

        emptyServis?.visibility = View.GONE
        container.visibility = View.VISIBLE

        for (servis in servisOrders) {
            val card = LayoutInflater.from(this).inflate(R.layout.item_status_servis, container, false)
            bindServisCard(card, servis)
            container.addView(card)
        }
    }

    private fun bindServisCard(card: View, servis: ServisController.ServisKomputer) {
        val tvTiketId = card.findViewById<TextView>(R.id.tvServisTiketId)
        val tvBadge = card.findViewById<TextView>(R.id.tvServisBadgeStatus)
        val tvPerangkat = card.findViewById<TextView>(R.id.tvServisPerangkat)
        val tvJenisLayanan = card.findViewById<TextView>(R.id.tvServisJenisLayanan)
        val tvKeluhan = card.findViewById<TextView>(R.id.tvServisKeluhan)
        val tvOrderDate = card.findViewById<TextView>(R.id.tvServisOrderDate)
        val tvAddress = card.findViewById<TextView>(R.id.tvServisAddress)
        val tvTechnician = card.findViewById<TextView>(R.id.tvServisTechnicianName)
        val tvProgressLabel = card.findViewById<TextView>(R.id.tvServisProgressLabel)
        val tvProgressPercent = card.findViewById<TextView>(R.id.tvServisProgressPercent)
        val pbProgress = card.findViewById<ProgressBar>(R.id.pbServisProgress)
        val btnDetail = card.findViewById<MaterialButton>(R.id.btnServisDetail)
        val btnChat = card.findViewById<MaterialButton>(R.id.btnServisChatTeknisi)

        tvTiketId?.text = servis.idTiket.ifBlank { servis.idServis }
        tvPerangkat?.text = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel.ifBlank { "Perangkat" }
        tvJenisLayanan?.text = "Layanan: ${servis.jenisLayanan.ifBlank { servis.metode.ifBlank { "-" } }}"

        val keluhan = if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan.ifBlank { "-" }
        tvKeluhan?.text = keluhan

        tvOrderDate?.text = servis.tanggalDibuat.ifBlank { "-" }
        tvAddress?.text = servis.alamat.ifBlank { servis.lokasiPenjemputan.ifBlank { "-" } }
        tvTechnician?.text = "Teknisi: Andi Teknisi"

        // Status & progress
        val status = servis.getDisplayStatus().trim()
        val (progress, displayStatus) = getServisStatusProgress(status)

        tvBadge?.text = displayStatus
        tvProgressPercent?.text = "${progress}%"
        pbProgress?.progress = progress

        // Warna badge sesuai status
        when {
            isServisSelesai(status) -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_selesai)
                tvBadge?.setTextColor(Color.parseColor("#16A34A"))
                tvProgressLabel?.text = "Perbaikan Selesai"
            }
            isServisBatal(status) -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvBadge?.setTextColor(Color.parseColor("#DC2626"))
                tvProgressLabel?.text = "Pesanan Dibatalkan"
            }
            status.contains("proses", ignoreCase = true) || status.contains("diperbaiki", ignoreCase = true) || status.contains("dikerjakan", ignoreCase = true) -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvBadge?.setTextColor(Color.parseColor("#EA580C"))
                tvProgressLabel?.text = "Progres Perbaikan"
            }
            else -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_status)
                tvBadge?.setTextColor(Color.parseColor("#0D5CE5"))
                tvProgressLabel?.text = "Progres Perbaikan"
            }
        }

        btnDetail?.setOnClickListener {
            val intent = Intent(this, TrackerActivity::class.java).apply {
                putExtra("EXTRA_TIKET_ID", servis.idTiket)
                putExtra("EXTRA_PERANGKAT", if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel)
                putExtra("EXTRA_KENDALA", if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan)
                putExtra("EXTRA_METODE", servis.metode)
                putExtra("EXTRA_TANGGAL_DIBUAT", servis.tanggalDibuat)
                putExtra("EXTRA_STATUS", servis.getDisplayStatus())
                putExtra("EXTRA_HASIL_SERVIS", servis.hasilServis)
            }
            startActivity(intent)
        }

        card.setOnClickListener {
            btnDetail?.performClick()
        }

        btnChat?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
            overridePendingTransition(0, 0)
        }
    }

    // --- Status Mapping WiFi ---
    private fun getWifiStatusProgress(status: String): Pair<Int, String> {
        val s = status.lowercase()
        return when {
            s.contains("dibatalkan") || s.contains("ditolak") -> 0 to "Pesanan Dibatalkan"
            s.contains("menunggu konfirmasi") -> 20 to "Menunggu Konfirmasi"
            s.contains("diterima") || s.contains("dikonfirmasi") -> 40 to "Pesanan Diterima"
            s.contains("ditugaskan") -> 60 to "Teknisi Ditugaskan"
            s.contains("menuju") || s.contains("dalam proses") || s.contains("dalam pengerjaan") -> 80 to "Dalam Proses Pemasangan"
            s.contains("selesai") || s.contains("aktif") || s.contains("terpasang") -> 100 to "Pemasangan Selesai"
            else -> 20 to status.ifBlank { "Menunggu Konfirmasi" }
        }
    }

    private fun isWifiSelesai(status: String): Boolean {
        val s = status.trim().lowercase()
        return s.contains("selesai") || s == "aktif" || s == "terpasang"
    }

    private fun isWifiBatal(status: String): Boolean {
        val s = status.trim().lowercase()
        return s.contains("dibatalkan") || s.contains("ditolak")
    }

    // --- Status Mapping Servis Komputer ---
    private fun getServisStatusProgress(status: String): Pair<Int, String> {
        val s = status.lowercase()
        return when {
            s.contains("dibatalkan") -> 0 to "Pesanan Dibatalkan"
            s.contains("tiket diterima") || s.contains("menunggu konfirmasi") -> 15 to "Menunggu Konfirmasi"
            s.contains("diterima") || s.contains("menunggu pemeriksaan") -> 30 to "Pesanan Diterima"
            s.contains("ditugaskan") -> 45 to "Teknisi Ditugaskan"
            s.contains("menuju") -> 60 to "Teknisi Menuju Lokasi"
            s.contains("sedang diperbaiki") || s.contains("sedang dikerjakan") || s.contains("dalam proses") -> 75 to "Dalam Proses Perbaikan"
            s.contains("persetujuan") -> 85 to "Menunggu Persetujuan Biaya"
            s.contains("selesai") || s.contains("completed") -> 100 to "Perbaikan Selesai"
            else -> 15 to status.ifBlank { "Menunggu Konfirmasi" }
        }
    }

    private fun isServisSelesai(status: String): Boolean {
        val s = status.trim().lowercase()
        return s.contains("selesai") || s.equals("completed", ignoreCase = true)
    }

    private fun isServisBatal(status: String): Boolean {
        val s = status.trim().lowercase()
        return s.contains("dibatalkan")
    }

    // --- UI Helpers ---
    private fun showLoading(show: Boolean) {
        findViewById<LinearLayout>(R.id.layoutLoadingStatus)?.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            findViewById<LinearLayout>(R.id.containerTabs)?.visibility = View.GONE
            findViewById<LinearLayout>(R.id.sectionWifi)?.visibility = View.GONE
            findViewById<LinearLayout>(R.id.sectionServis)?.visibility = View.GONE
            findViewById<LinearLayout>(R.id.layoutEmptyOverall)?.visibility = View.GONE
        }
    }

    private fun showError(message: String) {
        findViewById<LinearLayout>(R.id.layoutErrorStatus)?.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvErrorMessage)?.text = message
        findViewById<LinearLayout>(R.id.containerTabs)?.visibility = View.GONE
        findViewById<LinearLayout>(R.id.sectionWifi)?.visibility = View.GONE
        findViewById<LinearLayout>(R.id.sectionServis)?.visibility = View.GONE
        findViewById<LinearLayout>(R.id.layoutEmptyOverall)?.visibility = View.GONE
    }

    private fun hideError() {
        findViewById<LinearLayout>(R.id.layoutErrorStatus)?.visibility = View.GONE
    }

    private fun formatNumber(number: Int): String {
        return String.format("%,d", number).replace(',', '.')
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        super.onDestroy()
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        wifiController.removeListener("status_wifi_$currentUserId")
        servisController.removeListener("status_servis_$currentUserId")
    }
}
