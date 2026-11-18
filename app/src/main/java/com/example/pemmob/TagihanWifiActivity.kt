package com.example.pemmob

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class TagihanWifiActivity : BaseActivity() {

    override fun activeNavTab() = 1 // Tab Status
    private val wifiController = WifiController()
    private var currentOrder: WifiController.WifiOrder? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tagihan_wifi)
        setupBaseUI(R.id.rootCoordinator)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootCoordinator)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.btnNotifStatus)?.setOnClickListener {
            startActivity(Intent(this, NotifikasiActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.btnUnduhRekap)?.setOnClickListener {
            Toast.makeText(this, "Mengunduh rekap riwayat pembayaran 3 bulan terakhir...", Toast.LENGTH_LONG).show()
        }

        setupHistoryCards()
        loadTagihanData()
    }

    private fun loadTagihanData() {
        val isPaidExplicit = intent.getBooleanExtra("EXTRA_IS_PAID", false)

        wifiController.getTagihanAktif(
            onSuccess = { order ->
                currentOrder = order
                if (order != null) {
                    val isLunas = isPaidExplicit || order.statusPembayaran.equals("Lunas", ignoreCase = true)
                    bindTagihanUI(order, isLunas)
                }
            },
            onFailure = {
                // Fallback aman
            }
        )
    }

    private fun bindTagihanUI(order: WifiController.WifiOrder, isPaid: Boolean) {
        val tvStatus = findViewById<TextView>(R.id.tvStatusPembayaran)
        val badgeStatus = findViewById<LinearLayout>(R.id.badgeStatusPembayaran)
        val dotStatus = findViewById<View>(R.id.dotStatusPembayaran)
        val btnBayar = findViewById<MaterialButton>(R.id.btnBayarSekarang)
        val tvJatuhTempo = findViewById<TextView>(R.id.tvJatuhTempo)
        val tvSisaHari = findViewById<TextView>(R.id.tvSisaHari)

        val openBayar = {
            if (!isPaid) {
                val intent = Intent(this, BayarWifiActivity::class.java).apply {
                    putExtra("EXTRA_ID_ORDER", order.idOrder)
                    putExtra("EXTRA_ID_TAGIHAN", order.idTagihan.ifBlank { "#WF-99214" })
                    putExtra("EXTRA_NAMA", order.namaPelanggan.ifBlank { SessionManager.userName.ifBlank { "Budi Santoso" } })
                    putExtra("EXTRA_PERIODE", order.periode.ifBlank { "Juni 2026" })
                    putExtra("EXTRA_TOTAL", "Rp ${String.format("%,d", order.totalTagihan).replace(',', '.')}")
                }
                startActivity(intent)
            } else {
                Toast.makeText(this, "Tagihan periode ini sudah lunas.", Toast.LENGTH_SHORT).show()
            }
        }

        if (isPaid) {
            tvStatus.text = "Lunas"
            tvStatus.setTextColor(Color.parseColor("#059669"))
            badgeStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
            dotStatus.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#22C55E"))

            tvJatuhTempo.text = "Pembayaran diverifikasi: ${order.jatuhTempo.ifBlank { "13 Okt 2026" }}"
            tvJatuhTempo.setTextColor(Color.parseColor("#059669"))
            tvSisaHari.text = "Lunas Tepat Waktu"
            tvSisaHari.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
            tvSisaHari.setTextColor(Color.parseColor("#059669"))

            btnBayar.text = "Tagihan Sudah Lunas"
            btnBayar.isEnabled = false
            btnBayar.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
            btnBayar.setTextColor(Color.parseColor("#94A3B8"))
            btnBayar.icon = null
        } else {
            tvStatus.text = "Menunggu Pembayaran"
            btnBayar.isEnabled = true
            btnBayar.setOnClickListener { openBayar() }
        }

        findViewById<View>(R.id.btnQuickQris)?.setOnClickListener { openBayar() }
        findViewById<View>(R.id.btnQuickVa)?.setOnClickListener { openBayar() }
        findViewById<View>(R.id.btnQuickWallet)?.setOnClickListener { openBayar() }
    }

    private fun setupHistoryCards() {
        findViewById<MaterialCardView>(R.id.cardRiwayatMei)?.setOnClickListener {
            Toast.makeText(this, "Detail Pembayaran: Mei 2026 — Lunas (Rp 325.000)", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnStrukMei)?.setOnClickListener {
            Toast.makeText(this, "Mengunduh struk pembayaran Mei 2026...", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialCardView>(R.id.cardRiwayatApril)?.setOnClickListener {
            Toast.makeText(this, "Detail Pembayaran: April 2026 — Lunas (Rp 325.000)", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnStrukApril)?.setOnClickListener {
            Toast.makeText(this, "Mengunduh struk pembayaran April 2026...", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialCardView>(R.id.cardRiwayatMaret)?.setOnClickListener {
            Toast.makeText(this, "Detail Pembayaran: Maret 2026 — Lunas (Rp 325.000)", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnStrukMaret)?.setOnClickListener {
            Toast.makeText(this, "Mengunduh struk pembayaran Maret 2026...", Toast.LENGTH_SHORT).show()
        }
    }
}
