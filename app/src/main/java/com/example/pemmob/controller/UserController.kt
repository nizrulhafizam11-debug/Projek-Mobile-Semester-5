package com.example.pemmob.controller

import com.google.firebase.database.*

/**
 * Controller untuk mengelola autentikasi pengguna (registrasi & login),
 * profil akun, serta pemetaan role (User/Pelanggan, Teknisi, Admin).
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
        var role: String = "User"
    )

    // NOTE: Mendaftarkan akun baru ke database dengan enkripsi SHA-256 dan inisialisasi chat room otomatis jika role pelanggan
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

        // Periksa apakah email sudah terdaftar sebelumnya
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
                                // NOTE: Otomatis membuat room chat antara Pelanggan baru dan Teknisi utama (U003)
                                if (newUser.role.equals("User", ignoreCase = true) || newUser.role.equals("Pelanggan", ignoreCase = true)) {
                                    val chatController = ChatController()
                                    val roomId = chatController.generateRoomId(userId, DEFAULT_TEKNISI_ID)
                                    chatController.createRoomIfNotExists(roomId, userId, DEFAULT_TEKNISI_ID)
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

    // NOTE: Memvalidasi kredensial login pengguna berdasarkan kecocokan email dan hash password SHA-256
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

        val emailNormalized = email.trim().lowercase()
        val hashed = FirebaseHelper.sha256(password)

        database.getReference(NODE_USERS)
            .orderByChild("email")
            .equalTo(emailNormalized)
            .get()
            .addOnSuccessListener { snap ->
                val user = snap.children.mapNotNull {
                    it.getValue(User::class.java)
                }.firstOrNull { it.password == hashed }

                if (user == null) {
                    onFailure("Email atau password salah")
                    return@addOnSuccessListener
                }

                onSuccess(user)
            }
            .addOnFailureListener {
                onFailure(it.message ?: "Gagal proses login")
            }
    }

    // NOTE: Mengambil data profil lengkap seorang user berdasarkan ID (fallback ke user yang sedang login jika kosong)
    fun getProfile(
        userId: String = "",
        onSuccess: (User?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val targetId = if (userId.isNotBlank()) userId else SessionManager.userId

        if (targetId.isBlank()) {
            onFailure(Exception("UserId tidak ditemukan / belum login"))
            return
        }

        database.getReference(NODE_USERS)
            .child(targetId)
            .get()
            .addOnSuccessListener {
                onSuccess(it.getValue(User::class.java))
            }
            .addOnFailureListener {
                onFailure(it)
            }
    }

    // NOTE: Memperbarui informasi profil pengguna (nama, no HP, alamat, gender, password jika diisi)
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
            "alamat" to user.alamat
        )

        // Hanya enkripsi dan perbarui password baru jika diinputkan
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

    // NOTE: Mengambil nama lengkap user berdasarkan ID untuk keperluan penamaan di list/item tampilan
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

    // NOTE: Mengambil seluruh daftar pengguna (berguna bagi Teknisi/Admin untuk memantau data pengguna)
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

    // NOTE: Mengisi data awal (seeder) pengguna default: Admin (U001), Pelanggan (U002), dan Teknisi (U003)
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
                    role = "Admin"
                ),
                "U002" to User(
                    userid = "U002",
                    namaLengkap = "Budi Santoso",
                    nomorHP = "0822000002",
                    email = "user@gmail.com",
                    jenisKelamin = "Laki-laki",
                    alamat = "Rumah",
                    password = FirebaseHelper.sha256("user123"),
                    role = "User"
                ),
                "U003" to User(
                    userid = "U003",
                    namaLengkap = "Andi Teknisi",
                    nomorHP = "0833000003",
                    email = "teknisi@gmail.com",
                    jenisKelamin = "Laki-laki",
                    alamat = "Workshop",
                    password = FirebaseHelper.sha256("teknisi123"),
                    role = "Teknisi"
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
}
