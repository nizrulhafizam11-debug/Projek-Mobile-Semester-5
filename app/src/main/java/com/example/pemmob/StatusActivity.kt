package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import com.google.android.material.card.MaterialCardView

class StatusActivity : BaseActivity() {

    override fun activeNavTab() = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_status)
        setupBaseUI(R.id.rootCoordinator)
        setupClickListeners()
    }

    private fun setupClickListeners() {
        // Notification
        findViewById<FrameLayout>(R.id.btnNotifStatus)?.setOnClickListener {
            showToast("Notifikasi dibuka")
        }

        // Active Order Actions -> Buka Tracker status tiket aktif (#TC-2024-0087)
        val openActiveTracker = {
            val intent = Intent(this, TrackerActivity::class.java).apply {
                putExtra("EXTRA_TIKET_ID", "#TC-2024-0087")
                putExtra("EXTRA_PERANGKAT", "Laptop Asus ROG Strix G15")
                putExtra("EXTRA_KENDALA", "Overheat & Penggantian Thermal Paste")
                putExtra("EXTRA_METODE", "Penjemputan Teknisi")
                putExtra("EXTRA_TANGGAL_DIBUAT", "13 Okt 2026, 09:30 WIB")
                putExtra("EXTRA_STATUS", "Sedang Diperbaiki")
            }
            startActivity(intent)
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

        // Ketika riwayat Service Komputer ditekan, buka Tracker sesuai ID tiket yang sudah selesai
        findViewById<MaterialCardView>(R.id.cardHistory2)?.setOnClickListener {
            val intent = Intent(this, TrackerActivity::class.java).apply {
                putExtra("EXTRA_TIKET_ID", "#TC-2024-0062")
                putExtra("EXTRA_PERANGKAT", "PC Gaming Core i7 RTX 3070")
                putExtra("EXTRA_KENDALA", "Bersihkan Debu & Ganti PSU 650W")
                putExtra("EXTRA_METODE", "Drop In (Antar ke Toko)")
                putExtra("EXTRA_TANGGAL_DIBUAT", "28 Sep 2026, 10:00 WIB")
                putExtra("EXTRA_STATUS", "Selesai")
                putExtra("EXTRA_HASIL_SERVIS", "Pembersihan debu selesai dan pergantian PSU 650W Bronze berhasil. Stresstest berjalan stabil tanpa crash.")
            }
            startActivity(intent)
        }

        findViewById<MaterialCardView>(R.id.cardHistory3)?.setOnClickListener {
            showToast("Detail: Perpanjangan WiFi 30 Hari — 15 Sep 2026 (Diproses)")
        }
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
