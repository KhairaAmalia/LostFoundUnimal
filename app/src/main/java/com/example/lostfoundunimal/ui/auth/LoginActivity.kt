package com.example.lostfoundunimal.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.ActivityLoginBinding
import com.example.lostfoundunimal.ui.main.MainActivity
import com.example.lostfoundunimal.ui.util.applyInsetsMargin
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val vm: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge(darkHeader = true)

        // Sesi tersimpan: kalau sudah login, langsung ke Beranda.
        if (FirebaseAuth.getInstance().currentUser != null) {
            goToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.logoCard.applyInsetsMargin(top = true)
        binding.card.applyInsetsPadding(bottom = true)

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }
        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        vm.state.observe(this) { render(it) }
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.bannerError.isVisible = false

        var valid = true
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.error_required); valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_email_invalid); valid = false
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_required); valid = false
        }
        if (valid) vm.login(email, password)
    }

    private fun render(state: UiState) {
        val loading = state is UiState.Loading
        binding.progress.isVisible = loading
        binding.btnLogin.isEnabled = !loading

        when (state) {
            is UiState.Success -> {
                vm.consume()
                goToMain()
            }
            is UiState.Error -> {
                binding.tvBannerText.setText(state.messageRes)
                binding.bannerError.isVisible = true
                vm.consume()
            }
            else -> Unit
        }
    }

    private fun goToMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
