package com.example.pemmob

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class InternetWifiActivity : AppCompatActivity() {

    private val wifiController = WifiController()
    private lateinit var layoutLoading: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_internet_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        layoutLoading = findViewById(R.id.layoutLoading)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        setupMenuChoices()
    }

    private fun setupMenuChoices() {
        // Pilihan Menu B: Pasang Baru
        findViewById<MaterialCardView>(R.id.cardPasangBaru)?.setOnClickListener {
            val intent = Intent(this, PasangBaruWifiActivity::class.java)
            startActivity(intent)
        }

        // Pilihan Menu A: Upgrade Paket (Memeriksa status langganan terlebih dahulu)
        findViewById<MaterialCardView>(R.id.cardUpgradePaket)?.setOnClickListener {
            handleUpgradePaketClick()
        }
    }

    private fun handleUpgradePaketClick() {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        setLoading(true)

        wifiController.checkStatusLangganan(
            userId = currentUserId,
            onResult = { activeOrder, pendingOrder ->
                setLoading(false)

                when {
                    // Kondisi 1: Pelanggan memiliki langganan WiFi yang sedang aktif
                    activeOrder != null -> {
                        val intent = Intent(this, UpgradePaketWifiActivity::class.java).apply {
                            putExtra("EXTRA_ORDER_ID", activeOrder.idOrder)
                            putExtra("EXTRA_PAKET_SAAT_INI", activeOrder.paketWifi)
                            putExtra(
                                "EXTRA_KECEPATAN_SAAT_INI",
                                if (activeOrder.kecepatan.isNotBlank()) activeOrder.kecepatan else wifiController.getSpeed(activeOrder.paketWifi)
                            )
                            putExtra(
                                "EXTRA_HARGA_SAAT_INI",
                                if (activeOrder.totalTagihan > 0) activeOrder.totalTagihan else wifiController.calculatePrice(activeOrder.paketWifi)
                            )
                            putExtra("EXTRA_ID_TAGIHAN", activeOrder.idTagihan)
                            putExtra("EXTRA_ALAMAT", activeOrder.alamat)
                            putExtra("EXTRA_NAMA", activeOrder.namaPelanggan)
                            putExtra("EXTRA_NO_HP", activeOrder.nomorHp)
                        }
                        startActivity(intent)
                    }

                    // Kondisi 2: Pelanggan memiliki pesanan yang masih dalam proses konfirmasi / instalasi
                    pendingOrder != null -> {
                        showPendingOrderDialog(pendingOrder)
                    }

                    // Kondisi 3: Pelanggan belum memiliki langganan WiFi aktif sama sekali
                    else -> {
                        showBelumBerlanggananDialog()
                    }
                }
            },
            onError = { error ->
                setLoading(false)
                Toast.makeText(
                    this,
                    "Gagal memeriksa status langganan: ${error.message ?: "Koneksi bermasalah"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun showBelumBerlanggananDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_rekomendasi_pasang_wifi, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val tvMessage = dialogView.findViewById<TextView>(R.id.tvDialogMessage)
        val btnPasangBaru = dialogView.findViewById<MaterialButton>(R.id.btnDialogPasangBaru)
        val btnKembali = dialogView.findViewById<MaterialButton>(R.id.btnDialogKembali)

        tvTitle.text = "Anda Belum Berlangganan WiFi"
        tvMessage.text = "Anda belum memiliki layanan WiFi aktif. Untuk menikmati layanan internet dari Sahabat Teknisi, silakan lakukan pemasangan WiFi baru terlebih dahulu."

        btnPasangBaru.text = "Pasang WiFi Baru"
        btnPasangBaru.visibility = View.VISIBLE
        btnPasangBaru.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(this, PasangBaruWifiActivity::class.java))
        }

        btnKembali.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showPendingOrderDialog(order: WifiController.WifiOrder) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_rekomendasi_pasang_wifi, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val tvMessage = dialogView.findViewById<TextView>(R.id.tvDialogMessage)
        val btnPasangBaru = dialogView.findViewById<MaterialButton>(R.id.btnDialogPasangBaru)
        val btnKembali = dialogView.findViewById<MaterialButton>(R.id.btnDialogKembali)

        val statusText = if (order.statusPemasangan.isNotBlank()) order.statusPemasangan else "Menunggu Konfirmasi"

        tvTitle.text = "Layanan WiFi Belum Aktif"
        tvMessage.text = "Pesanan pemasangan WiFi Anda saat ini masih dalam proses ($statusText). Upgrade paket hanya dapat dilakukan setelah layanan WiFi aktif dan selesai dipasang."

        btnPasangBaru.visibility = View.GONE
        btnKembali.text = "Kembali"
        btnKembali.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setLoading(isLoading: Boolean) {
        layoutLoading.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
}
