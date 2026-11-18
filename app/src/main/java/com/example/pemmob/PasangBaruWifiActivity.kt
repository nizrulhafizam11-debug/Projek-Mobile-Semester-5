package com.example.pemmob

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import java.util.Calendar

class PasangBaruWifiActivity : AppCompatActivity() {

    private val wifiController = WifiController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pasang_baru_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        val etNama = findViewById<EditText>(R.id.etNama)
        val etNoHp = findViewById<EditText>(R.id.etNoHp)
        val etAlamat = findViewById<EditText>(R.id.etAlamat)

        if (SessionManager.userName.isNotBlank()) etNama.setText(SessionManager.userName)
        if (SessionManager.userPhone.isNotBlank()) etNoHp.setText(SessionManager.userPhone)
        if (SessionManager.userAlamat.isNotBlank()) etAlamat.setText(SessionManager.userAlamat)

        val paketList = arrayOf(
            "Paket Starter (30 Mbps) - Rp 225.000 /bln",
            "Paket Fast (50 Mbps) - Rp 325.000 /bln",
            "Paket Ultra (100 Mbps) - Rp 525.000 /bln"
        )
        val spinnerPaket = findViewById<Spinner>(R.id.spinnerPaket)
        val adapterPaket = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, paketList)
        spinnerPaket.adapter = adapterPaket

        val waktuList = arrayOf("Pagi (09:00 - 12:00 WIB)", "Siang (13:00 - 15:00 WIB)", "Sore (15:30 - 18:00 WIB)")
        val spinnerWaktu = findViewById<Spinner>(R.id.spinnerWaktu)
        val adapterWaktu = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, waktuList)
        spinnerWaktu.adapter = adapterWaktu

        val etTanggal = findViewById<EditText>(R.id.etTanggal)
        etTanggal.setOnClickListener {
            val c = Calendar.getInstance()
            val year = c.get(Calendar.YEAR)
            val month = c.get(Calendar.MONTH)
            val day = c.get(Calendar.DAY_OF_MONTH)

            val dpd = DatePickerDialog(this, { _, y, m, d ->
                etTanggal.setText("$d/${m + 1}/$y")
            }, year, month, day)
            dpd.show()
        }

        val btnKirim = findViewById<Button>(R.id.btnKirimPasangBaru)
        btnKirim?.setOnClickListener {
            val nama = etNama.text.toString().trim()
            val hp = etNoHp.text.toString().trim()
            val alamat = etAlamat.text.toString().trim()

            if (nama.isEmpty() || hp.isEmpty() || alamat.isEmpty()) {
                Toast.makeText(this, "Mohon lengkapi nama, nomor HP, dan alamat pemasangan!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val namaPaket = spinnerPaket.selectedItem.toString().substringBefore(" -")
            val tgl = etTanggal.text.toString().trim().ifBlank { "Kamis, 16 Oktober 2026" }
            val waktu = spinnerWaktu.selectedItem.toString()

            btnKirim.isEnabled = false
            btnKirim.text = "Mengirim Pendaftaran..."

            wifiController.createOrder(
                nama = nama,
                noHp = hp,
                alamat = alamat,
                paketWifi = namaPaket,
                tanggal = tgl,
                waktu = waktu,
                jenisLayanan = "Pemasangan Baru ($namaPaket)",
                onSuccess = { idOrder ->
                    Toast.makeText(this, "Pendaftaran Berhasil! ID Order: $idOrder", Toast.LENGTH_LONG).show()
                    val intent = Intent(this, InternetWifiActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    startActivity(intent)
                    finish()
                },
                onFailure = { error ->
                    btnKirim.isEnabled = true
                    btnKirim.text = "Kirim Pendaftaran"
                    Toast.makeText(this, "Gagal mendaftar: ${error.message}", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
}
