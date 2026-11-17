package com.example.pemmob

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.SessionManager
import com.google.android.material.card.MaterialCardView

class StatusActivity : BaseActivity() {

    override fun activeNavTab() = 1

    private val servisController = ServisController()
    private var activeServis: ServisController.ServisKomputer? = null
    private var historyServis: ServisController.ServisKomputer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_status)
        setupBaseUI(R.id.rootCoordinator)
        setupClickListeners()
        loadStatusData()
    }

    // NOTE: Mengambil data status servis aktif dan riwayat perbaikan secara realtime dari Firebase melalui ServisController
    private fun loadStatusData() {
        servisController.getServisAktifRealtime(
            onUpdate = { servis ->
                activeServis = servis
                val cardActive = findViewById<MaterialCardView>(R.id.cardActive1)
                val parentLayout = cardActive?.parent as? ViewGroup
                val cardIndex = parentLayout?.indexOfChild(cardActive) ?: -1
                val tvHeaderPesananAktif = if (cardIndex > 0) parentLayout?.getChildAt(cardIndex - 1) as? TextView else null

                if (servis != null && !servis.isSelesai()) {
                    // Pesanan aktif ada dan belum selesai -> Tampilkan kartu aktif
                    tvHeaderPesananAktif?.visibility = View.VISIBLE
                    cardActive?.visibility = View.VISIBLE
                    bindActiveOrder(servis)
                } else {
                    // Jika pesanan sudah Selesai (atau tidak ada), sembunyikan dari Pesanan Aktif
                    tvHeaderPesananAktif?.visibility = View.GONE
                    cardActive?.visibility = View.GONE
                }
            },
            onError = { error ->
                // Jika offline atau error, data default mockup tetap tampil aman
            }
        )

        servisController.getRiwayatServisRealtime(
            onUpdate = { list ->
                val selesai = list.firstOrNull()
                val cardHistory2 = findViewById<MaterialCardView>(R.id.cardHistory2)
                if (selesai != null) {
                    historyServis = selesai
                    cardHistory2?.visibility = View.VISIBLE
                    bindHistoryOrder(selesai)
                }
            },
            onError = { error ->
                // Jika offline, data mockup tetap tampil aman
            }
        )
    }

    // NOTE: Menampilkan data tiket aktif ke dalam komponen kartu pesanan aktif (cardActive1)
    private fun bindActiveOrder(servis: ServisController.ServisKomputer) {
        val cardActive = findViewById<MaterialCardView>(R.id.cardActive1) ?: return
        val rootContainer = cardActive.getChildAt(0) as? ViewGroup ?: return

        // Row 0: ID Tiket & Status Badge
        val rowHeader = rootContainer.getChildAt(0) as? ViewGroup
        val tvTiketId = rowHeader?.getChildAt(0) as? TextView
        val tvBadge = rowHeader?.getChildAt(1) as? TextView

        // Row 1: Informasi Perangkat & Kendala
        val rowDevice = rootContainer.getChildAt(1) as? ViewGroup
        val textContainer = rowDevice?.getChildAt(1) as? ViewGroup
        val tvPerangkat = textContainer?.getChildAt(0) as? TextView
        val tvKendala = textContainer?.getChildAt(1) as? TextView

        val displayStatus = servis.getDisplayStatus()
        tvTiketId?.text = servis.idTiket
        tvBadge?.text = displayStatus
        tvPerangkat?.text = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel
        tvKendala?.text = if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan

        // Update warna & background badge sesuai status
        when {
            servis.isSelesai() -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_selesai)
                tvBadge?.setTextColor(Color.parseColor("#16A34A"))
            }
            displayStatus.contains("proses", ignoreCase = true) -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
                tvBadge?.setTextColor(Color.parseColor("#EA580C"))
            }
            else -> {
                tvBadge?.setBackgroundResource(R.drawable.bg_badge_status)
                tvBadge?.setTextColor(Color.parseColor("#0D5CE5"))
            }
        }
    }

    // NOTE: Menampilkan data riwayat perbaikan selesai ke dalam kartu riwayat (cardHistory2)
    private fun bindHistoryOrder(servis: ServisController.ServisKomputer) {
        val cardHistory = findViewById<MaterialCardView>(R.id.cardHistory2) ?: return
        val rootContainer = cardHistory.getChildAt(0) as? ViewGroup ?: return
        val textContainer = rootContainer.getChildAt(1) as? ViewGroup ?: return

        val tvTitle = textContainer.getChildAt(0) as? TextView
        val tvPerangkat = textContainer.getChildAt(1) as? TextView
        val rowDate = textContainer.getChildAt(2) as? ViewGroup
        val tvDate = rowDate?.getChildAt(1) as? TextView
        val tvBadge = rootContainer.getChildAt(2) as? TextView

        val displayStatus = servis.getDisplayStatus()
        tvTitle?.text = "Service Komputer — ${servis.idTiket}"
        tvPerangkat?.text = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel
        tvDate?.text = "${servis.tanggalDibuat} • ${if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan}"
        tvBadge?.text = displayStatus

        if (servis.isSelesai()) {
            tvBadge?.setBackgroundResource(R.drawable.bg_badge_selesai)
            tvBadge?.setTextColor(Color.parseColor("#16A34A"))
        } else {
            tvBadge?.setBackgroundResource(R.drawable.bg_badge_proses)
            tvBadge?.setTextColor(Color.parseColor("#EA580C"))
        }
    }

    private fun setupClickListeners() {
        // Notification
        findViewById<FrameLayout>(R.id.btnNotifStatus)?.setOnClickListener {
            showToast("Notifikasi dibuka")
        }

        // Active Order Actions -> Buka Tracker status tiket aktif dari database
        val openActiveTracker = {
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
                showToast("Tidak ada pesanan aktif saat ini")
            }
        }

        findViewById<MaterialCardView>(R.id.cardActive1)?.setOnClickListener { openActiveTracker() }
        findViewById<LinearLayout>(R.id.btnLacakStatusPage)?.setOnClickListener { openActiveTracker() }

        findViewById<FrameLayout>(R.id.btnCallStatusPage)?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }

        // History Cards
        findViewById<MaterialCardView>(R.id.cardHistory1)?.setOnClickListener {
            showToast("Detail: Instalasi WiFi Baru — 04 Okt 2026 (Selesai)")
        }

        // Ketika riwayat Service Komputer ditekan, buka Tracker sesuai data tiket riwayat dari database
        findViewById<MaterialCardView>(R.id.cardHistory2)?.setOnClickListener {
            val servis = historyServis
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
                showToast("Belum ada riwayat servis komputer")
            }
        }

        findViewById<MaterialCardView>(R.id.cardHistory3)?.setOnClickListener {
            showToast("Detail: Perpanjangan WiFi 30 Hari — 15 Sep 2026 (Diproses)")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        servisController.removeListener("servis_aktif_$currentUserId")
        servisController.removeListener("servis_riwayat_$currentUserId")
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
