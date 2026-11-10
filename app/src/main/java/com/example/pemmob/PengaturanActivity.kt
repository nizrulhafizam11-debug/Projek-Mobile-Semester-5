package com.example.pemmob

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.google.android.material.button.MaterialButton

class PengaturanActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnSaveSetting: MaterialButton

    private lateinit var switchNotif: Switch
    private lateinit var switchDeveloperData: Switch
    private lateinit var switchCalendar: Switch
    private lateinit var switchPrivacy: Switch

    // SharedPreferences untuk menyimpan status switch secara lokal di HP
    private val sharedPrefs by lazy {
        getSharedPreferences("pengaturan_sahabat_teknisi", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pengaturan)

        // Inisialisasi View berdasarkan ID XML
        btnBack = findViewById(R.id.btnBack)
        btnSaveSetting = findViewById(R.id.btnSaveSetting)

        switchNotif = findViewById(R.id.switchNotif)
        switchDeveloperData = findViewById(R.id.switchDeveloperData)
        switchCalendar = findViewById(R.id.switchCalendar)
        switchPrivacy = findViewById(R.id.switchPrivacy)

        // 1. Muat status pengaturan yang tersimpan sebelumnya
        loadSavedSettings()

        // 2. Tombol Kembali
        btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // 3. Logika Interaktif saat Switch Notifikasi diaktifkan
        switchNotif.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                periksaDanMintaIzin(Manifest.permission.POST_NOTIFICATIONS, 101)
            }
        }

        // 4. Logika Interaktif saat Switch Kalender diaktifkan
        switchCalendar.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                periksaDanMintaIzin(Manifest.permission.WRITE_CALENDAR, 102)
            }
        }

        // 5. Tombol Simpan Pengaturan
        btnSaveSetting.setOnClickListener {
            saveSettingsToDevice()
        }
    }

    private fun loadSavedSettings() {
        // Mengambil data lama, jika belum ada default-nya false (mati)
        switchNotif.isChecked = sharedPrefs.getBoolean("notif", false)
        switchDeveloperData.isChecked = sharedPrefs.getBoolean("dev_data", false)
        switchCalendar.isChecked = sharedPrefs.getBoolean("calendar", false)
        switchPrivacy.isChecked = sharedPrefs.getBoolean("privacy", false)
    }

    private fun saveSettingsToDevice() {
        // Simpan semua status switch ke SharedPreferences
        sharedPrefs.edit {
            putBoolean("notif", switchNotif.isChecked)
            putBoolean("dev_data", switchDeveloperData.isChecked)
            putBoolean("calendar", switchCalendar.isChecked)
            putBoolean("privacy", switchPrivacy.isChecked)
        }

        // Feedback Toast
        Toast.makeText(
            this,
            "Pengaturan berhasil disimpan!",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    private fun periksaDanMintaIzin(permission: String, requestCode: Int) {
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(permission), requestCode)
        }
    }

    // Menangani respons ketika user menekan "Izinkan" atau "Tolak" pada pop-up sistem
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        val isGranted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED

        when (requestCode) {
            101 -> { // Respons Izin Notifikasi
                if (!isGranted) {
                    Toast.makeText(this, "Izin notifikasi ditolak", Toast.LENGTH_SHORT).show()
                    switchNotif.isChecked = false
                } else {
                    Toast.makeText(this, "Izin notifikasi aktif", Toast.LENGTH_SHORT).show()
                }
            }
            102 -> { // Respons Izin Kalender
                if (!isGranted) {
                    Toast.makeText(this, "Izin akses kalender ditolak", Toast.LENGTH_SHORT).show()
                    switchCalendar.isChecked = false
                } else {
                    Toast.makeText(this, "Izin akses kalender aktif", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
