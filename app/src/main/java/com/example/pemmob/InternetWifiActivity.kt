package com.example.pemmob

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class InternetWifiActivity : AppCompatActivity() {

    private val wifiController = WifiController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

        setupSpeedTest()
        setupPackageClicks()
        loadJadwalKunjunganRealtime()
    }

    private fun setupSpeedTest() {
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
    }

    private fun loadJadwalKunjunganRealtime() {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        wifiController.getSemuaOrderWifiRealtime(
            onUpdate = { list ->
                val userOrders = list.filter { it.userId.equals(currentUserId, ignoreCase = true) }
                val activeOrder = userOrders.firstOrNull {
                    val st = it.statusPemasangan.trim().lowercase()
                    st != "selesai" && st != "pengerjaan selesai"
                } ?: userOrders.firstOrNull()

                if (activeOrder != null) {
                    bindJadwalKunjungan(activeOrder)
                } else {
                    findViewById<LinearLayout>(R.id.layoutJadwalDetail)?.visibility = View.GONE
                    findViewById<LinearLayout>(R.id.layoutJadwalEmpty)?.visibility = View.VISIBLE
                    findViewById<TextView>(R.id.tvStatusKunjungan)?.visibility = View.GONE
                }
            },
            onError = {
                // Biarkan tampilan default jika offline
            }
        )
    }

    private fun bindJadwalKunjungan(order: WifiController.WifiOrder) {
        val layoutDetail = findViewById<LinearLayout>(R.id.layoutJadwalDetail)
        val layoutEmpty = findViewById<LinearLayout>(R.id.layoutJadwalEmpty)
        val tvStatus = findViewById<TextView>(R.id.tvStatusKunjungan)
        val tvJenis = findViewById<TextView>(R.id.tvJadwalJenisLayanan)
        val tvTanggal = findViewById<TextView>(R.id.tvJadwalTanggal)
        val tvWaktu = findViewById<TextView>(R.id.tvJadwalWaktu)
        val tvAlamat = findViewById<TextView>(R.id.tvJadwalAlamat)

        val serviceType = if (order.jenisLayanan.isNotBlank()) order.jenisLayanan else "Pemasangan WiFi (${order.paketWifi})"
        val date = if (order.tanggalPemasangan.isNotBlank()) order.tanggalPemasangan else "Rabu, 15 Oktober 2026"
        val time = if (order.waktuPemasangan.isNotBlank()) order.waktuPemasangan else "13:00 - 15:00 WIB"
        val address = if (order.alamat.isNotBlank()) order.alamat else "Jl. Merdeka No. 45, Blok B, Jakarta"
        val status = if (order.statusPemasangan.isNotBlank()) order.statusPemasangan else "Menunggu Konfirmasi Jadwal"

        layoutDetail?.visibility = View.VISIBLE
        layoutEmpty?.visibility = View.GONE
        tvStatus?.visibility = View.VISIBLE

        tvJenis?.text = serviceType
        tvTanggal?.text = date
        tvWaktu?.text = time
        tvAlamat?.text = address
        tvStatus?.text = status

        val s = status.trim().lowercase()
        when {
            s == "jadwal dikonfirmasi" -> {
                tvStatus?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                tvStatus?.setTextColor(Color.parseColor("#059669"))
            }
            s == "teknisi menuju lokasi" -> {
                tvStatus?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DBEAFE"))
                tvStatus?.setTextColor(Color.parseColor("#1D4ED8"))
            }
            s == "pengerjaan selesai" || s == "selesai" -> {
                tvStatus?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                tvStatus?.setTextColor(Color.parseColor("#059669"))
            }
            s == "jadwal perlu diubah" || s == "ditunda" -> {
                tvStatus?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                tvStatus?.setTextColor(Color.parseColor("#DC2626"))
            }
            else -> {
                tvStatus?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF3C7"))
                tvStatus?.setTextColor(Color.parseColor("#B45309"))
            }
        }
    }

    private fun setupPackageClicks() {
        findViewById<Button>(R.id.btnAjukanLayananEmpty)?.setOnClickListener {
            startActivity(Intent(this, PasangBaruWifiActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardPaketStarter)?.setOnClickListener {
            val intent = Intent(this, PasangBaruWifiActivity::class.java).apply {
                putExtra("EXTRA_SELECTED_PACKAGE", "Paket Starter")
            }
            startActivity(intent)
        }
        findViewById<MaterialCardView>(R.id.cardPaketFast)?.setOnClickListener {
            val intent = Intent(this, PasangBaruWifiActivity::class.java).apply {
                putExtra("EXTRA_SELECTED_PACKAGE", "Paket Fast")
            }
            startActivity(intent)
        }
        findViewById<MaterialCardView>(R.id.cardPaketUltra)?.setOnClickListener {
            val intent = Intent(this, PasangBaruWifiActivity::class.java).apply {
                putExtra("EXTRA_SELECTED_PACKAGE", "Paket Ultra")
            }
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnUpgradePaket)?.setOnClickListener {
            startActivity(Intent(this, UpgradePaketWifiActivity::class.java))
        }
        findViewById<Button>(R.id.btnPasangBaru)?.setOnClickListener {
            startActivity(Intent(this, PasangBaruWifiActivity::class.java))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        wifiController.removeListener("all_wifi_order")
    }
}
