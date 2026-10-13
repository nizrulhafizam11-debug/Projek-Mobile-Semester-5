package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class HasilPembayaranWifiActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_hasil_pembayaran_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val status = intent.getStringExtra("EXTRA_STATUS") ?: "Lunas"
        val metode = intent.getStringExtra("EXTRA_METODE") ?: "QRIS"
        val nominal = intent.getStringExtra("EXTRA_NOMINAL") ?: "Rp 325.000"
        val periode = intent.getStringExtra("EXTRA_PERIODE") ?: "Juni 2026"
        val trxId = intent.getStringExtra("EXTRA_TRX_ID") ?: "TRX-20260620-8812"
        val tagihanId = intent.getStringExtra("EXTRA_TAGIHAN_ID") ?: "#WF-99214"

        val tvTitle = findViewById<TextView>(R.id.tvTitleResult)
        val badge = findViewById<TextView>(R.id.badgeResult)
        val tvNominal = findViewById<TextView>(R.id.tvNominalResult)
        val tvTrx = findViewById<TextView>(R.id.tvTrxId)
        val tvTagihan = findViewById<TextView>(R.id.tvTagihanId)
        val tvPeriode = findViewById<TextView>(R.id.tvPeriodeResult)
        val tvMetode = findViewById<TextView>(R.id.tvMetodeResult)
        val frameIcon = findViewById<FrameLayout>(R.id.frameStatusIcon)
        val ivIcon = findViewById<ImageView>(R.id.ivStatusResult)

        tvTrx.text = trxId
        tvTagihan.text = tagihanId
        tvPeriode.text = periode
        tvMetode.text = metode
        tvNominal.text = nominal

        when (status) {
            "Lunas" -> {
                tvTitle.text = "Pembayaran Berhasil"
                badge.text = "Lunas"
                badge.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DCFCE7"))
                badge.setTextColor(android.graphics.Color.parseColor("#059669"))
                frameIcon.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DCFCE7"))
                ivIcon.setImageResource(R.drawable.ic_check)
                ivIcon.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#059669"))
            }
            "Menunggu Konfirmasi" -> {
                tvTitle.text = "Menunggu Konfirmasi"
                badge.text = "Menunggu Konfirmasi"
                badge.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FEF3C7"))
                badge.setTextColor(android.graphics.Color.parseColor("#B45309"))
                frameIcon.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FEF3C7"))
                ivIcon.setImageResource(R.drawable.ic_clock)
                ivIcon.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#B45309"))
            }
            "Gagal" -> {
                tvTitle.text = "Pembayaran Gagal"
                badge.text = "Gagal"
                badge.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FEE2E2"))
                badge.setTextColor(android.graphics.Color.parseColor("#DC2626"))
                frameIcon.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FEE2E2"))
                ivIcon.setImageResource(R.drawable.ic_help)
                ivIcon.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#DC2626"))
            }
        }

        findViewById<Button>(R.id.btnLihatDetail)?.setOnClickListener {
            Toast.makeText(this, "Menampilkan detail lengkap tagihan $periode", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnUnduhStruk)?.setOnClickListener {
            Toast.makeText(this, "Struk pembayaran $trxId berhasil diunduh ke perangkat!", Toast.LENGTH_LONG).show()
        }

        findViewById<Button>(R.id.btnKembaliKeTagihan)?.setOnClickListener {
            val intent = Intent(this, TagihanWifiActivity::class.java).apply {
                if (status == "Lunas") {
                    putExtra("EXTRA_IS_PAID", true)
                }
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(intent)
            finish()
        }
    }
}
