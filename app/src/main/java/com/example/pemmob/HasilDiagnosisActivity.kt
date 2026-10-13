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

class HasilDiagnosisActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_hasil_diagnosis)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        val masalah = intent.getStringExtra("EXTRA_MASALAH") ?: "Internet lambat"
        val answers = intent.getStringArrayListExtra("EXTRA_ANSWERS") ?: arrayListOf()

        findViewById<TextView>(R.id.tvHasilKeluhanTitle)?.text = masalah

        // Format ringkasan jawaban
        val sb = StringBuilder()
        if (answers.isNotEmpty()) {
            answers.forEachIndexed { i, ans ->
                sb.append("• P${i + 1}: $ans\n")
            }
        } else {
            sb.append("• Jawaban telah dianalisis otomatis oleh sistem TechCare.")
        }
        val ringkasanJawaban = sb.toString().trim()
        findViewById<TextView>(R.id.tvRingkasanJawaban)?.text = ringkasanJawaban

        // Dapatkan data diagnosis dan solusi yang spesifik untuk masalah ini
        val diag = DiagnosisDataRepository.getDiagnosisResult(masalah)

        findViewById<TextView>(R.id.tvKemungkinanDeskripsi)?.text = diag.possibleCause
        findViewById<TextView>(R.id.tvSolusiJudul1)?.text = diag.solution1Title
        findViewById<TextView>(R.id.tvSolusiDesc1)?.text = diag.solution1Desc

        findViewById<TextView>(R.id.tvSolusiJudul2)?.text = diag.solution2Title
        findViewById<TextView>(R.id.tvSolusiDesc2)?.text = diag.solution2Desc

        findViewById<TextView>(R.id.tvSolusiJudul3)?.text = diag.solution3Title
        findViewById<TextView>(R.id.tvSolusiDesc3)?.text = diag.solution3Desc

        // Tombol 1: Masalah Sudah Teratasi
        findViewById<MaterialButton>(R.id.btnMasalahTeratasi)?.setOnClickListener {
            Toast.makeText(this, "Senang bisa membantu! Masalah Anda telah berhasil diselesaikan.", Toast.LENGTH_LONG).show()
            val intent = Intent(this, CekBantuanActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(intent)
            finish()
        }

        // Tombol 2: Masih Bermasalah? Panggil Teknisi -> Halaman 5 (BantuanTeknisiActivity)
        findViewById<MaterialButton>(R.id.btnMasihBermasalah)?.setOnClickListener {
            val intent = Intent(this, BantuanTeknisiActivity::class.java).apply {
                putExtra("EXTRA_KELUHAN", masalah)
                putExtra("EXTRA_RINGKASAN", ringkasanJawaban)
                putExtra("EXTRA_DIAG_ID", "#TC-DIAG-${(8000..9999).random()}")
            }
            startActivity(intent)
        }
    }
}
