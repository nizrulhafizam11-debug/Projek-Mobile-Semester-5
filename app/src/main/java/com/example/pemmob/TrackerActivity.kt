package com.example.pemmob

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pemmob.controller.NotifikasiController
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class TrackerActivity : AppCompatActivity() {

    private val servisController = ServisController()
    private val notifikasiController = NotifikasiController()
    private var currentTiketId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tracker)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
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
                        val uid = servis.userId.ifBlank { SessionManager.userId.ifBlank { "U002" } }
                        val namaPerangkat = if (servis.perangkat.isNotBlank()) servis.perangkat else servis.merekModel.ifBlank { "Komputer" }
                        notifikasiController.checkAndNotifyStatusChange(
                            context = applicationContext,
                            userId = uid,
                            itemId = servis.idServis.ifBlank { servis.idTiket },
                            newStatus = statusToUse,
                            judul = "Status Servis Diperbarui",
                            isi = "Tiket servis ${servis.idTiket} ($namaPerangkat) sekarang: $statusToUse.",
                            kategori = "Servis"
                        )
                        bindTiketData(
                            id = servis.idTiket,
                            perangkat = namaPerangkat,
                            kendala = if (servis.kendala.isNotBlank()) servis.kendala else servis.keluhanKerusakan,
                            metode = servis.metode,
                            tanggal = servis.tanggalDibuat,
                            status = statusToUse,
                            hasil = servis.hasilServis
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
                            hasil = servis.hasilServis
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
        hasil: String?
    ) {
        findViewById<TextView>(R.id.tvHeaderTiketId)?.text = id
        findViewById<TextView>(R.id.tvHeaderPerangkat)?.text = perangkat
        findViewById<TextView>(R.id.tvRingkasanTiketId)?.text = id
        findViewById<TextView>(R.id.tvRingkasanPerangkat)?.text = perangkat
        findViewById<TextView>(R.id.tvRingkasanKendala)?.text = kendala
        findViewById<TextView>(R.id.tvRingkasanMetode)?.text = metode
        findViewById<TextView>(R.id.tvRingkasanTanggal)?.text = tanggal

        setupTimeline(status, hasil)
    }

    /**
     * Mengatur status tepat empat tahap:
     * 1. Tiket Diterima
     * 2. Menunggu Pemeriksaan
     * 3. Sedang Diperbaiki / Sedang Diproses
     * 4. Selesai
     */
    private fun setupTimeline(currentStatus: String, hasilServis: String?) {
        val tvHeaderStatusBadge = findViewById<TextView>(R.id.tvHeaderStatusBadge)
        tvHeaderStatusBadge?.text = currentStatus

        val circle1 = findViewById<FrameLayout>(R.id.circleStep1)
        val icon1 = findViewById<ImageView>(R.id.iconStep1)
        val line1 = findViewById<View>(R.id.lineStep1)
        val tvTitle1 = findViewById<TextView>(R.id.tvTitleStep1)

        val circle2 = findViewById<FrameLayout>(R.id.circleStep2)
        val icon2 = findViewById<ImageView>(R.id.iconStep2)
        val line2 = findViewById<View>(R.id.lineStep2)
        val tvTitle2 = findViewById<TextView>(R.id.tvTitleStep2)

        val circle3 = findViewById<FrameLayout>(R.id.circleStep3)
        val icon3 = findViewById<ImageView>(R.id.iconStep3)
        val line3 = findViewById<View>(R.id.lineStep3)
        val tvTitle3 = findViewById<TextView>(R.id.tvTitleStep3)
        val badge3 = findViewById<TextView>(R.id.badgeStep3)

        val circle4 = findViewById<FrameLayout>(R.id.circleStep4)
        val icon4 = findViewById<ImageView>(R.id.iconStep4)
        val tvTitle4 = findViewById<TextView>(R.id.tvTitleStep4)
        val tvTime4 = findViewById<TextView>(R.id.tvTimeStep4)
        val tvDesc4 = findViewById<TextView>(R.id.tvDescStep4)

        val cardHasil = findViewById<MaterialCardView>(R.id.cardHasilServis)
        val tvHasilDetail = findViewById<TextView>(R.id.tvHasilServisDetail)

        val colorSuccess = Color.parseColor("#22C55E")
        val colorPrimary = Color.parseColor("#0D5CE5")
        val colorNeutral = Color.parseColor("#E2E8F0")
        val textTitle = Color.parseColor("#0F172A")
        val textMuted = Color.parseColor("#94A3B8")

        // Reset badgeStep3 visibility default
        badge3?.visibility = View.GONE
        cardHasil?.visibility = View.GONE

        val statusLower = currentStatus.trim().lowercase()

        when {
            statusLower.contains("batal") || statusLower.contains("tolak") -> {
                val colorDanger = Color.parseColor("#DC2626")
                tvHeaderStatusBadge?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                tvHeaderStatusBadge?.setTextColor(colorDanger)

                circle1?.backgroundTintList = ColorStateList.valueOf(colorDanger)
                icon1?.setImageResource(R.drawable.ic_close)
                icon1?.imageTintList = ColorStateList.valueOf(Color.WHITE)
                line1?.backgroundTintList = ColorStateList.valueOf(colorNeutral)
                tvTitle1?.setTextColor(colorDanger)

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
            statusLower == "tiket diterima" || statusLower == "diterima" || statusLower.contains("menunggu konfirmasi") -> {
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
            statusLower == "menunggu pemeriksaan" || statusLower.contains("pemeriksaan") || statusLower.contains("ditugaskan") -> {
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
            statusLower == "sedang diperbaiki" || statusLower == "sedang diproses" || statusLower == "diproses" ||
            statusLower.contains("proses") || statusLower.contains("perbaikan") || statusLower.contains("menuju") -> {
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
                tvTitle3?.setTextColor(colorPrimary)
                badge3?.visibility = View.VISIBLE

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
                tvTime4?.text = "Selesai dikerjakan"
                tvTime4?.setTextColor(colorSuccess)
                tvDesc4?.setTextColor(Color.parseColor("#334155"))

                tvHeaderStatusBadge?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                tvHeaderStatusBadge?.setTextColor(Color.parseColor("#15803D"))

                // Tampilkan hasil servis jika selesai
                cardHasil?.visibility = View.VISIBLE
                if (!hasilServis.isNullOrEmpty()) {
                    tvHasilDetail?.text = hasilServis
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
        servisController.removeAllListeners()
    }
}
