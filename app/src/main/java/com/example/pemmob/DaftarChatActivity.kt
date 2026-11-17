package com.example.pemmob

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.pemmob.controller.ChatController
import com.example.pemmob.controller.SessionManager
import com.google.android.material.card.MaterialCardView

class DaftarChatActivity : BaseActivity() {

    override fun activeNavTab() = 2

    private val chatController = ChatController()
    private var currentFilter: String = "Semua"
    private var currentSearchQuery: String = ""

    // Model item chat lokal untuk manajemen filtering dan tampilan
    private data class LocalChatItem(
        val cardId: Int,
        val roomId: String,
        val title: String,
        val subtitle: String,
        val tag: String,
        val category: String, // "Teknisi" atau "Layanan CS"
        val lastMessage: String,
        val time: String,
        val isOnline: Boolean,
        val unreadCount: Int
    )

    private val chatList = mutableListOf(
        LocalChatItem(
            cardId = R.id.cardChat1,
            roomId = "U002_U003",
            title = "Budi Santoso - Teknisi",
            subtitle = "Online · Menuju lokasi Anda",
            tag = "Teknisi Komputer",
            category = "Teknisi",
            lastMessage = "Siap, perkiraan sampai dalam 10 menit.",
            time = "13:44",
            isOnline = true,
            unreadCount = 0
        ),
        LocalChatItem(
            cardId = R.id.cardChat2,
            roomId = "U002_CS",
            title = "Customer Service KOMNET",
            subtitle = "Online · Siap Membantu 24/7",
            tag = "Layanan CS",
            category = "Layanan CS",
            lastMessage = "Halo Budi! Ada kendala dengan koneksi yang bisa kami bantu?",
            time = "11:20",
            isOnline = true,
            unreadCount = 1
        ),
        LocalChatItem(
            cardId = R.id.cardChat3,
            roomId = "U002_WIFI",
            title = "Andi Pratama - Teknisi WiFi",
            subtitle = "Offline · Kunjungan Selesai",
            tag = "Teknisi Jaringan",
            category = "Teknisi",
            lastMessage = "Router sudah di-reset dan sinyal 5GHz kembali stabil.",
            time = "Kemarin",
            isOnline = false,
            unreadCount = 0
        ),
        LocalChatItem(
            cardId = R.id.cardChat4,
            roomId = "U002_BILLING",
            title = "Helpdesk & Billing KOMNET",
            subtitle = "Offline · Jam Kerja 08:00 - 20:00",
            tag = "Billing & Tagihan",
            category = "Layanan CS",
            lastMessage = "Tagihan WiFi bulan ini telah lunas. Terima kasih atas pembayarannya.",
            time = "04 Okt",
            isOnline = false,
            unreadCount = 0
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daftar_chat)
        setupBaseUI(R.id.rootCoordinator)
        setupFilterChips()
        setupSearchBar()
        setupClickListeners()
        loadChatRooms()
    }

    // NOTE: Menghubungkan listener realtime ke Firebase Database untuk menyinkronkan chat terbaru
    private fun loadChatRooms() {
        val userId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        chatController.getChatRooms(
            userId = userId,
            onUpdate = { rooms ->
                if (rooms.isNotEmpty()) {
                    rooms.forEach { room ->
                        val index = chatList.indexOfFirst { it.roomId == room.roomId }
                        if (index != -1) {
                            val old = chatList[index]
                            chatList[index] = old.copy(
                                title = if (room.title.isNotBlank()) room.title else old.title,
                                subtitle = if (room.statusSubtitle.isNotBlank()) room.statusSubtitle else old.subtitle,
                                lastMessage = if (room.lastMessage.isNotBlank()) room.lastMessage else old.lastMessage,
                                isOnline = room.isOnline
                            )
                        }
                    }
                    applyFilterAndSearch()
                }
            },
            onError = {
                // Gunakan data mockup yang sudah tersedia jika offline
            }
        )
    }

