package com.example.pemmob

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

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
        enableEdgeToEdge()
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNight
            isAppearanceLightNavigationBars = !isNight
        }
    }

    protected fun setupBaseUI(rootViewId: Int) {
        val root = findViewById<View>(rootViewId)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val nav = findViewById<View>(R.id.bottomNavBar)
            if (nav != null) {
                view.setPadding(bars.left, bars.top, bars.right, 0)
                nav.setPadding(
                    nav.paddingLeft,
                    nav.paddingTop,
                    nav.paddingRight,
                    bars.bottom.coerceAtLeast(8)
                )
            } else {
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            }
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
                disablePendingTransition()
                finish()
            }
        }
        navStatus.setOnClickListener {
            if (activeNavTab() != 1) {
                startActivity(Intent(this, StatusActivity::class.java))
                disablePendingTransition()
                finish()
            }
        }
        navChat.setOnClickListener {
            if (activeNavTab() != 2) {
                startActivity(Intent(this, DaftarChatActivity::class.java))
                disablePendingTransition()
                finish()
            }
        }
        navProfil.setOnClickListener {
            if (activeNavTab() != 3) {
                startActivity(Intent(this, ProfilActivity::class.java))
                disablePendingTransition()
                finish()
            }
        }
    }

    private fun disablePendingTransition() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
