package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView

class CekBantuanActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    }
}
