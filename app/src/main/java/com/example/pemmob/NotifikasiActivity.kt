package com.example.pemmob

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pemmob.controller.NotifikasiController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotifikasiActivity : AppCompatActivity() {

    private val notifikasiController by lazy { NotifikasiController() }
    private lateinit var adapter: NotifikasiAdapter
    private lateinit var rvNotifikasi: RecyclerView
    private lateinit var tvBadgeBaru: TextView
    private lateinit var layoutEmptyNotif: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifikasi)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        rvNotifikasi = findViewById(R.id.rvNotifikasi)
        tvBadgeBaru = findViewById(R.id.tvBadgeBaru)
        layoutEmptyNotif = findViewById(R.id.layoutEmptyNotif)

        val tvTanggalHariIni = findViewById<TextView>(R.id.tvTanggalHariIni)
        tvTanggalHariIni.text = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())

        adapter = NotifikasiAdapter(
            onItemClick = { item ->
                if (!item.isRead && item.idNotif.isNotBlank()) {
                    notifikasiController.markAsRead(
                        idNotif = item.idNotif,
                        onFailure = {
                            Toast.makeText(this, "Gagal memperbarui status notifikasi", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            },
            onDeleteClick = { item ->
                if (item.idNotif.isNotBlank()) {
                    notifikasiController.deleteNotifikasi(
                        idNotif = item.idNotif,
                        onSuccess = {
                            Toast.makeText(this, "Notifikasi dihapus", Toast.LENGTH_SHORT).show()
                        },
                        onFailure = {
                            Toast.makeText(this, "Gagal menghapus notifikasi", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        )

        rvNotifikasi.layoutManager = LinearLayoutManager(this)
        rvNotifikasi.adapter = adapter

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        findViewById<LinearLayout>(R.id.btnTandaiSemua)?.setOnClickListener {
            notifikasiController.markAllAsRead(
                onSuccess = {
                    Toast.makeText(this, "Semua notifikasi ditandai dibaca", Toast.LENGTH_SHORT).show()
                },
                onFailure = {
                    Toast.makeText(this, "Gagal menandai semua notifikasi", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        notifikasiController.getNotifikasiRealtime(
            onUpdate = { list ->
                adapter.submitList(list)
                val unreadCount = list.count { !it.isRead }
                if (unreadCount > 0) {
                    tvBadgeBaru.visibility = View.VISIBLE
                    tvBadgeBaru.text = "$unreadCount Baru"
                } else {
                    tvBadgeBaru.visibility = View.GONE
                }

                if (list.isEmpty()) {
                    rvNotifikasi.visibility = View.GONE
                    layoutEmptyNotif.visibility = View.VISIBLE
                } else {
                    rvNotifikasi.visibility = View.VISIBLE
                    layoutEmptyNotif.visibility = View.GONE
                }
            },
            onError = {
                Toast.makeText(this, "Gagal memuat notifikasi", Toast.LENGTH_SHORT).show()
            }
        )
    }

    override fun onStop() {
        super.onStop()
        notifikasiController.removeAllListeners()
    }
}
