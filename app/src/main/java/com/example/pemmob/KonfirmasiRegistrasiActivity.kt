package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.pemmob.databinding.ActivityKonfirmasiRegistrasiBinding

class KonfirmasiRegistrasiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityKonfirmasiRegistrasiBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityKonfirmasiRegistrasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val nama = intent.getStringExtra("nama") ?: "-"
        val email = intent.getStringExtra("email") ?: "-"
        val userId = intent.getStringExtra("userId") ?: "-"

        binding.txtNamaUser.text = nama
        binding.txtEmailUser.text = email
        binding.txtIdUser.text = userId

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
    }
}
