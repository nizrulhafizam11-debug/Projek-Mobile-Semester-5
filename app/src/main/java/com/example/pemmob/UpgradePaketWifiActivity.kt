package com.example.pemmob

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import java.util.Calendar

class UpgradePaketWifiActivity : AppCompatActivity() {

    private val wifiController = WifiController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upgrade_paket_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        val etAlamat = findViewById<EditText>(R.id.etAlamatUpgrade)
        if (SessionManager.userAlamat.isNotBlank()) etAlamat.setText(SessionManager.userAlamat)

        val paketList = arrayOf("Paket Ultra (100 Mbps) - Rp 525.000 /bln", "Paket Starter (30 Mbps) - Rp 225.000 /bln")
        val spinnerPaket = findViewById<Spinner>(R.id.spinnerPaketBaru)
        val adapterPaket = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, paketList)
        spinnerPaket.adapter = adapterPaket

        val waktuList = arrayOf("Pagi (09:00 - 12:00 WIB)", "Siang (13:00 - 15:00 WIB)", "Sore (15:30 - 18:00 WIB)")
        val spinnerWaktu = findViewById<Spinner>(R.id.spinnerWaktuUpgrade)
        val adapterWaktu = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, waktuList)
        spinnerWaktu.adapter = adapterWaktu

        val etTanggal = findViewById<EditText>(R.id.etTanggalUpgrade)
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

        val btnKirim = findViewById<Button>(R.id.btnKirimUpgrade)
        btnKirim?.setOnClickListener {
            val namaUser = SessionManager.userName.ifBlank { "Budi Santoso" }
            val hpUser = SessionManager.userPhone.ifBlank { "0822000002" }
            val alamat = etAlamat.text.toString().trim().ifBlank { "Jl. Merdeka No. 45, Blok B, Jakarta" }
            val namaPaket = spinnerPaket.selectedItem.toString().substringBefore(" -")
            val tgl = etTanggal.text.toString().trim().ifBlank { "Rabu, 15 Oktober 2026" }
            val waktu = spinnerWaktu.selectedItem.toString()

            btnKirim.isEnabled = false
            btnKirim.text = "Mengirim Pengajuan..."

            wifiController.createOrder(
                nama = namaUser,
                noHp = hpUser,
                alamat = alamat,
                paketWifi = namaPaket,
                tanggal = tgl,
                waktu = waktu,
                jenisLayanan = "Upgrade Paket ke $namaPaket",
                onSuccess = { idOrder ->
                    Toast.makeText(this, "Pengajuan Upgrade Dikirim! ID Order: $idOrder", Toast.LENGTH_LONG).show()
                    val intent = Intent(this, InternetWifiActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    startActivity(intent)
                    finish()
                },
                onFailure = { error ->
                    btnKirim.isEnabled = true
                    btnKirim.text = "Kirim Pengajuan Upgrade"
                    Toast.makeText(this, "Gagal upgrade: ${error.message}", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
}
