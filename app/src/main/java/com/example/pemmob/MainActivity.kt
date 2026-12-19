package com.example.pemmob

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.example.pemmob.controller.NotifikasiController
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.card.MaterialCardView

class MainActivity : BaseActivity() {

    override fun activeNavTab() = 0

    private val wifiController = WifiController()
    private val servisController = ServisController()
    private val notifikasiController = NotifikasiController()

    private val requestNotifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private var activeWifiOrder: WifiController.WifiOrder? = null
    private var activeServis: ServisController.ServisKomputer? = null

    private var cachedWifiOrders: List<WifiController.WifiOrder> = emptyList()
    private var cachedServisOrders: List<ServisController.ServisKomputer> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupBaseUI(R.id.rootCoordinator)
        notifikasiController.ensureNotificationChannel(this)
        requestNotificationPermissionIfNeeded()
        setupClickListeners()
        loadRealtimeActivity()
    }

    // NOTE: Meminta izin runtime POST_NOTIFICATIONS pada Android 13+ (API 33+)
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val query = intent.getStringExtra("EXTRA_SEARCH_QUERY")
        if (query != null) {
            findViewById<EditText>(R.id.etSearch)?.setText(query)
        }
    }

    // NOTE: Memuat data status aktivitas pesanan asli dari Firebase Realtime Database
    private fun loadRealtimeActivity() {
        val currentUserId = SessionManager.userId
        if (currentUserId.isBlank()) {
            cachedWifiOrders = emptyList()
            cachedServisOrders = emptyList()
            updateLatestActivity()
            return
        }

        // Listener Realtime Order WiFi
        wifiController.getOrderWifiRealtimeByUser(
            userId = currentUserId,
            onUpdate = { orders ->
                orders.forEach { order ->
                    notifikasiController.checkAndNotifyStatusChange(
                        context = applicationContext,
                        userId = currentUserId,
                        itemId = order.idOrder,
                        newStatus = order.statusPemasangan,
                        judul = "Status WiFi Diperbarui",
                        isi = "Pesanan WiFi ${order.idOrder} (${order.paketWifi.ifBlank { "WiFi" }}) sekarang: ${order.statusPemasangan}.",
                        kategori = "WiFi"
                    )
                }
                cachedWifiOrders = orders
                updateLatestActivity()
            },
            onError = {
                // Abaikan error jaringan agar tidak mengganggu UI lainnya
            }
        )

        // Listener Realtime Servis Komputer
        servisController.getAllServisRealtimeByUser(
            userId = currentUserId,
            onUpdate = { orders ->
                orders.forEach { servis ->
                    val statusTerkini = servis.getDisplayStatus()
                    val namaPerangkat = servis.perangkat.ifBlank { servis.merekModel.ifBlank { "Komputer" } }
                    notifikasiController.checkAndNotifyStatusChange(
                        context = applicationContext,
                        userId = currentUserId,
                        itemId = servis.idServis.ifBlank { servis.idTiket },
                        newStatus = statusTerkini,
                        judul = "Status Servis Diperbarui",
                        isi = "Tiket servis ${servis.idTiket} ($namaPerangkat) sekarang: $statusTerkini.",
                        kategori = "Servis"
                    )
                }
                cachedServisOrders = orders
                updateLatestActivity()
            },
            onError = {
                // Abaikan error jaringan agar tidak mengganggu UI lainnya
            }
        )

        // Listener Realtime Badge Notifikasi & Push Lokal Status Bar
        val viewNotifBadge = findViewById<View>(R.id.viewNotificationBadge)
        notifikasiController.getNotifikasiRealtime(
            userId = currentUserId,
            context = applicationContext,
            onUpdate = { list ->
                val hasUnread = list.any { !it.isRead }
                viewNotifBadge?.visibility = if (hasUnread) View.VISIBLE else View.GONE
            },
            onError = {
                // Abaikan error jaringan agar tidak mengganggu UI lainnya
            }
        )
    }

    // NOTE: Menentukan aktivitas pesanan terkini yang relevan untuk ditampilkan pada kartu beranda
    private fun updateLatestActivity() {
        val cardAktivitas = findViewById<MaterialCardView>(R.id.cardAktivitas) ?: return
        val layoutEmpty = findViewById<MaterialCardView>(R.id.layoutEmptyAktivitas) ?: return

        // 1. Cari pesanan yang masih aktif / berjalan (belum selesai & belum batal)
        val activeWifi = cachedWifiOrders.firstOrNull {
            val s = it.statusPemasangan.lowercase()
            !s.contains("selesai") && !s.contains("aktif") && !s.contains("terpasang") &&
                    !s.contains("dibatalkan") && !s.contains("ditolak")
        }

        val activeSrv = cachedServisOrders.firstOrNull {
            !it.isSelesai() && !it.getDisplayStatus().contains("batal", ignoreCase = true)
        }

        when {
            // Jika ada pesanan servis yang aktif
            activeSrv != null -> {
                cardAktivitas.visibility = View.VISIBLE
                layoutEmpty.visibility = View.GONE
                bindServisActivity(activeSrv)
            }
            // Jika ada pesanan WiFi yang aktif
            activeWifi != null -> {
                cardAktivitas.visibility = View.VISIBLE
                layoutEmpty.visibility = View.GONE
                bindWifiActivity(activeWifi)
            }
            // Jika tidak ada pesanan aktif, tampilkan pesanan terbaru yang telah selesai (riwayat terkini)
            cachedWifiOrders.isNotEmpty() || cachedServisOrders.isNotEmpty() -> {
                val latestWifi = cachedWifiOrders.firstOrNull()
                val latestSrv = cachedServisOrders.firstOrNull()

                val wifiTime = latestWifi?.waktuDaftar ?: 0L
                val srvTime = latestSrv?.tanggalMasuk ?: 0L

                cardAktivitas.visibility = View.VISIBLE
                layoutEmpty.visibility = View.GONE

                if (srvTime > wifiTime && latestSrv != null) {
                    bindServisActivity(latestSrv)
                } else if (latestWifi != null) {
                    bindWifiActivity(latestWifi)
                } else if (latestSrv != null) {
                    bindServisActivity(latestSrv)
                }
            }
            // Jika user sama sekali belum pernah memesan
            else -> {
                cardAktivitas.visibility = View.GONE
                layoutEmpty.visibility = View.VISIBLE
            }
        }
    }

    // NOTE: Menghubungkan data aktivitas pemesanan WiFi asli ke tampilan kartu beranda
    private fun bindWifiActivity(order: WifiController.WifiOrder) {
        activeWifiOrder = order
        activeServis = null

        val layoutStatusBadge = findViewById<LinearLayout>(R.id.layoutStatusBadge)
        val viewStatusDot = findViewById<View>(R.id.viewStatusDot)
        val tvStatusBadge = findViewById<TextView>(R.id.tvStatusBadge)
        val tvActivityTime = findViewById<TextView>(R.id.tvActivityTime)
        val frameActivityIcon = findViewById<FrameLayout>(R.id.frameActivityIcon)
        val ivActivityIcon = findViewById<ImageView>(R.id.ivActivityIcon)
        val tvActivityTitle = findViewById<TextView>(R.id.tvActivityTitle)
        val tvActivitySubtitle = findViewById<TextView>(R.id.tvActivitySubtitle)
        val progressBar = findViewById<ProgressBar>(R.id.progressBarStatus)
        val tvProgressEstimate = findViewById<TextView>(R.id.tvProgressEstimate)
        val tvProgressStage = findViewById<TextView>(R.id.tvProgressStage)
        val tvBtnLacak = findViewById<TextView>(R.id.tvBtnLacak)

        val status = order.statusPemasangan.trim()
        val s = status.lowercase()

        // Mapping progress
        val progress = when {
            s.contains("selesai") || s.contains("aktif") || s.contains("terpasang") -> 100
            s.contains("batal") || s.contains("tolak") -> 0
            s.contains("proses") || s.contains("pengerjaan") || s.contains("menuju") -> 80
            s.contains("ditugaskan") -> 60
            s.contains("diterima") || s.contains("dikonfirmasi") -> 40
            s.contains("menunggu konfirmasi") -> 20
            else -> 40
        }

        val displayStatus = when {
            s.contains("selesai") || s.contains("aktif") || s.contains("terpasang") -> "Pemasangan Selesai"
            s.contains("batal") || s.contains("tolak") -> "Pesanan Dibatalkan"
            s.contains("proses") || s.contains("pengerjaan") || s.contains("menuju") -> "Dalam Proses Pemasangan"
            s.contains("ditugaskan") -> "Teknisi Ditugaskan"
            s.contains("diterima") || s.contains("dikonfirmasi") -> "Pesanan Diterima"
            else -> status.ifBlank { "Menunggu Konfirmasi" }
        }

        // Teks Badge & Tanggal
        tvStatusBadge?.text = displayStatus
        val tanggal = if (order.tanggalPemasangan.isNotBlank()) {
            order.tanggalPemasangan
        } else if (order.waktuDaftar > 0) {
            wifiController.formatTanggalSingkat(order.waktuDaftar)
        } else {
            "-"
        }
        tvActivityTime?.text = tanggal

        // Warna badge & dot
        when {
            s.contains("selesai") || s.contains("aktif") || s.contains("terpasang") -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_selesai)
                tvStatusBadge?.setTextColor(Color.parseColor("#16A34A"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#16A34A"))
            }
            s.contains("batal") || s.contains("tolak") -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvStatusBadge?.setTextColor(Color.parseColor("#DC2626"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DC2626"))
            }
            s.contains("proses") || s.contains("pengerjaan") || s.contains("menuju") -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvStatusBadge?.setTextColor(Color.parseColor("#EA580C"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EA580C"))
            }
            else -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_status)
                tvStatusBadge?.setTextColor(Color.parseColor("#0D5CE5"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#0D5CE5"))
            }
        }

        // Ikon & Judul WiFi
        ivActivityIcon?.setImageResource(R.drawable.ic_wifi)
        ivActivityIcon?.imageTintList = ColorStateList.valueOf(getColor(R.color.primary_blue))
        frameActivityIcon?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))

        val paket = order.paketWifi.ifBlank { "Paket WiFi" }
        tvActivityTitle?.text = "Instalasi WiFi — $paket"
        tvActivitySubtitle?.text = if (order.alamat.isNotBlank()) "Lokasi: ${order.alamat}" else "Teknisi: Andi Teknisi"

        // Progress Bar & Labels
        progressBar?.progress = progress
        tvProgressEstimate?.text = "Status: $displayStatus"
        tvProgressStage?.text = "$progress%"
        tvBtnLacak?.text = "Lihat Status WiFi"
    }

    // NOTE: Menghubungkan data aktivitas servis komputer asli ke tampilan kartu beranda
    private fun bindServisActivity(servis: ServisController.ServisKomputer) {
        activeServis = servis
        activeWifiOrder = null

        val layoutStatusBadge = findViewById<LinearLayout>(R.id.layoutStatusBadge)
        val viewStatusDot = findViewById<View>(R.id.viewStatusDot)
        val tvStatusBadge = findViewById<TextView>(R.id.tvStatusBadge)
        val tvActivityTime = findViewById<TextView>(R.id.tvActivityTime)
        val frameActivityIcon = findViewById<FrameLayout>(R.id.frameActivityIcon)
        val ivActivityIcon = findViewById<ImageView>(R.id.ivActivityIcon)
        val tvActivityTitle = findViewById<TextView>(R.id.tvActivityTitle)
        val tvActivitySubtitle = findViewById<TextView>(R.id.tvActivitySubtitle)
        val progressBar = findViewById<ProgressBar>(R.id.progressBarStatus)
        val tvProgressEstimate = findViewById<TextView>(R.id.tvProgressEstimate)
        val tvProgressStage = findViewById<TextView>(R.id.tvProgressStage)
        val tvBtnLacak = findViewById<TextView>(R.id.tvBtnLacak)

        val displayStatus = servis.getDisplayStatus()
        val s = displayStatus.lowercase()

        // Mapping progress
        val progress = when {
            s.contains("selesai") || s.contains("completed") -> 100
            s.contains("batal") -> 0
            s.contains("persetujuan") -> 85
            s.contains("sedang diperbaiki") || s.contains("dikerjakan") || s.contains("proses") -> 75
            s.contains("menuju") -> 60
            s.contains("ditugaskan") -> 45
            s.contains("diterima") || s.contains("pemeriksaan") -> 30
            s.contains("tiket diterima") || s.contains("menunggu konfirmasi") -> 15
            else -> 30
        }

        // Teks Badge & Tanggal
        tvStatusBadge?.text = displayStatus
        tvActivityTime?.text = servis.tanggalDibuat.ifBlank { "-" }

        // Warna badge & dot
        when {
            servis.isSelesai() -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_selesai)
                tvStatusBadge?.setTextColor(Color.parseColor("#16A34A"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#16A34A"))
            }
            s.contains("batal") -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvStatusBadge?.setTextColor(Color.parseColor("#DC2626"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DC2626"))
            }
            s.contains("proses") || s.contains("perbaikan") || s.contains("dikerjakan") || s.contains("menuju") -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvStatusBadge?.setTextColor(Color.parseColor("#EA580C"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EA580C"))
            }
            else -> {
                layoutStatusBadge?.setBackgroundResource(R.drawable.bg_badge_status)
                tvStatusBadge?.setTextColor(Color.parseColor("#0D5CE5"))
                viewStatusDot?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#0D5CE5"))
            }
        }

        // Ikon & Judul Servis
        ivActivityIcon?.setImageResource(R.drawable.ic_computer)
        ivActivityIcon?.imageTintList = ColorStateList.valueOf(getColor(R.color.primary_blue))
        frameActivityIcon?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))

        val perangkat = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel.ifBlank { "Komputer/Laptop" }
        tvActivityTitle?.text = "Servis — $perangkat"

        val keluhan = if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan.ifBlank { "-" }
        tvActivitySubtitle?.text = "Keluhan: $keluhan"

        // Progress Bar & Labels
        progressBar?.progress = progress
        tvProgressEstimate?.text = "Status: $displayStatus"
        tvProgressStage?.text = "$progress%"
        tvBtnLacak?.text = "Lacak Status"
    }

    private fun setupClickListeners() {
        // Notification & Profile Buttons
        findViewById<FrameLayout>(R.id.btnGreetingNotification)?.setOnClickListener {
            startActivity(Intent(this, NotifikasiActivity::class.java))
        }
        findViewById<FrameLayout>(R.id.btnTopProfile)?.setOnClickListener {
            startActivity(Intent(this, ProfilActivity::class.java))
            applyTransition(0, 0)
            finish()
        }

        // Fitur Pencarian Lengkap & Realtime
        setupSearch()

        // Promo Banner & Service Komputer
        val openService = {
            startActivity(Intent(this, ServiceKomputerActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.btnOrderPromo)?.setOnClickListener { openService() }

        // Layanan 4 Cards
        val cardService = findViewById<MaterialCardView>(R.id.cardServiceKomputer)
        cardService?.setOnClickListener { openService() }
        cardService?.getChildAt(0)?.setOnClickListener { openService() }
        findViewById<MaterialCardView>(R.id.cardWifiInternet)?.setOnClickListener {
            startActivity(Intent(this, InternetWifiActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardTagihanWifi)?.setOnClickListener {
            startActivity(Intent(this, TagihanWifiActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardCekBantuan)?.setOnClickListener {
            startActivity(Intent(this, CekBantuanActivity::class.java))
        }

        // Aktivitas Terbaru -> Navigasi ke StatusActivity atau Tracker
        findViewById<TextView>(R.id.tvLihatSemua)?.setOnClickListener {
            startActivity(Intent(this, StatusActivity::class.java))
            applyTransition(0, 0)
            finish()
        }

        // Tombol Lacak Status
        findViewById<LinearLayout>(R.id.btnLacakStatus)?.setOnClickListener {
            val servis = activeServis
            if (servis != null) {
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
            } else {
                startActivity(Intent(this, StatusActivity::class.java))
                applyTransition(0, 0)
                finish()
            }
        }

        // Klik kartu aktivitas langsung membuka detail / status
        findViewById<MaterialCardView>(R.id.cardAktivitas)?.setOnClickListener {
            findViewById<LinearLayout>(R.id.btnLacakStatus)?.performClick()
        }

        // Tombol Chat / Hubungi Teknisi
        findViewById<FrameLayout>(R.id.btnCallTeknisi)?.setOnClickListener {
            val intent = Intent(this, ChatActivity::class.java).apply {
                putExtra("EXTRA_TITLE", "Andi Teknisi")
                putExtra("EXTRA_SUBTITLE", "Online · Siap Membantu")
                putExtra("EXTRA_IS_ONLINE", true)
            }
            startActivity(intent)
            applyTransition(0, 0)
            finish()
        }
    }

    private fun applyTransition(enterAnim: Int, exitAnim: Int, isClose: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val type = if (isClose) OVERRIDE_TRANSITION_CLOSE else OVERRIDE_TRANSITION_OPEN
            overrideActivityTransition(type, enterAnim, exitAnim)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(enterAnim, exitAnim)
        }
    }

    // NOTE: Menangani fitur pencarian layanan secara realtime pada halaman Beranda
    private fun setupSearch() {
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val btnClear = findViewById<ImageView>(R.id.btnClearSearch)
        val btnFilter = findViewById<FrameLayout>(R.id.btnFilter)
        val btnReset = findViewById<TextView>(R.id.btnResetSearch)

        etSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                btnClear?.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filterServices(query)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClear?.setOnClickListener {
            etSearch?.setText("")
            etSearch?.clearFocus()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(etSearch?.windowToken, 0)
        }

        btnReset?.setOnClickListener {
            etSearch?.setText("")
        }

        btnFilter?.setOnClickListener {
            showFilterDialog(etSearch)
        }

        val initialQuery = intent.getStringExtra("EXTRA_SEARCH_QUERY")
        if (!initialQuery.isNullOrBlank()) {
            etSearch?.setText(initialQuery)
        }

        etSearch?.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = etSearch.text.toString().trim()
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(etSearch.windowToken, 0)
                handleDirectSearchAction(q)
                true
            } else false
        }
    }

    // NOTE: Menyaring tampilan layanan di Beranda berdasarkan kata kunci pencarian
    private fun filterServices(query: String) {
        val cardPromo = findViewById<FrameLayout>(R.id.cardPromo)
        val row1 = findViewById<LinearLayout>(R.id.rowLayanan1)
        val row2 = findViewById<LinearLayout>(R.id.rowLayanan2)
        val cardService = findViewById<MaterialCardView>(R.id.cardServiceKomputer)
        val cardWifi = findViewById<MaterialCardView>(R.id.cardWifiInternet)
        val cardTagihan = findViewById<MaterialCardView>(R.id.cardTagihanWifi)
        val cardBantuan = findViewById<MaterialCardView>(R.id.cardCekBantuan)
        val headerAktivitas = findViewById<LinearLayout>(R.id.headerAktivitasTerbaru)
        val cardAktivitas = findViewById<MaterialCardView>(R.id.cardAktivitas)
        val layoutEmptyAktivitas = findViewById<MaterialCardView>(R.id.layoutEmptyAktivitas)
        val layoutEmptySearch = findViewById<LinearLayout>(R.id.layoutEmptySearch)
        val tvEmptyDesc = findViewById<TextView>(R.id.tvEmptySearchDesc)

        if (query.isEmpty()) {
            cardPromo?.visibility = View.VISIBLE
            row1?.visibility = View.VISIBLE
            cardService?.visibility = View.VISIBLE
            cardWifi?.visibility = View.VISIBLE
            row2?.visibility = View.VISIBLE
            cardTagihan?.visibility = View.VISIBLE
            cardBantuan?.visibility = View.VISIBLE
            headerAktivitas?.visibility = View.VISIBLE
            layoutEmptySearch?.visibility = View.GONE
            updateLatestActivity()
            return
        }

        val q = query.lowercase()

        val matchServis = listOf("servis", "service", "komputer", "laptop", "pc", "hardware", "perbaikan", "rusak", "cpu", "ram", "layar", "keyboard", "pasta", "install")
            .any { it.contains(q) || q.contains(it) }

        val matchWifi = listOf("wifi", "internet", "pasang", "baru", "paket", "fiber", "jaringan", "speed", "mbps", "router", "modem")
            .any { it.contains(q) || q.contains(it) }

        val matchTagihan = listOf("tagihan", "bayar", "pembayaran", "iuran", "billing", "invoice", "rekening", "lunas")
            .any { it.contains(q) || q.contains(it) }

        val matchBantuan = listOf("bantuan", "help", "cs", "cek", "diagnosis", "mandiri", "solusi", "dukungan", "keluhan", "panduan")
            .any { it.contains(q) || q.contains(it) }

        val matchPromo = listOf("promo", "diskon", "spesial", "antar jemput", "gratis")
            .any { it.contains(q) || q.contains(it) }

        val matchStatus = listOf("status", "lacak", "pesanan", "riwayat", "progres")
            .any { it.contains(q) || q.contains(it) }

        val matchChat = listOf("chat", "teknisi", "andi", "pesan")
            .any { it.contains(q) || q.contains(it) }

        cardService?.visibility = if (matchServis) View.VISIBLE else View.GONE
        cardWifi?.visibility = if (matchWifi) View.VISIBLE else View.GONE
        row1?.visibility = if (matchServis || matchWifi) View.VISIBLE else View.GONE

        cardTagihan?.visibility = if (matchTagihan) View.VISIBLE else View.GONE
        cardBantuan?.visibility = if (matchBantuan) View.VISIBLE else View.GONE
        row2?.visibility = if (matchTagihan || matchBantuan) View.VISIBLE else View.GONE

        cardPromo?.visibility = if (matchPromo || matchServis) View.VISIBLE else View.GONE

        val hasAnyServiceMatch = matchServis || matchWifi || matchTagihan || matchBantuan || matchPromo || matchStatus || matchChat

        if (hasAnyServiceMatch) {
            layoutEmptySearch?.visibility = View.GONE
            headerAktivitas?.visibility = if (matchStatus || matchWifi || matchServis) View.VISIBLE else View.GONE
            if (!matchStatus && !matchWifi && !matchServis) {
                cardAktivitas?.visibility = View.GONE
                layoutEmptyAktivitas?.visibility = View.GONE
            }
        } else {
            layoutEmptySearch?.visibility = View.VISIBLE
            tvEmptyDesc?.text = "Tidak ada layanan yang cocok dengan \"$query\"."
            headerAktivitas?.visibility = View.GONE
            cardAktivitas?.visibility = View.GONE
            layoutEmptyAktivitas?.visibility = View.GONE
        }
    }

    // NOTE: Membuka halaman layanan secara langsung jika pencarian tepat mengarah ke suatu fitur
    private fun handleDirectSearchAction(query: String) {
        val q = query.lowercase()
        when {
            listOf("servis", "service", "komputer", "laptop", "pc", "perbaikan", "hardware").any { q.contains(it) } -> {
                startActivity(Intent(this, ServiceKomputerActivity::class.java))
            }
            listOf("wifi", "internet", "pasang", "paket", "fiber").any { q.contains(it) } -> {
                startActivity(Intent(this, InternetWifiActivity::class.java))
            }
            listOf("tagihan", "bayar", "iuran", "billing").any { q.contains(it) } -> {
                startActivity(Intent(this, TagihanWifiActivity::class.java))
            }
            listOf("bantuan", "help", "cs", "diagnosis").any { q.contains(it) } -> {
                startActivity(Intent(this, CekBantuanActivity::class.java))
            }
            listOf("chat", "teknisi", "andi", "pesan").any { q.contains(it) } -> {
                startActivity(Intent(this, DaftarChatActivity::class.java))
            }
            listOf("status", "lacak", "pesanan", "riwayat").any { q.contains(it) } -> {
                startActivity(Intent(this, StatusActivity::class.java))
            }
        }
    }

    // NOTE: Menampilkan dialog filter kategori layanan untuk mempercepat pencarian
    private fun showFilterDialog(etSearch: EditText?) {
        val options = arrayOf(
            "Semua Layanan",
            "Service Komputer",
            "WiFi Internet",
            "Tagihan WiFi",
            "Cek & Bantuan"
        )
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Pilih Filter Layanan")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> etSearch?.setText("")
                    1 -> etSearch?.setText("Service Komputer")
                    2 -> etSearch?.setText("WiFi Internet")
                    3 -> etSearch?.setText("Tagihan WiFi")
                    4 -> etSearch?.setText("Cek & Bantuan")
                }
                dialog.dismiss()
            }
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        val currentUserId = SessionManager.userId
        if (currentUserId.isNotBlank()) {
            wifiController.removeListener("status_wifi_$currentUserId")
            servisController.removeListener("status_servis_$currentUserId")
        }
        notifikasiController.removeAllListeners()
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
