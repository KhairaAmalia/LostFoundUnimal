package com.example.lostfoundunimal.ui.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.ActivityDetailBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.auth.UiState
import com.example.lostfoundunimal.ui.form.FormActivity
import com.example.lostfoundunimal.ui.main.ItemViewModel
import com.example.lostfoundunimal.ui.util.DateFormats
import com.example.lostfoundunimal.ui.util.ImageUtils
import com.example.lostfoundunimal.ui.util.applySystemBarsPadding
import com.example.lostfoundunimal.ui.util.normalizeWaNumber
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding
    private val vm: ItemViewModel by viewModels()
    private var current: Item? = null
    private var deleting = false

    private val uid get() = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val id = intent.getStringExtra(EXTRA_ID)
        if (id == null) {
            finish()
            return
        }

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.loading.show()
        vm.load(id)

        vm.item.observe(this) { item ->
            binding.loading.hide()
            if (item == null) {
                if (!deleting) Toast.makeText(this, R.string.detail_deleted, Toast.LENGTH_LONG).show()
                finish()
            } else {
                current = item
                bind(item)
            }
        }
        vm.loadError.observe(this) { failed ->
            if (failed == true) {
                binding.loading.hide()
                binding.content.isVisible = false
                binding.tvError.isVisible = true
            }
        }
        vm.state.observe(this) { render(it) }

        binding.btnKlaim.setOnClickListener { confirmClaim() }
        binding.btnWhatsapp.setOnClickListener { openWhatsApp() }
        binding.btnEdit.setOnClickListener { current?.let { startActivity(FormActivity.intent(this, it.id)) } }
        binding.btnSelesai.setOnClickListener { confirmDone() }
        binding.btnHapus.setOnClickListener { confirmDelete() }
    }

    private fun bind(item: Item) {
        binding.content.isVisible = true
        binding.tvError.isVisible = false

        val bmp = ImageUtils.fromBase64(item.id, item.fotoBase64)
        if (bmp != null) {
            binding.ivFoto.scaleType = ImageView.ScaleType.CENTER_CROP
            binding.ivFoto.setImageBitmap(bmp)
        } else {
            binding.ivFoto.scaleType = ImageView.ScaleType.CENTER
            binding.ivFoto.setImageResource(R.drawable.ic_image)
        }

        val isLost = item.tipe == Tipe.HILANG
        binding.chipTipe.setText(if (isLost) R.string.tipe_hilang else R.string.tipe_ditemukan)
        binding.chipStatus.setText(
            when (item.status) {
                Status.DIKLAIM -> R.string.status_diklaim
                Status.SELESAI -> R.string.status_selesai
                else -> R.string.status_aktif
            }
        )

        binding.tvNama.text = item.nama
        binding.tvPelapor.text = getString(R.string.detail_pelapor, item.namaPelapor)
        binding.tvKategori.text = getString(R.string.detail_kategori, item.kategori)
        binding.tvLokasi.text = getString(
            if (isLost) R.string.detail_lokasi_hilang else R.string.detail_lokasi_ditemukan, item.lokasi
        )
        binding.tvTanggal.text = getString(R.string.detail_tanggal, DateFormats.format(item.tanggal))
        binding.tvPenyimpanan.isVisible = item.lokasiPenyimpanan.isNotBlank()
        binding.tvPenyimpanan.text = getString(R.string.detail_penyimpanan, item.lokasiPenyimpanan)
        binding.tvDeskripsi.text = item.deskripsi

        val isOwner = item.userId == uid
        binding.btnKlaim.isVisible = !isOwner && item.status == Status.AKTIF
        binding.btnKlaim.setText(if (isLost) R.string.btn_klaim_temukan else R.string.btn_klaim_milik)
        binding.btnWhatsapp.isVisible = !isOwner && item.kontak.isNotBlank()
        binding.groupOwner.isVisible = isOwner
        binding.btnSelesai.isVisible = isOwner && item.status != Status.SELESAI
        binding.tvKlaimInfo.isVisible = !isOwner && item.status == Status.DIKLAIM
    }

    private fun render(state: UiState) {
        val loading = state is UiState.Loading
        if (loading) binding.loading.show()
        listOf(binding.btnKlaim, binding.btnWhatsapp, binding.btnEdit, binding.btnSelesai, binding.btnHapus)
            .forEach { it.isEnabled = !loading }

        when (state) {
            is UiState.Success -> {
                vm.consume()
                binding.loading.hide()
                if (deleting) finish()
                else Snackbar.make(binding.root, R.string.action_success, Snackbar.LENGTH_SHORT).show()
            }
            is UiState.Error -> {
                vm.consume()
                binding.loading.hide()
                deleting = false
                Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
            }
            else -> Unit
        }
    }

    private fun confirmClaim() {
        val item = current ?: return
        val isLost = item.tipe == Tipe.HILANG
        MaterialAlertDialogBuilder(this)
            .setTitle(if (isLost) R.string.dialog_klaim_temukan_title else R.string.dialog_klaim_milik_title)
            .setMessage(R.string.dialog_klaim_message)
            .setPositiveButton(R.string.dialog_confirm) { _, _ -> vm.claim(item.id, uid) }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun confirmDone() {
        val item = current ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_selesai_title)
            .setMessage(R.string.dialog_selesai_message)
            .setPositiveButton(R.string.dialog_confirm) { _, _ -> vm.markDone(item.id) }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun confirmDelete() {
        val item = current ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_hapus_title)
            .setMessage(R.string.dialog_hapus_message)
            .setPositiveButton(R.string.btn_hapus) { _, _ ->
                deleting = true
                vm.delete(item.id)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun openWhatsApp() {
        val item = current ?: return
        val text = getString(R.string.wa_message, item.nama)
        val uri = Uri.parse("https://wa.me/${normalizeWaNumber(item.kontak)}?text=${Uri.encode(text)}")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_no_app, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        private const val EXTRA_ID = "item_id"
        fun intent(context: Context, id: String) =
            Intent(context, DetailActivity::class.java).putExtra(EXTRA_ID, id)
    }
}
