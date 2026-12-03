package com.example.lostfoundunimal.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.ActivityRegisterBinding
import com.example.lostfoundunimal.ui.main.MainActivity
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.setupEdgeToEdge
import com.google.android.material.snackbar.Snackbar

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val vm: AuthViewModel by viewModels()

    // Nomor HP Indonesia: 08xx..., 628xx..., atau +628xx...
    private val phoneRegex = Regex("^(\\+62|62|0)8[0-9]{8,11}$")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge(darkHeader = true)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.header.applyInsetsPadding(top = true)
        binding.footer.applyInsetsPadding(bottom = true)

        binding.btnBack.setOnClickListener { finish() }
        binding.tvLogin.setOnClickListener { finish() }
        binding.btnRegister.setOnClickListener { attemptRegister() }

        vm.state.observe(this) { render(it) }
    }

    private fun attemptRegister() {
        val nama = binding.etNama.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val noHp = binding.etNoHp.text.toString().replace(" ", "").trim()
        val password = binding.etPassword.text.toString()

        listOf(binding.tilNama, binding.tilEmail, binding.tilNoHp, binding.tilPassword)
            .forEach { it.error = null }

        var valid = true
        if (nama.isEmpty()) {
            binding.tilNama.error = getString(R.string.error_required); valid = false
        }
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.error_required); valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_email_invalid); valid = false
        }
        if (noHp.isEmpty()) {
            binding.tilNoHp.error = getString(R.string.error_required); valid = false
        } else if (!phoneRegex.matches(noHp)) {
            binding.tilNoHp.error = getString(R.string.error_phone_invalid); valid = false
        }
        // Sesuai desain: minimal 8 karakter, kombinasi huruf dan angka.
        if (password.length < 8 || password.none { it.isLetter() } || password.none { it.isDigit() }) {
            binding.tilPassword.error = getString(R.string.error_password_rule); valid = false
        }

        if (valid) vm.register(nama, email, noHp, password)
    }

    private fun render(state: UiState) {
        val loading = state is UiState.Loading
        binding.progress.isVisible = loading
        binding.btnRegister.isEnabled = !loading

        when (state) {
            is UiState.Success -> {
                vm.consume()
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
            is UiState.Error -> {
                Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
                vm.consume()
            }
            else -> Unit
        }
    }
}
