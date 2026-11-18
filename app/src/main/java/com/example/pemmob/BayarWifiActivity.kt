package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import com.example.pemmob.controller.WifiController

class BayarWifiActivity : AppCompatActivity() {

    private val wifiController = WifiController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bayar_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        val idOrder = intent.getStringExtra("EXTRA_ID_ORDER") ?: "OW001"
        val idTagihan = intent.getStringExtra("EXTRA_ID_TAGIHAN") ?: "#WF-99214"
        val nominal = intent.getStringExtra("EXTRA_TOTAL") ?: "Rp 325.000"
        val periode = intent.getStringExtra("EXTRA_PERIODE") ?: "Juni 2026"

        val rgMetode = findViewById<RadioGroup>(R.id.rgMetode)
        val containerQris = findViewById<LinearLayout>(R.id.containerQris)
        val containerVa = findViewById<LinearLayout>(R.id.containerVa)
        val containerWallet = findViewById<LinearLayout>(R.id.containerWallet)

        rgMetode.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbQris -> {
                    containerQris.visibility = View.VISIBLE
                    containerVa.visibility = View.GONE
                    containerWallet.visibility = View.GONE
                }
                R.id.rbVa -> {
                    containerQris.visibility = View.GONE
                    containerVa.visibility = View.VISIBLE
                    containerWallet.visibility = View.GONE
                }
                R.id.rbWallet -> {
                    containerQris.visibility = View.GONE
                    containerVa.visibility = View.GONE
                    containerWallet.visibility = View.VISIBLE
                }
            }
        }

        val btnKonfirmasi = findViewById<Button>(R.id.btnKonfirmasiBayar)
        btnKonfirmasi.setOnClickListener {
            val selectedMetode = when (rgMetode.checkedRadioButtonId) {
                R.id.rbVa -> "Virtual Account (BCA)"
                R.id.rbWallet -> "E-Wallet (GoPay)"
                else -> "QRIS"
            }

            btnKonfirmasi.isEnabled = false
            btnKonfirmasi.text = "Memverifikasi Pembayaran..."
            Toast.makeText(this, "Menghubungi sistem pembayaran...", Toast.LENGTH_SHORT).show()

            wifiController.payOrder(
                idOrder = idOrder,
                metodeBayar = selectedMetode,
                onSuccess = { generatedTrxId ->
                    val intent = Intent(this, HasilPembayaranWifiActivity::class.java).apply {
                        putExtra("EXTRA_STATUS", "Lunas")
                        putExtra("EXTRA_METODE", selectedMetode)
                        putExtra("EXTRA_NOMINAL", nominal)
                        putExtra("EXTRA_PERIODE", periode)
                        putExtra("EXTRA_TRX_ID", generatedTrxId)
                        putExtra("EXTRA_TAGIHAN_ID", idTagihan)
                    }
                    startActivity(intent)
                    finish()
                },
                onFailure = { error ->
                    btnKonfirmasi.isEnabled = true
                    btnKonfirmasi.text = "Konfirmasi Pembayaran"
                    Toast.makeText(this, "Gagal memproses pembayaran: ${error.message}", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
}
