package com.example.lostfoundunimal.ui.form

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ImageView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.UserRepository
import com.example.lostfoundunimal.databinding.ActivityFormBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Kategori
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.auth.UiState
import com.example.lostfoundunimal.ui.main.ItemViewModel
import com.example.lostfoundunimal.ui.util.DateFormats
import com.example.lostfoundunimal.ui.util.ImageUtils
import com.example.lostfoundunimal.ui.util.applySystemBarsPadding
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import java.util.Date

// Satu layar untuk Tambah dan Edit laporan (mode edit jika ada EXTRA_ID).
class FormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormBinding
    private val vm: ItemViewModel by viewModels()
    private var editId: String? = null
    private var profileNama = ""

    private val phoneRegex = Regex("^(\\+62|62|0)8[0-9]{8,11}$")

    // Galeri: Photo Picker bawaan Android, tidak butuh izin.
    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onBitmapReady(ImageUtils.bitmapFromUri(this, uri))
        }

    // Kamera: hasilnya thumbnail (cukup, karena foto toh dikecilkan).
    private val takePhoto =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
            if (bmp != null) onBitmapReady(ImageUtils.scaleDown(bmp))
        }

    // Izin kamera diminta saat runtime. Kalau ditolak, aplikasi tetap jalan (pakai galeri).
    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) takePhoto.launch(null)
            else Snackbar.make(binding.root, R.string.error_camera_denied, Snackbar.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        editId = intent.getStringExtra(EXTRA_ID)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.setTitle(if (editId == null) R.string.form_title_new else R.string.form_title_edit)

        binding.actKategori.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, Kategori.semua)
        )

        binding.toggleTipe.addOnButtonCheckedListener { _, _, isChecked ->
            if (isChecked) updateTipeUi()
        }
        if (savedInstanceState == null) binding.toggleTipe.check(R.id.btnHilang)
        updateTipeUi()

        binding.etTanggal.setOnClickListener { showDatePicker() }
        binding.etTanggal.setText(DateFormats.format(vm.tanggalMillis))

        showPhoto(vm.photoBase64)
        binding.btnKamera.setOnClickListener { openCamera() }
        binding.btnGaleri.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnSimpan.setOnClickListener { save() }

        // Profil dipakai untuk nama pelapor dan mengisi kontak otomatis.
        UserRepository().getProfile { result ->
            result.onSuccess {
                profileNama = it.nama
                if (editId == null && binding.etKontak.text.isNullOrBlank()) {
                    binding.etKontak.setText(it.noHp)
                }
            }
        }

        editId?.let { id ->
            vm.load(id)
            vm.item.observe(this) { item -> if (item != null && !vm.prefilled) prefill(item) }
        }

        vm.state.observe(this) { render(it) }
    }

    private fun prefill(item: Item) {
        vm.prefilled = true
        binding.toggleTipe.check(if (item.tipe == Tipe.DITEMUKAN) R.id.btnDitemukan else R.id.btnHilang)
        binding.etNama.setText(item.nama)
        binding.etDeskripsi.setText(item.deskripsi)
        binding.actKategori.setText(item.kategori, false)
        binding.etLokasi.setText(item.lokasi)
        binding.etKontak.setText(item.kontak)
        binding.etPenyimpanan.setText(item.lokasiPenyimpanan)
        vm.tanggalMillis = item.tanggal.toDate().time
        binding.etTanggal.setText(DateFormats.format(vm.tanggalMillis))
        vm.photoBase64 = item.fotoBase64.ifEmpty { null }
        showPhoto(vm.photoBase64)
        updateTipeUi()
    }

    private fun isDitemukan() = binding.toggleTipe.checkedButtonId == R.id.btnDitemukan

    private fun updateTipeUi() {
        val found = isDitemukan()
        binding.tilLokasi.hint = getString(if (found) R.string.hint_lokasi_ditemukan else R.string.hint_lokasi_hilang)
        binding.tilPenyimpanan.visibility = if (found) View.VISIBLE else View.GONE
    }

    private fun showDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.hint_tanggal)
            .setSelection(vm.tanggalMillis)
            .build()
        picker.addOnPositiveButtonClickListener {
            vm.tanggalMillis = it
            binding.etTanggal.setText(DateFormats.format(it))
        }
        picker.show(supportFragmentManager, "date")
    }

    private fun openCamera() {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) takePhoto.launch(null) else cameraPermission.launch(Manifest.permission.CAMERA)
    }

    private fun onBitmapReady(bmp: Bitmap?) {
        if (bmp == null) {
            Snackbar.make(binding.root, R.string.error_image, Snackbar.LENGTH_LONG).show()
            return
        }
        vm.photoBase64 = ImageUtils.toBase64(bmp)
        showPhoto(vm.photoBase64)
    }

    private fun showPhoto(base64: String?) {
        val bmp = base64?.let { ImageUtils.fromBase64("form", it) }
        if (bmp != null) {
            binding.ivPreview.scaleType = ImageView.ScaleType.CENTER_CROP
            binding.ivPreview.setImageBitmap(bmp)
        } else {
            binding.ivPreview.scaleType = ImageView.ScaleType.CENTER
            binding.ivPreview.setImageResource(R.drawable.ic_image)
        }
    }

    private fun save() {
        val nama = binding.etNama.text.toString().trim()
        val deskripsi = binding.etDeskripsi.text.toString().trim()
        val kategori = binding.actKategori.text.toString().trim()
        val lokasi = binding.etLokasi.text.toString().trim()
        val kontak = binding.etKontak.text.toString().trim()
        val penyimpanan = binding.etPenyimpanan.text.toString().trim()
        val found = isDitemukan()

        listOf(
            binding.tilNama, binding.tilDeskripsi, binding.tilKategori,
            binding.tilLokasi, binding.tilKontak, binding.tilPenyimpanan
        ).forEach { it.error = null }

        var valid = true
        if (nama.isEmpty()) { binding.tilNama.error = getString(R.string.error_required); valid = false }
        if (deskripsi.isEmpty()) { binding.tilDeskripsi.error = getString(R.string.error_required); valid = false }
        if (kategori !in Kategori.semua) { binding.tilKategori.error = getString(R.string.error_kategori); valid = false }
        if (lokasi.isEmpty()) { binding.tilLokasi.error = getString(R.string.error_required); valid = false }
        if (kontak.isEmpty()) {
            binding.tilKontak.error = getString(R.string.error_required); valid = false
        } else if (!phoneRegex.matches(kontak)) {
            binding.tilKontak.error = getString(R.string.error_phone_invalid); valid = false
        }
        if (found && penyimpanan.isEmpty()) {
            binding.tilPenyimpanan.error = getString(R.string.error_required); valid = false
        }
        if (!valid) return

        val tipe = if (found) Tipe.DITEMUKAN else Tipe.HILANG
        val tanggal = Timestamp(Date(vm.tanggalMillis))
        val foto = vm.photoBase64.orEmpty()
        val storage = if (found) penyimpanan else ""
        val id = editId

        if (id == null) {
            val user = FirebaseAuth.getInstance().currentUser ?: return
            vm.add(
                Item(
                    nama = nama, deskripsi = deskripsi, kategori = kategori, lokasi = lokasi,
                    tanggal = tanggal, tipe = tipe, fotoBase64 = foto, kontak = kontak,
                    lokasiPenyimpanan = storage, userId = user.uid,
                    namaPelapor = profileNama.ifBlank { user.email.orEmpty() }
                )
            )
        } else {
            vm.update(
                id,
                mapOf(
                    "nama" to nama, "deskripsi" to deskripsi, "kategori" to kategori,
                    "lokasi" to lokasi, "tanggal" to tanggal, "tipe" to tipe,
                    "fotoBase64" to foto, "kontak" to kontak, "lokasiPenyimpanan" to storage
                )
            )
        }
    }

    private fun render(state: UiState) {
        val loading = state is UiState.Loading
        binding.loading.isVisible = loading
        binding.btnSimpan.isEnabled = !loading

        when (state) {
            is UiState.Success -> {
                vm.consume()
                finish()
            }
            is UiState.Error -> {
                vm.consume()
                Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
            }
            else -> Unit
        }
    }

    companion object {
        private const val EXTRA_ID = "item_id"
        fun intent(context: Context, id: String) =
            Intent(context, FormActivity::class.java).putExtra(EXTRA_ID, id)
    }
}
