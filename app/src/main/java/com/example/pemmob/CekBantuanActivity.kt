package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class CekBantuanActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_cek_bantuan)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        // 1. Kategori Komputer & Laptop
        findViewById<MaterialCardView>(R.id.cardKategoriKomputer)?.setOnClickListener {
            val intent = Intent(this, PilihMasalahActivity::class.java).apply {
                putExtra("EXTRA_KATEGORI", "KOMPUTER")
            }
            startActivity(intent)
        }

        // 2. Kategori WiFi & Internet
        findViewById<MaterialCardView>(R.id.cardKategoriWifi)?.setOnClickListener {
            val intent = Intent(this, PilihMasalahActivity::class.java).apply {
                putExtra("EXTRA_KATEGORI", "WIFI")
            }
            startActivity(intent)
        }

        // Cek Ulang Gateway
        findViewById<TextView>(R.id.btnCekUlangGateway)?.setOnClickListener {
            Toast.makeText(this, "Memeriksa gateway lokal... Koneksi FiberNode-R7 stabil (Ping 8ms).", Toast.LENGTH_SHORT).show()
        }

        // 3. Edukasi Mandiri (Artikel Pembelajaran)
        findViewById<MaterialCardView>(R.id.cardArtikel1)?.setOnClickListener {
            Toast.makeText(this, "Artikel Edukasi: Cara Merawat Laptop/PC Agar Tidak Cepat Panas", Toast.LENGTH_SHORT).show()
        }
        findViewById<MaterialCardView>(R.id.cardArtikel2)?.setOnClickListener {
            Toast.makeText(this, "Artikel Edukasi: Arti Warna Lampu Indikator Router WiFi (Hijau/Merah/Kuning)", Toast.LENGTH_SHORT).show()
        }
        findViewById<MaterialCardView>(R.id.cardArtikel3)?.setOnClickListener {
            Toast.makeText(this, "Artikel Edukasi: Langkah Restart Router yang Benar (Power Cycle 30 Detik)", Toast.LENGTH_SHORT).show()
        }
        findViewById<MaterialCardView>(R.id.cardArtikel4)?.setOnClickListener {
            Toast.makeText(this, "Artikel Edukasi: Tips Membersihkan File Sampah & Cache Komputer", Toast.LENGTH_SHORT).show()
        }

        // 4. Bantuan Langsung Banner
        findViewById<MaterialButton>(R.id.btnChatTeknisiDirect)?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        findViewById<MaterialButton>(R.id.btnPanggilanSiaga)?.setOnClickListener {
            val intent = Intent(this, BantuanTeknisiActivity::class.java).apply {
                putExtra("EXTRA_KELUHAN", "Konsultasi Bantuan Umum")
                putExtra("EXTRA_RINGKASAN", "Pengguna mengajukan panggilan siaga dari menu utama Cek & Bantuan.")
            }
            startActivity(intent)
        }
    }
}
