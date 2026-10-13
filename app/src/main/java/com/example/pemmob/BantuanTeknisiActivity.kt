package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class BantuanTeknisiActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_bantuan_teknisi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        val keluhan = intent.getStringExtra("EXTRA_KELUHAN") ?: "Kendala Layanan"
        val ringkasan = intent.getStringExtra("EXTRA_RINGKASAN") ?: "Hasil diagnosis mandiri terlampir."
        val diagId = intent.getStringExtra("EXTRA_DIAG_ID") ?: "#TC-DIAG-9941"

        findViewById<TextView>(R.id.tvBantuanDiagId)?.text = diagId
        findViewById<TextView>(R.id.tvBantuanKeluhanDanStatus)?.text = "Kendala: $keluhan (Pemeriksaan Mandiri Selesai)"
        findViewById<TextView>(R.id.tvBantuanRingkasanJawaban)?.text = "Ringkasan Parameter:\n$ringkasan"

        // Opsi 1: Chat Teknisi
        val startChat = {
            val intent = Intent(this, ChatActivity::class.java).apply {
                putExtra("EXTRA_PREFILLED_MESSAGE", "Halo teknisi, saya mengalami kendala: $keluhan ($diagId).\n$ringkasan")
            }
            startActivity(intent)
        }
        findViewById<MaterialCardView>(R.id.cardOpsiChat)?.setOnClickListener { startChat() }
        findViewById<MaterialButton>(R.id.btnMulaiChatTeknisi)?.setOnClickListener { startChat() }

        // Opsi 2: Bantuan Jarak Jauh (Remote Assistance)
        val requestRemote = {
            Toast.makeText(this, "Permintaan Remote Assistance untuk $diagId terkirim. Teknisi akan menghubungi Anda via Chat/Telepon.", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, ChatActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardOpsiRemote)?.setOnClickListener { requestRemote() }
        findViewById<MaterialButton>(R.id.btnRequestRemote)?.setOnClickListener { requestRemote() }

        // Opsi 3: Ajukan Kunjungan Teknisi ke Lokasi
        val requestVisit = {
            val intent = Intent(this, ServiceKomputerActivity::class.java).apply {
                putExtra("EXTRA_KENDALA", keluhan)
            }
            startActivity(intent)
        }
        findViewById<MaterialCardView>(R.id.cardOpsiKunjungan)?.setOnClickListener { requestVisit() }
        findViewById<MaterialButton>(R.id.btnAjukanKunjungan)?.setOnClickListener { requestVisit() }
    }
}
