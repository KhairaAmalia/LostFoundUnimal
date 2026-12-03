package com.example.lostfoundunimal.ui.splash

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.lostfoundunimal.databinding.ActivitySplashBinding
import com.example.lostfoundunimal.ui.auth.LoginActivity
import com.example.lostfoundunimal.ui.main.MainActivity
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth

// Layar sambutan.
// - Sudah login: tampil sebentar lalu otomatis ke Beranda.
// - Belum login: tampil tombol "Mulai" yang membuka Login.
class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge(darkHeader = false)

        val binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.topBar.applyInsetsPadding(top = true)
        binding.panel.applyInsetsPadding(bottom = true)

        val loggedIn = FirebaseAuth.getInstance().currentUser != null
        binding.groupLoading.isVisible = loggedIn
        binding.btnMulai.isVisible = !loggedIn

        if (loggedIn) {
            handler.postDelayed({ open(MainActivity::class.java) }, SPLASH_DELAY_MS)
        } else {
            binding.btnMulai.setOnClickListener { open(LoginActivity::class.java) }
        }
    }

    private fun open(destination: Class<*>) {
        startActivity(Intent(this, destination))
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private companion object {
        const val SPLASH_DELAY_MS = 1500L
    }
}