package com.example.pemmob

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pemmob.controller.NotifikasiController
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotifikasiAdapter(
    private val onItemClick: (NotifikasiController.Notifikasi) -> Unit,
    private val onDeleteClick: (NotifikasiController.Notifikasi) -> Unit
) : ListAdapter<NotifikasiController.Notifikasi, NotifikasiAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardNotifikasi: MaterialCardView = view.findViewById(R.id.cardNotifikasi)
        val viewUnreadIndicator: View = view.findViewById(R.id.viewUnreadIndicator)
        val frameIconNotif: FrameLayout = view.findViewById(R.id.frameIconNotif)
        val ivIconNotif: ImageView = view.findViewById(R.id.ivIconNotif)
        val tvJudulNotif: TextView = view.findViewById(R.id.tvJudulNotif)
        val tvWaktuNotif: TextView = view.findViewById(R.id.tvWaktuNotif)
        val viewUnreadDot: View = view.findViewById(R.id.viewUnreadDot)
        val btnHapusNotif: ImageView = view.findViewById(R.id.btnHapusNotif)
        val tvIsiNotif: TextView = view.findViewById(R.id.tvIsiNotif)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notifikasi, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context

        holder.tvJudulNotif.text = item.judul.ifBlank { "Notifikasi" }
        holder.tvIsiNotif.text = item.isi
        holder.tvWaktuNotif.text = formatWaktu(item)

        // Tampilan card unread vs read
        if (!item.isRead) {
            holder.cardNotifikasi.setCardBackgroundColor(Color.parseColor("#F4F7FF"))
            holder.cardNotifikasi.strokeWidth = 0
            holder.viewUnreadIndicator.visibility = View.VISIBLE
            holder.viewUnreadDot.visibility = View.VISIBLE
        } else {
            holder.cardNotifikasi.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.white))
            holder.cardNotifikasi.strokeColor = ContextCompat.getColor(ctx, R.color.card_stroke)
            holder.cardNotifikasi.strokeWidth = (1 * ctx.resources.displayMetrics.density).toInt()
            holder.viewUnreadIndicator.visibility = View.GONE
            holder.viewUnreadDot.visibility = View.GONE
        }

        // Ikon dan warna berdasarkan kategori notifikasi
        when (item.kategori.trim().lowercase(Locale.ROOT)) {
            "servis" -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_computer)
                if (!item.isRead) {
                    holder.frameIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                    holder.ivIconNotif.imageTintList = ColorStateList.valueOf(Color.WHITE)
                } else {
                    holder.frameIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                    holder.ivIconNotif.imageTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                }
            }
            "tagihan", "pembayaran", "produk" -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_receipt)
                holder.frameIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
                holder.ivIconNotif.imageTintList = ColorStateList.valueOf(Color.parseColor("#16A34A"))
            }
            "wifi", "bantuan" -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_wifi)
                holder.frameIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                holder.ivIconNotif.imageTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
            }
            else -> {
                holder.ivIconNotif.setImageResource(R.drawable.ic_bell)
                holder.frameIconNotif.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                holder.ivIconNotif.imageTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
            }
        }

        holder.cardNotifikasi.setOnClickListener {
            onItemClick(item)
        }

        holder.btnHapusNotif.setOnClickListener {
            onDeleteClick(item)
        }
    }

    private fun formatWaktu(item: NotifikasiController.Notifikasi): String {
        if (item.waktuFormat.isNotBlank()) return item.waktuFormat
        if (item.timestamp <= 0L) return ""
        return SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID")).format(Date(item.timestamp))
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<NotifikasiController.Notifikasi>() {
            override fun areItemsTheSame(
                oldItem: NotifikasiController.Notifikasi,
                newItem: NotifikasiController.Notifikasi
            ): Boolean = oldItem.idNotif == newItem.idNotif

            override fun areContentsTheSame(
                oldItem: NotifikasiController.Notifikasi,
                newItem: NotifikasiController.Notifikasi
            ): Boolean = oldItem == newItem
        }
    }
}
