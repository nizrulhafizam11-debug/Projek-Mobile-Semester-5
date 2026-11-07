package com.example.pemmob.controller

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

/**
 * Kelas Application utama untuk inisialisasi Firebase, SessionManager,
 * disk persistence, dan seeder data awal (testing).
 *
 * NOTE: Daftarkan kelas ini pada AndroidManifest.xml:
 * <application
 *     android:name=".controller.MyApp" ...>
 */
class MyApp : Application() {

    companion object {
        private const val TAG = "MyApp"
    }

    private val userController by lazy { UserController() }
    private val chatController by lazy { ChatController() }
    private val notifikasiController by lazy { NotifikasiController() }
    private val perlengkapanController by lazy { PerlengkapanController() }

    override fun onCreate() {
        super.onCreate()

        // NOTE: Inisialisasi Firebase Core
        FirebaseApp.initializeApp(this)

        // NOTE: Inisialisasi SessionManager lokal SharedPreferences
        SessionManager.init(this)

        // NOTE: Mengaktifkan offline disk persistence pada Firebase Realtime Database
        try {
            val db = FirebaseDatabase.getInstance()
            db.setPersistenceEnabled(true)
        } catch (e: Exception) {
            Log.w(TAG, "Persistence sudah aktif atau gagal diaktifkan: ${e.message}")
        }

        // NOTE: Jika ingin menjalankan seeder secara otomatis saat pertama kali pasang di tahap debug,
        // aktifkan pemanggilan berikut ini:
        // runAllSeeders()
    }

    // NOTE: Menjalankan seluruh seeder (Users -> ChatRooms -> Notifikasi -> Produk) secara berurutan
    fun runAllSeeders(
        onFinished: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        userController.seedUsers(
            onSuccess = {
                Log.d(TAG, "Seeder User berhasil")

                chatController.seedChatRooms(
                    onSuccess = {
                        Log.d(TAG, "Seeder ChatRooms berhasil")

                        notifikasiController.seedNotifikasi(
                            onSuccess = {
                                Log.d(TAG, "Seeder Notifikasi berhasil")

                                perlengkapanController.seedProduk(
                                    onSuccess = {
                                        Log.d(TAG, "Seeder Produk berhasil. Semua data awal siap!")
                                        onFinished?.invoke()
                                    },
                                    onFailure = { err ->
                                        Log.w(TAG, "Seeder Produk: $err")
                                        onError?.invoke(err)
                                    }
                                )
                            },
                            onFailure = { err ->
                                Log.w(TAG, "Seeder Notifikasi: $err")
                                onError?.invoke(err)
                            }
                        )
                    },
                    onFailure = { err ->
                        Log.w(TAG, "Seeder ChatRooms: $err")
                        onError?.invoke(err)
                    }
                )
            },
            onFailure = { err ->
                Log.w(TAG, "Seeder User: $err")
                onError?.invoke(err)
            }
        )
    }
}
