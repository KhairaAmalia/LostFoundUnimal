package com.example.lostfoundunimal.ui.main

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.ItemRepository
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.ui.auth.UiState
import com.google.firebase.firestore.ListenerRegistration

// Dipakai DetailActivity dan FormActivity: memuat satu laporan + aksi tambah/ubah/hapus/klaim/selesai.
class ItemViewModel(
    private val repo: ItemRepository = ItemRepository()
) : ViewModel() {

    private val _state = MutableLiveData<UiState>(UiState.Idle)
    val state: LiveData<UiState> = _state

    private val _item = MutableLiveData<Item?>()
    val item: LiveData<Item?> = _item

    private val _loadError = MutableLiveData<Boolean>()
    val loadError: LiveData<Boolean> = _loadError

    // State form yang harus selamat dari rotasi layar.
    var photoBase64: String? = null
    var tanggalMillis: Long = System.currentTimeMillis()
    var prefilled = false

    private var registration: ListenerRegistration? = null
    private val handler = Handler(Looper.getMainLooper())

    fun load(id: String) {
        if (registration != null) return
        registration = repo.listenOne(id) { result ->
            result
                .onSuccess { _item.value = it }
                .onFailure { _loadError.value = true }
        }
    }

    fun add(item: Item) = perform { cb -> repo.add(item, cb) }
    fun update(id: String, fields: Map<String, Any?>) = perform { cb -> repo.update(id, fields, cb) }
    fun delete(id: String) = perform { cb -> repo.delete(id, cb) }
    fun claim(id: String, uid: String) = perform { cb -> repo.claim(id, uid, cb) }
    fun markDone(id: String) = perform { cb -> repo.markDone(id, cb) }

    fun consume() {
        _state.value = UiState.Idle
    }

    // Menjalankan aksi dengan timeout 15 detik supaya tidak loading selamanya saat jaringan bermasalah.
    private fun perform(op: ((Result<Unit>) -> Unit) -> Unit) {
        _state.value = UiState.Loading
        var finished = false
        val timeout = Runnable {
            if (!finished) {
                finished = true
                _state.value = UiState.Error(R.string.error_network)
            }
        }
        handler.postDelayed(timeout, 15_000)
        op { result ->
            if (!finished) {
                finished = true
                handler.removeCallbacks(timeout)
                _state.value = result.fold(
                    onSuccess = { UiState.Success },
                    onFailure = { UiState.Error(R.string.error_generic) }
                )
            }
        }
    }

    override fun onCleared() {
        registration?.remove()
        handler.removeCallbacksAndMessages(null)
    }
}
