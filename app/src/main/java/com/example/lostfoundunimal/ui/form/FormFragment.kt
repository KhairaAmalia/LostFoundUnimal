package com.example.lostfoundunimal.ui.form

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.UserRepository
import com.example.lostfoundunimal.databinding.FragmentFormBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Kategori
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.auth.UiState
import com.example.lostfoundunimal.ui.main.ItemViewModel
import com.example.lostfoundunimal.ui.util.DateFormats
import com.example.lostfoundunimal.ui.util.ImageUtils
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

// Activity yang menampung form harus mengimplementasikan ini (MainActivity).
interface FormHost {
    fun onFormSaved(edited: Boolean)
}

// Tab "Lapor" (buat laporan baru) sekaligus mode edit (jika argumen item_id ada).
class FormFragment : Fragment() {

    private var _binding: FragmentFormBinding? = null
    private val binding get() = _binding!!
    private val vm: ItemViewModel by viewModels()

    private var editId: String? = null
    private var profileNama = ""

    private val phoneRegex = Regex("^(\\+62|62|0)8[0-9]{8,11}$")

    // Galeri: Photo Picker bawaan Android, tidak butuh izin.
    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onBitmapReady(ImageUtils.bitmapFromUri(requireContext(), uri))
        }

    // Kamera: hasilnya thumbnail (cukup, karena foto toh dikecilkan).
    // Kamera: foto resolusi penuh disimpan ke file sementara, lalu dikecilkan oleh ImageUtils.
    private var photoUri: Uri? = null
    private var photoFile: File? = null

    private val takePhoto =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val uri = photoUri
            if (saved && uri != null) {
                onBitmapReady(ImageUtils.bitmapFromUri(requireContext(), uri))
            }
            photoFile?.delete()
            photoFile = null
            photoUri = null
        }

    private fun launchCamera() {
        val ctx = requireContext()
        val dir = File(ctx.cacheDir, "photos").apply { mkdirs() }
        val file = File.createTempFile("capture_", ".jpg", dir)
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        photoFile = file
        photoUri = uri
        takePhoto.launch(uri)
    }
    // Izin kamera diminta saat runtime. Kalau ditolak, aplikasi tetap jalan (pakai galeri).
    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                launchCamera()
            } else {
                _binding?.let {
                    Snackbar.make(it.root, R.string.error_camera_denied, Snackbar.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        editId = arguments?.getString(ARG_ITEM_ID)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.applyInsetsPadding(top = true)

        val editing = editId != null
        binding.tvTitle.setText(if (editing) R.string.form_title_edit else R.string.form_title_new)
        binding.tvSubtitle.setText(if (editing) R.string.form_subtitle_edit else R.string.form_subtitle_new)
        binding.btnSimpan.setText(if (editing) R.string.btn_simpan_edit else R.string.btn_terbitkan)

        binding.actKategori.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, Kategori.semua)
        )

        // Segmen Hilang / Ditemukan
        binding.btnHilang.setOnClickListener { applyTipe(found = false) }
        binding.btnDitemukan.setOnClickListener { applyTipe(found = true) }
        if (savedInstanceState == null) applyTipe(found = false) else applyTipe(binding.btnDitemukan.isChecked)

        binding.etTanggal.setOnClickListener { showDatePicker() }
        binding.etWaktu.setOnClickListener { showTimePicker() }
        showDateTime()

        showPhoto(vm.photoBase64)
        binding.btnKamera.setOnClickListener { openCamera() }
        binding.btnGaleri.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnSimpan.setOnClickListener { save() }

        // Profil dipakai untuk nama pelapor dan mengisi kontak otomatis.
        UserRepository().getProfile { result ->
            val b = _binding ?: return@getProfile  // fragment sudah ditutup
            result.onSuccess {
                profileNama = it.nama
                if (editId == null && b.etKontak.text.isNullOrBlank()) b.etKontak.setText(it.noHp)
            }
        }

        editId?.let { id ->
            vm.load(id)
            vm.item.observe(viewLifecycleOwner) { item -> if (item != null && !vm.prefilled) prefill(item) }
        }

        vm.state.observe(viewLifecycleOwner) { render(it) }
    }

    private fun prefill(item: Item) {
        vm.prefilled = true
        applyTipe(found = item.tipe == Tipe.DITEMUKAN)
        binding.etNama.setText(item.nama)
        binding.actKategori.setText(item.kategori, false)
        binding.etLokasi.setText(item.lokasi)
        binding.etPenyimpanan.setText(item.lokasiPenyimpanan)
        binding.etDeskripsi.setText(item.deskripsi)
        binding.etKontak.setText(item.kontak)
        vm.tanggalMillis = item.tanggal.toDate().time
        showDateTime()
        vm.photoBase64 = item.fotoBase64.ifEmpty { null }
        showPhoto(vm.photoBase64)
    }

    private fun isFound() = binding.btnDitemukan.isChecked

    private fun applyTipe(found: Boolean) {
        binding.btnDitemukan.isChecked = found
        binding.btnHilang.isChecked = !found
        binding.labelLokasi.setText(if (found) R.string.label_lokasi_ditemukan else R.string.label_lokasi_hilang)
        binding.labelTanggal.setText(if (found) R.string.label_tanggal_ditemukan else R.string.label_tanggal_hilang)
        binding.groupPenyimpanan.isVisible = found
    }

    // ---------- Tanggal & waktu ----------

    private fun showDateTime() {
        binding.etTanggal.setText(DateFormats.date(vm.tanggalMillis))
        binding.etWaktu.setText(DateFormats.time(vm.tanggalMillis))
    }

    private fun showDatePicker() {
        val local = Calendar.getInstance().apply { timeInMillis = vm.tanggalMillis }
        // MaterialDatePicker memakai tengah malam UTC untuk tanggal terpilih.
        val utcSelection = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.picker_tanggal_title)
            .setSelection(utcSelection)
            .setCalendarConstraints(
                CalendarConstraints.Builder().setValidator(DateValidatorPointBackward.now()).build()
            )
            .build()
        picker.addOnPositiveButtonClickListener { selection ->
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = selection }
            val cal = Calendar.getInstance().apply {
                timeInMillis = vm.tanggalMillis
                set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
            }
            vm.tanggalMillis = minOf(cal.timeInMillis, System.currentTimeMillis())
            showDateTime()
        }
        picker.show(childFragmentManager, "date")
    }

    private fun showTimePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = vm.tanggalMillis }
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(cal.get(Calendar.HOUR_OF_DAY))
            .setMinute(cal.get(Calendar.MINUTE))
            .setTitleText(R.string.picker_waktu_title)
            .build()
        picker.addOnPositiveButtonClickListener {
            cal.set(Calendar.HOUR_OF_DAY, picker.hour)
            cal.set(Calendar.MINUTE, picker.minute)
            vm.tanggalMillis = minOf(cal.timeInMillis, System.currentTimeMillis())
            showDateTime()
        }
        picker.show(childFragmentManager, "time")
    }

    // ---------- Foto ----------

    private fun openCamera() {
        val granted = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else cameraPermission.launch(Manifest.permission.CAMERA)
    }

    private fun onBitmapReady(bmp: Bitmap?) {
        val b = _binding ?: return
        if (bmp == null) {
            Snackbar.make(b.root, R.string.error_image, Snackbar.LENGTH_LONG).show()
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
            binding.tvFotoHint.setText(R.string.foto_hint_selected)
            binding.tvFotoError.isVisible = false
        } else {
            binding.ivPreview.scaleType = ImageView.ScaleType.CENTER
            binding.ivPreview.setImageResource(R.drawable.ic_image)
            binding.tvFotoHint.setText(R.string.foto_hint_empty)
        }
    }

    // ---------- Simpan ----------

    private fun save() {
        val nama = binding.etNama.text.toString().trim()
        val kategori = binding.actKategori.text.toString().trim()
        val lokasi = binding.etLokasi.text.toString().trim()
        val penyimpanan = binding.etPenyimpanan.text.toString().trim()
        val deskripsi = binding.etDeskripsi.text.toString().trim()
        val kontak = binding.etKontak.text.toString().replace(" ", "").trim()
        val found = isFound()

        listOf(
            binding.tilNama, binding.tilKategori, binding.tilLokasi,
            binding.tilDeskripsi, binding.tilKontak
        ).forEach { it.error = null }
        binding.tvFotoError.isVisible = false

        var valid = true
        if (vm.photoBase64.isNullOrEmpty()) { binding.tvFotoError.isVisible = true; valid = false }
        if (nama.isEmpty()) { binding.tilNama.error = getString(R.string.error_required); valid = false }
        if (kategori !in Kategori.semua) { binding.tilKategori.error = getString(R.string.error_kategori); valid = false }
        if (lokasi.isEmpty()) { binding.tilLokasi.error = getString(R.string.error_required); valid = false }
        if (deskripsi.isEmpty()) { binding.tilDeskripsi.error = getString(R.string.error_required); valid = false }
        if (kontak.isEmpty()) {
            binding.tilKontak.error = getString(R.string.error_required); valid = false
        } else if (!phoneRegex.matches(kontak)) {
            binding.tilKontak.error = getString(R.string.error_phone_invalid); valid = false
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
                val edited = editId != null
                Toast.makeText(
                    requireContext(),
                    if (edited) R.string.form_saved_edit else R.string.form_saved_new,
                    Toast.LENGTH_SHORT
                ).show()
                (activity as? FormHost)?.onFormSaved(edited)
            }
            is UiState.Error -> {
                vm.consume()
                Snackbar.make(binding.root, state.messageRes, Snackbar.LENGTH_LONG).show()
            }
            else -> Unit
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_ITEM_ID = "item_id"

        fun newInstance(itemId: String?): FormFragment = FormFragment().apply {
            arguments = Bundle().apply { putString(ARG_ITEM_ID, itemId) }
        }
    }
}
