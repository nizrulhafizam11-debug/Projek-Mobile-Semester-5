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

        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.gender_options,
            R.layout.component_spinner_item_gender
        )

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.genderSpinner.adapter = adapter

        binding.btnBack.setOnClickListener {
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
            val gender = binding.genderSpinner.selectedItem.toString()

            if (nama.isEmpty()) {
                binding.nameInput.error = "Nama wajib diisi"
                return@setOnClickListener
            }

            if (phone.isEmpty()) {
                binding.phoneInput.error = "Nomor HP wajib diisi"
                return@setOnClickListener
            }

            if (email.isEmpty()) {
                binding.emailInput.error = "Email wajib diisi"
                return@setOnClickListener
            }

            if (alamat.isEmpty()) {
                binding.addressInput.error = "Alamat wajib diisi"
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                binding.passwordRegisterInput.error = "Password wajib diisi"
                return@setOnClickListener
            }

            if (password != confirm) {
                binding.confirmPasswordInput.error = "Password tidak cocok"
                return@setOnClickListener
            }

            if (genderIndex == 0) {
                Toast.makeText(this, "Pilih jenis kelamin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userBaru = User(
                namaLengkap = nama,
                nomorHP = phone,
                email = email,
                jenisKelamin = gender,
                alamat = alamat,
                password = password
            )

            binding.progressBar.visibility = View.VISIBLE
            binding.tombolRegister.isEnabled = false

            Log.d("RegistrasiActivity", "attempt_register email=$email")

            userController.registerUser(
                userBaru,
                onSuccess = { userId ->

                    binding.progressBar.visibility = View.GONE
                    binding.tombolRegister.isEnabled = true

                    Log.d("RegistrasiActivity", "register_success userId=$userId")

                    SessionManager.setUserId(
                        this, userId

                    )

                    Log.d(
                        "RegistrasiActivity",
                        "session_saved isLoggedIn=${SessionManager.isLoggedIn}, userId=${SessionManager.userId}"
                    )

                    Toast.makeText(this, "Registrasi berhasil", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this, KonfirmasiRegistrasiActivity::class.java).apply {
                        putExtra("nama", nama)
                        putExtra("email", email)
                        putExtra("userId", userId)
                    }
                    startActivity(intent)
                    finish()
                },
                onFailure = { message ->

                    binding.progressBar.visibility = View.GONE
                    binding.tombolRegister.isEnabled = true

                    Log.e("RegistrasiActivity", "register_failed reason=$message")

                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}