    // NOTE: Inisialisasi chip filter kategori (Semua, Teknisi, Layanan CS, Belum Dibaca)
    private fun setupFilterChips() {
        val chipSemua = findViewById<TextView>(R.id.chipSemua)
        val chipTeknisi = findViewById<TextView>(R.id.chipTeknisi)
        val chipCS = findViewById<TextView>(R.id.chipCS)
        val chipBelumDibaca = findViewById<TextView>(R.id.chipBelumDibaca)

        val chips = listOf(
            chipSemua to "Semua",
            chipTeknisi to "Teknisi",
            chipCS to "Layanan CS",
            chipBelumDibaca to "Belum Dibaca"
        )

        chips.forEach { (chipView, category) ->
            chipView?.setOnClickListener {
                currentFilter = category
                updateChipStyles(chips, chipView)
                applyFilterAndSearch()
            }
        }
    }

    private fun updateChipStyles(chips: List<Pair<TextView?, String>>, selectedChip: TextView?) {
        chips.forEach { (view, _) ->
            if (view == selectedChip) {
                view?.setBackgroundResource(R.drawable.bg_chip_active)
                view?.setTextColor(Color.WHITE)
            } else {
                view?.setBackgroundResource(R.drawable.bg_chip_inactive)
                view?.setTextColor(Color.parseColor("#64748B"))
            }
        }
    }

    // NOTE: Menangani pencarian teks pada search bar secara realtime
    private fun setupSearchBar() {
        val etSearch = findViewById<EditText>(R.id.etSearchChat)
        val btnClear = findViewById<ImageView>(R.id.btnClearSearch)

        etSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s?.toString()?.trim() ?: ""
                btnClear?.visibility = if (currentSearchQuery.isNotEmpty()) View.VISIBLE else View.GONE
                applyFilterAndSearch()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClear?.setOnClickListener {
            etSearch?.setText("")
            currentSearchQuery = ""
            btnClear.visibility = View.GONE
            applyFilterAndSearch()
        }
    }

    // NOTE: Menyaring kartu chat berdasarkan kategori dan query pencarian pengguna
    private fun applyFilterAndSearch() {
        var visibleCount = 0

        chatList.forEach { item ->
            val matchesCategory = when (currentFilter) {
                "Semua" -> true
                "Teknisi" -> item.category == "Teknisi"
                "Layanan CS" -> item.category == "Layanan CS"
                "Belum Dibaca" -> item.unreadCount > 0
                else -> true
            }

            val matchesSearch = currentSearchQuery.isEmpty() ||
                    item.title.contains(currentSearchQuery, ignoreCase = true) ||
                    item.lastMessage.contains(currentSearchQuery, ignoreCase = true) ||
                    item.tag.contains(currentSearchQuery, ignoreCase = true)

            val isVisible = matchesCategory && matchesSearch
            findViewById<MaterialCardView>(item.cardId)?.visibility = if (isVisible) View.VISIBLE else View.GONE

            if (isVisible) {
                visibleCount++
                bindCardData(item)
            }
        }

        val emptyView = findViewById<LinearLayout>(R.id.layoutEmptyChat)
        val tvCounter = findViewById<TextView>(R.id.tvTotalChatCount)

        emptyView?.visibility = if (visibleCount == 0) View.VISIBLE else View.GONE
        tvCounter?.text = "$visibleCount Percakapan"
    }

