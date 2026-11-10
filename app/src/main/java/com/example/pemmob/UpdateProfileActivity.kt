package com.example.pemmob

import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pemmob.databinding.ActivityUpdateProfileBinding
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.UserController

class UpdateProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUpdateProfileBinding

    private val tag = "UpdateProfileActivity"
    private val userController = UserController()
    private var currentUser: UserController.User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityUpdateProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!SessionManager.isLoggedIn) {
            Toast.makeText(this, "User belum login", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadUserData()

        binding.btnBackUpdate.setOnClickListener {
            finish()
        }

        binding.btnSimpanProfil.setOnClickListener {
            updateUserData()
        }
    }

    private fun loadUserData() {
        binding.progressBar.visibility = View.VISIBLE

        userController.getProfile(
            userId = SessionManager.userId,
            onSuccess = { user ->
                binding.progressBar.visibility = View.GONE

                if (user == null) {
                    Toast.makeText(this, "Data user tidak ditemukan", Toast.LENGTH_SHORT).show()
                    return@getProfile
                }

                currentUser = user

                binding.etUpdateNama.setText(user.namaLengkap)
                binding.etUpdatePhone.setText(user.nomorHP)
                binding.etUpdateEmail.setText(user.email)
                binding.etUpdateAlamat.setText(user.alamat)

                when {
                    user.jenisKelamin.contains("Laki", ignoreCase = true) -> {
                        binding.rbUpdateLaki.isChecked = true
                    }
                    user.jenisKelamin.contains("Perempuan", ignoreCase = true) -> {
                        binding.rbUpdatePerempuan.isChecked = true
                    }
                }
            },
            onFailure = { error ->
                binding.progressBar.visibility = View.GONE
                Log.e(tag, "Load profile error: ${error.message}", error)
                Toast.makeText(
                    this,
                    "Gagal mengambil data profil",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    private fun updateUserData() {
        val nama = binding.etUpdateNama.text.toString().trim()
        val phone = binding.etUpdatePhone.text.toString().trim()
        val email = binding.etUpdateEmail.text.toString().trim()
        val alamat = binding.etUpdateAlamat.text.toString().trim()

        val passwordBaru = binding.etUpdatePassword.text.toString().trim()
        val konfirmasiPassword = binding.etUpdateKonfirmasiPassword.text.toString().trim()

        val gender = when (binding.rgUpdateGender.checkedRadioButtonId) {
            R.id.rbUpdateLaki -> "Laki-laki"
            R.id.rbUpdatePerempuan -> "Perempuan"
            else -> currentUser?.jenisKelamin ?: ""
        }

        if (nama.isEmpty() || phone.isEmpty() || email.isEmpty() || alamat.isEmpty() || gender.isEmpty()) {
            Toast.makeText(this, "Semua data profil harus diisi", Toast.LENGTH_SHORT).show()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Format email tidak valid", Toast.LENGTH_SHORT).show()
            return
        }

        if (passwordBaru.isNotEmpty() || konfirmasiPassword.isNotEmpty()) {
            if (passwordBaru.length < 6) {
                Toast.makeText(this, "Password minimal 6 karakter", Toast.LENGTH_SHORT).show()
                return
            }
            if (passwordBaru != konfirmasiPassword) {
                Toast.makeText(this, "Konfirmasi password tidak sama", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val userBaru = (currentUser ?: UserController.User()).copy(
            userid = SessionManager.userId,
            namaLengkap = nama,
            nomorHP = phone,
            email = email,
            jenisKelamin = gender,
            alamat = alamat,
            password = passwordBaru
        )

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSimpanProfil.isEnabled = false

        userController.updateProfile(
            user = userBaru,
            onSuccess = {
                binding.progressBar.visibility = View.GONE
                binding.btnSimpanProfil.isEnabled = true

                // Update data sesi lokal agar seluruh View yang menggunakan SessionManager ikut ter-update
                SessionManager.setSession(
                    context = this@UpdateProfileActivity,
                    id = SessionManager.userId,
                    role = currentUser?.role ?: SessionManager.userRole,
                    name = nama,
                    email = email,
                    phone = phone,
                    alamat = alamat
                )

                Toast.makeText(this, "Profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                finish()
            },
            onFailure = { error ->
                binding.progressBar.visibility = View.GONE
                binding.btnSimpanProfil.isEnabled = true

                Log.e(tag, "Update error: $error")
                Toast.makeText(this, "Gagal update profile: $error", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
