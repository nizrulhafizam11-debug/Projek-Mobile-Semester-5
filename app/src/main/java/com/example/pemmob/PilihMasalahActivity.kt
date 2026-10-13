package com.example.pemmob

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class PilihMasalahActivity : AppCompatActivity() {

    private var selectedIssue: String = ""
    private var kategori: String = "KOMPUTER"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pilih_masalah)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        kategori = intent.getStringExtra("EXTRA_KATEGORI") ?: "KOMPUTER"

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        setupCategoryUI()
        setupIssueSelection()

        findViewById<MaterialButton>(R.id.btnMulaiDiagnosis)?.setOnClickListener {
            val intent = Intent(this, PertanyaanDiagnosisActivity::class.java).apply {
                putExtra("EXTRA_KATEGORI", kategori)
                putExtra("EXTRA_MASALAH", selectedIssue)
            }
            startActivity(intent)
        }
    }

    private fun setupCategoryUI() {
        val tvHeader = findViewById<TextView>(R.id.tvHeaderTitle)
        val ivIcon = findViewById<ImageView>(R.id.ivHeaderCategoryIcon)
        val tvHeading = findViewById<TextView>(R.id.tvCategoryHeading)
        val tvSub = findViewById<TextView>(R.id.tvCategorySubheading)

        val tvT1 = findViewById<TextView>(R.id.tvIssueTitle1)
        val tvS1 = findViewById<TextView>(R.id.tvIssueSub1)
        val tvT2 = findViewById<TextView>(R.id.tvIssueTitle2)
        val tvS2 = findViewById<TextView>(R.id.tvIssueSub2)
        val tvT3 = findViewById<TextView>(R.id.tvIssueTitle3)
        val tvS3 = findViewById<TextView>(R.id.tvIssueSub3)
        val tvT4 = findViewById<TextView>(R.id.tvIssueTitle4)
        val tvS4 = findViewById<TextView>(R.id.tvIssueSub4)
        val tvT5 = findViewById<TextView>(R.id.tvIssueTitle5)
        val tvS5 = findViewById<TextView>(R.id.tvIssueSub5)
        val tvT6 = findViewById<TextView>(R.id.tvIssueTitle6)
        val tvS6 = findViewById<TextView>(R.id.tvIssueSub6)
        val tvT7 = findViewById<TextView>(R.id.tvIssueTitle7)
        val tvS7 = findViewById<TextView>(R.id.tvIssueSub7)
        val tvT8 = findViewById<TextView>(R.id.tvIssueTitle8)
        val tvS8 = findViewById<TextView>(R.id.tvIssueSub8)

        if (kategori == "WIFI") {
            tvHeader?.text = "Diagnosis WiFi Mandiri"
            ivIcon?.setImageResource(R.drawable.ic_wifi)
            tvHeading?.text = "Diagnosis Jaringan WiFi Rumah"
            tvSub?.text = "Pilih kendala konektivitas yang paling menggambarkan gangguan internet Anda saat ini."

            tvT1?.text = "Internet lambat"
            tvS1?.text = "Speed drop / Buffering"

            tvT2?.text = "Sinyal lemah"
            tvS2?.text = "Bar sinyal minim / Jauh"

            tvT3?.text = "Tidak bisa terhubung"
            tvS3?.text = "Gagal auth / Password salah"

            tvT4?.text = "Sering terputus"
            tvS4?.text = "Disconnect tiba-tiba"

            tvT5?.text = "Terhubung tanpa internet"
            tvS5?.text = "Tanda seru (!) / No internet"

            tvT6?.text = "Lampu router bermasalah"
            tvS6?.text = "LOS merah / Indikator mati"

            tvT7?.text = "Ping tinggi / Lag game"
            tvS7?.text = "Latency tidak stabil"

            tvT8?.text = "Masalah lainnya"
            tvS8?.text = "Tidak ada di daftar"

            selectedIssue = "Internet lambat"
        } else {
            tvHeader?.text = "Diagnosis Komputer"
            ivIcon?.setImageResource(R.drawable.ic_laptop)
            tvHeading?.text = "Diagnosis Awal Komputer"
            tvSub?.text = "Panduan interaktif langkah demi langkah untuk mendeteksi kendala perangkat Anda."

            tvT1?.text = "Tidak bisa menyala"
            tvS1?.text = "Mati total / No Power"

            tvT2?.text = "Komputer lambat"
            tvS2?.text = "Lemot / Freeze / Lag"

            tvT3?.text = "Cepat panas"
            tvS3?.text = "Kipas bising / Overheat"

            tvT4?.text = "Layar tidak tampil"
            tvS4?.text = "Layar hitam / No Signal"

            tvT5?.text = "Tidak ada suara"
            tvS5?.text = "Audio bisu / No Device"

            tvT6?.text = "Tidak bisa internet"
            tvS6?.text = "Gagal connect / DNS error"

            tvT7?.text = "Sering mati sendiri"
            tvS7?.text = "Restart tiba-tiba / BSOD"

            tvT8?.text = "Masalah lainnya"
            tvS8?.text = "Kendala spesifik lain"

            selectedIssue = "Tidak bisa menyala"
        }
    }

    private fun setupIssueSelection() {
        val cards = listOf(
            findViewById<MaterialCardView>(R.id.cardIssue1),
            findViewById<MaterialCardView>(R.id.cardIssue2),
            findViewById<MaterialCardView>(R.id.cardIssue3),
            findViewById<MaterialCardView>(R.id.cardIssue4),
            findViewById<MaterialCardView>(R.id.cardIssue5),
            findViewById<MaterialCardView>(R.id.cardIssue6),
            findViewById<MaterialCardView>(R.id.cardIssue7),
            findViewById<MaterialCardView>(R.id.cardIssue8)
        )

        val titles = listOf(
            findViewById<TextView>(R.id.tvIssueTitle1),
            findViewById<TextView>(R.id.tvIssueTitle2),
            findViewById<TextView>(R.id.tvIssueTitle3),
            findViewById<TextView>(R.id.tvIssueTitle4),
            findViewById<TextView>(R.id.tvIssueTitle5),
            findViewById<TextView>(R.id.tvIssueTitle6),
            findViewById<TextView>(R.id.tvIssueTitle7),
            findViewById<TextView>(R.id.tvIssueTitle8)
        )

        fun updateSelection(selectedIndex: Int) {
            cards.forEachIndexed { index, card ->
                if (index == selectedIndex) {
                    card?.strokeColor = Color.parseColor("#0D5CE5")
                    card?.strokeWidth = (2 * resources.displayMetrics.density).toInt()
                    card?.setCardBackgroundColor(Color.parseColor("#EFF6FF"))
                    selectedIssue = titles[index]?.text.toString()
                } else {
                    card?.strokeColor = Color.parseColor("#E2E8F0")
                    card?.strokeWidth = (1 * resources.displayMetrics.density).toInt()
                    card?.setCardBackgroundColor(Color.WHITE)
                }
            }
        }

        cards.forEachIndexed { index, card ->
            card?.setOnClickListener {
                updateSelection(index)
            }
        }

        updateSelection(0)
    }
}
