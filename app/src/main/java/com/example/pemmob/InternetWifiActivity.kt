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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class InternetWifiActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_internet_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        findViewById<LinearLayout>(R.id.btnBantuan)?.setOnClickListener {
            Toast.makeText(this, "Pusat Bantuan & Kendala Jaringan WiFi", Toast.LENGTH_SHORT).show()
        }

        // Tombol Uji Kecepatan Sekarang
        val tvPing = findViewById<TextView>(R.id.tvPingVal)
        val tvDownload = findViewById<TextView>(R.id.tvDownloadVal)
        val tvUpload = findViewById<TextView>(R.id.tvUploadVal)
        val btnUji = findViewById<MaterialButton>(R.id.btnUjiKecepatan)

        btnUji?.setOnClickListener {
            Toast.makeText(this, "Menguji kecepatan jaringan...", Toast.LENGTH_SHORT).show()
            btnUji.isEnabled = false
            btnUji.text = "Menguji..."
            btnUji.postDelayed({
                tvPing?.text = (7..12).random().toString()
                tvDownload?.text = String.format("%.1f", (500..550).random() / 10.0)
                tvUpload?.text = String.format("%.1f", (470..510).random() / 10.0)
                btnUji.isEnabled = true
                btnUji.text = "Uji Kecepatan Sekarang"
                Toast.makeText(this, "Uji kecepatan selesai! Jaringan sangat prima.", Toast.LENGTH_SHORT).show()
            }, 1200)
        }

        // Jadwal Kunjungan Teknisi Card Setup
        val layoutDetail = findViewById<LinearLayout>(R.id.layoutJadwalDetail)
        val layoutEmpty = findViewById<LinearLayout>(R.id.layoutJadwalEmpty)
        val tvStatus = findViewById<TextView>(R.id.tvStatusKunjungan)
        val tvJenis = findViewById<TextView>(R.id.tvJadwalJenisLayanan)
        val tvTanggal = findViewById<TextView>(R.id.tvJadwalTanggal)
        val tvWaktu = findViewById<TextView>(R.id.tvJadwalWaktu)
        val tvAlamat = findViewById<TextView>(R.id.tvJadwalAlamat)

        val hasSchedule = intent.getBooleanExtra("EXTRA_HAS_SCHEDULE", true) // default true with placeholder
        if (!hasSchedule) {
            layoutDetail?.visibility = View.GONE
            layoutEmpty?.visibility = View.VISIBLE
            tvStatus?.visibility = View.GONE
        } else {
            layoutDetail?.visibility = View.VISIBLE
            layoutEmpty?.visibility = View.GONE
            tvStatus?.visibility = View.VISIBLE

            val serviceType = intent.getStringExtra("EXTRA_SERVICE_TYPE") ?: "Upgrade Router & Jalur Fiber"
            val date = intent.getStringExtra("EXTRA_DATE") ?: "Rabu, 15 Oktober 2026"
            val time = intent.getStringExtra("EXTRA_TIME") ?: "13:00 - 15:00 WIB"
            val address = intent.getStringExtra("EXTRA_ADDRESS") ?: "Jl. Merdeka No. 45, Blok B, Jakarta"
            val status = intent.getStringExtra("EXTRA_STATUS") ?: "Menunggu Konfirmasi Jadwal"

            tvJenis?.text = serviceType
            tvTanggal?.text = date
            tvWaktu?.text = time
            tvAlamat?.text = address
            tvStatus?.text = status

            // Update badge color according to status
            when (status) {
                "Jadwal Dikonfirmasi" -> {
                    tvStatus?.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DCFCE7"))
                    tvStatus?.setTextColor(android.graphics.Color.parseColor("#059669"))
                }
                "Teknisi Menuju Lokasi" -> {
                    tvStatus?.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DBEAFE"))
                    tvStatus?.setTextColor(android.graphics.Color.parseColor("#1D4ED8"))
                }
                "Pengerjaan Selesai" -> {
                    tvStatus?.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DCFCE7"))
                    tvStatus?.setTextColor(android.graphics.Color.parseColor("#059669"))
                }
                "Jadwal Perlu Diubah" -> {
                    tvStatus?.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FEE2E2"))
                    tvStatus?.setTextColor(android.graphics.Color.parseColor("#DC2626"))
                }
                else -> { // Menunggu Konfirmasi Jadwal
                    tvStatus?.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FEF3C7"))
                    tvStatus?.setTextColor(android.graphics.Color.parseColor("#B45309"))
                }
            }
        }

        // Empty state button
        findViewById<Button>(R.id.btnAjukanLayananEmpty)?.setOnClickListener {
            startActivity(Intent(this, PasangBaruWifiActivity::class.java))
        }

        // Click on package cards
        findViewById<MaterialCardView>(R.id.cardPaketStarter)?.setOnClickListener {
            val i = Intent(this, UpgradePaketWifiActivity::class.java)
            startActivity(i)
        }
        findViewById<MaterialCardView>(R.id.cardPaketFast)?.setOnClickListener {
            Toast.makeText(this, "Paket Fast adalah paket aktif Anda saat ini.", Toast.LENGTH_SHORT).show()
        }
        findViewById<MaterialCardView>(R.id.cardPaketUltra)?.setOnClickListener {
            val i = Intent(this, UpgradePaketWifiActivity::class.java)
            startActivity(i)
        }

        // Bottom Actions
        findViewById<Button>(R.id.btnUpgradePaket)?.setOnClickListener {
            startActivity(Intent(this, UpgradePaketWifiActivity::class.java))
        }

        findViewById<Button>(R.id.btnPasangBaru)?.setOnClickListener {
            startActivity(Intent(this, PasangBaruWifiActivity::class.java))
        }
    }
}
