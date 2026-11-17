package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.SessionManager
import com.google.android.material.card.MaterialCardView

class MainActivity : BaseActivity() {

    override fun activeNavTab() = 0

    private val servisController = ServisController()
    private var activeServis: ServisController.ServisKomputer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupBaseUI(R.id.rootCoordinator)
        setupClickListeners()
        loadActiveStatus()
    }

    // NOTE: Memuat data status pesanan servis aktif untuk ditampilkan pada kartu 'Aktivitas Terbaru' di beranda
    private fun loadActiveStatus() {
        servisController.getServisAktifRealtime(
            onUpdate = { servis ->
                if (servis != null) {
                    activeServis = servis
                    bindActiveStatus(servis)
                }
            },
            onError = { /* Biarkan data default mockup jika offline */ }
        )
    }

    // NOTE: Menghubungkan data servis aktif dari database ke elemen teks kartu status di halaman utama
    private fun bindActiveStatus(servis: ServisController.ServisKomputer) {
        val btnLacak = findViewById<LinearLayout>(R.id.btnLacakStatus) ?: return
        val cardLayout = btnLacak.parent?.parent as? ViewGroup ?: return

        // Row 0: Badge Status
        val rowStatus = cardLayout.getChildAt(0) as? ViewGroup
        val statusBadgeContainer = rowStatus?.getChildAt(0) as? ViewGroup
        val tvStatusBadge = statusBadgeContainer?.getChildAt(1) as? TextView

        // Row 1: Informasi Perangkat & Kendala
        val rowDevice = cardLayout.getChildAt(1) as? ViewGroup
        val textContainer = rowDevice?.getChildAt(1) as? ViewGroup
        val tvDeviceTitle = textContainer?.getChildAt(0) as? TextView
        val tvKendala = textContainer?.getChildAt(1) as? TextView

        // Progress bar
        val progressBar = findViewById<ProgressBar>(R.id.progressBarStatus)

        val displayStatus = servis.getDisplayStatus()
        tvStatusBadge?.text = displayStatus
        tvDeviceTitle?.text = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel
        tvKendala?.text = "Keluhan: ${if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan}"

        val statusLower = displayStatus.trim().lowercase()
        when {
            statusLower.contains("terima") -> progressBar?.progress = 25
            statusLower.contains("periksa") -> progressBar?.progress = 50
            statusLower.contains("proses") || statusLower.contains("perbaikan") || statusLower.contains("menuju") -> progressBar?.progress = 75
            statusLower.contains("selesai") || statusLower.contains("completed") -> progressBar?.progress = 100
            else -> progressBar?.progress = 66
        }
    }

    private fun setupClickListeners() {
        // Notification & Profile Buttons
        findViewById<FrameLayout>(R.id.btnGreetingNotification)?.setOnClickListener {
            startActivity(Intent(this, NotifikasiActivity::class.java))
        }
        findViewById<FrameLayout>(R.id.btnTopProfile)?.setOnClickListener {
            startActivity(Intent(this, ProfilActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }

        // Search Bar
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch?.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = etSearch.text.toString().trim()
                if (q.isNotEmpty()) showToast("Mencari: $q")
                true
            } else false
        }
        findViewById<FrameLayout>(R.id.btnFilter)?.setOnClickListener {
            showToast("Filter pencarian")
        }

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
            overridePendingTransition(0, 0)
            finish()
        }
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
                overridePendingTransition(0, 0)
                finish()
            }
        }
        findViewById<FrameLayout>(R.id.btnCallTeknisi)?.setOnClickListener {
            val intent = Intent(this, ChatActivity::class.java).apply {
                putExtra("EXTRA_TITLE", "Andi Teknisi")
                putExtra("EXTRA_SUBTITLE", "Online · Menuju lokasi Anda")
                putExtra("EXTRA_IS_ONLINE", true)
            }
            startActivity(intent)
            overridePendingTransition(0, 0)
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        servisController.removeListener("servis_aktif_$currentUserId")
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}