package com.example.pemmob

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.SessionManager
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip

class ServiceKomputerActivity : AppCompatActivity() {

    private val servisController = ServisController()
    private var selectedMetode = "Penjemputan Teknisi"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_service_komputer)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        setupUserData()
        setupGejalaChips()
        setupMetodeServis()
        setupLokasiButton()
        setupCharCounter()

        val btnAjukan = findViewById<Button>(R.id.btnAjukan)
        val progressBar = findViewById<ProgressBar>(R.id.progressAjukan)
        btnAjukan?.setOnClickListener {
            submitServis(btnAjukan, progressBar)
        }
    }

    private fun setupUserData() {
        val etNama = findViewById<EditText>(R.id.etNamaPelanggan)
        if (SessionManager.userName.isNotBlank()) {
            etNama?.setText(SessionManager.userName)
        }

        val etNomorHp = findViewById<EditText>(R.id.etNomorHp)
        if (SessionManager.userPhone.isNotBlank()) {
            val phone = SessionManager.userPhone.removePrefix("+62").removePrefix("62").removePrefix("0")
            etNomorHp?.setText(phone)
        }
    }

    private fun setupGejalaChips() {
        val etKendala = findViewById<EditText>(R.id.etKendala) ?: return

        val chipAction: (String) -> Unit = { gejala ->
            val currentText = etKendala.text.toString().trim()
            if (currentText.isBlank()) {
                etKendala.setText(gejala)
            } else if (!currentText.contains(gejala, ignoreCase = true)) {
                etKendala.setText("$currentText, $gejala")
            }
            etKendala.setSelection(etKendala.text.length)
        }

        findViewById<Chip>(R.id.chipLayarBlank)?.setOnClickListener { chipAction("Layar Blank") }
        findViewById<Chip>(R.id.chipMatiTotal)?.setOnClickListener { chipAction("Mati Total") }
        findViewById<Chip>(R.id.chipLambatHang)?.setOnClickListener { chipAction("Lambat / Hang") }
        findViewById<Chip>(R.id.chipKenaAir)?.setOnClickListener { chipAction("Kena Air") }
    }

    private fun setupMetodeServis() {
        val cardDropIn = findViewById<MaterialCardView>(R.id.cardMethodDropIn)
        val cardPenjemputan = findViewById<MaterialCardView>(R.id.cardMethodPenjemputan)
        val frameRadioDropIn = findViewById<FrameLayout>(R.id.frameRadioDropIn)
        val frameRadioPenjemputan = findViewById<FrameLayout>(R.id.frameRadioPenjemputan)
        val iconRadioDropIn = findViewById<ImageView>(R.id.iconRadioDropIn)
        val iconRadioPenjemputan = findViewById<ImageView>(R.id.iconRadioPenjemputan)
        val cardDetailLokasi = findViewById<MaterialCardView>(R.id.cardDetailLokasi)

        val colorPrimary = Color.parseColor("#2563EB")
        val colorStroke = Color.parseColor("#E2E8F0")

        cardDropIn?.setOnClickListener {
            selectedMetode = "Drop In (Antar ke Toko)"
            cardDropIn.strokeColor = colorPrimary
            cardDropIn.strokeWidth = 4
            cardPenjemputan?.strokeColor = colorStroke
            cardPenjemputan?.strokeWidth = 2

            frameRadioDropIn?.setBackgroundResource(R.drawable.bg_circle_blue)
            iconRadioDropIn?.visibility = View.VISIBLE
            frameRadioPenjemputan?.setBackgroundResource(R.drawable.bg_circle_white)
            iconRadioPenjemputan?.visibility = View.GONE

            cardDetailLokasi?.visibility = View.GONE
        }

        cardPenjemputan?.setOnClickListener {
            selectedMetode = "Penjemputan Teknisi"
            cardPenjemputan.strokeColor = colorPrimary
            cardPenjemputan.strokeWidth = 4
            cardDropIn?.strokeColor = colorStroke
            cardDropIn?.strokeWidth = 2

            frameRadioPenjemputan?.setBackgroundResource(R.drawable.bg_circle_blue)
            iconRadioPenjemputan?.visibility = View.VISIBLE
            frameRadioDropIn?.setBackgroundResource(R.drawable.bg_circle_white)
            iconRadioDropIn?.visibility = View.GONE

            cardDetailLokasi?.visibility = View.VISIBLE
        }
    }

    private fun setupLokasiButton() {
        findViewById<View>(R.id.btnGunakanLokasi)?.setOnClickListener {
            val etAlamat = findViewById<EditText>(R.id.etAlamat)
            etAlamat?.setText("Jl. Sudirman No. 45, Karet Semanggi, Jakarta Selatan")
            Toast.makeText(this, "Lokasi saat ini berhasil diterapkan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupCharCounter() {
        val etKendala = findViewById<EditText>(R.id.etKendala)
        val tvCharCounter = findViewById<TextView>(R.id.tvCharCounter)

        tvCharCounter?.text = "${etKendala?.text?.length ?: 0}/300"
        etKendala?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                tvCharCounter?.text = "${s?.length ?: 0}/300"
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun submitServis(btnAjukan: Button, progressBar: ProgressBar?) {
        val etNama = findViewById<EditText>(R.id.etNamaPelanggan)
        val etPerangkat = findViewById<EditText>(R.id.etNamaPerangkat)
        val etKendala = findViewById<EditText>(R.id.etKendala)
        val etAlamat = findViewById<EditText>(R.id.etAlamat)
        val etNomorHp = findViewById<EditText>(R.id.etNomorHp)
        val etCatatan = findViewById<EditText>(R.id.etCatatanKurir)

        val nama = etNama?.text?.toString()?.trim() ?: ""
        val perangkat = etPerangkat?.text?.toString()?.trim() ?: ""
        val kendala = etKendala?.text?.toString()?.trim() ?: ""
        val alamat = if (selectedMetode.contains("Drop In", ignoreCase = true)) {
            "Workshop Pemmob TechCare, Jl. Pemuda No. 12"
        } else {
            etAlamat?.text?.toString()?.trim() ?: ""
        }
        val nomorHpRaw = etNomorHp?.text?.toString()?.trim() ?: ""
        val nomorHp = if (nomorHpRaw.startsWith("0")) nomorHpRaw else "08$nomorHpRaw"
        val catatan = etCatatan?.text?.toString()?.trim() ?: ""

        if (nama.isBlank()) {
            Toast.makeText(this, "Mohon isi nama lengkap pelanggan", Toast.LENGTH_SHORT).show()
            return
        }
        if (perangkat.isBlank()) {
            Toast.makeText(this, "Mohon isi nama komputer/perangkat", Toast.LENGTH_SHORT).show()
            return
        }
        if (kendala.isBlank()) {
            Toast.makeText(this, "Mohon isi kendala yang dialami", Toast.LENGTH_SHORT).show()
            return
        }
        if (!selectedMetode.contains("Drop In", ignoreCase = true) && alamat.isBlank()) {
            Toast.makeText(this, "Mohon isi alamat lengkap penjemputan", Toast.LENGTH_SHORT).show()
            return
        }

        btnAjukan.isEnabled = false
        progressBar?.visibility = View.VISIBLE

        servisController.insertServis(
            namaPelanggan = nama,
            perangkat = perangkat,
            kendala = kendala,
            metode = selectedMetode,
            alamat = alamat,
            nomorHp = nomorHp,
            catatan = catatan,
            onSuccess = { idTiket ->
                progressBar?.visibility = View.GONE
                Toast.makeText(this, "Pengajuan servis berhasil: $idTiket", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, TrackerActivity::class.java).apply {
                    putExtra("EXTRA_TIKET_ID", idTiket)
                    putExtra("EXTRA_PERANGKAT", perangkat)
                    putExtra("EXTRA_KENDALA", kendala)
                    putExtra("EXTRA_METODE", selectedMetode)
                    putExtra("EXTRA_STATUS", "Tiket Diterima")
                }
                startActivity(intent)
                finish()
            },
            onFailure = { e ->
                progressBar?.visibility = View.GONE
                btnAjukan.isEnabled = true
                Toast.makeText(this, "Gagal mengajukan servis: ${e.message}", Toast.LENGTH_LONG).show()
            }
        )
    }
}
