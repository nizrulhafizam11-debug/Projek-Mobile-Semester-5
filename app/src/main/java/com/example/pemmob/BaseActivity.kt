package com.example.pemmob

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Kelas dasar yang menyediakan fungsionalitas bottom navigation bersama
 * untuk semua halaman (Home, Status, Chat, Profil).
 */
abstract class BaseActivity : AppCompatActivity() {

    /**
     * Kembalikan ID tab yang sedang aktif:
     * 0=Home, 1=Status, 2=Chat, 3=Profil
     */
    abstract fun activeNavTab(): Int

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    protected fun setupBaseUI(rootViewId: Int) {
        val root = findViewById<View>(rootViewId)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, 0)
            val nav = findViewById<View>(R.id.bottomNavBar)
            nav?.setPadding(
                nav.paddingLeft,
                nav.paddingTop,
                nav.paddingRight,
                bars.bottom.coerceAtLeast(8)
            )
            insets
        }
        setupBottomNav()
    }

    private fun setupBottomNav() {
        val navHome = findViewById<LinearLayout>(R.id.navHome) ?: return
        val navStatus = findViewById<LinearLayout>(R.id.navStatus) ?: return
        val navChat = findViewById<LinearLayout>(R.id.navChat) ?: return
        val navProfil = findViewById<LinearLayout>(R.id.navProfil) ?: return

        navHome.setOnClickListener {
            if (activeNavTab() != 0) {
                startActivity(Intent(this, MainActivity::class.java))
                overridePendingTransition(0, 0)
                finish()
            }
        }
        navStatus.setOnClickListener {
            if (activeNavTab() != 1) {
                startActivity(Intent(this, StatusActivity::class.java))
                overridePendingTransition(0, 0)
                finish()
            }
        }
        navChat.setOnClickListener {
            if (activeNavTab() != 2) {
                startActivity(Intent(this, DaftarChatActivity::class.java))
                overridePendingTransition(0, 0)
                finish()
            }
        }
        navProfil.setOnClickListener {
            if (activeNavTab() != 3) {
                startActivity(Intent(this, ProfilActivity::class.java))
                overridePendingTransition(0, 0)
                finish()
            }
        }
    }
}
