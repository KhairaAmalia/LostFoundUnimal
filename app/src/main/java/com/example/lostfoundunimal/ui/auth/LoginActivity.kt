package com.example.lostfoundunimal.ui.auth

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.AuthRepository
import com.example.lostfoundunimal.databinding.ActivityLoginBinding
import com.example.lostfoundunimal.databinding.DialogForgotPasswordBinding
import com.example.lostfoundunimal.ui.main.MainActivity
import com.example.lostfoundunimal.ui.util.applyInsetsMargin
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.setupEdgeToEdge
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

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
        binding.tvForgot.setOnClickListener { showForgotDialog() }
        binding.btnGoogle.setOnClickListener { signInWithGoogle() }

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

    // ---------- Lupa sandi ----------

    private fun showForgotDialog() {
        val form = DialogForgotPasswordBinding.inflate(layoutInflater)
        form.etResetEmail.setText(binding.etEmail.text.toString().trim())

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.forgot_title)
            .setMessage(R.string.forgot_message)
            .setView(form.root)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.forgot_send, null) // diganti di bawah agar tidak menutup saat tidak valid
            .create()

        dialog.setOnShowListener {
            val send = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
            send.setOnClickListener {
                val email = form.etResetEmail.text.toString().trim()
                when {
                    email.isEmpty() -> {
                        form.tilResetEmail.error = getString(R.string.error_required)
                        return@setOnClickListener
                    }
                    !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                        form.tilResetEmail.error = getString(R.string.error_email_invalid)
                        return@setOnClickListener
                    }
                }
                form.tilResetEmail.error = null
                send.isEnabled = false
                AuthRepository().resetPassword(email) { result ->
                    send.isEnabled = true
                    if (isDestroyed) return@resetPassword
                    result.onSuccess {
                        dialog.dismiss()
                        Snackbar.make(binding.root, R.string.forgot_sent, Snackbar.LENGTH_LONG).show()
                    }.onFailure {
                        form.tilResetEmail.error = getString(R.string.forgot_failed)
                    }
                }
            }
        }
        dialog.show()
    }

    // ---------- Masuk dengan Google ----------

    private fun signInWithGoogle() {
        setBusy(true)
        binding.bannerError.isVisible = false

        val option = GetSignInWithGoogleOption.Builder(getString(R.string.default_web_client_id)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()

        lifecycleScope.launch {
            try {
                val result = CredentialManager.create(this@LoginActivity)
                    .getCredential(this@LoginActivity, request)
                val cred = result.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    AuthRepository().loginWithGoogle(token) { r ->
                        if (isDestroyed) return@loginWithGoogle
                        setBusy(false)
                        r.onSuccess { goToMain() }
                            .onFailure { showBanner(R.string.error_google_failed) }
                    }
                } else {
                    setBusy(false)
                    showBanner(R.string.error_google_failed)
                }
            } catch (e: GetCredentialCancellationException) {
                setBusy(false) // pengguna menutup pemilih akun, tidak perlu pesan error
            } catch (e: GetCredentialException) {
                setBusy(false)
                showBanner(R.string.error_google_failed)
            } catch (e: GoogleIdTokenParsingException) {
                setBusy(false)
                showBanner(R.string.error_google_failed)
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        binding.progress.isVisible = busy
        binding.btnLogin.isEnabled = !busy
        binding.btnGoogle.isEnabled = !busy
    }

    private fun showBanner(@StringRes res: Int) {
        binding.tvBannerText.setText(res)
        binding.bannerError.isVisible = true
    }

    private fun render(state: UiState) {
        val loading = state is UiState.Loading
        binding.progress.isVisible = loading
        binding.btnLogin.isEnabled = !loading
        binding.btnGoogle.isEnabled = !loading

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