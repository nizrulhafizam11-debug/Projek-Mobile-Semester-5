package com.example.pemmob.controller

import android.content.Context
import androidx.core.content.edit

/**
 * Pengelola sesi lokal pengguna (SharedPreferences).
 * Menyimpan informasi login seperti userId, role, nama, email, nomor HP, dan alamat
 * agar sinkron dengan kebutuhan View (ProfilActivity, ServiceKomputerActivity, TagihanWifiActivity).
 */
object SessionManager {

    private const val PREF_NAME = "session"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_ROLE = "user_role"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_USER_PHONE = "user_phone"
    private const val KEY_USER_ALAMAT = "user_alamat"

    var userId: String = ""
        private set

    var userRole: String = ""
        private set

    var userName: String = ""
        private set

    var userEmail: String = ""
        private set

    var userPhone: String = ""
        private set

    var userAlamat: String = ""
        private set

    val isLoggedIn: Boolean
        get() = userId.isNotEmpty()

    // NOTE: Inisialisasi data sesi dari SharedPreferences saat aplikasi pertama kali berjalan
    fun init(context: Context) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        userId = sp.getString(KEY_USER_ID, "") ?: ""
        userRole = sp.getString(KEY_USER_ROLE, "") ?: ""
        userName = sp.getString(KEY_USER_NAME, "") ?: ""
        userEmail = sp.getString(KEY_USER_EMAIL, "") ?: ""
        userPhone = sp.getString(KEY_USER_PHONE, "") ?: ""
        userAlamat = sp.getString(KEY_USER_ALAMAT, "") ?: ""

        // NOTE: Inisialisasi data demo fallback jika session masih kosong agar tampilan View dapat terisi langsung
        if (userId.isEmpty()) {
            initDefaultDemoUser(context)
        }
    }

    // NOTE: Menetapkan pengguna demo default (U002 - Budi Santoso) agar data pada View prototipe langsung aktif
    fun initDefaultDemoUser(context: Context) {
        setSession(
            context = context,
            id = "U002",
            role = "User",
            name = "Budi Santoso",
            email = "user@gmail.com",
            phone = "0822000002",
            alamat = "Apartemen Sudirman Tower A Lt. 12 No. 1204, Jakarta Selatan"
        )
    }

    // NOTE: Menyimpan ID user yang berhasil login ke SharedPreferences dan memori lokal
    fun setUserId(context: Context, id: String) {
        userId = id
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit {
            putString(KEY_USER_ID, id)
        }
    }

    // NOTE: Menyimpan informasi sesi singkat (userId dan role) untuk kompatibilitas lama
    fun setSession(context: Context, id: String, role: String) {
        setSession(context, id, role, userName, userEmail, userPhone, userAlamat)
    }

    // NOTE: Menyimpan seluruh atribut profil sesi pengguna ke SharedPreferences agar sinkron dengan View
    fun setSession(
        context: Context,
        id: String,
        role: String,
        name: String,
        email: String = "",
        phone: String = "",
        alamat: String = ""
    ) {
        userId = id
        userRole = role
        userName = name
        userEmail = email
        userPhone = phone
        userAlamat = alamat
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit {
            putString(KEY_USER_ID, id)
            putString(KEY_USER_ROLE, role)
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_USER_PHONE, phone)
            putString(KEY_USER_ALAMAT, alamat)
        }
    }

    // NOTE: Menghapus seluruh data sesi saat pengguna melakukan aksi logout dari menu profil
    fun clear(context: Context) {
        userId = ""
        userRole = ""
        userName = ""
        userEmail = ""
        userPhone = ""
        userAlamat = ""
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit {
                clear()
            }
    }

    // TODO: Tambahkan enkripsi EncryptedSharedPreferences untuk meningkatkan keamanan token sesi lokal jika diperlukan
}
