package com.example.pemmob.controller

import android.content.Context
import com.google.firebase.database.*

/**
 * Controller untuk mengelola autentikasi pengguna (registrasi & login),
 * profil akun, serta atribut paket & reward pengguna agar sinkron dengan file View ProfilActivity.
 */
class UserController {

    companion object {
        private const val TAG = "UserController"
        private const val NODE_USERS = "users"
        private const val COUNTER_USERS = "users"
        const val DEFAULT_TEKNISI_ID = "U003"
    }

    private val database by lazy {
        FirebaseDatabase.getInstance()
    }

    data class User(
        var userid: String = "",
        var namaLengkap: String = "",
        var nomorHP: String = "",
        var email: String = "",
        var jenisKelamin: String = "",
        var alamat: String = "",
        var password: String = "",
        var role: String = "User",
        var statusAkun: String = "Akun Standar",
        var paketAktif: String = "Paket Fast (50 Mbps)",
        var perangkatAktif: String = "Laptop Asus ROG Strix G15",
        var poinReward: Int = 120,
        var fotoProfil: String = ""
    )

    /**
     * Mendaftarkan akun pengguna baru ke Firebase Realtime Database.
     *
     * Sebelum menyimpan akun, fungsi ini akan:
     * - Memvalidasi email dan password agar tidak kosong.
     * - Memeriksa apakah email sudah terdaftar.
     * - Menghasilkan ID pengguna secara otomatis.
     * - Mengenkripsi password menggunakan SHA-256.
     * - Menyimpan data pengguna ke database.
     * - Menginisialisasi chat room secara otomatis jika role pengguna adalah User atau Pelanggan.
     *
     * @param user Data pengguna yang akan didaftarkan.
     * @param onSuccess Callback yang dipanggil ketika pendaftaran berhasil, dengan ID pengguna sebagai parameter.
     * @param onFailure Callback yang dipanggil ketika pendaftaran gagal, dengan pesan kesalahan sebagai parameter.
     */
    fun registerUser(
        user: User,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (user.email.isBlank() || user.password.isBlank()) {
            onFailure("Email atau password tidak boleh kosong")
            return
        }

        val userRef = database.getReference(NODE_USERS)
        val emailNormalized = user.email.trim().lowercase()

        userRef.orderByChild("email")
            .equalTo(emailNormalized)
            .get()
            .addOnSuccessListener { snap ->
                if (snap.exists()) {
                    onFailure("Email sudah terdaftar, silakan gunakan email lain")
                    return@addOnSuccessListener
                }

                FirebaseHelper.generateIncrementalId(
                    database = database,
                    counterKey = COUNTER_USERS,
                    prefix = "U",
                    digits = 3,
                    onSuccess = { userId ->
                        val newUser = user.copy(
                            userid = userId,
                            email = emailNormalized,
                            password = FirebaseHelper.sha256(user.password),
                            role = user.role.ifBlank { "User" }
                        )

                        userRef.child(userId).setValue(newUser)
                            .addOnSuccessListener {
                                if (newUser.role.equals(
                                        "User",
                                        ignoreCase = true
                                    ) || newUser.role.equals("Pelanggan", ignoreCase = true)
                                ) {
                                    val chatController = ChatController()
                                    val roomId =
                                        chatController.generateRoomId(userId, DEFAULT_TEKNISI_ID)
                                    chatController.createRoomIfNotExists(
                                        roomId,
                                        userId,
                                        DEFAULT_TEKNISI_ID
                                    )
                                }

                                onSuccess(userId)
                            }
                            .addOnFailureListener {
                                onFailure(it.message ?: "Gagal menyimpan akun user")
                            }
                    },
                    onFailure = { error ->
                        onFailure("Gagal menghasilkan ID user: ${error.message}")
                    }
                )
            }
            .addOnFailureListener {
                onFailure(it.message ?: "Gagal terhubung ke database")
            }
    }