    // NOTE: Memperbarui data teks, waktu, dan status online pada komponen kartu
    private fun bindCardData(item: LocalChatItem) {
        when (item.cardId) {
            R.id.cardChat1 -> {
                findViewById<TextView>(R.id.tvTitle1)?.text = item.title
                findViewById<TextView>(R.id.tvLastMsg1)?.text = item.lastMessage
                findViewById<TextView>(R.id.tvTime1)?.text = item.time
                findViewById<View>(R.id.dotOnline1)?.setBackgroundResource(
                    if (item.isOnline) R.drawable.bg_circle_green else R.drawable.bg_circle_offline
                )
            }
            R.id.cardChat2 -> {
                findViewById<TextView>(R.id.tvTitle2)?.text = item.title
                findViewById<TextView>(R.id.tvLastMsg2)?.text = item.lastMessage
                findViewById<TextView>(R.id.tvTime2)?.text = item.time
                findViewById<View>(R.id.dotOnline2)?.setBackgroundResource(
                    if (item.isOnline) R.drawable.bg_circle_green else R.drawable.bg_circle_offline
                )
            }
            R.id.cardChat3 -> {
                findViewById<TextView>(R.id.tvTitle3)?.text = item.title
                findViewById<TextView>(R.id.tvLastMsg3)?.text = item.lastMessage
                findViewById<TextView>(R.id.tvTime3)?.text = item.time
                findViewById<View>(R.id.dotOnline3)?.setBackgroundResource(
                    if (item.isOnline) R.drawable.bg_circle_green else R.drawable.bg_circle_offline
                )
            }
            R.id.cardChat4 -> {
                findViewById<TextView>(R.id.tvTitle4)?.text = item.title
                findViewById<TextView>(R.id.tvLastMsg4)?.text = item.lastMessage
                findViewById<TextView>(R.id.tvTime4)?.text = item.time
                findViewById<View>(R.id.dotOnline4)?.setBackgroundResource(
                    if (item.isOnline) R.drawable.bg_circle_green else R.drawable.bg_circle_offline
                )
            }
        }
    }

    private fun setupClickListeners() {
        // Klik kartu chat untuk membuka ruang obrolan (ChatActivity)
        chatList.forEach { item ->
            findViewById<MaterialCardView>(item.cardId)?.setOnClickListener {
                openChatRoom(item)
            }
        }

        // Banner bantuan cepat teknisi
        findViewById<MaterialCardView>(R.id.cardQuickAssistance)?.setOnClickListener {
            val intent = Intent(this, ChatActivity::class.java).apply {
                putExtra("EXTRA_TITLE", "Budi Santoso - Teknisi")
                putExtra("EXTRA_SUBTITLE", "Online · Siaga 24 Jam")
                putExtra("EXTRA_IS_ONLINE", true)
                putExtra("EXTRA_PREFILLED_MESSAGE", "Halo teknisi KOMNET, saya membutuhkan bantuan terkait kendala perangkat/jaringan saya.")
            }
            startActivity(intent)
        }

        // Tombol CS di header
        findViewById<FrameLayout>(R.id.btnHeaderHelp)?.setOnClickListener {
            val csItem = chatList.firstOrNull { it.roomId == "U002_CS" }
            if (csItem != null) {
                openChatRoom(csItem)
            } else {
                val intent = Intent(this, ChatActivity::class.java).apply {
                    putExtra("EXTRA_TITLE", "Customer Service KOMNET")
                    putExtra("EXTRA_SUBTITLE", "Online · Siap Membantu 24/7")
                    putExtra("EXTRA_IS_ONLINE", true)
                }
                startActivity(intent)
            }
        }

        // Reset filter saat hasil kosong
        findViewById<TextView>(R.id.btnResetFilterEmpty)?.setOnClickListener {
            findViewById<EditText>(R.id.etSearchChat)?.setText("")
            currentSearchQuery = ""
            currentFilter = "Semua"
            val chips = listOf(
                findViewById<TextView>(R.id.chipSemua) to "Semua",
                findViewById<TextView>(R.id.chipTeknisi) to "Teknisi",
                findViewById<TextView>(R.id.chipCS) to "Layanan CS",
                findViewById<TextView>(R.id.chipBelumDibaca) to "Belum Dibaca"
            )
            updateChipStyles(chips, findViewById(R.id.chipSemua))
            applyFilterAndSearch()
        }
    }

    // NOTE: Berpindah ke ChatActivity dengan meneruskan detail nama, status, dan roomId
    private fun openChatRoom(item: LocalChatItem) {
        val intent = Intent(this, ChatActivity::class.java).apply {
            putExtra("EXTRA_ROOM_ID", item.roomId)
            putExtra("EXTRA_TITLE", item.title)
            putExtra("EXTRA_SUBTITLE", item.subtitle)
            putExtra("EXTRA_IS_ONLINE", item.isOnline)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        val userId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        chatController.removeListener("chatRooms_$userId")
    }
}

