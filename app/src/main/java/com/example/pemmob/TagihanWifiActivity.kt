package com.example.pemmob

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.NumberFormat
import java.util.Locale

class TagihanWifiActivity : BaseActivity() {

    override fun activeNavTab() = 1 // Tab Status

    private val wifiController = WifiController()

    private var activeServicesList: List<WifiController.WifiOrder> = emptyList()
    private var allInvoicesList: List<WifiController.TagihanWifi> = emptyList()
    private var selectedServiceIndex = 0

    // Views
    private lateinit var layoutLoadingTagihan: LinearLayout
    private lateinit var layoutKontenTagihan: LinearLayout
    private lateinit var layoutEmptyState: MaterialCardView
    private lateinit var cardServiceSelector: MaterialCardView
    private lateinit var spinnerLayananWifi: Spinner

    // Info Langganan Views
    private lateinit var tvNamaPaketLayanan: TextView
    private lateinit var tvTarifBulananLayanan: TextView
    private lateinit var tvKecepatanLayanan: TextView
    private lateinit var tvTanggalPemasanganLayanan: TextView
    private lateinit var badgeStatusLayanan: TextView

    // Tagihan Utama Views
    private lateinit var tvNomorTagihan: TextView
    private lateinit var badgeStatusPembayaran: LinearLayout
    private lateinit var dotStatusPembayaran: View
    private lateinit var tvStatusPembayaran: TextView
    private lateinit var tvPeriodeTagihan: TextView
    private lateinit var tvTanggalTerbit: TextView
    private lateinit var tvNominalBesar: TextView
    private lateinit var ivIconTempo: ImageView
    private lateinit var tvJatuhTempo: TextView
    private lateinit var tvSisaHari: TextView
    private lateinit var tvRincianPaketNama: TextView
    private lateinit var tvRincianPaketHarga: TextView
    private lateinit var btnBayarSekarang: MaterialButton

    // Riwayat Views
    private lateinit var layoutDaftarRiwayat: LinearLayout
    private lateinit var tvEmptyRiwayat: TextView