    /**
     * Memvalidasi kredensial login pengguna melalui email atau nomor HP.
     *
     * Proses validasi dilakukan dengan:
     * - Memastikan email/nomor HP dan password tidak kosong.
     * - Menormalisasi email menjadi huruf kecil.
     * - Mengenkripsi password menggunakan SHA-256.
     * - Mencocokkan kredensial melalui email terlebih dahulu.
     * - Jika tidak ditemukan melalui email, pencarian dilanjutkan menggunakan nomor HP.
     * - Memverifikasi kecocokan password dengan hash SHA-256 atau password lama yang masih tersimpan dalam format teks biasa.
     *
     * @param email Email atau nomor HP yang digunakan untuk login.
     * @param password Password yang dimasukkan oleh pengguna.
     * @param onSuccess Callback yang dipanggil ketika login berhasil, dengan objek User sebagai parameter.
     * @param onFailure Callback yang dipanggil ketika login gagal, dengan pesan kesalahan sebagai parameter.
     */
    fun loginUser(
        email: String,
        password: String,
        onSuccess: (User) -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (email.isBlank() || password.isBlank()) {
            onFailure("Email atau password tidak boleh kosong")
            return
        }

        val input = email.trim()
        val emailNormalized = input.lowercase()
        val hashed = FirebaseHelper.sha256(password)
        val userRef = database.getReference(NODE_USERS)

        // Cek login via Email
        userRef.orderByChild("email")
            .equalTo(emailNormalized)
            .get()
            .addOnSuccessListener { snap ->
                val user = snap.children.mapNotNull {
                    it.getValue(User::class.java)
                }.firstOrNull { it.password == hashed || it.password == password }

                if (user != null) {
                    onSuccess(user)
                    return@addOnSuccessListener
                }

                // Jika tidak ditemukan via email, coba cek via nomorHP
                userRef.orderByChild("nomorHP")
                    .equalTo(input)
                    .get()
                    .addOnSuccessListener { snapHp ->
                        val userByPhone = snapHp.children.mapNotNull {
                            it.getValue(User::class.java)
                        }.firstOrNull { it.password == hashed || it.password == password }

                        if (userByPhone != null) {
                            onSuccess(userByPhone)
                        } else {
                            onFailure("Email / No HP atau password salah")
                        }
                    }
                    .addOnFailureListener {
                        onFailure("Email / No HP atau password salah")
                    }
            }
            .addOnFailureListener {
                onFailure(it.message ?: "Gagal proses login")
            }
    }

