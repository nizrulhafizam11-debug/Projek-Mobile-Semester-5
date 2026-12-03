package com.example.pemmob

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.SessionManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import java.util.Locale

class ServiceKomputerActivity : AppCompatActivity() {

    private val servisController = ServisController()
    private var selectedMetode = "Penjemputan Teknisi"
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var isFetchingLocation = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineLocationGranted || coarseLocationGranted) {
            fetchCurrentLocation()
        } else {
            Toast.makeText(this, "Izin lokasi diperlukan untuk mengisi alamat secara otomatis", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_service_komputer)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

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
            if (isFetchingLocation) {
                Toast.makeText(this, "Sedang mengambil lokasi, mohon tunggu...", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            checkLocationPermissionAndFetch()
        }
    }

    private fun checkLocationPermissionAndFetch() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            fetchCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation() {
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val isGpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) ?: false
        val isNetworkEnabled = locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ?: false

        if (!isGpsEnabled && !isNetworkEnabled) {
            Toast.makeText(this, "Silakan aktifkan GPS / Lokasi perangkat Anda", Toast.LENGTH_LONG).show()
            return
        }

        val tvGunakanLokasi = findViewById<TextView>(R.id.tvGunakanLokasi)
        tvGunakanLokasi?.text = "Mencari lokasi..."
        isFetchingLocation = true
        Toast.makeText(this, "Sedang mendeteksi lokasi saat ini...", Toast.LENGTH_SHORT).show()

        val cancellationTokenSource = CancellationTokenSource()

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    getAddressFromLocation(location)
                } else {
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc: Location? ->
                        if (lastLoc != null) {
                            getAddressFromLocation(lastLoc)
                        } else {
                            resetLocationUi()
                            Toast.makeText(this, "Gagal mendapatkan lokasi. Pastikan GPS aktif.", Toast.LENGTH_SHORT).show()
                        }
                    }.addOnFailureListener {
                        resetLocationUi()
                        Toast.makeText(this, "Gagal mendapatkan lokasi saat ini.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .addOnFailureListener { e ->
                resetLocationUi()
                Toast.makeText(this, "Gagal mendeteksi lokasi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun resetLocationUi() {
        isFetchingLocation = false
        val tvGunakanLokasi = findViewById<TextView>(R.id.tvGunakanLokasi)
        tvGunakanLokasi?.text = "Gunakan Lokasi Saat Ini"
    }

    private fun getAddressFromLocation(location: Location) {
        val etAlamat = findViewById<EditText>(R.id.etAlamat)
        Thread {
            try {
                val geocoder = Geocoder(this, Locale.forLanguageTag("id-ID"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    geocoder.getFromLocation(location.latitude, location.longitude, 1) { addresses ->
                        runOnUiThread {
                            applyAddressResult(addresses, location, etAlamat)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    runOnUiThread {
                        applyAddressResult(addresses, location, etAlamat)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    resetLocationUi()
                    etAlamat?.setText("Lokasi: ${location.latitude}, ${location.longitude}")
                    Toast.makeText(this, "Lokasi koordinat berhasil didapatkan", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun applyAddressResult(addresses: List<Address>?, location: Location, etAlamat: EditText?) {
        resetLocationUi()
        if (!addresses.isNullOrEmpty()) {
            val address = addresses[0]
            val fullAddress = address.getAddressLine(0)
                ?: listOfNotNull(
                    address.thoroughfare,
                    address.subLocality,
                    address.locality,
                    address.subAdminArea,
                    address.adminArea
                ).joinToString(", ")

            if (fullAddress.isNotBlank()) {
                etAlamat?.setText(fullAddress)
                Toast.makeText(this, "Lokasi saat ini berhasil diterapkan", Toast.LENGTH_SHORT).show()
            } else {
                etAlamat?.setText("Lokasi: ${location.latitude}, ${location.longitude}")
                Toast.makeText(this, "Lokasi koordinat berhasil didapatkan", Toast.LENGTH_SHORT).show()
            }
        } else {
            etAlamat?.setText("Lokasi: ${location.latitude}, ${location.longitude}")
            Toast.makeText(this, "Lokasi koordinat berhasil didapatkan", Toast.LENGTH_SHORT).show()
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
