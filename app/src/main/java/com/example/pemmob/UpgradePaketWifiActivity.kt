package com.example.pemmob

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.WifiController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.NumberFormat
import java.util.Locale

class UpgradePaketWifiActivity : AppCompatActivity() {

    private val wifiController = WifiController()

    // Data Paket Saat Ini
    private var currentOrderId = ""
    private var currentPaket = "Paket Starter (30 Mbps)"
    private var currentSpeed = "30 Mbps"
    private var currentPrice = 225000
    private var currentAlamat = "Jl. Merdeka No. 45, Bengkalis"
    private var currentNama = "Pelanggan Sahabat Teknisi"
    private var currentNoHp = "0822000002"
    private var currentTagihanId = "#WF-99214"

    // Data Paket Upgrade yang Dipilih
    private var selectedPaketNama = "Paket Fast"
    private var selectedSpeed = "50 Mbps"
    private var selectedPrice = 325000

    // Views
    private lateinit var tvCurrentPaketNama: TextView
    private lateinit var tvCurrentSpeed: TextView
    private lateinit var tvCurrentPrice: TextView
    private lateinit var tvCurrentDetail: TextView

    private lateinit var layoutPilihanPaketUpgrade: LinearLayout
    private lateinit var cardOptionFast: MaterialCardView
    private lateinit var cardOptionUltra: MaterialCardView
    private lateinit var cardMaxPackageNotice: MaterialCardView

    private lateinit var ivRadioFast: ImageView
    private lateinit var ivRadioUltra: ImageView
    private lateinit var tvSelisihFast: TextView
    private lateinit var tvSelisihUltra: TextView

    private lateinit var cardRingkasanUpgrade: MaterialCardView
    private lateinit var tvSummaryPaketBaru: TextView
    private lateinit var tvSummaryTarifBaru: TextView
    private lateinit var tvSummarySelisih: TextView

