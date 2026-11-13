package com.example.lostfoundunimal.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.AuthRepository
import com.example.lostfoundunimal.databinding.ActivityMainBinding
import com.example.lostfoundunimal.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth

// Placeholder: nanti diganti BottomNavigationView (Beranda, Lapor, Profil).
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            goToLogin()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvWelcome.text = getString(R.string.main_welcome, user.email)
        binding.btnLogout.setOnClickListener {
            AuthRepository().logout()
            goToLogin()
        }
    }

    private fun goToLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
