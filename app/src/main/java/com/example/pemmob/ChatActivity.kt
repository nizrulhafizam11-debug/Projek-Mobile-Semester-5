package com.example.pemmob

import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge

class ChatActivity : BaseActivity() {

    override fun activeNavTab() = 2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_chat)
        setupBaseUI(R.id.rootCoordinator)
        setupClickListeners()
    }

    private fun setupClickListeners() {
        // Tombol telepon di header
        findViewById<FrameLayout>(R.id.btnCallChat)?.setOnClickListener {
            showToast("Menghubungi Budi Santoso - Teknisi...")
        }

        // Tombol kirim pesan
        val etInput = findViewById<EditText>(R.id.etChatInput)
        findViewById<FrameLayout>(R.id.btnSendChat)?.setOnClickListener {
            val pesan = etInput?.text?.toString()?.trim() ?: ""
            if (pesan.isNotEmpty()) {
                showToast("Pesan terkirim: \"$pesan\"")
                etInput?.setText("")
                // Sembunyikan keyboard
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(etInput?.windowToken, 0)
            } else {
                showToast("Tulis pesan terlebih dahulu")
            }
        }
    }

    private fun showToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
