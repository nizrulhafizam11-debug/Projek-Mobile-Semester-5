package com.example.pemmob

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.ServisController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class TrackerActivity : AppCompatActivity() {

    private val servisController = ServisController()
    private var currentTiketId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tracker)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.btnKembaliKeBeranda)?.setOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.btnHubungiTeknisi)?.setOnClickListener {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        // Ambil data tiket dari Intent jika dikirimkan oleh pemanggil
        val tiketId = intent.getStringExtra("EXTRA_TIKET_ID") ?: ""
        currentTiketId = tiketId
        val perangkat = intent.getStringExtra("EXTRA_PERANGKAT") ?: ""
        val kendala = intent.getStringExtra("EXTRA_KENDALA") ?: ""
        val metode = intent.getStringExtra("EXTRA_METODE") ?: ""
        val tanggalDibuat = intent.getStringExtra("EXTRA_TANGGAL_DIBUAT") ?: ""
        val statusTerkini = intent.getStringExtra("EXTRA_STATUS") ?: ""
        val hasilServis = intent.getStringExtra("EXTRA_HASIL_SERVIS")

        if (tiketId.isNotEmpty()) {
            bindTiketData(tiketId, perangkat, kendala, metode, tanggalDibuat, statusTerkini, hasilServis)
        }

        // NOTE: Mengambil dan memantau pembaruan status pengerjaan tiket servis secara realtime dari database Firebase
        if (tiketId.isNotEmpty()) {
            servisController.getServisByTiketIdRealtime(
                tiketId = tiketId,
                onUpdate = { servis ->
                    if (servis != null) {
                        val statusToUse = servis.getDisplayStatus()
                        bindTiketData(
                            id = servis.idTiket,
                            perangkat = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel,
                            kendala = if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan,
                            metode = servis.metode,
                            tanggal = servis.tanggalDibuat,
                            status = statusToUse,
                            hasil = servis.hasilServis,
                            servis = servis
                        )
                    }
                },
                onError = { error ->
                    Log.e("TrackerActivity", "Gagal memuat status tiket realtime: ${error.message}")
                }
            )
        } else {
            // Jika Tracker dibuka tanpa tiket spesifik, ambil pesanan aktif dari database
            servisController.getServisAktifRealtime(
                onUpdate = { servis ->
                    if (servis != null) {
                        currentTiketId = servis.idTiket
                        val statusToUse = servis.getDisplayStatus()
                        bindTiketData(
                            id = servis.idTiket,
                            perangkat = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel,
                            kendala = if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan,
                            metode = servis.metode,
                            tanggal = servis.tanggalDibuat,
                            status = statusToUse,
                            hasil = servis.hasilServis,
                            servis = servis
                        )
                    }
                },
                onError = { error ->
                    Log.e("TrackerActivity", "Gagal memuat tiket aktif: ${error.message}")
                }
            )
        }
    }

    // NOTE: Memperbarui elemen teks antarmuka dan timeline dengan data tiket servis terbaru
    private fun bindTiketData(
        id: String,
        perangkat: String,
        kendala: String,
        metode: String,
        tanggal: String,
        status: String,
        hasil: String?,
        servis: ServisController.ServisKomputer? = null
    ) {
        findViewById<TextView>(R.id.tvHeaderTiketId)?.text = id
        findViewById<TextView>(R.id.tvHeaderPerangkat)?.text = perangkat
        findViewById<TextView>(R.id.tvRingkasanTiketId)?.text = id
        findViewById<TextView>(R.id.tvRingkasanPerangkat)?.text = perangkat
        findViewById<TextView>(R.id.tvRingkasanKendala)?.text = kendala
        findViewById<TextView>(R.id.tvRingkasanMetode)?.text = metode
        findViewById<TextView>(R.id.tvRingkasanTanggal)?.text = tanggal

        setupTimeline(status, hasil, servis)
    }

    /**
     * Mengatur status pengerjaan servis pada timeline tracker pelanggan:
     * 1. Tiket Diterima
     * 2. Menunggu Pemeriksaan / Ditunda
     * 3. Sedang Dikerjakan / Diperbaiki
     * 4. Selesai beserta ringkasan dan foto hasil servis dari teknisi
     */
    private fun setupTimeline(
        currentStatus: String,
        hasilServis: String?,
        servis: ServisController.ServisKomputer? = null
    ) {
        val tvHeaderStatusBadge = findViewById<TextView>(R.id.tvHeaderStatusBadge)
        tvHeaderStatusBadge?.text = currentStatus

        val circle1 = findViewById<FrameLayout>(R.id.circleStep1)
        val icon1 = findViewById<ImageView>(R.id.iconStep1)
        val line1 = findViewById<View>(R.id.lineStep1)
        val tvTitle1 = findViewById<TextView>(R.id.tvTitleStep1)
        val tvTime1 = findViewById<TextView>(R.id.tvTimeStep1)

        val circle2 = findViewById<FrameLayout>(R.id.circleStep2)
        val icon2 = findViewById<ImageView>(R.id.iconStep2)
        val line2 = findViewById<View>(R.id.lineStep2)
        val tvTitle2 = findViewById<TextView>(R.id.tvTitleStep2)
        val tvTime2 = findViewById<TextView>(R.id.tvTimeStep2)
        val tvDesc2 = findViewById<TextView>(R.id.tvDescStep2)

        val circle3 = findViewById<FrameLayout>(R.id.circleStep3)
        val icon3 = findViewById<ImageView>(R.id.iconStep3)
        val line3 = findViewById<View>(R.id.lineStep3)
        val tvTitle3 = findViewById<TextView>(R.id.tvTitleStep3)
        val tvTime3 = findViewById<TextView>(R.id.tvTimeStep3)
        val tvDesc3 = findViewById<TextView>(R.id.tvDescStep3)
        val badge3 = findViewById<TextView>(R.id.badgeStep3)

        val circle4 = findViewById<FrameLayout>(R.id.circleStep4)
        val icon4 = findViewById<ImageView>(R.id.iconStep4)
        val tvTitle4 = findViewById<TextView>(R.id.tvTitleStep4)
        val tvTime4 = findViewById<TextView>(R.id.tvTimeStep4)
        val tvDesc4 = findViewById<TextView>(R.id.tvDescStep4)

        val cardHasil = findViewById<MaterialCardView>(R.id.cardHasilServis)
        val tvWaktuSelesai = findViewById<TextView>(R.id.tvWaktuSelesai)
        val tvHasilDetail = findViewById<TextView>(R.id.tvHasilServisDetail)
        val ivHasilFoto = findViewById<ImageView>(R.id.ivTrackerHasilFoto)

        val colorSuccess = Color.parseColor("#22C55E")
        val colorPrimary = Color.parseColor("#0D5CE5")
        val colorWarning = Color.parseColor("#D97706")
        val colorNeutral = Color.parseColor("#E2E8F0")
        val textTitle = Color.parseColor("#0F172A")
        val textMuted = Color.parseColor("#94A3B8")

        // Reset badgeStep3 visibility default
        badge3?.visibility = View.GONE
        cardHasil?.visibility = View.GONE
        ivHasilFoto?.visibility = View.GONE

        // Update waktu step dari data Firebase jika tersedia
        if (servis != null) {
            if (servis.tanggalDibuat.isNotBlank()) tvTime1?.text = servis.tanggalDibuat
            tvTime2?.text = when {
                servis.tanggalDitunda.isNotBlank() -> servis.tanggalDitunda
                servis.tanggalMulai.isNotBlank() -> servis.tanggalMulai
                else -> "-"
            }
            tvTime3?.text = servis.tanggalMulai.ifBlank { "-" }
            tvTime4?.text = servis.tanggalSelesai.ifBlank { "Menunggu" }
        }

        val statusLower = currentStatus.trim().lowercase()

        when {
            statusLower == "tiket diterima" || statusLower == "diterima" -> {
                tvHeaderStatusBadge?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EBF2FE"))
                tvHeaderStatusBadge?.setTextColor(colorPrimary)

                // Step 1: Active (Blue)
                circle1?.backgroundTintList = ColorStateList.valueOf(colorPrimary)
                icon1?.setImageResource(R.drawable.ic_clipboard_check)
                icon1?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line1?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle1?.setTextColor(colorPrimary)

                // Step 2, 3, 4: Neutral
                circle2?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon2?.imageTintList = ColorStateList.valueOf(textMuted)
                line2?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle2?.setTextColor(textMuted)

                circle3?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon3?.imageTintList = ColorStateList.valueOf(textMuted)
                line3?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle3?.setTextColor(textMuted)

                circle4?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon4?.imageTintList = ColorStateList.valueOf(textMuted)
                tvTitle4?.setTextColor(textMuted)
            }
            statusLower == "ditunda" || statusLower.contains("tunda") -> {
                tvHeaderStatusBadge?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF3C7"))
                tvHeaderStatusBadge?.setTextColor(colorWarning)

                // Step 1: Done (Green)
                circle1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon1?.setImageResource(R.drawable.ic_check)
                icon1?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                tvTitle1?.setTextColor(textTitle)

                // Step 2: Pemeriksaan / Ditunda (Amber)
                circle2?.backgroundTintList = ColorStateList.valueOf(colorWarning)
                icon2?.setImageResource(R.drawable.ic_search)
                icon2?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line2?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle2?.text = "Ditunda / Pemeriksaan"
                tvTitle2?.setTextColor(colorWarning)
                if (servis != null) {
                    val info = buildString {
                        if (servis.alasanPenundaan.isNotBlank()) append("Alasan: ${servis.alasanPenundaan}")
                        if (servis.hasilPemeriksaan.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append("Pemeriksaan: ${servis.hasilPemeriksaan}")
                        }
                    }
                    if (info.isNotBlank()) tvDesc2?.text = info
                }

                // Step 3, 4: Neutral
                circle3?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon3?.imageTintList = ColorStateList.valueOf(textMuted)
                line3?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle3?.setTextColor(textMuted)

                circle4?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon4?.imageTintList = ColorStateList.valueOf(textMuted)
                tvTitle4?.setTextColor(textMuted)
            }
            statusLower == "menunggu pemeriksaan" || statusLower.contains("pemeriksaan") -> {
                tvHeaderStatusBadge?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EBF2FE"))
                tvHeaderStatusBadge?.setTextColor(colorPrimary)

                // Step 1: Done (Green)
                circle1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon1?.setImageResource(R.drawable.ic_check)
                icon1?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                tvTitle1?.setTextColor(textTitle)

                // Step 2: Active (Blue)
                circle2?.backgroundTintList = ColorStateList.valueOf(colorPrimary)
                icon2?.setImageResource(R.drawable.ic_search)
                icon2?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line2?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle2?.setTextColor(colorPrimary)

                // Step 3, 4: Neutral
                circle3?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon3?.imageTintList = ColorStateList.valueOf(textMuted)
                line3?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle3?.setTextColor(textMuted)

                circle4?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon4?.imageTintList = ColorStateList.valueOf(textMuted)
                tvTitle4?.setTextColor(textMuted)
            }
            statusLower == "sedang diperbaiki" || statusLower == "sedang dikerjakan" || statusLower == "sedang diproses" || statusLower == "diproses" ||
            statusLower.contains("proses") || statusLower.contains("perbaikan") || statusLower.contains("dikerjakan") || statusLower.contains("menuju") -> {
                tvHeaderStatusBadge?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EBF2FE"))
                tvHeaderStatusBadge?.setTextColor(colorPrimary)

                // Step 1: Done (Green)
                circle1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon1?.setImageResource(R.drawable.ic_check)
                icon1?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                tvTitle1?.setTextColor(textTitle)

                // Step 2: Done (Green)
                circle2?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon2?.setImageResource(R.drawable.ic_check)
                icon2?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line2?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                tvTitle2?.setTextColor(textTitle)

                // Step 3: Active (Blue)
                circle3?.backgroundTintList = ColorStateList.valueOf(colorPrimary)
                icon3?.setImageResource(R.drawable.ic_tool)
                icon3?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line3?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle3?.text = "Sedang Dikerjakan"
                tvTitle3?.setTextColor(colorPrimary)
                badge3?.visibility = View.VISIBLE
                if (servis?.catatanTeknisi?.isNotBlank() == true) {
                    tvDesc3?.text = "Catatan teknisi: ${servis.catatanTeknisi}"
                }

                // Step 4: Neutral
                circle4?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                icon4?.imageTintList = ColorStateList.valueOf(textMuted)
                tvTitle4?.setTextColor(textMuted)
            }
            statusLower == "selesai" || statusLower == "completed" -> {
                // All Steps 1, 2, 3, 4: Done (Green)
                circle1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon1?.setImageResource(R.drawable.ic_check)
                icon1?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line1?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                tvTitle1?.setTextColor(textTitle)

                circle2?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon2?.setImageResource(R.drawable.ic_check)
                icon2?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line2?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                tvTitle2?.setTextColor(textTitle)

                circle3?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon3?.setImageResource(R.drawable.ic_check)
                icon3?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line3?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                tvTitle3?.setTextColor(textTitle)

                circle4?.backgroundTintList = ColorStateList.valueOf(colorSuccess)
                icon4?.setImageResource(R.drawable.ic_check)
                icon4?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                tvTitle4?.setTextColor(colorSuccess)
                tvTime4?.text = servis?.tanggalSelesai?.ifBlank { "Selesai dikerjakan" } ?: "Selesai dikerjakan"
                tvTime4?.setTextColor(colorSuccess)
                tvDesc4?.setTextColor(Color.parseColor("#334155"))

                tvHeaderStatusBadge?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                tvHeaderStatusBadge?.setTextColor(Color.parseColor("#15803D"))

                // Tampilkan hasil servis terstruktur jika selesai
                cardHasil?.visibility = View.VISIBLE
                tvWaktuSelesai?.text = servis?.tanggalSelesai?.ifBlank { "Selesai" } ?: "Selesai"

                val detailText = if (servis != null && (servis.deskripsiPekerjaan.isNotBlank() || servis.tindakanPerbaikan.isNotBlank())) {
                    buildString {
                        if (servis.deskripsiPekerjaan.isNotBlank()) append("Pekerjaan: ${servis.deskripsiPekerjaan}")
                        if (servis.penyebabKerusakan.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append("Penyebab: ${servis.penyebabKerusakan}")
                        }
                        if (servis.tindakanPerbaikan.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append("Tindakan: ${servis.tindakanPerbaikan}")
                        }
                        if (servis.komponenDiganti.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append("Komponen Diganti: ${servis.komponenDiganti}")
                        }
                        if (servis.catatanTeknisi.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append("Catatan Teknisi: ${servis.catatanTeknisi}")
                        }
                    }
                } else {
                    hasilServis
                }

                if (!detailText.isNullOrEmpty()) {
                    tvHasilDetail?.text = detailText
                }

                if (servis != null && servis.fotoHasilBase64.isNotBlank()) {
                    try {
                        val cleanBase64 = servis.fotoHasilBase64.substringAfter("base64,", servis.fotoHasilBase64)
                        val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bmp != null) {
                            ivHasilFoto?.setImageBitmap(bmp)
                            ivHasilFoto?.visibility = View.VISIBLE
                        }
                    } catch (_: Exception) {
                        ivHasilFoto?.visibility = View.GONE
                    }
                }
            }
            else -> {
                // Fallback default
                circle1?.backgroundTintList = ColorStateList.valueOf(colorPrimary)
                icon1?.setImageResource(R.drawable.ic_clipboard_check)
                icon1?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line1?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle1?.setTextColor(colorPrimary)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        val cleanId = currentTiketId.removePrefix("#")
        servisController.removeListener("servis_detail_$cleanId")
    }
}
