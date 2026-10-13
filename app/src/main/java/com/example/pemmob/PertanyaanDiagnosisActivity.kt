package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton

class PertanyaanDiagnosisActivity : AppCompatActivity() {

    private var kategori: String = "KOMPUTER"
    private var masalah: String = "Tidak bisa menyala"
    private var questions: List<Question> = emptyList()
    private var currentIndex: Int = 0
    private val userAnswers = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pertanyaan_diagnosis)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        kategori = intent.getStringExtra("EXTRA_KATEGORI") ?: "KOMPUTER"
        masalah = intent.getStringExtra("EXTRA_MASALAH") ?: "Tidak bisa menyala"

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            if (currentIndex > 0) {
                currentIndex--
                renderQuestion()
            } else {
                finish()
            }
        }

        questions = DiagnosisDataRepository.getQuestions(masalah)
        findViewById<TextView>(R.id.tvDiagnosisIssueName)?.text = masalah

        renderQuestion()

        findViewById<MaterialButton>(R.id.btnSebelumnyaPertanyaan)?.setOnClickListener {
            if (currentIndex > 0) {
                currentIndex--
                renderQuestion()
            } else {
                finish()
            }
        }

        findViewById<MaterialButton>(R.id.btnLanjutPertanyaan)?.setOnClickListener {
            val rg = findViewById<RadioGroup>(R.id.rgOpsiJawaban)
            val selectedRbId = rg.checkedRadioButtonId
            val selectedAnswer = if (selectedRbId != -1) {
                findViewById<RadioButton>(selectedRbId).text.toString()
            } else {
                "Tidak Tahu / Belum Yakin"
            }

            if (currentIndex < userAnswers.size) {
                userAnswers[currentIndex] = selectedAnswer
            } else {
                userAnswers.add(selectedAnswer)
            }

            if (currentIndex < questions.size - 1) {
                currentIndex++
                renderQuestion()
            } else {
                // Selesai seluruh pertanyaan -> Lanjut ke Hasil Diagnosis & Solusi (Halaman 6)
                val intent = Intent(this, HasilDiagnosisActivity::class.java).apply {
                    putExtra("EXTRA_KATEGORI", kategori)
                    putExtra("EXTRA_MASALAH", masalah)
                    putStringArrayListExtra("EXTRA_ANSWERS", ArrayList(userAnswers))
                }
                startActivity(intent)
                finish()
            }
        }
    }

    private fun renderQuestion() {
        if (questions.isEmpty()) return

        val q = questions[currentIndex]
        val total = questions.size

        findViewById<TextView>(R.id.tvDiagnosisStepIndicator)?.text = "• PERTANYAAN ${currentIndex + 1} DARI $total"
        val percent = ((currentIndex + 1) * 100) / total
        findViewById<TextView>(R.id.tvDiagnosisProgressPercent)?.text = "$percent% Selesai"
        findViewById<TextView>(R.id.tvNomorPertanyaan)?.text = "Pertanyaan ${currentIndex + 1}"
        findViewById<TextView>(R.id.tvTeksPertanyaan)?.text = q.title
        findViewById<TextView>(R.id.tvSubteksPertanyaan)?.text = q.subtitle

        val rbA = findViewById<RadioButton>(R.id.rbOpsiA)
        val rbB = findViewById<RadioButton>(R.id.rbOpsiB)
        val rbC = findViewById<RadioButton>(R.id.rbOpsiC)
        val rbTidakTahu = findViewById<RadioButton>(R.id.rbOpsiTidakTahu)

        rbA.visibility = if (q.options.isNotEmpty()) View.VISIBLE else View.GONE
        if (q.options.isNotEmpty()) rbA.text = q.options[0]

        rbB.visibility = if (q.options.size > 1) View.VISIBLE else View.GONE
        if (q.options.size > 1) rbB.text = q.options[1]

        rbC.visibility = if (q.options.size > 2) View.VISIBLE else View.GONE
        if (q.options.size > 2) rbC.text = q.options[2]

        val rg = findViewById<RadioGroup>(R.id.rgOpsiJawaban)
        rg.check(R.id.rbOpsiA)

        val btnLanjut = findViewById<MaterialButton>(R.id.btnLanjutPertanyaan)
        if (currentIndex == total - 1) {
            btnLanjut?.text = "Lihat Hasil Diagnosis →"
        } else {
            btnLanjut?.text = "Lanjut →"
        }
    }
}
