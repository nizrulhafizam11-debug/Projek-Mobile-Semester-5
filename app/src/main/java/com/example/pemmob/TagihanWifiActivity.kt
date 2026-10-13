package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class TagihanWifiActivity : BaseActivity() {

    override fun activeNavTab() = 1 // Tab Status

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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

        // Unduh Rekap
        findViewById<LinearLayout>(R.id.btnUnduhRekap)?.setOnClickListener {
            Toast.makeText(this, "Mengunduh rekap riwayat pembayaran 3 bulan terakhir...", Toast.LENGTH_LONG).show()
        }

        // Cek apakah tagihan aktif sudah lunas
        val isPaid = intent.getBooleanExtra("EXTRA_IS_PAID", false)
        val tvStatus = findViewById<TextView>(R.id.tvStatusPembayaran)
        val badgeStatus = findViewById<LinearLayout>(R.id.badgeStatusPembayaran)
        val dotStatus = findViewById<View>(R.id.dotStatusPembayaran)
        val btnBayar = findViewById<MaterialButton>(R.id.btnBayarSekarang)
        val tvJatuhTempo = findViewById<TextView>(R.id.tvJatuhTempo)
        val tvSisaHari = findViewById<TextView>(R.id.tvSisaHari)

        if (isPaid) {
            tvStatus.text = "Lunas"
            tvStatus.setTextColor(android.graphics.Color.parseColor("#059669"))
            badgeStatus.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DCFCE7"))
            dotStatus.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#22C55E"))

            tvJatuhTempo.text = "Pembayaran diverifikasi: 13 Okt 2026"
            tvJatuhTempo.setTextColor(android.graphics.Color.parseColor("#059669"))
            tvSisaHari.text = "Lunas Tepat Waktu"
            tvSisaHari.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DCFCE7"))
            tvSisaHari.setTextColor(android.graphics.Color.parseColor("#059669"))

            btnBayar.text = "Tagihan Sudah Lunas"
            btnBayar.isEnabled = false
            btnBayar.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E2E8F0"))
            btnBayar.setTextColor(android.graphics.Color.parseColor("#94A3B8"))
            btnBayar.icon = null
        } else {
            // Default: Menunggu Pembayaran
            tvStatus.text = "Menunggu Pembayaran"
            btnBayar.setOnClickListener {
                val intent = Intent(this, BayarWifiActivity::class.java).apply {
                    putExtra("EXTRA_ID_TAGIHAN", "#WF-99214")
                    putExtra("EXTRA_NAMA", "Pengguna Baru")
                    putExtra("EXTRA_PERIODE", "Juni 2026")
                    putExtra("EXTRA_TOTAL", "Rp 325.000")
                }
                startActivity(intent)
            }
        }

        // Quick click metode
        findViewById<View>(R.id.btnQuickQris)?.setOnClickListener {
            if (!isPaid) {
                startActivity(Intent(this, BayarWifiActivity::class.java))
            } else {
                Toast.makeText(this, "Tagihan periode ini sudah lunas.", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<View>(R.id.btnQuickVa)?.setOnClickListener {
            if (!isPaid) {
                startActivity(Intent(this, BayarWifiActivity::class.java))
            } else {
                Toast.makeText(this, "Tagihan periode ini sudah lunas.", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<View>(R.id.btnQuickWallet)?.setOnClickListener {
            if (!isPaid) {
                startActivity(Intent(this, BayarWifiActivity::class.java))
            } else {
                Toast.makeText(this, "Tagihan periode ini sudah lunas.", Toast.LENGTH_SHORT).show()
            }
        }

        // Riwayat Pembayaran Detail & Struk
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
