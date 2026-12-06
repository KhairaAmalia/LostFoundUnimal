package com.example.lostfoundunimal.ui.main

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.lostfoundunimal.data.repository.ItemRepository
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.google.firebase.firestore.ListenerRegistration

sealed class FeedState {
    object Loading : FeedState()
    object Empty : FeedState()      // belum ada laporan sama sekali
    object NoResult : FeedState()   // ada laporan, tapi tidak cocok dengan pencarian/filter
    object Error : FeedState()      // gagal memuat (jaringan, dll.)
    data class Data(val items: List<Item>) : FeedState()
}

// Dipakai bersama oleh Beranda dan Profil (activityViewModels).
class FeedViewModel(
    private val repo: ItemRepository = ItemRepository()
) : ViewModel() {

    private val _all = MutableLiveData<List<Item>>(emptyList())
    val all: LiveData<List<Item>> = _all

    private val _state = MutableLiveData<FeedState>(FeedState.Loading)
    val state: LiveData<FeedState> = _state

    var query = ""
        private set
    var tipe: String? = null
        private set
    var kategori: String? = null
        private set
    var newestFirst = true
        private set

    private var loaded = false
    private var registration: ListenerRegistration? = null
    private val handler = Handler(Looper.getMainLooper())

    init {
        start()
    }

    fun start() {
        registration?.remove()
        loaded = false
        _state.value = FeedState.Loading

        // Kalau 10 detik belum ada data (misalnya offline), tampilkan error state, bukan layar kosong.
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ if (!loaded) _state.value = FeedState.Error }, 10_000)

        registration = repo.listenAll { result ->
            result
                .onSuccess {
                    loaded = true
                    handler.removeCallbacksAndMessages(null)
                    _all.value = it
                    publish()
                }
                .onFailure {
                    handler.removeCallbacksAndMessages(null)
                    _state.value = FeedState.Error
                }
        }
    }

    fun setQuery(value: String) {
        query = value
        if (loaded) publish()
    }

    fun setTipe(value: String?) {
        tipe = value
        if (loaded) publish()
    }

    fun setKategori(value: String?) {
        kategori = value
        if (loaded) publish()
    }

    fun setNewestFirst(value: Boolean) {
        newestFirst = value
        if (loaded) publish()
    }

    // Tombol filter di kolom pencarian: kembalikan semua pencarian dan filter ke awal.
    fun reset() {
        query = ""
        tipe = null
        kategori = null
        if (loaded) publish()
    }

    private fun publish() {
        // Laporan yang sudah dikembalikan tidak ditampilkan di Beranda (tetap ada di Profil).
        val visible = _all.value.orEmpty().filter { it.status != Status.SELESAI }
        if (visible.isEmpty()) {
            _state.value = FeedState.Empty
            return
        }
        val q = query.trim().lowercase()
        val filtered = visible.filter { item ->
            (tipe == null || item.tipe == tipe) &&
                    (kategori == null || item.kategori == kategori) &&
                    (q.isEmpty() ||
                            item.nama.lowercase().contains(q) ||
                            item.deskripsi.lowercase().contains(q) ||
                            item.lokasi.lowercase().contains(q))
        }
        val sorted = if (newestFirst) filtered.sortedByDescending { it.tanggal }
        else filtered.sortedBy { it.tanggal }
        _state.value = if (sorted.isEmpty()) FeedState.NoResult else FeedState.Data(sorted)
    }

    override fun onCleared() {
        registration?.remove()
        handler.removeCallbacksAndMessages(null)
    }
}
