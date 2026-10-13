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
import java.util.Calendar

class UpgradePaketWifiActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_upgrade_paket_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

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

        findViewById<Button>(R.id.btnKirimUpgrade)?.setOnClickListener {
            val intent = Intent(this, InternetWifiActivity::class.java).apply {
                putExtra("EXTRA_HAS_SCHEDULE", true)
                putExtra("EXTRA_SERVICE_TYPE", "Upgrade Paket ke ${spinnerPaket.selectedItem.toString().substringBefore(" -")}")
                val tgl = etTanggal.text.toString().trim()
                putExtra("EXTRA_DATE", if (tgl.isNotEmpty()) tgl else "Rabu, 15 Oktober 2026")
                putExtra("EXTRA_TIME", spinnerWaktu.selectedItem.toString())
                val alamat = findViewById<EditText>(R.id.etAlamatUpgrade).text.toString().trim()
                putExtra("EXTRA_ADDRESS", if (alamat.isNotEmpty()) alamat else "Jl. Merdeka No. 45, Blok B, Jakarta")
                putExtra("EXTRA_STATUS", "Menunggu Konfirmasi Jadwal")
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            Toast.makeText(this, "Pengajuan Upgrade Dikirim! Status: Menunggu Konfirmasi Jadwal", Toast.LENGTH_LONG).show()
            startActivity(intent)
            finish()
        }
    }
}
