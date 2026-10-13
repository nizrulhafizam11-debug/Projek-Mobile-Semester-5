package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import com.google.android.material.card.MaterialCardView

class MainActivity : BaseActivity() {

    override fun activeNavTab() = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        setupBaseUI(R.id.rootCoordinator)
        setupClickListeners()
    }

    private fun setupClickListeners() {
        // Notification & Profile Buttons
        findViewById<FrameLayout>(R.id.btnTopNotification)?.setOnClickListener {
            startActivity(Intent(this, NotifikasiActivity::class.java))
        }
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

        // Promo Banner
        findViewById<LinearLayout>(R.id.btnOrderPromo)?.setOnClickListener {
            showToast("Pesan Sekarang: Promo Spesial Servis Komputer")
        }

        // Layanan 4 Cards
        findViewById<MaterialCardView>(R.id.cardServiceKomputer)?.setOnClickListener {
            startActivity(Intent(this, ServiceKomputerActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardWifiInternet)?.setOnClickListener {
            showToast("WiFi Internet — Paket & Instalasi")
        }
        findViewById<MaterialCardView>(R.id.cardTagihanWifi)?.setOnClickListener {
            showToast("Tagihan WiFi — Cek & Bayar Tagihan")
        }
        findViewById<MaterialCardView>(R.id.cardCekBantuan)?.setOnClickListener {
            showToast("Cek & Bantuan — Diagnosis Mandiri & Solusi")
        }

        // Aktivitas Terbaru
        findViewById<TextView>(R.id.tvLihatSemua)?.setOnClickListener {
            startActivity(Intent(this, StatusActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }
        findViewById<LinearLayout>(R.id.btnLacakStatus)?.setOnClickListener {
            startActivity(Intent(this, StatusActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }
        findViewById<FrameLayout>(R.id.btnCallTeknisi)?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}