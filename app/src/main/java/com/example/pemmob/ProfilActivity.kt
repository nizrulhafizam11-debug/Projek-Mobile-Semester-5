package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import com.example.pemmob.controller.SessionManager

class ProfilActivity : BaseActivity() {

    override fun activeNavTab() = 3

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profil)
        setupBaseUI(R.id.rootCoordinator)
        setupUserProfile()
        setupClickListeners()
    }

    private fun setupUserProfile() {
        val tvName = findViewById<TextView>(R.id.tvProfileName)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)

        if (SessionManager.userName.isNotBlank()) {
            tvName?.text = SessionManager.userName
        }
        if (SessionManager.userEmail.isNotBlank()) {
            tvEmail?.text = SessionManager.userEmail
        }
    }

    private fun setupClickListeners() {
        findViewById<LinearLayout>(R.id.btnEditAvatar)?.setOnClickListener {
            showToast("Edit Foto Profil")
        }
        findViewById<LinearLayout>(R.id.menuEditProfil)?.setOnClickListener {
            showToast("Menu Edit Profil")
        }
        findViewById<LinearLayout>(R.id.menuRiwayat)?.setOnClickListener {
            showToast("Menu Riwayat Pesanan")
        }
        findViewById<LinearLayout>(R.id.menuReward)?.setOnClickListener {
            showToast("Menu Reward & Poin")
        }
        findViewById<LinearLayout>(R.id.menuKeamanan)?.setOnClickListener {
            showToast("Menu Keamanan Akun")
        }
        findViewById<LinearLayout>(R.id.menuTelepon)?.setOnClickListener {
            showToast("Menu Nomor Telepon")
        }

        // Tombol Logout berfungsi menghapus sesi dan kembali ke LoginActivity
        findViewById<LinearLayout>(R.id.btnLogout)?.setOnClickListener {
            SessionManager.clear(this)
            showToast("Berhasil Keluar")
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
