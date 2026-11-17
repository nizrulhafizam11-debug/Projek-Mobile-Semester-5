package com.example.pemmob.controller

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

/**
 * Kelas Application utama untuk inisialisasi Firebase, SessionManager,
 * offline persistence, dan seeder data awal aplikasi.
 */
class MyApp : Application() {

    companion object {
        private const val TAG = "MyApp"
    }

    private val userController by lazy { UserController() }
    private val chatController by lazy { ChatController() }
    private val notifikasiController by lazy { NotifikasiController() }
    private val perlengkapanController by lazy { PerlengkapanController() }
    private val servisController by lazy { ServisController() }
    private val wifiController by lazy { WifiController() }
    private val keluhanController by lazy { KeluhanController() }



    override fun onCreate() {
        super.onCreate()
        Log.d("MyAppCheck", "KODE MYAPP BERHASIL DIPANGGIL OTOMATIS!")
        // NOTE: Inisialisasi Firebase Core saat aplikasi pertama kali berjalan
        FirebaseApp.initializeApp(this)

        // NOTE: Inisialisasi SessionManager lokal SharedPreferences
        SessionManager.init(this)

        // NOTE: Mengaktifkan offline disk persistence pada Firebase Realtime Database
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true)

        } catch (e: Exception) {
            Log.w(TAG, "Persistence sudah aktif atau gagal diaktifkan: ${e.message}")
        }

        // NOTE: Eksekusi seeder lengkap untuk mempersiapkan mockup data di seluruh halaman View
        runAllSeeders()
    }

      /**
     * Menjalankan seluruh seeder data aplikasi secara berurutan,
     * mulai dari User, Chat, Notifikasi, Produk, Servis, WiFi, hingga Keluhan.
     *
     * @param onFinished Callback ketika proses seeder selesai.
     * @param onError Callback ketika terjadi kegagalan pada proses seeder tertentu,
     *                dengan pesan kesalahan sebagai parameter.
     */
    fun runAllSeeders(
        onFinished: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        val continueToKeluhan = {
            keluhanController.seedKeluhan(
                onSuccess = {
                    Log.d(TAG, "Semua seeder database berhasil dijalankan!")
                    onFinished?.invoke()
                },
                onFailure = { err ->
                    Log.w(TAG, "Seeder Keluhan: $err")
                    onFinished?.invoke()
                }
            )
        }

        val continueToWifi = {
            wifiController.seedWifiOrders(
                onSuccess = {
                    Log.d(TAG, "Seeder Order WiFi & Tagihan berhasil")
                    continueToKeluhan()
                },
                onFailure = { err ->
                    Log.w(TAG, "Seeder WiFi: $err")
                    continueToKeluhan()
                }
            )
        }

        val continueToServis = {
            servisController.seedServis(
                onSuccess = {
                    Log.d(TAG, "Seeder Servis Komputer berhasil")
                    continueToWifi()
                },
                onFailure = { err ->
                    Log.w(TAG, "Seeder Servis: $err")
                    continueToWifi()
                }
            )
        }

        val continueToProduk = {
            perlengkapanController.seedProduk(
                onSuccess = {
                    Log.d(TAG, "Seeder Produk berhasil")
                    continueToServis()
                },
                onFailure = { err ->
                    Log.w(TAG, "Seeder Produk: $err")
                    continueToServis()
                }
            )
        }

        val continueToNotifikasi = {
            notifikasiController.seedNotifikasi(
                onSuccess = {
                    Log.d(TAG, "Seeder Notifikasi berhasil")
                    continueToProduk()
                },
                onFailure = { err ->
                    Log.w(TAG, "Seeder Notifikasi: $err")
                    continueToProduk()
                }
            )
        }

        val continueToChat = {
            chatController.seedChatRooms(
                onSuccess = {
                    Log.d(TAG, "Seeder ChatRooms berhasil")
                    continueToNotifikasi()
                },
                onFailure = { err ->
                    Log.w(TAG, "Seeder ChatRooms: $err")
                    continueToNotifikasi()
                }
            )
        }

        userController.seedUsers(
            onSuccess = {
                Log.d(TAG, "Seeder User berhasil")
                continueToChat()
            },
            onFailure = { err ->
                Log.w(TAG, "Seeder User: $err")
                continueToChat()
            }
        )
    }

    // TODO: Tambahkan konfigurasi Crashlytics atau Remote Config jika monitoring analitik diaktifkan
}
