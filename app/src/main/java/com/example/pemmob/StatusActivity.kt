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

        // Active Order Actions
        findViewById<LinearLayout>(R.id.btnLacakStatusPage)?.setOnClickListener {
            showToast("Melacak lokasi teknisi... Estimasi tiba ~15 Menit")
        }
        findViewById<FrameLayout>(R.id.btnCallStatusPage)?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }

        // History Cards
        findViewById<MaterialCardView>(R.id.cardHistory1)?.setOnClickListener {
            showToast("Detail: Instalasi WiFi Baru — 04 Okt 2026 (Selesai)")
        }
        findViewById<MaterialCardView>(R.id.cardHistory2)?.setOnClickListener {
            showToast("Detail: Service PC Gaming — 28 Sep 2026 (Selesai)")
        }
        findViewById<MaterialCardView>(R.id.cardHistory3)?.setOnClickListener {
            showToast("Detail: Perpanjangan WiFi 30 Hari — 15 Sep 2026 (Diproses)")
        }
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
