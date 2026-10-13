package com.example.pemmob

import android.os.Bundle
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge

class ProfilActivity : BaseActivity() {

    override fun activeNavTab() = 3

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profil)
        setupBaseUI(R.id.rootCoordinator)
        setupClickListeners()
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
        findViewById<LinearLayout>(R.id.btnLogout)?.setOnClickListener {
            showToast("Berhasil Keluar")
        }
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
