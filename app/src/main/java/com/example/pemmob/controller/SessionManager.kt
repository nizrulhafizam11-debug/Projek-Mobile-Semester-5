package com.example.pemmob.controller

import android.content.Context
import androidx.core.content.edit

/**
 * Pengelola sesi lokal pengguna (SharedPreferences).
 * Menyimpan informasi login seperti userId dan role pengguna saat aktif di aplikasi.
 */
object SessionManager {

    private const val PREF_NAME = "session"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_ROLE = "user_role"

    var userId: String = ""
        private set

    var userRole: String = ""
        private set

    val isLoggedIn: Boolean
        get() = userId.isNotEmpty()

    // NOTE: Inisialisasi data sesi dari SharedPreferences saat aplikasi pertama kali berjalan
    fun init(context: Context) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        userId = sp.getString(KEY_USER_ID, "") ?: ""
        userRole = sp.getString(KEY_USER_ROLE, "") ?: ""
    }

    // NOTE: Menyimpan ID user yang berhasil login ke SharedPreferences dan memori lokal
    fun setUserId(context: Context, id: String) {
        userId = id
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit {
            putString(KEY_USER_ID, id)
        }
    }

    // NOTE: Menyimpan informasi sesi lengkap (userId dan role pengguna)
    fun setSession(context: Context, id: String, role: String) {
        userId = id
        userRole = role
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit {
            putString(KEY_USER_ID, id)
            putString(KEY_USER_ROLE, role)
        }
    }

    // NOTE: Menghapus seluruh data sesi saat pengguna melakukan logout
    fun clear(context: Context) {
        userId = ""
        userRole = ""
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit {
                clear()
            }
    }
}
