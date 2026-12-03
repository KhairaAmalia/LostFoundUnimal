package com.example.lostfoundunimal.ui.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.ActivityDetailBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.auth.UiState
import com.example.lostfoundunimal.ui.main.ItemAdapter
import com.example.lostfoundunimal.ui.main.ItemViewModel
import com.example.lostfoundunimal.ui.main.MainActivity
import com.example.lostfoundunimal.ui.util.DateFormats
import com.example.lostfoundunimal.ui.util.ImageUtils
import com.example.lostfoundunimal.ui.util.applyInsetsMargin
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.initials
import com.example.lostfoundunimal.ui.util.normalizeWaNumber
import com.example.lostfoundunimal.ui.util.setupEdgeToEdge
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
        setupEdgeToEdge(darkHeader = true)

        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.topRow.applyInsetsMargin(top = true)
        binding.sheet.applyInsetsPadding(bottom = true)

        val id = intent.getStringExtra(EXTRA_ID)
        if (id == null) {
            finish()
            return
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.ivFoto.setOnClickListener { showFullPhoto() }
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
        binding.btnEdit.setOnClickListener {
            current?.let { startActivity(MainActivity.editIntent(this, it.id)) }
        }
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

        // Label tipe (navy = ditemukan, crimson = hilang) + status
        binding.tvTag.text = ItemAdapter.tipeLabel(this, item)
        ViewCompat.setBackgroundTintList(
            binding.tvTag, ColorStateList.valueOf(ItemAdapter.tagColor(this, item))
        )
        binding.tvStatus.setText(
            when (item.status) {
                Status.DIKLAIM -> R.string.status_diklaim
                Status.SELESAI -> R.string.status_returned
                else -> R.string.status_aktif
            }
        )
        binding.tvMeta.text = getString(R.string.detail_meta, item.kategori, item.id.take(4).uppercase())

        binding.tvNama.text = item.nama

        binding.tvLokasi.text = item.lokasi
        binding.tvLokasiSub.text =
            if (item.lokasiPenyimpanan.isNotBlank()) getString(R.string.detail_penyimpanan, item.lokasiPenyimpanan)
            else getString(if (isLost) R.string.label_lokasi_hilang_plain else R.string.label_lokasi_ditemukan_plain)
        binding.tvTanggal.text = DateFormats.dateTime(item.tanggal)
        binding.tvDeskripsi.text = item.deskripsi

        val isOwner = item.userId == uid
        binding.tvAvatar.text = initials(item.namaPelapor)
        binding.tvPelapor.text = item.namaPelapor
        binding.tvPelaporRole.setText(if (isOwner) R.string.detail_pelapor_you else R.string.detail_pelapor)

        binding.btnWhatsapp.isVisible = !isOwner && item.kontak.isNotBlank()
        binding.btnKlaim.isVisible = !isOwner && item.status == Status.AKTIF
        binding.btnKlaim.setText(if (isLost) R.string.btn_klaim_temukan else R.string.btn_klaim_milik)
        binding.tvKlaimInfo.isVisible = !isOwner && item.status == Status.DIKLAIM
        binding.groupOwner.isVisible = isOwner
        binding.btnSelesai.isVisible = isOwner && item.status != Status.SELESAI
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
        val dialog = MaterialAlertDialogBuilder(this)
            .setIcon(R.drawable.ic_delete)
            .setTitle(R.string.dialog_hapus_title)
            .setMessage(R.string.dialog_hapus_message)
            .setPositiveButton(R.string.dialog_hapus_confirm) { _, _ ->
                deleting = true
                vm.delete(item.id)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
        // Tombol hapus berwarna crimson supaya jelas ini aksi berbahaya.
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
            .setTextColor(ContextCompat.getColor(this, R.color.ketemu_crimson))
    }

    private fun showFullPhoto() {
        val item = current ?: return
        val bmp = ImageUtils.fromBase64(item.id, item.fotoBase64) ?: return
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val view = ImageView(this).apply {
            setImageBitmap(bmp)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(android.graphics.Color.BLACK)
            contentDescription = getString(R.string.cd_foto_barang)
            setOnClickListener { dialog.dismiss() }
        }
        dialog.setContentView(view)
        dialog.show()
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
