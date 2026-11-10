package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class KonfirmasiRegistrasiActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_konfirmasi_registrasi)

        val nama = intent.getStringExtra("nama") ?: "-"
        val email = intent.getStringExtra("email") ?: "-"
        val userId = intent.getStringExtra("userId") ?: "-"

        findViewById<TextView>(R.id.txtNamaUser).text = nama
        findViewById<TextView>(R.id.txtEmailUser).text = email
        findViewById<TextView>(R.id.txtIdUser).text = userId

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnBack.setOnClickListener {
            finish()
        }

        btnLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
    }
}