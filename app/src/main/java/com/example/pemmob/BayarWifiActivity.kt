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

class BayarWifiActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_bayar_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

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
            Toast.makeText(this, "Menghubungi sistem perbankan...", Toast.LENGTH_SHORT).show()

            // Simulasi konfirmasi pembayaran
            btnKonfirmasi.postDelayed({
                val intent = Intent(this, HasilPembayaranWifiActivity::class.java).apply {
                    putExtra("EXTRA_STATUS", "Lunas")
                    putExtra("EXTRA_METODE", selectedMetode)
                    putExtra("EXTRA_NOMINAL", "Rp 325.000")
                    putExtra("EXTRA_PERIODE", "Juni 2026")
                    putExtra("EXTRA_TRX_ID", "TRX-20260620-${(1000..9999).random()}")
                    putExtra("EXTRA_TAGIHAN_ID", "#WF-99214")
                }
                startActivity(intent)
                finish()
            }, 1200)
        }
    }
}