    // Empty State Views
    private lateinit var tvEmptyTitle: TextView
    private lateinit var tvEmptyMessage: TextView
    private lateinit var btnEmptyAction: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tagihan_wifi)
        setupBaseUI(R.id.rootCoordinator)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootCoordinator)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        initViews()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        listenTagihanData()
    }

    override fun onDestroy() {
        super.onDestroy()
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        wifiController.removeListener("tagihan_realtime_$currentUserId")
    }

    private fun initViews() {
        layoutLoadingTagihan = findViewById(R.id.layoutLoadingTagihan)
        layoutKontenTagihan = findViewById(R.id.layoutKontenTagihan)
        layoutEmptyState = findViewById(R.id.layoutEmptyState)
        cardServiceSelector = findViewById(R.id.cardServiceSelector)
        spinnerLayananWifi = findViewById(R.id.spinnerLayananWifi)

        tvNamaPaketLayanan = findViewById(R.id.tvNamaPaketLayanan)
        tvTarifBulananLayanan = findViewById(R.id.tvTarifBulananLayanan)
        tvKecepatanLayanan = findViewById(R.id.tvKecepatanLayanan)
        tvTanggalPemasanganLayanan = findViewById(R.id.tvTanggalPemasanganLayanan)
        badgeStatusLayanan = findViewById(R.id.badgeStatusLayanan)

        tvNomorTagihan = findViewById(R.id.tvNomorTagihan)
        badgeStatusPembayaran = findViewById(R.id.badgeStatusPembayaran)
        dotStatusPembayaran = findViewById(R.id.dotStatusPembayaran)
        tvStatusPembayaran = findViewById(R.id.tvStatusPembayaran)
        tvPeriodeTagihan = findViewById(R.id.tvPeriodeTagihan)
        tvTanggalTerbit = findViewById(R.id.tvTanggalTerbit)
        tvNominalBesar = findViewById(R.id.tvNominalBesar)
        ivIconTempo = findViewById(R.id.ivIconTempo)
        tvJatuhTempo = findViewById(R.id.tvJatuhTempo)
        tvSisaHari = findViewById(R.id.tvSisaHari)
        tvRincianPaketNama = findViewById(R.id.tvRincianPaketNama)
        tvRincianPaketHarga = findViewById(R.id.tvRincianPaketHarga)
        btnBayarSekarang = findViewById(R.id.btnBayarSekarang)

        layoutDaftarRiwayat = findViewById(R.id.layoutDaftarRiwayat)
        tvEmptyRiwayat = findViewById(R.id.tvEmptyRiwayat)

        tvEmptyTitle = findViewById(R.id.tvEmptyTitle)
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage)
        btnEmptyAction = findViewById(R.id.btnEmptyAction)
    }

    private fun setupListeners() {
        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.btnNotifStatus)?.setOnClickListener {
            startActivity(Intent(this, NotifikasiActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.btnUnduhRekap)?.setOnClickListener {
            if (activeServicesList.isEmpty()) {
                Toast.makeText(this, "Tidak ada data tagihan untuk diunduh.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Mengunduh rekap riwayat tagihan & pembayaran...", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun listenTagihanData() {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        setLoading(true)

        wifiController.listenTagihanRealtime(
            userId = currentUserId,
            onUpdate = { activeServices, allInvoices, hasPending, pendingStatus ->
                setLoading(false)
                activeServicesList = activeServices
                allInvoicesList = allInvoices

                if (activeServices.isEmpty()) {
                    showEmptyState(hasPending, pendingStatus)
                } else {
                    showActiveBillsState(activeServices, allInvoices)
                }
            },
            onError = { error ->
                setLoading(false)
                Toast.makeText(this, "Gagal memuat data tagihan: ${error.message}", Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun loadTagihanData() {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        setLoading(true)

        wifiController.syncAndGetTagihan(
            userId = currentUserId,
            onSuccess = { activeServices, allInvoices, hasPending, pendingStatus ->
                setLoading(false)
                activeServicesList = activeServices
                allInvoicesList = allInvoices

                if (activeServices.isEmpty()) {
                    showEmptyState(hasPending, pendingStatus)
                } else {
                    showActiveBillsState(activeServices, allInvoices)
                }
            },
            onFailure = { error ->
                setLoading(false)
                Toast.makeText(this, "Gagal memuat data tagihan: ${error.message}", Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun showEmptyState(hasPending: Boolean, pendingStatus: String) {
        layoutKontenTagihan.visibility = View.GONE
        cardServiceSelector.visibility = View.GONE
        layoutEmptyState.visibility = View.VISIBLE

        if (hasPending) {
            tvEmptyTitle.text = "Pemasangan WiFi Sedang Berlangsung"
            val displayStatus = if (pendingStatus.isNotBlank()) pendingStatus else "Menunggu Konfirmasi"
            tvEmptyMessage.text = "Pesanan WiFi Anda saat ini masih dalam proses ($displayStatus). Tagihan resmi hanya akan diterbitkan setelah pemasangan selesai dan layanan aktif."
            btnEmptyAction.text = "Cek Status Layanan"
            btnEmptyAction.setOnClickListener {
                startActivity(Intent(this, StatusActivity::class.java))
            }
        } else {
            tvEmptyTitle.text = "Belum Ada Tagihan WiFi"
            tvEmptyMessage.text = "Anda belum memiliki layanan WiFi aktif. Tagihan hanya akan diterbitkan setelah Anda melakukan pemasangan WiFi baru dan layanan dinyatakan aktif."
            btnEmptyAction.text = "Pasang WiFi Baru"
            btnEmptyAction.setOnClickListener {
                startActivity(Intent(this, PasangBaruWifiActivity::class.java))
            }
        }
    }

    private fun showActiveBillsState(
        activeServices: List<WifiController.WifiOrder>,
        allInvoices: List<WifiController.TagihanWifi>
    ) {
        layoutEmptyState.visibility = View.GONE
        layoutKontenTagihan.visibility = View.VISIBLE

        if (activeServices.size > 1) {
            cardServiceSelector.visibility = View.VISIBLE
            val serviceLabels = activeServices.mapIndexed { idx, s ->
                val addr = if (s.alamat.isNotBlank()) s.alamat.take(24) + "..." else "Bengkalis"
                "${idx + 1}. ${s.paketWifi} ($addr)"
            }
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, serviceLabels)
            spinnerLayananWifi.adapter = adapter
            spinnerLayananWifi.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedServiceIndex = position
                    bindServiceAndInvoices(activeServices[position], allInvoices)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
            bindServiceAndInvoices(activeServices[selectedServiceIndex.coerceIn(0, activeServices.size - 1)], allInvoices)
        } else {
            cardServiceSelector.visibility = View.GONE
            selectedServiceIndex = 0
            bindServiceAndInvoices(activeServices[0], allInvoices)
        }
    }

    private fun bindServiceAndInvoices(
        service: WifiController.WifiOrder,
        allInvoices: List<WifiController.TagihanWifi>
    ) {
        // 1. Informasi Langganan
        tvNamaPaketLayanan.text = service.paketWifi
        val speed = if (service.kecepatan.isNotBlank()) service.kecepatan else wifiController.getSpeed(service.paketWifi)
        tvKecepatanLayanan.text = speed
        val price = if (service.totalTagihan > 0) service.totalTagihan else wifiController.calculatePrice(service.paketWifi)
        tvTarifBulananLayanan.text = "Rp ${formatRupiah(price)} /bulan"

        val tglPasang = if (service.tanggalSelesai.isNotBlank()) {
            service.tanggalSelesai
        } else if (service.tanggalPemasangan.isNotBlank()) {
            service.tanggalPemasangan
        } else if (service.waktuDaftar > 0) {
            wifiController.formatTanggalIndo(service.waktuDaftar)
        } else {
            "24 November 2026"
        }
        tvTanggalPemasanganLayanan.text = "Pemasangan: $tglPasang"
        badgeStatusLayanan.text = "LAYANAN AKTIF"

        // 2. Filter tagihan untuk layanan ini
        val serviceInvoices = allInvoices.filter { it.wifiServiceId == service.idOrder }
        val activeInvoice = serviceInvoices.firstOrNull { it.paymentStatus != "LUNAS" } ?: serviceInvoices.firstOrNull()

        if (activeInvoice != null) {
            bindActiveInvoice(service, activeInvoice)
        }

        // 3. Riwayat tagihan sebelumnya
        val historyInvoices = if (activeInvoice != null) {
            serviceInvoices.filter { it.invoiceId != activeInvoice.invoiceId }
        } else {
            emptyList()
        }
        bindInvoiceHistory(historyInvoices)
    }

    private fun bindActiveInvoice(
        service: WifiController.WifiOrder,
        invoice: WifiController.TagihanWifi
    ) {
        tvNomorTagihan.text = invoice.invoiceId
        tvPeriodeTagihan.text = "${invoice.billingPeriodStart} - ${invoice.billingPeriodEnd}"
        tvTanggalTerbit.text = invoice.issueDate
        tvNominalBesar.text = "Rp ${formatRupiah(invoice.amount)}"
        tvJatuhTempo.text = "Jatuh tempo: ${invoice.dueDate}"
        tvRincianPaketNama.text = "${invoice.packageName} (${invoice.kecepatan})"
        tvRincianPaketHarga.text = "Rp ${formatRupiah(invoice.amount)}"

        val status = invoice.paymentStatus.trim().uppercase()
        val openPayment = {
            if (status != "LUNAS") {
                val intent = Intent(this, BayarWifiActivity::class.java).apply {
                    putExtra("EXTRA_INVOICE_ID", invoice.invoiceId)
                    putExtra("EXTRA_ID_ORDER", service.idOrder)
                    putExtra("EXTRA_ID_TAGIHAN", invoice.invoiceId)
                    putExtra("EXTRA_NAMA", service.namaPelanggan.ifBlank { SessionManager.userName })
                    putExtra("EXTRA_PERIODE", "${invoice.billingPeriodStart} - ${invoice.billingPeriodEnd}")
                    putExtra("EXTRA_TOTAL", "Rp ${formatRupiah(invoice.amount)}")
                    putExtra("EXTRA_AMOUNT", invoice.amount)
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, "Tagihan periode ini sudah lunas.", Toast.LENGTH_SHORT).show()
            }
        }

        when (status) {
            "LUNAS" -> {
                tvStatusPembayaran.text = "LUNAS"
                tvStatusPembayaran.setTextColor(Color.parseColor("#059669"))
                badgeStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                dotStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#22C55E"))

                val paidDateText = if (invoice.paidAt > 0) wifiController.formatTanggalSingkat(invoice.paidAt) else invoice.dueDate
                tvJatuhTempo.text = "Pembayaran lunas: $paidDateText"
                tvJatuhTempo.setTextColor(Color.parseColor("#059669"))
                ivIconTempo.setColorFilter(Color.parseColor("#059669"))

                tvSisaHari.text = "Lunas Tepat Waktu"
                tvSisaHari.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                tvSisaHari.setTextColor(Color.parseColor("#059669"))

                btnBayarSekarang.text = "Tagihan Sudah Lunas"
                btnBayarSekarang.isEnabled = false
                btnBayarSekarang.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
                btnBayarSekarang.setTextColor(Color.parseColor("#94A3B8"))
                btnBayarSekarang.icon = null
            }

            "TERLAMBAT" -> {
                tvStatusPembayaran.text = "TERLAMBAT"
                tvStatusPembayaran.setTextColor(Color.parseColor("#DC2626"))
                badgeStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                dotStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EF4444"))

                tvJatuhTempo.setTextColor(Color.parseColor("#DC2626"))
                ivIconTempo.setColorFilter(Color.parseColor("#DC2626"))

                tvSisaHari.text = "Melewati Jatuh Tempo"
                tvSisaHari.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                tvSisaHari.setTextColor(Color.parseColor("#DC2626"))

                btnBayarSekarang.text = "Bayar Sekarang (Terlambat)"
                btnBayarSekarang.isEnabled = true
                btnBayarSekarang.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.primary_blue))
                btnBayarSekarang.setTextColor(Color.WHITE)
                btnBayarSekarang.icon = ContextCompat.getDrawable(this, R.drawable.ic_arrow_right)
                btnBayarSekarang.setOnClickListener { openPayment() }
            }

            "MENUNGGU VERIFIKASI", "MENUNGGU PEMBAYARAN" -> {
                tvStatusPembayaran.text = status
                tvStatusPembayaran.setTextColor(Color.parseColor("#1D4ED8"))
                badgeStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DBEAFE"))
                dotStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3B82F6"))

                tvSisaHari.text = "Menunggu Verifikasi"
                tvSisaHari.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DBEAFE"))
                tvSisaHari.setTextColor(Color.parseColor("#1D4ED8"))

                btnBayarSekarang.text = "Menunggu Verifikasi"
                btnBayarSekarang.isEnabled = false
                btnBayarSekarang.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DBEAFE"))
                btnBayarSekarang.setTextColor(Color.parseColor("#1D4ED8"))
            }

            else -> { // "BELUM BAYAR"
                tvStatusPembayaran.text = "BELUM BAYAR"
                tvStatusPembayaran.setTextColor(Color.parseColor("#B45309"))
                badgeStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF3C7"))
                dotStatusPembayaran.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F59E0B"))

                tvJatuhTempo.setTextColor(Color.parseColor("#B45309"))
                ivIconTempo.setColorFilter(Color.parseColor("#D97706"))

                val daysLeft = calculateDaysRemaining(invoice.dueDateTimestamp)
                tvSisaHari.text = if (daysLeft > 0) "Sisa $daysLeft Hari" else "Jatuh Tempo Hari Ini"
                tvSisaHari.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF3C7"))
                tvSisaHari.setTextColor(Color.parseColor("#B45309"))

                btnBayarSekarang.text = "Bayar Sekarang"
                btnBayarSekarang.isEnabled = true
                btnBayarSekarang.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.primary_blue))
                btnBayarSekarang.setTextColor(Color.WHITE)
                btnBayarSekarang.icon = ContextCompat.getDrawable(this, R.drawable.ic_arrow_right)
                btnBayarSekarang.setOnClickListener { openPayment() }
            }
        }

        findViewById<View>(R.id.btnQuickQris)?.setOnClickListener { openPayment() }
        findViewById<View>(R.id.btnQuickVa)?.setOnClickListener { openPayment() }
        findViewById<View>(R.id.btnQuickWallet)?.setOnClickListener { openPayment() }
    }

    private fun bindInvoiceHistory(historyList: List<WifiController.TagihanWifi>) {
        layoutDaftarRiwayat.removeAllViews()

        if (historyList.isEmpty()) {
            tvEmptyRiwayat.visibility = View.VISIBLE
            return
        }

        tvEmptyRiwayat.visibility = View.GONE
        val inflater = LayoutInflater.from(this)

        for (item in historyList) {
            val itemView = inflater.inflate(R.layout.item_riwayat_tagihan, layoutDaftarRiwayat, false)

            val tvInvoiceId = itemView.findViewById<TextView>(R.id.tvRiwayatInvoiceId)
            val tvBadgeStatus = itemView.findViewById<TextView>(R.id.tvRiwayatBadgeStatus)
            val tvPeriode = itemView.findViewById<TextView>(R.id.tvRiwayatPeriode)
            val tvTanggalBayar = itemView.findViewById<TextView>(R.id.tvRiwayatTanggalBayar)
            val tvNominal = itemView.findViewById<TextView>(R.id.tvRiwayatNominal)

            tvInvoiceId.text = item.invoiceId
            tvPeriode.text = "Periode: ${item.billingPeriodStart} - ${item.billingPeriodEnd}"
            tvNominal.text = "Rp ${formatRupiah(item.amount)}"

            val st = item.paymentStatus.trim().uppercase()
            when (st) {
                "LUNAS" -> {
                    tvBadgeStatus.text = "Lunas"
                    tvBadgeStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                    tvBadgeStatus.setTextColor(Color.parseColor("#059669"))
                    val paidDate = if (item.paidAt > 0) wifiController.formatTanggalSingkat(item.paidAt) else item.dueDate
                    tvTanggalBayar.text = "Dibayar: $paidDate"
                }
                "TERLAMBAT" -> {
                    tvBadgeStatus.text = "Terlambat"
                    tvBadgeStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                    tvBadgeStatus.setTextColor(Color.parseColor("#DC2626"))
                    tvTanggalBayar.text = "Jatuh tempo: ${item.dueDate}"
                }
                else -> {
                    tvBadgeStatus.text = "Belum Bayar"
                    tvBadgeStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF3C7"))
                    tvBadgeStatus.setTextColor(Color.parseColor("#B45309"))
                    tvTanggalBayar.text = "Jatuh tempo: ${item.dueDate}"
                }
            }

            itemView.setOnClickListener {
                Toast.makeText(
                    this,
                    "Tagihan ${item.invoiceId}: ${item.packageName} — $st (Rp ${formatRupiah(item.amount)})",
                    Toast.LENGTH_SHORT
                ).show()
            }

            layoutDaftarRiwayat.addView(itemView)
        }
    }

    private fun calculateDaysRemaining(dueTimestamp: Long): Long {
        val diff = dueTimestamp - System.currentTimeMillis()
        return if (diff > 0) diff / (24 * 60 * 60 * 1000L) else 0L
    }

    private fun formatRupiah(amount: Int): String {
        return NumberFormat.getNumberInstance(Locale("id", "ID")).format(amount)
    }

    private fun setLoading(isLoading: Boolean) {
        layoutLoadingTagihan.visibility = if (isLoading) View.VISIBLE else View.GONE
        if (isLoading) {
            layoutKontenTagihan.visibility = View.GONE
            layoutEmptyState.visibility = View.GONE
        }
    }
}
