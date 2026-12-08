package com.example.pemmob

import android.Manifest
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import android.view.MotionEvent
import androidx.core.widget.NestedScrollView
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PasangBaruWifiActivity : AppCompatActivity(), OnMapReadyCallback {

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001

        // Polygon batas administratif Kecamatan Bengkalis, Kabupaten Bengkalis, Riau
        private val POLYGON_BENGKALIS = listOf(
            LatLng(1.565, 102.050),
            LatLng(1.580, 102.100),
            LatLng(1.550, 102.180),
            LatLng(1.520, 102.260),
            LatLng(1.480, 102.320),
            LatLng(1.420, 102.310),
            LatLng(1.380, 102.280),
            LatLng(1.370, 102.220),
            LatLng(1.410, 102.140),
            LatLng(1.430, 102.070),
            LatLng(1.470, 102.040),
            LatLng(1.530, 102.030)
        )
    }

    private val wifiController = WifiController()

    // Google Maps MapView & Fused Location Provider Client
    private var mapView: MapView? = null
    private var googleMap: GoogleMap? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    // Status step saat ini (1 sampai 5)
    private var currentStep = 1

    // Data Step 1: Pilihan Paket WiFi
    private var selectedPaket = "Paket Fast"
    private var selectedSpeed = "50 Mbps"
    private var selectedPrice = 325000

    // Data Step 2: Titik Lokasi Pemasangan (Default: Bengkalis Kota)
    private var selectedLat = 1.4812
    private var selectedLng = 102.1334
    private var selectedJalan = "Jl. Jend. Sudirman"
    private var selectedKelurahan = "Bengkalis Kota"
    private var selectedKecamatan = "Kecamatan Bengkalis"
    private var selectedKabupatenProvinsi = "Kab. Bengkalis, Riau"
    private var selectedAddress = "Jl. Jend. Sudirman, Bengkalis Kota, Kec. Bengkalis, Kab. Bengkalis, Riau 28711"
    private var isLocationValid = false
    private var isCoverageChecked = false
    private var hasClickedLokasiSaya = false

    // Data Step 3: Data Diri Pemohon
    private var namaPemohon = ""
    private var noHpPemohon = ""
    private var emailPemohon = ""
    private var alamatPemasangan = ""
    private var catatanLokasi = ""
    private var lastSyncedLocationAddress = ""

    // Data Step 4: Jadwal Instalasi
    private var selectedTanggal = ""
    private var selectedWaktuSlot = "Pagi (09:00 - 12:00 WIB)"
    private var catatanTeknisi = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        // Inisialisasi Google Maps SDK
        try {
            MapsInitializer.initialize(applicationContext)
        } catch (_: Exception) {}

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pasang_baru_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Cek jika ada paket yang dikirim melalui Intent dari halaman sebelumnya
        intent.getStringExtra("EXTRA_SELECTED_PACKAGE")?.let { pkg ->
            when {
                pkg.contains("starter", ignoreCase = true) -> {
                    selectedPaket = "Paket Starter"
                    selectedSpeed = "30 Mbps"
                    selectedPrice = 225000
                }
                pkg.contains("ultra", ignoreCase = true) -> {
                    selectedPaket = "Paket Ultra"
                    selectedSpeed = "100 Mbps"
                    selectedPrice = 525000
                }
                else -> {
                    selectedPaket = "Paket Fast"
                    selectedSpeed = "50 Mbps"
                    selectedPrice = 325000
                }
            }
        }

        setupNavigationAndBack()
        setupStep1Paket()
        setupStep2GoogleMaps(savedInstanceState)
        setupStep3DataDiri()
        setupStep4Jadwal()
        setupStep5Konfirmasi()

        updateStepperUI(1)
    }

    private fun setupNavigationAndBack() {
        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            handleBackNavigation()
        }

        findViewById<MaterialButton>(R.id.btnBackStep)?.setOnClickListener {
            handleBackNavigation()
        }

        findViewById<MaterialButton>(R.id.btnNextStep)?.setOnClickListener {
            handleNextNavigation()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackNavigation()
            }
        })
    }

    private fun handleBackNavigation() {
        if (currentStep > 1) {
            goToStep(currentStep - 1)
        } else {
            finish()
        }
    }

    private fun handleNextNavigation() {
        when (currentStep) {
            1 -> {
                goToStep(2)
            }
            2 -> {
                // Step 2: Pastikan ketersediaan jaringan sudah dicek dan tercover wilayah Kecamatan Bengkalis
                if (!isCoverageChecked) {
                    Toast.makeText(this, "Silakan klik Cek Ketersediaan Jaringan terlebih dahulu", Toast.LENGTH_SHORT).show()
                    return
                }
                if (!isLocationValid) {
                    showWilayahWarningDialog()
                    return
                }
                goToStep(3)
            }
            3 -> {
                // Step 3: Validasi input data diri pemohon
                val etNama = findViewById<EditText>(R.id.etNama)
                val etNoHp = findViewById<EditText>(R.id.etNoHp)
                val etEmail = findViewById<EditText>(R.id.etEmail)
                val etAlamat = findViewById<EditText>(R.id.etAlamat)
                val etCatatan = findViewById<EditText>(R.id.etCatatanTambahan)

                namaPemohon = etNama?.text?.toString()?.trim().orEmpty()
                noHpPemohon = etNoHp?.text?.toString()?.trim().orEmpty()
                emailPemohon = etEmail?.text?.toString()?.trim().orEmpty()
                alamatPemasangan = etAlamat?.text?.toString()?.trim().orEmpty()
                catatanLokasi = etCatatan?.text?.toString()?.trim().orEmpty()

                if (namaPemohon.isBlank()) {
                    etNama?.error = "Nama lengkap wajib diisi"
                    etNama?.requestFocus()
                    Toast.makeText(this, "Mohon masukkan nama lengkap pemohon", Toast.LENGTH_SHORT).show()
                    return
                }

                if (noHpPemohon.isBlank()) {
                    etNoHp?.error = "Nomor WhatsApp wajib diisi"
                    etNoHp?.requestFocus()
                    Toast.makeText(this, "Mohon masukkan nomor WhatsApp pemohon", Toast.LENGTH_SHORT).show()
                    return
                }

                if (noHpPemohon.length < 9) {
                    etNoHp?.error = "Nomor WhatsApp minimal 9 digit"
                    etNoHp?.requestFocus()
                    Toast.makeText(this, "Format nomor WhatsApp tidak valid", Toast.LENGTH_SHORT).show()
                    return
                }

                if (emailPemohon.isNotBlank() && (!emailPemohon.contains("@") || !emailPemohon.contains("."))) {
                    etEmail?.error = "Format email tidak valid"
                    etEmail?.requestFocus()
                    Toast.makeText(this, "Format email tidak valid", Toast.LENGTH_SHORT).show()
                    return
                }

                if (alamatPemasangan.isBlank()) {
                    etAlamat?.error = "Alamat lengkap wajib diisi"
                    etAlamat?.requestFocus()
                    Toast.makeText(this, "Mohon masukkan alamat lengkap pemasangan", Toast.LENGTH_SHORT).show()
                    return
                }

                goToStep(4)
            }
            4 -> {
                // Step 4: Validasi jadwal pemasangan
                val etCatatanTeknisi = findViewById<EditText>(R.id.etCatatanTeknisi)
                catatanTeknisi = etCatatanTeknisi?.text?.toString()?.trim().orEmpty()

                if (selectedTanggal.isBlank()) {
                    Toast.makeText(this, "Silakan tentukan tanggal pemasangan terlebih dahulu", Toast.LENGTH_SHORT).show()
                    return
                }

                if (selectedWaktuSlot.isBlank()) {
                    Toast.makeText(this, "Silakan pilih salah satu slot waktu kedatangan", Toast.LENGTH_SHORT).show()
                    return
                }

                populateSummaryStep5()
                goToStep(5)
            }
            5 -> {
                // Step 5: Konfirmasi dan kirim pesanan
                submitOrderWifi()
            }
        }
    }

    private fun goToStep(targetStep: Int) {
        currentStep = targetStep
        if (targetStep == 3) {
            syncAlamatFromLokasi(force = false)
        }
        updateStepperUI(targetStep)
    }

    private fun updateStepperUI(step: Int) {
        val tvHeaderSubtitle = findViewById<TextView>(R.id.tvHeaderSubtitle)
        val btnBackStep = findViewById<MaterialButton>(R.id.btnBackStep)
        val btnNextStep = findViewById<MaterialButton>(R.id.btnNextStep)

        // Update Subtitle Header
        val stepNames = listOf(
            "Pilihan Paket WiFi",
            "Titik Lokasi Pemasangan",
            "Data Diri Pemohon",
            "Jadwal Instalasi",
            "Ringkasan & Konfirmasi"
        )
        tvHeaderSubtitle?.text = "Langkah $step dari 5: ${stepNames[step - 1]}"

        // Update visibility kontainer masing-masing step
        val isStep2 = (step == 2)
        findViewById<View>(R.id.layoutStep1Paket)?.visibility = if (step == 1) View.VISIBLE else View.GONE
        findViewById<View>(R.id.layoutStep2Lokasi)?.visibility = if (isStep2) View.VISIBLE else View.GONE
        findViewById<View>(R.id.layoutStep3DataDiri)?.visibility = if (step == 3) View.VISIBLE else View.GONE
        findViewById<View>(R.id.layoutStep4Jadwal)?.visibility = if (step == 4) View.VISIBLE else View.GONE
        findViewById<View>(R.id.layoutStep5Konfirmasi)?.visibility = if (step == 5) View.VISIBLE else View.GONE

        if (isStep2) {
            mapView?.onResume()
        }

        // Update stepper badges & labels
        val badges = listOf(
            findViewById<TextView>(R.id.tvStep1Badge),
            findViewById<TextView>(R.id.tvStep2Badge),
            findViewById<TextView>(R.id.tvStep3Badge),
            findViewById<TextView>(R.id.tvStep4Badge),
            findViewById<TextView>(R.id.tvStep5Badge)
        )
        val labels = listOf(
            findViewById<TextView>(R.id.tvStep1Label),
            findViewById<TextView>(R.id.tvStep2Label),
            findViewById<TextView>(R.id.tvStep3Label),
            findViewById<TextView>(R.id.tvStep4Label),
            findViewById<TextView>(R.id.tvStep5Label)
        )
        val lines = listOf(
            findViewById<View>(R.id.lineStep1to2),
            findViewById<View>(R.id.lineStep2to3),
            findViewById<View>(R.id.lineStep3to4),
            findViewById<View>(R.id.lineStep4to5)
        )

        for (i in 0 until 5) {
            val stepNumber = i + 1
            val badge = badges[i]
            val label = labels[i]

            when {
                stepNumber < step -> {
                    badge?.setBackgroundResource(R.drawable.bg_badge_selesai)
                    badge?.text = "✓"
                    badge?.setTextColor(Color.parseColor("#16A34A"))
                    label?.setTextColor(Color.parseColor("#16A34A"))
                }
                stepNumber == step -> {
                    badge?.setBackgroundResource(R.drawable.bg_circle_blue)
                    badge?.text = "$stepNumber"
                    badge?.setTextColor(Color.WHITE)
                    label?.setTextColor(ContextCompat.getColor(this, R.color.primary_blue))
                }
                else -> {
                    badge?.setBackgroundResource(R.drawable.bg_circle_white)
                    badge?.text = "$stepNumber"
                    badge?.setTextColor(Color.parseColor("#94A3B8"))
                    label?.setTextColor(Color.parseColor("#94A3B8"))
                }
            }
        }

        for (i in 0 until 4) {
            val line = lines[i]
            if (i + 1 < step) {
                line?.setBackgroundColor(Color.parseColor("#16A34A"))
            } else {
                line?.setBackgroundColor(Color.parseColor("#E2E8F0"))
            }
        }

        // Tombol Kembali
        btnBackStep?.visibility = if (step > 1) View.VISIBLE else View.GONE

        // Teks tombol Lanjut / Konfirmasi
        btnNextStep?.text = when (step) {
            1 -> "Lanjutkan ke Pemilihan Lokasi"
            2 -> "Lanjutkan ke Data Diri"
            3 -> "Lanjutkan ke Jadwal Instalasi"
            4 -> "Lanjutkan ke Konfirmasi"
            5 -> "Konfirmasi & Kirim Pesanan"
            else -> "Lanjutkan"
        }

        // Tombol lanjutkan hanya aktif jika jaringan sudah dicek dan tercover saat berada di step 2
        if (step == 2) {
            btnNextStep?.isEnabled = isCoverageChecked && isLocationValid
            findViewById<MaterialButton>(R.id.btnGunakanLokasiIni)?.isEnabled = true
        } else {
            btnNextStep?.isEnabled = true
        }

        if (step == 3) {
            val tvRingkasPaket = findViewById<TextView>(R.id.tvStep3RingkasPaket)
            val tvRingkasLokasi = findViewById<TextView>(R.id.tvStep3RingkasLokasi)
            tvRingkasPaket?.text = "$selectedPaket ($selectedSpeed) — Rp ${String.format("%,d", selectedPrice).replace(',', '.')} /bln"
            tvRingkasLokasi?.text = "Lokasi: $selectedAddress"

            val etAlamat = findViewById<EditText>(R.id.etAlamat)
            if (etAlamat?.text.isNullOrBlank()) {
                etAlamat?.setText(selectedAddress)
            }
        }
    }

    // =========================================================================
    // STEP 1: PILIHAN PAKET WIFI
    // =========================================================================
    private fun setupStep1Paket() {
        val cardStarter = findViewById<MaterialCardView>(R.id.cardPaketStarter)
        val cardFast = findViewById<MaterialCardView>(R.id.cardPaketFast)
        val cardUltra = findViewById<MaterialCardView>(R.id.cardPaketUltra)

        val updateSelection = {
            cardStarter?.strokeColor = if (selectedPaket == "Paket Starter") ContextCompat.getColor(this, R.color.primary_blue) else ContextCompat.getColor(this, R.color.card_stroke)
            cardStarter?.strokeWidth = if (selectedPaket == "Paket Starter") 6 else 3
            findViewById<ImageView>(R.id.ivRadioStarter)?.setImageResource(if (selectedPaket == "Paket Starter") R.drawable.bg_circle_blue else R.drawable.bg_circle_white)

            cardFast?.strokeColor = if (selectedPaket == "Paket Fast") ContextCompat.getColor(this, R.color.primary_blue) else ContextCompat.getColor(this, R.color.card_stroke)
            cardFast?.strokeWidth = if (selectedPaket == "Paket Fast") 6 else 3
            findViewById<ImageView>(R.id.ivRadioFast)?.setImageResource(if (selectedPaket == "Paket Fast") R.drawable.bg_circle_blue else R.drawable.bg_circle_white)

            cardUltra?.strokeColor = if (selectedPaket == "Paket Ultra") ContextCompat.getColor(this, R.color.primary_blue) else ContextCompat.getColor(this, R.color.card_stroke)
            cardUltra?.strokeWidth = if (selectedPaket == "Paket Ultra") 6 else 3
            findViewById<ImageView>(R.id.ivRadioUltra)?.setImageResource(if (selectedPaket == "Paket Ultra") R.drawable.bg_circle_blue else R.drawable.bg_circle_white)
        }

        cardStarter?.setOnClickListener {
            selectedPaket = "Paket Starter"
            selectedSpeed = "30 Mbps"
            selectedPrice = 225000
            updateSelection()
        }

        cardFast?.setOnClickListener {
            selectedPaket = "Paket Fast"
            selectedSpeed = "50 Mbps"
            selectedPrice = 325000
            updateSelection()
        }

        cardUltra?.setOnClickListener {
            selectedPaket = "Paket Ultra"
            selectedSpeed = "100 Mbps"
            selectedPrice = 525000
            updateSelection()
        }

        updateSelection()
    }

    // =========================================================================
    // STEP 2: GOOGLE MAPS ASLI & VALIDASI WILAYAH KECAMATAN BENGKALIS
    // =========================================================================
    private fun setupStep2GoogleMaps(savedInstanceState: Bundle?) {
        mapView = findViewById(R.id.mapView)
        mapView?.onCreate(savedInstanceState)
        mapView?.getMapAsync(this)

        // Cegah NestedScrollView induk memotong gesture scroll/zoom peta
        val nestedScroll = findViewById<NestedScrollView>(R.id.nestedScrollContainer)
        val mapContainer = findViewById<View>(R.id.mapContainer)
        mapContainer?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    nestedScroll?.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    nestedScroll?.requestDisallowInterceptTouchEvent(false)
                }
            }
            false
        }

        // Tombol Lokasi Saya (Current Location GPS)
        findViewById<View>(R.id.btnGpsLocation)?.setOnClickListener {
            checkLocationPermissionAndMove()
        }

        // Tombol Cek Ketersediaan Jaringan (generate lokasi otomatis + validasi cakupan)
        findViewById<MaterialButton>(R.id.btnGunakanLokasiIni)?.setOnClickListener {
            checkLocationPermissionAndMove()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // 1. Tipe peta normal resolusi penuh dengan pewarnaan standar Google Maps yang tajam
        map.mapType = GoogleMap.MAP_TYPE_NORMAL
        map.isBuildingsEnabled = true
        map.isIndoorEnabled = true

        // 2. Kontrol UI interaktif Google Maps
        map.uiSettings.apply {
            isCompassEnabled = true
            isRotateGesturesEnabled = true
            isScrollGesturesEnabled = true
            isZoomGesturesEnabled = true
            isTiltGesturesEnabled = true
            isZoomControlsEnabled = true
            isMyLocationButtonEnabled = false
            isMapToolbarEnabled = false
        }

        // 3. Batas wilayah Kecamatan Bengkalis: garis biru bersih TANPA fill/overlay berwarna yang mengaburkan detail jalan
        map.addPolygon(
            PolygonOptions()
                .addAll(POLYGON_BENGKALIS)
                .strokeColor(Color.parseColor("#2563EB"))
                .strokeWidth(5f)
                .fillColor(Color.TRANSPARENT)
        )

        // 4. Posisi kamera awal (Bengkalis Kota) dengan zoom level optimal (15.5) agar detail jalan terlihat jelas
        val initialLatLng = LatLng(selectedLat, selectedLng)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(initialLatLng, 15.5f))

        // 5. Listener saat kamera peta digeser dan berhenti (mengambil titik koordinat di tengah peta)
        map.setOnCameraIdleListener {
            if (!hasClickedLokasiSaya) return@setOnCameraIdleListener
            val center = map.cameraPosition.target
            onCoordinateSelected(center.latitude, center.longitude)
        }

        // 6. Listener saat peta diketuk
        map.setOnMapClickListener { latLng ->
            map.animateCamera(CameraUpdateFactory.newLatLng(latLng))
            onCoordinateSelected(latLng.latitude, latLng.longitude)
        }
    }

    private fun moveCameraTo(lat: Double, lng: Double, zoom: Float = 16.0f) {
        val target = LatLng(lat, lng)
        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(target, zoom))
        onCoordinateSelected(lat, lng)
    }

    private fun checkLocationPermissionAndMove() {
        val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
            return
        }

        fetchCurrentDeviceLocation()
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentDeviceLocation() {
        Toast.makeText(this, "Mendeteksi koordinat GPS...", Toast.LENGTH_SHORT).show()

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    hasClickedLokasiSaya = true
                    isCoverageChecked = true
                    findViewById<View>(R.id.cardRincianAlamatPeta)?.visibility = View.VISIBLE
                    moveCameraTo(location.latitude, location.longitude, 16.5f)
                    Toast.makeText(this, "Lokasi GPS berhasil diterapkan", Toast.LENGTH_SHORT).show()
                } else {
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            hasClickedLokasiSaya = true
                            isCoverageChecked = true
                            findViewById<View>(R.id.cardRincianAlamatPeta)?.visibility = View.VISIBLE
                            moveCameraTo(lastLoc.latitude, lastLoc.longitude, 16.5f)
                        } else {
                            Toast.makeText(this, "Pastikan GPS aktif pada perangkat Anda", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal mendapatkan lokasi GPS: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            fetchCurrentDeviceLocation()
        }
    }

    // NOTE: Algoritma Point in Polygon (Ray Casting) untuk validasi batas administratif wilayah Kecamatan Bengkalis
    private fun isPointInBengkalisPolygon(lat: Double, lng: Double): Boolean {
        var inside = false
        var j = POLYGON_BENGKALIS.size - 1
        for (i in POLYGON_BENGKALIS.indices) {
            val pi = POLYGON_BENGKALIS[i]
            val pj = POLYGON_BENGKALIS[j]
            if ((pi.latitude > lat) != (pj.latitude > lat) &&
                (lng < (pj.longitude - pi.longitude) * (lat - pi.latitude) / (pj.latitude - pi.latitude) + pi.longitude)
            ) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    // NOTE: Mengevaluasi titik koordinat dan menjalankan Reverse Geocoding untuk menampilkan rincian alamat lengkap
    private fun onCoordinateSelected(lat: Double, lng: Double) {
        selectedLat = lat
        selectedLng = lng

        val tvCoordinates = findViewById<TextView>(R.id.tvCoordinates)
        tvCoordinates?.text = String.format(Locale.US, "Koordinat: %.5f, %.5f", lat, lng)

        // Validasi titik koordinat terhadap polygon Kecamatan Bengkalis
        val insideBengkalis = isPointInBengkalisPolygon(lat, lng)

        Thread {
            var namaJalan = "Jl. Titik Pemasangan"
            var kelurahanDesa = "Bengkalis Kota"
            var kecamatan = "Kecamatan Bengkalis"
            var kabupatenProvinsi = "Kab. Bengkalis, Riau"
            var fullAddress = "Kecamatan Bengkalis, Kabupaten Bengkalis, Provinsi Riau"

            try {
                val geocoder = Geocoder(this@PasangBaruWifiActivity, Locale.Builder().setLanguage("id").setRegion("ID").build())
                @Suppress("DEPRECATION")
                val addressList = geocoder.getFromLocation(lat, lng, 1)

                if (!addressList.isNullOrEmpty()) {
                    val addr = addressList[0]
                    namaJalan = addr.thoroughfare ?: addr.featureName ?: "Jl. Titik Terpilih"
                    kelurahanDesa = addr.subLocality ?: addr.locality ?: "Bengkalis"
                    kecamatan = addr.subAdminArea?.takeIf { it.contains("bengkalis", ignoreCase = true) }
                        ?: "Kecamatan Bengkalis"
                    kabupatenProvinsi = "${addr.subAdminArea ?: "Kab. Bengkalis"}, ${addr.adminArea ?: "Riau"}"

                    val fullLines = (0..addr.maxAddressLineIndex).joinToString(", ") { addr.getAddressLine(it) }
                    if (fullLines.isNotBlank()) {
                        fullAddress = fullLines
                    }
                }
            } catch (e: Exception) {
                // Fallback default wilayah
            }

            runOnUiThread {
                if (insideBengkalis) {
                    isLocationValid = true
                    selectedJalan = namaJalan
                    selectedKelurahan = kelurahanDesa
                    selectedKecamatan = "Kecamatan Bengkalis"
                    selectedKabupatenProvinsi = "Kab. Bengkalis, Riau"
                    selectedAddress = if (fullAddress.contains("bengkalis", ignoreCase = true)) fullAddress else "$selectedJalan, $selectedKelurahan, Kec. Bengkalis, Kab. Bengkalis, Riau"

                    displayValidationSuccess(selectedJalan, selectedKelurahan, selectedKecamatan, selectedKabupatenProvinsi, selectedAddress)
                    syncAlamatFromLokasi(force = false)
                } else {
                    isLocationValid = false
                    selectedJalan = namaJalan
                    selectedKelurahan = kelurahanDesa
                    selectedKecamatan = "Di Luar Wilayah Layanan"
                    selectedKabupatenProvinsi = kabupatenProvinsi
                    selectedAddress = "Titik koordinat berada di luar wilayah Kecamatan Bengkalis (Lat: $lat, Lng: $lng)"

                    displayValidationFailed(selectedJalan, selectedKelurahan, selectedKecamatan, selectedKabupatenProvinsi, selectedAddress)
                }

                if (currentStep == 2) {
                    findViewById<MaterialButton>(R.id.btnNextStep)?.isEnabled = isCoverageChecked && isLocationValid
                }
            }
        }.start()
    }

    private fun displayValidationSuccess(
        jalan: String,
        kelurahan: String,
        kecamatan: String,
        kabProv: String,
        alamatLengkap: String
    ) {
        findViewById<TextView>(R.id.tvNamaJalan)?.text = jalan
        findViewById<TextView>(R.id.tvKelurahanDesa)?.text = kelurahan
        findViewById<TextView>(R.id.tvKecamatan)?.text = kecamatan
        findViewById<TextView>(R.id.tvKabupatenProvinsi)?.text = kabProv
        findViewById<TextView>(R.id.tvSelectedAddress)?.text = alamatLengkap

        val layoutValidation = findViewById<LinearLayout>(R.id.layoutValidationBadge)
        val ivIcon = findViewById<ImageView>(R.id.ivValidationIcon)
        val tvText = findViewById<TextView>(R.id.tvValidationText)

        layoutValidation?.setBackgroundResource(R.drawable.bg_badge_baru)
        layoutValidation?.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.transparent)
        layoutValidation?.setBackgroundColor(Color.parseColor("#DCFCE7"))
        ivIcon?.setImageResource(R.drawable.ic_check)
        ivIcon?.setColorFilter(Color.parseColor("#059669"))
        tvText?.text = "Wilayah Tercover: Kecamatan Bengkalis, Kab. Bengkalis, Riau"
        tvText?.setTextColor(Color.parseColor("#059669"))
    }

    private fun displayValidationFailed(
        jalan: String,
        kelurahan: String,
        kecamatan: String,
        kabProv: String,
        alamatLengkap: String
    ) {
        findViewById<TextView>(R.id.tvNamaJalan)?.text = jalan
        findViewById<TextView>(R.id.tvKelurahanDesa)?.text = kelurahan
        findViewById<TextView>(R.id.tvKecamatan)?.text = kecamatan
        findViewById<TextView>(R.id.tvKabupatenProvinsi)?.text = kabProv
        findViewById<TextView>(R.id.tvSelectedAddress)?.text = alamatLengkap

        val layoutValidation = findViewById<LinearLayout>(R.id.layoutValidationBadge)
        val ivIcon = findViewById<ImageView>(R.id.ivValidationIcon)
        val tvText = findViewById<TextView>(R.id.tvValidationText)

        layoutValidation?.setBackgroundResource(R.drawable.bg_badge_baru)
        layoutValidation?.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.transparent)
        layoutValidation?.setBackgroundColor(Color.parseColor("#FEE2E2"))
        ivIcon?.setImageResource(R.drawable.ic_warning)
        ivIcon?.setColorFilter(Color.parseColor("#DC2626"))
        tvText?.text = "Maaf, pemasangan WiFi hanya tersedia di Kecamatan Bengkalis, Kabupaten Bengkalis, Provinsi Riau."
        tvText?.setTextColor(Color.parseColor("#DC2626"))
    }

    private fun showWilayahWarningDialog() {
        AlertDialog.Builder(this)
            .setTitle("Wilayah di Luar Jangkauan")
            .setMessage("Maaf, pemasangan WiFi hanya tersedia di Kecamatan Bengkalis, Kabupaten Bengkalis, Provinsi Riau.\n\nSilakan geser peta ke dalam wilayah Kecamatan Bengkalis atau pilih salah satu pilihan cepat wilayah di bawah peta.")
            .setIcon(R.drawable.ic_warning)
            .setPositiveButton("Ke Bengkalis Kota") { dialog, _ ->
                moveCameraTo(1.4812, 102.1334)
                dialog.dismiss()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    // =========================================================================
    // STEP 3: PENGISIAN DATA DIRI
    // =========================================================================
    private fun setupStep3DataDiri() {
        val etNama = findViewById<EditText>(R.id.etNama)
        val etNoHp = findViewById<EditText>(R.id.etNoHp)

        if (SessionManager.userName.isNotBlank()) {
            etNama?.setText(SessionManager.userName)
        }
        if (SessionManager.userPhone.isNotBlank()) {
            etNoHp?.setText(SessionManager.userPhone)
        }
        syncAlamatFromLokasi(force = true)
    }

    // NOTE: Mengisi alamat Step 3 secara otomatis sesuai titik lokasi yang dipilih pada Step 2
    private fun syncAlamatFromLokasi(force: Boolean) {
        if (!isLocationValid || selectedAddress.isBlank()) return
        val etAlamat = findViewById<EditText>(R.id.etAlamat) ?: return
        val currentAlamat = etAlamat.text?.toString()?.trim().orEmpty()
        if (force || currentAlamat.isBlank() || currentAlamat == lastSyncedLocationAddress) {
            etAlamat.setText(selectedAddress)
            alamatPemasangan = selectedAddress
            lastSyncedLocationAddress = selectedAddress
        }
    }

    // =========================================================================
    // STEP 4: PEMILIHAN JADWAL INSTALASI
    // =========================================================================
    private fun setupStep4Jadwal() {
        val tvSelectedTanggal = findViewById<TextView>(R.id.tvSelectedTanggal)

        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val sdf = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.Builder().setLanguage("id").setRegion("ID").build())
        selectedTanggal = sdf.format(calendar.time)
        tvSelectedTanggal?.text = selectedTanggal

        findViewById<View>(R.id.btnPilihTanggal)?.setOnClickListener {
            val c = Calendar.getInstance()
            val year = c.get(Calendar.YEAR)
            val month = c.get(Calendar.MONTH)
            val day = c.get(Calendar.DAY_OF_MONTH)

            val dpd = DatePickerDialog(this, { _, y, m, d ->
                val selectedCal = Calendar.getInstance()
                selectedCal.set(y, m, d)
                selectedTanggal = sdf.format(selectedCal.time)
                tvSelectedTanggal?.text = selectedTanggal
            }, year, month, day)

            dpd.datePicker.minDate = System.currentTimeMillis() + 86400000L
            dpd.show()
        }

        findViewById<View>(R.id.btnQuickBesok)?.setOnClickListener {
            val calBesok = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
            selectedTanggal = sdf.format(calBesok.time)
            tvSelectedTanggal?.text = selectedTanggal
            Toast.makeText(this, "Jadwal dipilih: $selectedTanggal", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btnQuickLusa)?.setOnClickListener {
            val calLusa = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 2) }
            selectedTanggal = sdf.format(calLusa.time)
            tvSelectedTanggal?.text = selectedTanggal
            Toast.makeText(this, "Jadwal dipilih: $selectedTanggal", Toast.LENGTH_SHORT).show()
        }

        val cardPagi = findViewById<MaterialCardView>(R.id.cardSlotPagi)
        val cardSiang = findViewById<MaterialCardView>(R.id.cardSlotSiang)
        val cardSore = findViewById<MaterialCardView>(R.id.cardSlotSore)

        val ivCheckPagi = findViewById<ImageView>(R.id.ivCheckSlotPagi)
        val ivCheckSiang = findViewById<ImageView>(R.id.ivCheckSlotSiang)
        val ivCheckSore = findViewById<ImageView>(R.id.ivCheckSlotSore)

        val updateSlots = {
            val primaryColor = ContextCompat.getColor(this, R.color.primary_blue)
            val strokeColor = ContextCompat.getColor(this, R.color.card_stroke)

            val isPagi = selectedWaktuSlot.contains("Pagi", ignoreCase = true)
            val isSiang = selectedWaktuSlot.contains("Siang", ignoreCase = true)
            val isSore = selectedWaktuSlot.contains("Sore", ignoreCase = true)

            cardPagi?.strokeColor = if (isPagi) primaryColor else strokeColor
            cardPagi?.strokeWidth = if (isPagi) 4 else 2
            cardPagi?.setCardBackgroundColor(if (isPagi) Color.parseColor("#EFF6FF") else Color.WHITE)
            ivCheckPagi?.visibility = if (isPagi) View.VISIBLE else View.GONE

            cardSiang?.strokeColor = if (isSiang) primaryColor else strokeColor
            cardSiang?.strokeWidth = if (isSiang) 4 else 2
            cardSiang?.setCardBackgroundColor(if (isSiang) Color.parseColor("#EFF6FF") else Color.WHITE)
            ivCheckSiang?.visibility = if (isSiang) View.VISIBLE else View.GONE

            cardSore?.strokeColor = if (isSore) primaryColor else strokeColor
            cardSore?.strokeWidth = if (isSore) 4 else 2
            cardSore?.setCardBackgroundColor(if (isSore) Color.parseColor("#EFF6FF") else Color.WHITE)
            ivCheckSore?.visibility = if (isSore) View.VISIBLE else View.GONE
        }

        cardPagi?.setOnClickListener {
            selectedWaktuSlot = "Pagi (09:00 - 12:00 WIB)"
            updateSlots()
        }

        cardSiang?.setOnClickListener {
            selectedWaktuSlot = "Siang (13:00 - 15:00 WIB)"
            updateSlots()
        }

        cardSore?.setOnClickListener {
            selectedWaktuSlot = "Sore (15:30 - 18:00 WIB)"
            updateSlots()
        }

        updateSlots()
    }

    // =========================================================================
    // STEP 5: KONFIRMASI PESANAN & SUBMIT KE FIREBASE
    // =========================================================================
    private fun setupStep5Konfirmasi() {
        // Setup awal jika diperlukan
    }

    private fun populateSummaryStep5() {
        findViewById<TextView>(R.id.tvSummaryPaketNama)?.text = selectedPaket
        findViewById<TextView>(R.id.tvSummaryPaketSpeed)?.text = selectedSpeed
        findViewById<TextView>(R.id.tvSummaryPaketHarga)?.text = "Rp ${String.format("%,d", selectedPrice).replace(',', '.')} /bulan"

        findViewById<TextView>(R.id.tvSummaryAlamat)?.text = alamatPemasangan
        findViewById<TextView>(R.id.tvSummaryKoordinat)?.text = String.format(Locale.US, "Titik Koordinat: %.5f, %.5f (%s, %s)", selectedLat, selectedLng, selectedKelurahan, selectedKecamatan)

        findViewById<TextView>(R.id.tvSummaryNama)?.text = namaPemohon
        findViewById<TextView>(R.id.tvSummaryNoHp)?.text = noHpPemohon
        findViewById<TextView>(R.id.tvSummaryEmail)?.text = if (emailPemohon.isNotBlank()) emailPemohon else "-"

        findViewById<TextView>(R.id.tvSummaryJadwal)?.text = "$selectedTanggal • $selectedWaktuSlot"
        findViewById<TextView>(R.id.tvSummaryCatatanTeknisi)?.text = if (catatanTeknisi.isNotBlank()) "Catatan: $catatanTeknisi" else if (catatanLokasi.isNotBlank()) "Catatan Lokasi: $catatanLokasi" else "Catatan: -"
    }

    private fun submitOrderWifi() {
        val btnNext = findViewById<MaterialButton>(R.id.btnNextStep)
        val btnBack = findViewById<MaterialButton>(R.id.btnBackStep)
        val progressBar = findViewById<ProgressBar>(R.id.progressSubmit)

        btnNext?.isEnabled = false
        btnNext?.text = ""
        btnBack?.isEnabled = false
        progressBar?.visibility = View.VISIBLE

        val targetUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val fullNotes = listOfNotNull(
            catatanLokasi.takeIf { it.isNotBlank() }?.let { "Lokasi: $it" },
            catatanTeknisi.takeIf { it.isNotBlank() }?.let { "Teknisi: $it" }
        ).joinToString(" | ")

        val order = WifiController.WifiOrder(
            userId = targetUserId,
            namaPelanggan = namaPemohon,
            nomorHp = noHpPemohon,
            email = emailPemohon,
            alamat = alamatPemasangan,
            catatan = fullNotes,
            paketWifi = selectedPaket,
            kecepatan = selectedSpeed,
            totalTagihan = selectedPrice,
            statusPembayaran = "Menunggu Pembayaran",
            statusPemasangan = "Menunggu Konfirmasi Jadwal",
            metodeBayar = "QRIS",
            tanggalPemasangan = selectedTanggal,
            waktuPemasangan = selectedWaktuSlot,
            latitude = selectedLat,
            longitude = selectedLng,
            jenisLayanan = "Pemasangan Baru ($selectedPaket)"
        )

        wifiController.createOrder(
            order = order,
            onSuccess = { idOrder ->
                progressBar?.visibility = View.GONE
                btnNext?.isEnabled = true
                btnNext?.text = "Pesanan Berhasil!"

                showOrderSuccessDialog(idOrder)
            },
            onFailure = { error ->
                progressBar?.visibility = View.GONE
                btnNext?.isEnabled = true
                btnNext?.text = "Konfirmasi & Kirim Pesanan"
                btnBack?.isEnabled = true
                Toast.makeText(this, "Gagal mengirim pesanan: ${error.message}", Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun showOrderSuccessDialog(idOrder: String) {
        AlertDialog.Builder(this)
            .setTitle("Pesanan WiFi Berhasil Terkirim!")
            .setMessage("Nomor Pesanan: $idOrder\nPaket: $selectedPaket ($selectedSpeed)\nJadwal: $selectedTanggal\nStatus: Menunggu Konfirmasi Jadwal\n\nTim teknisi kami akan segera mengonfirmasi pesanan dan menghubungi nomor WhatsApp Anda.")
            .setIcon(R.drawable.ic_check)
            .setCancelable(false)
            .setPositiveButton("Lihat Status Pesanan") { dialog, _ ->
                dialog.dismiss()
                val intent = Intent(this, InternetWifiActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                startActivity(intent)
                finish()
            }
            .show()
    }

    // =========================================================================
    // SIKLUS HIDUP MAPVIEW (GOOGLE MAPS SDK MAPVIEW LIFECYCLE)
    // =========================================================================
    override fun onStart() {
        super.onStart()
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView?.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView?.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView?.onSaveInstanceState(outState)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView?.onDestroy()
    }
}
