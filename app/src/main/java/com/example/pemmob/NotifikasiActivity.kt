package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pemmob.controller.NotifikasiController
import com.example.pemmob.controller.SessionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

class NotifikasiActivity : AppCompatActivity() {

    private val notifikasiController = NotifikasiController()
    private lateinit var rvNotifikasi: RecyclerView
    private lateinit var notifikasiAdapter: NotifikasiAdapter
    private lateinit var pbLoading: ProgressBar
    private lateinit var layoutEmpty: LinearLayout
    private lateinit var layoutFooter: LinearLayout
    private lateinit var tvBadgeBaru: TextView
    private lateinit var btnTandaiSemua: LinearLayout
    private var currentUserId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifikasi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Inisialisasi session jika belum
        SessionManager.init(this)
        currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        initViews()
        setupRecyclerView()
        setupListeners()
        loadNotifikasiRealtime()
    }

    private fun initViews() {
        rvNotifikasi = findViewById(R.id.rvNotifikasi)
        pbLoading = findViewById(R.id.pbLoadingNotifikasi)
        layoutEmpty = findViewById(R.id.layoutEmptyNotifikasi)
        layoutFooter = findViewById(R.id.layoutFooterNotifikasi)
        tvBadgeBaru = findViewById(R.id.tvBadgeBaru)
        btnTandaiSemua = findViewById(R.id.btnTandaiSemua)
    }

    private fun setupRecyclerView() {
        notifikasiAdapter = NotifikasiAdapter(mutableListOf()) { item ->
            handleItemClick(item)
        }
        rvNotifikasi.layoutManager = LinearLayoutManager(this)
        rvNotifikasi.adapter = notifikasiAdapter
    }

    private fun setupListeners() {
        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        btnTandaiSemua.setOnClickListener {
            notifikasiController.markAllAsRead(
                userId = currentUserId,
                onSuccess = {
                    Toast.makeText(this, "Semua notifikasi telah ditandai dibaca", Toast.LENGTH_SHORT).show()
                },
                onFailure = { error ->
                    Toast.makeText(this, "Gagal memperbarui notifikasi: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun loadNotifikasiRealtime() {
        pbLoading.visibility = View.VISIBLE
        layoutEmpty.visibility = View.GONE
        rvNotifikasi.visibility = View.GONE
        layoutFooter.visibility = View.GONE

        notifikasiController.getNotifikasiRealtime(
            userId = currentUserId,
            onUpdate = { list ->
                pbLoading.visibility = View.GONE

                val unreadCount = list.count { !it.isItemRead() }
                if (unreadCount > 0) {
                    tvBadgeBaru.visibility = View.VISIBLE
                    tvBadgeBaru.text = "$unreadCount Baru"
                } else {
                    tvBadgeBaru.visibility = View.GONE
                }

                if (list.isEmpty()) {
                    layoutEmpty.visibility = View.VISIBLE
                    rvNotifikasi.visibility = View.GONE
                    layoutFooter.visibility = View.GONE
                } else {
                    layoutEmpty.visibility = View.GONE
                    rvNotifikasi.visibility = View.VISIBLE
                    layoutFooter.visibility = View.VISIBLE
                    notifikasiAdapter.submitList(list)
                }
            },
            onError = { error ->
                pbLoading.visibility = View.GONE
                layoutEmpty.visibility = View.VISIBLE
                Toast.makeText(this, "Gagal memuat notifikasi: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun handleItemClick(item: NotifikasiController.Notifikasi) {
        // Tandai sebagai dibaca jika belum
        if (!item.isItemRead()) {
            notifikasiController.markAsRead(item.idNotif)
        }

        // Tampilkan dialog detail pemberitahuan dengan opsi aksi langsung
        val builder = MaterialAlertDialogBuilder(this)
            .setTitle(item.judul)
            .setMessage(item.isi)

        val kategori = item.kategori.lowercase(Locale.getDefault())
        val judul = item.judul.lowercase(Locale.getDefault())
        val isi = item.isi.lowercase(Locale.getDefault())

        if (kategori.contains("tagihan") || judul.contains("tagihan") || isi.contains("tagihan") || isi.contains("bayar")) {
            builder.setPositiveButton("Lihat Tagihan") { _, _ ->
                startActivity(Intent(this, TagihanWifiActivity::class.java))
            }
            builder.setNegativeButton("Tutup", null)
        } else if (kategori.contains("servis") || kategori.contains("wifi") || judul.contains("status") || isi.contains("status")) {
            builder.setPositiveButton("Lacak Status") { _, _ ->
                startActivity(Intent(this, StatusActivity::class.java))
            }
            builder.setNegativeButton("Tutup", null)
        } else {
            builder.setPositiveButton("Tutup", null)
        }

        builder.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        notifikasiController.removeAllListeners()
    }
}
