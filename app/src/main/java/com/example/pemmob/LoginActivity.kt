package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pemmob.databinding.ActivityLoginBinding
import com.example.pemmob.controller.SessionManager
import com.example.pemmob.controller.UserController

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val userController = UserController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cek status session jika user sudah login sebelumnya
        if (SessionManager.isLoggedIn) {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
    }

    private fun setupListeners() {
        binding.tombolLogin.setOnClickListener {
            val identifier = binding.usernameInput.text.toString().trim()
            val password = binding.passwordInput.text.toString().trim()

            if (identifier.isEmpty()) {
                binding.usernameInput.error = "Email / No HP wajib diisi"
                binding.usernameInput.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                binding.passwordInput.error = "Password wajib diisi"
                binding.passwordInput.requestFocus()
                return@setOnClickListener
            }

            setLoading(true)

            Log.d("LoginActivity", "attempt_login identifier=$identifier")

            userController.loginUser(
                email = identifier,
                password = password,
                onSuccess = { user ->
                    setLoading(false)

                    Log.d("LoginActivity", "login_success userId=${user.userid}")

                    // Simpan data sesi lengkap ke SessionManager
                    SessionManager.setSession(
                        context = this,
                        id = user.userid,
                        role = user.role,
                        name = user.namaLengkap,
                        email = user.email,
                        phone = user.nomorHP,
                        alamat = user.alamat
                    )

                    Toast.makeText(this, "Login Berhasil! Selamat datang, ${user.namaLengkap}", Toast.LENGTH_SHORT).show()

                    // Arahkan ke halaman utama (MainActivity)
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                },
                onFailure = { message ->
                    setLoading(false)
                    Log.e("LoginActivity", "login_failed reason=$message")
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Navigasi ke halaman Registrasi
        binding.txtDaftar.setOnClickListener {
            startActivity(Intent(this, RegistrasiActivity::class.java))
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.tombolLogin.isEnabled = !isLoading
    }
}
