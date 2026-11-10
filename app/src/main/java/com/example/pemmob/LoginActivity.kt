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

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tombolLogin.setOnClickListener {

            val email = binding.usernameInput.text.toString().trim()
            val password = binding.passwordInput.text.toString().trim()

            if (email.isEmpty()) {
                binding.usernameInput.error = "Email wajib diisi"
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                binding.passwordInput.error = "Password wajib diisi"
                return@setOnClickListener
            }

            binding.progressBar.visibility = View.VISIBLE
            binding.tombolLogin.isEnabled = false

            Log.d("LoginActivity", "attempt_login email=$email")

            userController.loginUser(
                email = email,
                password = password,
                onSuccess = { user ->

                    Log.d("LoginActivity", "login_success userId=${user.userid}")

                    SessionManager.setUserId(this, user.userid)

                    binding.progressBar.visibility = View.GONE
                    binding.tombolLogin.isEnabled = true

                    Log.d(
                        "LoginActivity",
                        "session_saved userId=${SessionManager.userId}"
                    )

                    Toast.makeText(this, "Login Berhasil!", Toast.LENGTH_SHORT).show()

                    startActivity(Intent(this, BerandaActivity::class.java))
                    finish()
                },
                onFailure = { message ->

                    Log.e("LoginActivity", "login_failed reason=$message")

                    binding.progressBar.visibility = View.GONE
                    binding.tombolLogin.isEnabled = true

                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            )
        }

        binding.txtDaftar.setOnClickListener {
            startActivity(Intent(this, RegistrasiActivity::class.java))
        }



    }

    //belum diimplementasikan, penggunaan setLoading(true), setLoading(false)
    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.tombolLogin.isEnabled = !isLoading
    }
}