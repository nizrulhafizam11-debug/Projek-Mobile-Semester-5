package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pemmob.databinding.ActivityRegistrasiBinding
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.UserController
import com.example.pemmob.controller.UserController.User

class RegistrasiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrasiBinding
    private val userController = UserController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegistrasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupGenderSpinner()
        setupListeners()
    }

    private fun setupGenderSpinner() {
        val genderOptions = arrayOf("Pilih Jenis Kelamin", "Laki-laki", "Perempuan")
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            genderOptions
        )
        binding.genderSpinner.adapter = adapter
    }

    private fun setupListeners() {
        // Navigasi kembali ke LoginActivity via tombol back di header
        binding.btnBack.setOnClickListener {
            finish()
        }

        // Navigasi kembali ke LoginActivity via teks di bawah form registrasi
        binding.txtLogin.setOnClickListener {
            finish()
        }

        binding.tombolRegister.setOnClickListener {
            val nama = binding.nameInput.text.toString().trim()
            val phone = binding.phoneInput.text.toString().trim()
            val email = binding.emailInput.text.toString().trim()
            val alamat = binding.addressInput.text.toString().trim()
            val password = binding.passwordRegisterInput.text.toString().trim()
            val confirm = binding.confirmPasswordInput.text.toString().trim()

            val genderIndex = binding.genderSpinner.selectedItemPosition
            val gender = if (genderIndex > 0) binding.genderSpinner.selectedItem.toString() else ""

            if (nama.isEmpty()) {
                binding.nameInput.error = "Nama wajib diisi"
                binding.nameInput.requestFocus()
                return@setOnClickListener
            }

            if (phone.isEmpty()) {
                binding.phoneInput.error = "Nomor HP wajib diisi"
                binding.phoneInput.requestFocus()
                return@setOnClickListener
            }

            if (email.isEmpty()) {
                binding.emailInput.error = "Email wajib diisi"
                binding.emailInput.requestFocus()
                return@setOnClickListener
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.emailInput.error = "Format email tidak valid"
                binding.emailInput.requestFocus()
                return@setOnClickListener
            }

            if (genderIndex == 0 || gender.isEmpty()) {
                Toast.makeText(this, "Silakan pilih jenis kelamin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (alamat.isEmpty()) {
                binding.addressInput.error = "Alamat wajib diisi"
                binding.addressInput.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                binding.passwordRegisterInput.error = "Password wajib diisi"
                binding.passwordRegisterInput.requestFocus()
                return@setOnClickListener
            }

            if (password.length < 6) {
                binding.passwordRegisterInput.error = "Password minimal 6 karakter"
                binding.passwordRegisterInput.requestFocus()
                return@setOnClickListener
            }

            if (password != confirm) {
                binding.confirmPasswordInput.error = "Password tidak cocok"
                binding.confirmPasswordInput.requestFocus()
                return@setOnClickListener
            }

            setLoading(true)

            val userBaru = User(
                namaLengkap = nama,
                nomorHP = phone,
                email = email,
                jenisKelamin = gender,
                alamat = alamat,
                password = password,
                role = "User"
            )

            Log.d("RegistrasiActivity", "attempt_register email=$email")

            userController.registerUser(
                user = userBaru,
                onSuccess = { userId ->
                    setLoading(false)

                    Log.d("RegistrasiActivity", "register_success userId=$userId")

                    // Simpan data sesi baru ke SessionManager
                    SessionManager.setSession(
                        context = this,
                        id = userId,
                        role = "User",
                        name = nama,
                        email = email,
                        phone = phone,
                        alamat = alamat
                    )

                    Toast.makeText(this, "Registrasi berhasil!", Toast.LENGTH_SHORT).show()

                    // Pindah ke halaman konfirmasi registrasi
                    val intent = Intent(this, KonfirmasiRegistrasiActivity::class.java).apply {
                        putExtra("nama", nama)
                        putExtra("email", email)
                        putExtra("userId", userId)
                    }
                    startActivity(intent)
                    finish()
                },
                onFailure = { message ->
                    setLoading(false)
                    Log.e("RegistrasiActivity", "register_failed reason=$message")
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.tombolRegister.isEnabled = !isLoading
    }
}