    private lateinit var btnKirimUpgrade: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upgrade_paket_wifi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initViews()
        loadDataFromIntentOrSession()
        setupCurrentPackageUI()
        setupUpgradeOptions()
        setupSubmitButton()
    }

    private fun initViews() {
        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        tvCurrentPaketNama = findViewById(R.id.tvCurrentPaketNama)
        tvCurrentSpeed = findViewById(R.id.tvCurrentSpeed)
        tvCurrentPrice = findViewById(R.id.tvCurrentPrice)
        tvCurrentDetail = findViewById(R.id.tvCurrentDetail)

        layoutPilihanPaketUpgrade = findViewById(R.id.layoutPilihanPaketUpgrade)
        cardOptionFast = findViewById(R.id.cardOptionFast)
        cardOptionUltra = findViewById(R.id.cardOptionUltra)
        cardMaxPackageNotice = findViewById(R.id.cardMaxPackageNotice)

        ivRadioFast = findViewById(R.id.ivRadioFast)
        ivRadioUltra = findViewById(R.id.ivRadioUltra)
        tvSelisihFast = findViewById(R.id.tvSelisihFast)
        tvSelisihUltra = findViewById(R.id.tvSelisihUltra)

        cardRingkasanUpgrade = findViewById(R.id.cardRingkasanUpgrade)
        tvSummaryPaketBaru = findViewById(R.id.tvSummaryPaketBaru)
        tvSummaryTarifBaru = findViewById(R.id.tvSummaryTarifBaru)
        tvSummarySelisih = findViewById(R.id.tvSummarySelisih)

        // Sembunyikan card jadwal kunjungan teknisi (tidak diperlukan untuk upgrade)
        findViewById<MaterialCardView>(R.id.cardJadwalUpgrade)?.visibility = View.GONE

        btnKirimUpgrade = findViewById(R.id.btnKirimUpgrade)
    }

    private fun loadDataFromIntentOrSession() {
        currentOrderId = intent.getStringExtra("EXTRA_ORDER_ID") ?: ""
        currentPaket = intent.getStringExtra("EXTRA_PAKET_SAAT_INI") ?: "Paket Starter (30 Mbps)"
        currentSpeed = intent.getStringExtra("EXTRA_KECEPATAN_SAAT_INI") ?: wifiController.getSpeed(currentPaket)
        currentPrice = intent.getIntExtra("EXTRA_HARGA_SAAT_INI", wifiController.calculatePrice(currentPaket))
        currentAlamat = intent.getStringExtra("EXTRA_ALAMAT") ?: if (SessionManager.userAlamat.isNotBlank()) SessionManager.userAlamat else "Kecamatan Bengkalis, Riau"
        currentNama = intent.getStringExtra("EXTRA_NAMA") ?: if (SessionManager.userName.isNotBlank()) SessionManager.userName else "Pelanggan Sahabat Teknisi"
        currentNoHp = intent.getStringExtra("EXTRA_NO_HP") ?: if (SessionManager.userPhone.isNotBlank()) SessionManager.userPhone else "0822000002"
        currentTagihanId = intent.getStringExtra("EXTRA_ID_TAGIHAN") ?: "#WF-99214"
    }

    private fun setupCurrentPackageUI() {
        tvCurrentPaketNama.text = currentPaket
        tvCurrentSpeed.text = currentSpeed
        tvCurrentPrice.text = "Rp ${formatRupiah(currentPrice)} /bln"
        tvCurrentDetail.text = "ID Layanan: $currentOrderId • Alamat: $currentAlamat"
    }

    private fun setupUpgradeOptions() {
        val currentSpeedVal = wifiController.getSpeedMbps(currentPaket)

        val priceFast = 325000
        val priceUltra = 525000

        val selisihFast = priceFast - currentPrice
        val selisihUltra = priceUltra - currentPrice

        tvSelisihFast.text = if (selisihFast > 0) "+Rp ${formatRupiah(selisihFast)} /bln" else "Rp 0 /bln"
        tvSelisihUltra.text = if (selisihUltra > 0) "+Rp ${formatRupiah(selisihUltra)} /bln" else "Rp 0 /bln"

        when {
            currentSpeedVal < 50 -> {
                cardOptionFast.visibility = View.VISIBLE
                cardOptionUltra.visibility = View.VISIBLE
                cardMaxPackageNotice.visibility = View.GONE
                cardRingkasanUpgrade.visibility = View.VISIBLE
                btnKirimUpgrade.isEnabled = true
                btnKirimUpgrade.text = "Ajukan Upgrade Paket"
                selectPackage("Fast")
            }
            currentSpeedVal in 50..99 -> {
                cardOptionFast.visibility = View.GONE
                cardOptionUltra.visibility = View.VISIBLE
                cardMaxPackageNotice.visibility = View.GONE
                cardRingkasanUpgrade.visibility = View.VISIBLE
                btnKirimUpgrade.isEnabled = true
                btnKirimUpgrade.text = "Ajukan Upgrade Paket"
                selectPackage("Ultra")
            }
            else -> {
                cardOptionFast.visibility = View.GONE
                cardOptionUltra.visibility = View.GONE
                cardMaxPackageNotice.visibility = View.VISIBLE
                cardRingkasanUpgrade.visibility = View.GONE
                btnKirimUpgrade.isEnabled = false
                btnKirimUpgrade.text = "Sudah Paket Tertinggi"
            }
        }

        cardOptionFast.setOnClickListener { selectPackage("Fast") }
        cardOptionUltra.setOnClickListener { selectPackage("Ultra") }
    }

    private fun selectPackage(type: String) {
        val colorPrimary = ContextCompat.getColor(this, R.color.primary_blue)
        val colorMuted = ContextCompat.getColor(this, R.color.text_muted)
        val colorStrokeDefault = Color.parseColor("#CBD5E1")

        if (type.equals("Fast", ignoreCase = true)) {
            selectedPaketNama = "Paket Fast"
            selectedSpeed = "50 Mbps"
            selectedPrice = 325000

            cardOptionFast.strokeColor = colorPrimary
            cardOptionFast.strokeWidth = 4
            cardOptionFast.setCardBackgroundColor(Color.parseColor("#F8FAFC"))
            ivRadioFast.setImageResource(R.drawable.baseline_check_circle_24)
            ivRadioFast.setColorFilter(colorPrimary)

            cardOptionUltra.strokeColor = colorStrokeDefault
            cardOptionUltra.strokeWidth = 2
            cardOptionUltra.setCardBackgroundColor(Color.WHITE)
            ivRadioUltra.setImageResource(R.drawable.bg_step_circle)
            ivRadioUltra.setColorFilter(colorMuted)
        } else {
            selectedPaketNama = "Paket Ultra"
            selectedSpeed = "100 Mbps"
            selectedPrice = 525000

            cardOptionUltra.strokeColor = colorPrimary
            cardOptionUltra.strokeWidth = 4
            cardOptionUltra.setCardBackgroundColor(Color.parseColor("#F8FAFC"))
            ivRadioUltra.setImageResource(R.drawable.baseline_check_circle_24)
            ivRadioUltra.setColorFilter(colorPrimary)

            cardOptionFast.strokeColor = colorStrokeDefault
            cardOptionFast.strokeWidth = 2
            cardOptionFast.setCardBackgroundColor(Color.WHITE)
            ivRadioFast.setImageResource(R.drawable.bg_step_circle)
            ivRadioFast.setColorFilter(colorMuted)
        }

        updateSummary()
    }

    private fun updateSummary() {
        val selisih = selectedPrice - currentPrice
        tvSummaryPaketBaru.text = "$selectedPaketNama ($selectedSpeed)"
        tvSummaryTarifBaru.text = "Rp ${formatRupiah(selectedPrice)} /bln"
        tvSummarySelisih.text = if (selisih > 0) "+Rp ${formatRupiah(selisih)} /bln" else "Rp 0 /bln"
    }

    private fun setupSubmitButton() {
        btnKirimUpgrade.setOnClickListener {
            showConfirmationDialog()
        }
    }

    // Menampilkan dialog ringkasan sebelum mengirim permintaan upgrade
    private fun showConfirmationDialog() {
        val selisih = selectedPrice - currentPrice

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_konfirmasi_upgrade, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialogView.findViewById<TextView>(R.id.tvNamaPelanggan).text = currentNama
        dialogView.findViewById<TextView>(R.id.tvLayananWifi).text = "$currentOrderId - $currentPaket"
        dialogView.findViewById<TextView>(R.id.tvAlamatPemasangan).text = currentAlamat
        dialogView.findViewById<TextView>(R.id.tvPaketLama).text = "$currentPaket ($currentSpeed)"
        dialogView.findViewById<TextView>(R.id.tvPaketBaru).text = "$selectedPaketNama ($selectedSpeed)"
        dialogView.findViewById<TextView>(R.id.tvHargaLama).text = "Rp ${formatRupiah(currentPrice)} /bln"
        dialogView.findViewById<TextView>(R.id.tvHargaBaru).text = "Rp ${formatRupiah(selectedPrice)} /bln"
        dialogView.findViewById<TextView>(R.id.tvSelisihBiaya).text = "+Rp ${formatRupiah(selisih)} /bln"

        dialogView.findViewById<MaterialButton>(R.id.btnKirimPermintaan).setOnClickListener {
            dialog.dismiss()
            handleSubmitUpgrade()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnBatalUpgrade).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun handleSubmitUpgrade() {
        val userId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val selisih = selectedPrice - currentPrice

        btnKirimUpgrade.isEnabled = false
        btnKirimUpgrade.text = "Mengirim Pengajuan..."

        val request = WifiController.UpgradeWifiRequest(
            customerId = userId,
            customerName = currentNama,
            customerPhone = currentNoHp,
            wifiServiceId = currentOrderId,
            installationAddress = currentAlamat,
            oldPackageId = currentOrderId,
            newPackageId = "",
            oldPackageName = currentPaket,
            newPackageName = "$selectedPaketNama ($selectedSpeed)",
            oldSpeed = currentSpeed,
            newSpeed = selectedSpeed,
            oldPrice = currentPrice,
            newPrice = selectedPrice,
            priceDifference = selisih
        )

        wifiController.createUpgradeRequest(
            request = request,
            onSuccess = { upgradeId ->
                showSuccessUpgradeDialog(upgradeId)
            },
            onFailure = { error ->
                btnKirimUpgrade.isEnabled = true
                btnKirimUpgrade.text = "Ajukan Upgrade Paket"
                Toast.makeText(this, "Gagal mengajukan upgrade: ${error.message}", Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun showSuccessUpgradeDialog(upgradeId: String) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_rekomendasi_pasang_wifi, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val ivIcon = dialogView.findViewById<ImageView>(R.id.ivDialogIcon)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val tvMessage = dialogView.findViewById<TextView>(R.id.tvDialogMessage)
        val btnPasangBaru = dialogView.findViewById<MaterialButton>(R.id.btnDialogPasangBaru)
        val btnKembali = dialogView.findViewById<MaterialButton>(R.id.btnDialogKembali)

        ivIcon.setImageResource(R.drawable.baseline_check_circle_24)
        ivIcon.setColorFilter(ContextCompat.getColor(this, R.color.indicator_green))

        tvTitle.text = "Pengajuan Upgrade Berhasil!"
        tvMessage.text = "Pengajuan upgrade ke $selectedPaketNama ($selectedSpeed) dengan ID $upgradeId telah berhasil dikirim.\n\nTeknisi kami akan memeriksa dan mengkonfirmasi permintaan upgrade Anda. Silakan cek status pengajuan secara berkala."

        btnPasangBaru.text = "Selesai"
        btnPasangBaru.visibility = View.VISIBLE
        btnPasangBaru.setOnClickListener {
            dialog.dismiss()
            finish()
        }

        btnKembali.visibility = View.GONE

        dialog.show()
    }

    private fun formatRupiah(amount: Int): String {
        return NumberFormat.getNumberInstance(Locale("id", "ID")).format(amount)
    }
}