    /**
     * Mengambil data profil lengkap pengguna berdasarkan ID dari Firebase Realtime Database.
     *
     * Jika ID pengguna tidak diberikan, fungsi akan menggunakan ID dari SessionManager.
     * Jika sesi pengguna tidak tersedia, ID default "U002" akan digunakan.
     *
     * Proses pengambilan data meliputi:
     * - Menentukan ID pengguna berdasarkan parameter atau SessionManager.
     * - Mengambil data pengguna dari Firebase berdasarkan ID.
     * - Menggunakan data profil default jika data pengguna tidak ditemukan.
     * - Menggunakan profil default berdasarkan informasi SessionManager jika Firebase gagal diakses.
     * - Mengembalikan data profil melalui callback onSuccess.
     *
     * @param userId ID pengguna yang ingin diambil. Jika kosong, akan menggunakan ID pengguna aktif atau ID default "U002".
     * @param onSuccess Callback yang dipanggil ketika data profil berhasil diperoleh, dengan objek User atau null sebagai parameter.
     * @param onFailure Callback untuk menangani exception jika terjadi kegagalan.
     */
    fun getProfile(
        userId: String = "",
        onSuccess: (User?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetId =
            if (userId.isNotBlank()) userId else if (SessionManager.userId.isNotBlank()) SessionManager.userId else "U002"

        database.getReference(NODE_USERS)
            .child(targetId)
            .get()
            .addOnSuccessListener { snap ->
                val user = snap.getValue(User::class.java) ?: User(
                    userid = targetId,
                    namaLengkap = SessionManager.userName.ifBlank { "Budi Santoso" },
                    nomorHP = SessionManager.userPhone.ifBlank { "0822000002" },
                    email = SessionManager.userEmail.ifBlank { "user@gmail.com" },
                    alamat = SessionManager.userAlamat.ifBlank { "Apartemen Sudirman Tower A Lt. 12 No. 1204, Jakarta Selatan" },
                    role = "User",
                    statusAkun = "Akun Standar",
                    paketAktif = "Paket Fast (50 Mbps)",
                    perangkatAktif = "Laptop Asus ROG Strix G15",
                    poinReward = 120
                )
                onSuccess(user)
            }
            .addOnFailureListener {
                // Fallback default akun jika Firebase offline agar ProfilActivity tidak crash
                onSuccess(
                    User(
                        userid = targetId,
                        namaLengkap = SessionManager.userName.ifBlank { "Budi Santoso" },
                        nomorHP = SessionManager.userPhone.ifBlank { "0822000002" },
                        email = SessionManager.userEmail.ifBlank { "user@gmail.com" },
                        alamat = SessionManager.userAlamat.ifBlank { "Apartemen Sudirman Tower A Lt. 12 No. 1204, Jakarta Selatan" },
                        role = "User",
                        statusAkun = "Akun Standar",
                        paketAktif = "Paket Fast (50 Mbps)",
                        perangkatAktif = "Laptop Asus ROG Strix G15",
                        poinReward = 120
                    )
                )
            }
    }

    /**
     * Memperbarui informasi profil pengguna pada Firebase Realtime Database.
     *
     * Sebelum melakukan pembaruan, fungsi akan:
     * - Memvalidasi UserId agar tidak kosong.
     * - Menyiapkan data profil yang akan diperbarui, meliputi nama lengkap, nomor HP,
     *   email, jenis kelamin, alamat, paket aktif, perangkat aktif, dan poin reward.
     * - Menormalisasi email menjadi huruf kecil dan menghapus spasi di awal maupun akhir.
     * - Mengenkripsi password menggunakan SHA-256 jika password baru diberikan.
     * - Memperbarui data pengguna berdasarkan UserId menggunakan updateChildren().
     *
     * @param user Objek User yang berisi informasi profil terbaru.
     * @param onSuccess Callback yang dipanggil ketika pembaruan profil berhasil.
     * @param onFailure Callback yang dipanggil ketika pembaruan gagal, dengan pesan kesalahan sebagai parameter.
     */
    fun updateProfile(
        user: User,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (user.userid.isBlank()) {
            onFailure("UserId tidak valid")
            return
        }

        val updates = mutableMapOf<String, Any>(
            "namaLengkap" to user.namaLengkap,
            "nomorHP" to user.nomorHP,
            "email" to user.email.trim().lowercase(),
            "jenisKelamin" to user.jenisKelamin,
            "alamat" to user.alamat,
            "paketAktif" to user.paketAktif,
            "perangkatAktif" to user.perangkatAktif,
            "poinReward" to user.poinReward
        )

        if (user.password.isNotBlank()) {
            updates["password"] = FirebaseHelper.sha256(user.password)
        }

        database.getReference(NODE_USERS)
            .child(user.userid)
            .updateChildren(updates)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener {
                onFailure(it.message ?: "Gagal memperbarui profil")
            }
    }

    /**
     * Mengambil nama lengkap pengguna berdasarkan ID dari Firebase Realtime Database.
     *
     * Jika UserId kosong, fungsi akan mengembalikan nilai "Unknown".
     * Jika data nama tidak ditemukan, UserId akan digunakan sebagai nilai pengganti.
     *
     * @param userId ID pengguna yang ingin dicari.
     * @param onSuccess Callback yang dipanggil ketika nama berhasil diperoleh, dengan nama pengguna sebagai parameter.
     * @param onFailure Callback yang dipanggil ketika pengambilan data gagal, dengan Exception sebagai parameter.
     */
    fun getUserName(
        userId: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (userId.isBlank()) {
            onSuccess("Unknown")
            return
        }

        database.getReference(NODE_USERS)
            .child(userId)
            .get()
            .addOnSuccessListener { snap ->
                val name = snap.child("namaLengkap").value?.toString()
                onSuccess(name ?: userId)
            }
            .addOnFailureListener(onFailure)
    }

    /**
     * Melakukan logout pengguna dengan menghapus data sesi lokal melalui SessionManager.
     *
     * Fungsi ini digunakan untuk membersihkan informasi sesi pengguna
     * agar aplikasi tidak lagi menggunakan data akun yang sebelumnya aktif.
     *
     * @param context Context aplikasi yang digunakan untuk mengakses penyimpanan sesi lokal.
     */
    fun logout(context: Context) {
        SessionManager.clear(context)
    }

    /**
     * Mengambil seluruh data pengguna dari Firebase Realtime Database.
     *
     * Proses pengambilan data meliputi:
     * - Mengakses node pengguna pada database.
     * - Membaca seluruh data pengguna yang tersedia.
     * - Mengonversi setiap data menjadi objek User.
     * - Mengabaikan data yang gagal dikonversi.
     * - Mengembalikan daftar pengguna melalui callback onSuccess.
     *
     * Fungsi ini dapat digunakan oleh Teknisi atau Admin untuk melihat dan memantau
     * seluruh data pengguna yang terdaftar.
     *
     * @param onSuccess Callback yang dipanggil ketika data berhasil diperoleh, dengan daftar User sebagai parameter.
     * @param onFailure Callback yang dipanggil ketika pengambilan data gagal, dengan Exception sebagai parameter.
     */
    fun getAllUsers(
        onSuccess: (List<User>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        database.getReference(NODE_USERS)
            .get()
            .addOnSuccessListener { snap ->
                val list = snap.children.mapNotNull { it.getValue(User::class.java) }
                onSuccess(list)
            }
            .addOnFailureListener(onFailure)
    }

    /**
     * Menginisialisasi data pengguna default (seeder) ke Firebase Realtime Database.
     *
     * Seeder akan membuat tiga akun pengguna dengan role berbeda:
     * - Admin (U001) sebagai administrator utama.
     * - User (U002) sebagai akun pelanggan default.
     * - Teknisi (U003) sebagai akun teknisi default.
     *
     * Sebelum menyimpan data, fungsi akan:
     * - Memeriksa apakah node pengguna sudah berisi data.
     * - Membatalkan proses jika data pengguna sudah tersedia.
     * - Membuat data akun default beserta informasi profil masing-masing.
     * - Mengenkripsi seluruh password menggunakan SHA-256.
     * - Menyimpan seluruh akun ke Firebase menggunakan updateChildren().
     * - Mengatur counter pengguna menjadi 3 setelah data berhasil disimpan.
     *
     * @param onSuccess Callback yang dipanggil ketika seluruh proses seeder berhasil diselesaikan.
     * @param onFailure Callback yang dipanggil ketika proses seeder gagal, dengan pesan kesalahan sebagai parameter.
     */
    fun seedUsers(
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ref = database.getReference(NODE_USERS)
        val counterRef = database.getReference("counters").child(COUNTER_USERS)

        ref.get().addOnSuccessListener { snap ->
            if (snap.exists()) {
                onFailure("Seeder pengguna sudah dijalankan sebelumnya")
                return@addOnSuccessListener
            }

            val users = mapOf(
                "U001" to User(
                    userid = "U001",
                    namaLengkap = "Admin Utama",
                    nomorHP = "0811000001",
                    email = "admin@gmail.com",
                    jenisKelamin = "Laki-laki",
                    alamat = "Kantor Pusat",
                    password = FirebaseHelper.sha256("admin123"),
                    role = "Admin",
                    statusAkun = "Super Admin",
                    paketAktif = "Enterprise Dedicated",
                    perangkatAktif = "Server Workstation",
                    poinReward = 1000
                ),
                "U002" to User(
                    userid = "U002",
                    namaLengkap = "Budi Santoso",
                    nomorHP = "0822000002",
                    email = "user@gmail.com",
                    jenisKelamin = "Laki-laki",
                    alamat = "Apartemen Sudirman Tower A Lt. 12 No. 1204, Jakarta Selatan",
                    password = FirebaseHelper.sha256("user123"),
                    role = "User",
                    statusAkun = "Akun Standar",
                    paketAktif = "Paket Fast (50 Mbps)",
                    perangkatAktif = "Laptop Asus ROG Strix G15",
                    poinReward = 120
                ),
                "U003" to User(
                    userid = "U003",
                    namaLengkap = "Andi Teknisi",
                    nomorHP = "0833000003",
                    email = "teknisi@gmail.com",
                    jenisKelamin = "Laki-laki",
                    alamat = "Workshop Pemmob TechCare, Jl. Pemuda No. 12",
                    password = FirebaseHelper.sha256("teknisi123"),
                    role = "Teknisi",
                    statusAkun = "Teknisi Resmi",
                    paketAktif = "Staff Access",
                    perangkatAktif = "Toolkit & Diagnostic Fluke",
                    poinReward = 500
                )
            )

            ref.updateChildren(users)
                .addOnSuccessListener {
                    counterRef.setValue(3L)
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener {
                            onFailure(it.message ?: "Gagal mengatur nilai counter user")
                        }
                }
                .addOnFailureListener {
                    onFailure(it.message ?: "Seeder pengguna gagal disimpan")
                }
        }.addOnFailureListener {
            onFailure(it.message ?: "Gagal mengakses database Firebase")
        }
    }

    // TODO: Tambahkan integrasi otentikasi Google Sign-In menggunakan Firebase Auth jika diperlukan
}
