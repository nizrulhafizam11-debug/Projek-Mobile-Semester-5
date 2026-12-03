package com.example.pemmob

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.pemmob.controller.NotifikasiController
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Adapter untuk menampilkan daftar notifikasi pelanggan secara dinamis
class NotifikasiAdapter(
    private var listNotifikasi: MutableList<NotifikasiController.Notifikasi>,
    private val onItemClick: (NotifikasiController.Notifikasi) -> Unit
) : RecyclerView.Adapter<NotifikasiAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cardNotifikasi: MaterialCardView = itemView.findViewById(R.id.cardNotifikasi)
        val viewUnreadIndicator: View = itemView.findViewById(R.id.viewUnreadIndicator)
        val layoutIconNotif: FrameLayout = itemView.findViewById(R.id.layoutIconNotif)
        val ivIconNotif: ImageView = itemView.findViewById(R.id.ivIconNotif)
        val tvNotifJudul: TextView = itemView.findViewById(R.id.tvNotifJudul)
        val tvNotifWaktu: TextView = itemView.findViewById(R.id.tvNotifWaktu)
        val dotUnread: View = itemView.findViewById(R.id.dotUnread)
        val tvNotifIsi: TextView = itemView.findViewById(R.id.tvNotifIsi)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notifikasi, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = listNotifikasi.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listNotifikasi[position]
        val context = holder.itemView.context
        val isRead = item.isItemRead()

        holder.tvNotifJudul.text = item.judul
        holder.tvNotifIsi.text = item.isi
        holder.tvNotifWaktu.text = formatWaktuNotifikasi(item.timestamp, item.waktuFormat)

        // Penyesuaian ikon dan warna berdasarkan kategori / judul / konten
        val combinedText = "${item.kategori} ${item.judul} ${item.isi}".lowercase(Locale.getDefault())
        when {
            combinedText.contains("wifi") || combinedText.contains("upgrade") -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_wifi)
                holder.layoutIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
            }
            combinedText.contains("tagihan") || combinedText.contains("bayar") || combinedText.contains("invoice") -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_wallet)
                holder.layoutIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F59E0B"))
            }
            combinedText.contains("servis") || combinedText.contains("komputer") || combinedText.contains("laptop") -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_computer)
                holder.layoutIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
            }
            else -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_bell)
                holder.layoutIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#6366F1"))
            }
        }

        // Tampilan status dibaca / belum dibaca
        val density = context.resources.displayMetrics.density
        if (isRead) {
            holder.cardNotifikasi.setCardBackgroundColor(Color.parseColor("#FFFFFF"))
            holder.cardNotifikasi.strokeWidth = (1 * density).toInt()
            holder.viewUnreadIndicator.visibility = View.GONE
            holder.dotUnread.visibility = View.GONE
            holder.tvNotifJudul.setTextColor(Color.parseColor("#334155"))
        } else {
            holder.cardNotifikasi.setCardBackgroundColor(Color.parseColor("#F4F7FF"))
            holder.cardNotifikasi.strokeWidth = 0
            holder.viewUnreadIndicator.visibility = View.VISIBLE
            holder.dotUnread.visibility = View.VISIBLE
            holder.tvNotifJudul.setTextColor(Color.parseColor("#0F172A"))
        }

        holder.cardNotifikasi.setOnClickListener {
            onItemClick(item)
        }
    }

    fun submitList(newList: List<NotifikasiController.Notifikasi>) {
        listNotifikasi.clear()
        listNotifikasi.addAll(newList)
        notifyDataSetChanged()
    }

    private fun formatWaktuNotifikasi(timestamp: Long, fallback: String): String {
        if (timestamp <= 0L) {
            return if (fallback.isNotBlank()) fallback else "Baru saja"
        }

        val notifCal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val nowCal = Calendar.getInstance()

        val timeFormatter = SimpleDateFormat("HH:mm 'WIB'", Locale.forLanguageTag("id-ID"))
        val formattedClock = timeFormatter.format(Date(timestamp))

        val isSameDay = notifCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                notifCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)

        val isYesterday = notifCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                notifCal.get(Calendar.DAY_OF_YEAR) == (nowCal.get(Calendar.DAY_OF_YEAR) - 1)

        return when {
            isSameDay -> formattedClock
            isYesterday -> "Kemarin"
            else -> {
                val dateFormatter = SimpleDateFormat("dd MMM", Locale.forLanguageTag("id-ID"))
                dateFormatter.format(Date(timestamp))
            }
        }
    }
}
