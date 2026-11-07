package com.example.pemmob.controller

import android.util.Log
import com.google.firebase.database.*
import java.security.MessageDigest
import java.util.Locale

/**
 * Helper class untuk operasi umum Firebase & database
 * Menerapkan prinsip DRY (Don't Repeat Yourself) untuk:
 * - Pembuatan counter / ID otomatis berurutan (atomik via transaction)
 * - Manajemen listener realtime (mencegah duplicate listener & memory leak)
 * - Enkripsi/hashing password
 */
object FirebaseHelper {

    private const val TAG = "FirebaseHelper"
    private const val NODE_COUNTERS = "counters"

    // NOTE: Menghasilkan hash SHA-256 dari teks input (misalnya untuk mengamankan password)
    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    // NOTE: Menghasilkan ID unik berurutan secara atomik menggunakan Firebase Transaction (contoh: K001, TC-2024-0001, OW001)
    fun generateIncrementalId(
        database: FirebaseDatabase,
        counterKey: String,
        prefix: String,
        digits: Int = 3,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val counterRef = database.getReference(NODE_COUNTERS).child(counterKey)

        counterRef.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                val value = currentData.value
                val counter = when (value) {
                    is Long -> value
                    is Int -> value.toLong()
                    is String -> value.toLongOrNull() ?: 0L
                    else -> 0L
                }
                currentData.value = counter + 1
                return Transaction.success(currentData)
            }

            override fun onComplete(
                error: DatabaseError?,
                committed: Boolean,
                snapshot: DataSnapshot?
            ) {
                if (error != null || !committed) {
                    Log.e(TAG, "Gagal generate ID untuk $counterKey: ${error?.message}")
                    onFailure(Exception("Gagal membuat ID otomatis: ${error?.message ?: "Transaksi dibatalkan"}"))
                    return
                }

                val counter = when (val v = snapshot?.value) {
                    is Long -> v
                    is Int -> v.toLong()
                    is String -> v.toLongOrNull() ?: 1L
                    else -> 1L
                }

                val formatPattern = "%s%0${digits}d"
                val generatedId = String.format(Locale.US, formatPattern, prefix, counter)
                onSuccess(generatedId)
            }
        })
    }

    /**
     * Helper pengelola ValueEventListener Firebase untuk mencegah duplicate listener dan kebocoran memori.
     */
    class ListenerManager {
        private val listeners = mutableMapOf<String, Pair<DatabaseReference, ValueEventListener>>()

        // NOTE: Mendaftarkan listener realtime baru jika belum ada listener aktif dengan key yang sama
        fun registerListener(key: String, ref: DatabaseReference, listener: ValueEventListener): Boolean {
            if (listeners.containsKey(key)) {
                Log.w(TAG, "Listener dengan key '$key' sudah aktif, registrasi dilewati.")
                return false
            }
            ref.addValueEventListener(listener)
            listeners[key] = ref to listener
            return true
        }

        // NOTE: Menghapus listener realtime tertentu berdasarkan key
        fun removeListener(key: String) {
            val pair = listeners[key] ?: return
            val (ref, listener) = pair
            ref.removeEventListener(listener)
            listeners.remove(key)
        }

        // NOTE: Membersihkan semua listener yang terdaftar untuk mencegah kebocoran memori (leak)
        fun removeAllListeners() {
            listeners.forEach { (_, pair) ->
                val (ref, listener) = pair
                ref.removeEventListener(listener)
            }
            listeners.clear()
        }
    }

    // TODO: Tambahkan mekanisme retry otomatis dengan exponential backoff untuk koneksi transaksi yang terputus
}
