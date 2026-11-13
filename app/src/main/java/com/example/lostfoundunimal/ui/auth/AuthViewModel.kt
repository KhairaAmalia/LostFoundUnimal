package com.example.lostfoundunimal.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.AuthRepository
import com.example.lostfoundunimal.model.User
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

sealed class UiState {
    object Idle : UiState()
    object Loading : UiState()
    object Success : UiState()
    data class Error(@StringRes val messageRes: Int) : UiState()
}

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _state = MutableLiveData<UiState>(UiState.Idle)
    val state: LiveData<UiState> = _state

    fun login(email: String, password: String) {
        _state.value = UiState.Loading
        repo.login(email, password) { _state.value = it.toUiState() }
    }

    fun register(nama: String, email: String, noHp: String, password: String) {
        _state.value = UiState.Loading
        repo.register(User(nama = nama, email = email, noHp = noHp), password) {
            _state.value = it.toUiState()
        }
    }

    // Dipanggil setelah Activity selesai menangani Success/Error supaya tidak terpicu ulang saat layar diputar.
    fun consume() {
        _state.value = UiState.Idle
    }

    private fun Result<Unit>.toUiState(): UiState =
        fold(onSuccess = { UiState.Success }, onFailure = { UiState.Error(mapError(it)) })

    private fun mapError(e: Throwable): Int = when (e) {
        is FirebaseNetworkException -> R.string.error_network
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> R.string.error_invalid_credentials
        is FirebaseAuthUserCollisionException -> R.string.error_email_taken
        is FirebaseAuthWeakPasswordException -> R.string.error_weak_password
        else -> R.string.error_generic
    }
}
