package com.example.pemmob

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.pemmob.controller.ChatController
import com.example.pemmob.controller.SessionManager
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DaftarChatActivity : BaseActivity() {

    override fun activeNavTab() = 2

    private val chatController = ChatController()
    private var currentFilter: String = "Semua"
    private var currentSearchQuery: String = ""

    // Model item chat untuk filtering dan tampilan dinamis
    data class ChatRoomItem(
        val roomId: String,
        val title: String,
        val subtitle: String,
        val tag: String,
        val category: String, // "Teknisi" atau "Layanan CS"
        val lastMessage: String,
        val time: String,
        val isOnline: Boolean,
        val unreadCount: Int,
        val timestamp: Long
    )

    private val chatList = mutableListOf<ChatRoomItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daftar_chat)
        setupBaseUI(R.id.rootCoordinator)
        setupFilterChips()
        setupSearchBar()
        setupClickListeners()
        loadChatRooms()
    }

    // NOTE: Menghubungkan listener realtime ke Firebase Database untuk menyinkronkan chat milik user secara realtime
    private fun loadChatRooms() {
        val userId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        chatController.getChatRooms(
            userId = userId,
            onUpdate = { rooms ->
                chatList.clear()

                val timeFormat = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))
                val dateFormat = SimpleDateFormat("dd/MM", Locale.forLanguageTag("id-ID"))
                val todayCalendar = java.util.Calendar.getInstance()

                rooms.forEach { room ->
                    val isToday = if (room.lastTime > 0) {
                        val msgCalendar = java.util.Calendar.getInstance().apply { timeInMillis = room.lastTime }
                        todayCalendar.get(java.util.Calendar.YEAR) == msgCalendar.get(java.util.Calendar.YEAR) &&
                                todayCalendar.get(java.util.Calendar.DAY_OF_YEAR) == msgCalendar.get(java.util.Calendar.DAY_OF_YEAR)
                    } else false

                    val formattedTime = if (room.lastTime > 0) {
                        if (isToday) timeFormat.format(Date(room.lastTime)) else dateFormat.format(Date(room.lastTime))
                    } else ""

                    val isCs = room.category.equals("Layanan CS", ignoreCase = true) || room.title.contains("Customer Service", ignoreCase = true)
                    val tag = if (isCs) "Layanan CS" else "Teknisi"
                    val category = if (isCs) "Layanan CS" else "Teknisi"
                    val displayTitle = if (isCs) {
                        if (room.title.isNotBlank()) room.title else "Customer Service KOMNET"
                    } else {
                        "Andi Teknisi"
                    }

                    val lastMsgDisplay = if (room.lastMessage.isBlank() || room.lastMessage == "Mulai percakapan dengan teknisi") {
                        "Belum ada pesan"
                    } else {
                        room.lastMessage
                    }

                    chatList.add(
                        ChatRoomItem(
                            roomId = room.roomId,
                            title = displayTitle,
                            subtitle = if (room.statusSubtitle.isNotBlank()) room.statusSubtitle else "Online · Siaga",
                            tag = tag,
                            category = category,
                            lastMessage = lastMsgDisplay,
                            time = formattedTime,
                            isOnline = room.isOnline,
                            unreadCount = room.unreadCount,
                            timestamp = room.lastTime
                        )
                    )
                }

                applyFilterAndSearch()
            },
            onError = {
                applyFilterAndSearch()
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

        etSearch?.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(etSearch.windowToken, 0)
                true
            } else false
        }
    }

    // NOTE: Menyaring kartu chat berdasarkan kategori dan query pencarian pengguna secara dinamis
    private fun applyFilterAndSearch() {
        val container = findViewById<LinearLayout>(R.id.chatItemsContainer) ?: return
        container.removeAllViews()

        val filteredList = chatList.filter { item ->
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

            matchesCategory && matchesSearch
        }

        val emptyView = findViewById<LinearLayout>(R.id.layoutEmptyChat)
        val tvEmptyTitle = findViewById<TextView>(R.id.tvEmptyTitle)
        val tvEmptyDesc = findViewById<TextView>(R.id.tvEmptyDesc)
        val btnMulaiChatEmpty = findViewById<TextView>(R.id.btnMulaiChatEmpty)
        val btnResetFilterEmpty = findViewById<TextView>(R.id.btnResetFilterEmpty)
        val tvCounter = findViewById<TextView>(R.id.tvTotalChatCount)

        tvCounter?.text = "${filteredList.size} Percakapan"

        if (filteredList.isEmpty()) {
            emptyView?.visibility = View.VISIBLE

            if (currentSearchQuery.isNotEmpty() || currentFilter != "Semua") {
                tvEmptyTitle?.text = "Tidak Ada Percakapan Ditemukan"
                tvEmptyDesc?.text = "Tidak ada chat yang sesuai dengan pencarian atau filter yang dipilih."
                btnMulaiChatEmpty?.visibility = View.GONE
                btnResetFilterEmpty?.visibility = View.VISIBLE
            } else {
                tvEmptyTitle?.text = "Belum Ada Percakapan"
                tvEmptyDesc?.text = "Belum ada riwayat pesan. Hubungi teknisi kami untuk konsultasi atau bantuan."
                btnMulaiChatEmpty?.visibility = View.VISIBLE
                btnResetFilterEmpty?.visibility = View.GONE
            }
        } else {
            emptyView?.visibility = View.GONE

            val inflater = LayoutInflater.from(this)
            for (item in filteredList) {
                val card = inflater.inflate(R.layout.item_chat_room, container, false)
                bindCardData(card, item)
                container.addView(card)
            }
        }
    }

    // NOTE: Menghubungkan data room ke tampilan item kartu chat
    private fun bindCardData(card: View, item: ChatRoomItem) {
        val tvTitle = card.findViewById<TextView>(R.id.tvChatTitle)
        val tvTime = card.findViewById<TextView>(R.id.tvChatTime)
        val tvTag = card.findViewById<TextView>(R.id.tvChatTag)
        val tvLastMsg = card.findViewById<TextView>(R.id.tvChatLastMsg)
        val tvUnread = card.findViewById<TextView>(R.id.tvUnreadBadge)
        val dotOnline = card.findViewById<View>(R.id.dotOnline)

        tvTitle?.text = item.title
        tvTime?.text = item.time
        tvTag?.text = item.tag
        tvLastMsg?.text = item.lastMessage

        dotOnline?.setBackgroundResource(
            if (item.isOnline) R.drawable.bg_circle_green else R.drawable.bg_circle_offline
        )

        if (item.unreadCount > 0) {
            tvUnread?.text = item.unreadCount.toString()
            tvUnread?.visibility = View.VISIBLE
        } else {
            tvUnread?.visibility = View.GONE
        }

        card.setOnClickListener {
            openChatRoom(item)
        }
    }

    private fun setupClickListeners() {
        // Banner bantuan cepat teknisi
        findViewById<MaterialCardView>(R.id.cardQuickAssistance)?.setOnClickListener {
            openNewChatWithTeknisi()
        }

        // Tombol mulai chat saat daftar kosong
        findViewById<TextView>(R.id.btnMulaiChatEmpty)?.setOnClickListener {
            openNewChatWithTeknisi()
        }

        // Tombol CS di header
        findViewById<FrameLayout>(R.id.btnHeaderHelp)?.setOnClickListener {
            val csItem = chatList.firstOrNull { it.category == "Layanan CS" }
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

    // NOTE: Membuka chat langsung dengan teknisi Andi
    private fun openNewChatWithTeknisi() {
        val currentUserId = if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"
        val roomId = chatController.generateRoomId(currentUserId, "U003")

        val intent = Intent(this, ChatActivity::class.java).apply {
            putExtra("EXTRA_ROOM_ID", roomId)
            putExtra("EXTRA_TITLE", "Andi Teknisi")
            putExtra("EXTRA_SUBTITLE", "Online · Menuju lokasi Anda")
            putExtra("EXTRA_IS_ONLINE", true)
        }
        startActivity(intent)
    }

    // NOTE: Berpindah ke ChatActivity dengan meneruskan detail nama, status, dan roomId
    private fun openChatRoom(item: ChatRoomItem) {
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
