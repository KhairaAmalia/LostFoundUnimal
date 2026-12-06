package com.example.lostfoundunimal.ui.main

import android.Manifest
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.AuthRepository
import com.example.lostfoundunimal.data.repository.UserRepository
import com.example.lostfoundunimal.databinding.DialogEditProfileBinding
import com.example.lostfoundunimal.databinding.FragmentProfileBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.example.lostfoundunimal.model.User
import com.example.lostfoundunimal.ui.auth.LoginActivity
import com.example.lostfoundunimal.ui.detail.DetailActivity
import com.example.lostfoundunimal.ui.util.DateFormats
import com.example.lostfoundunimal.ui.util.ImageUtils
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.bindAvatar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import java.io.File
import com.example.lostfoundunimal.ui.util.ThemePrefs

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val vm: FeedViewModel by activityViewModels()

    private lateinit var mineAdapter: ItemAdapter
    private lateinit var claimedAdapter: ItemAdapter

    private var currentUser = User()
    private var photoUri: Uri? = null

    // Galeri tidak butuh izin. Kamera butuh izin CAMERA karena sudah dideklarasikan di Manifest.
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processPhoto(it) }
    }
    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photoUri?.let { processPhoto(it) }
    }
    private val askCamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else toast(R.string.profile_camera_denied)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.applyInsetsPadding(top = true)

        val open: (Item) -> Unit = { startActivity(DetailActivity.intent(requireContext(), it.id)) }
        mineAdapter = ItemAdapter(open)
        claimedAdapter = ItemAdapter(open)
        binding.rvMine.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMine.adapter = mineAdapter
        binding.rvMine.isNestedScrollingEnabled = false
        binding.rvClaimed.layoutManager = LinearLayoutManager(requireContext())
        binding.rvClaimed.adapter = claimedAdapter
        binding.rvClaimed.isNestedScrollingEnabled = false

        binding.tvEmail.text = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
        loadProfile()

        vm.all.observe(viewLifecycleOwner) { refresh(it) }

        binding.avatarContainer.setOnClickListener { showPhotoOptions() }
        binding.btnEditProfile.setOnClickListener { showEditDialog() }

        updateThemeLabel()
        binding.cardTheme.setOnClickListener { showThemeDialog() }

        binding.btnLogout.setOnClickListener {
            AuthRepository().logout()
            startActivity(
                Intent(requireContext(), LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            requireActivity().finish()
        }
    }

    private fun loadProfile() {
        UserRepository().getProfile { result ->
            val b = _binding ?: return@getProfile  // fragment sudah ditutup
            result.onSuccess {
                currentUser = it
                b.tvNama.text = it.nama
                b.tvNoHp.text = it.noHp.ifEmpty { getString(R.string.profile_hp_empty) }
                b.tvSince.text = getString(R.string.member_since, DateFormats.monthYear(it.createdAt))
                bindAvatar(b.ivAvatar, b.tvAvatar, it)
            }
        }
    }

    // ---------- Edit nama & nomor HP ----------

    private fun showEditDialog() {
        val form = DialogEditProfileBinding.inflate(layoutInflater)
        form.etNama.setText(currentUser.nama)
        form.etNoHp.setText(currentUser.noHp)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_edit_title)
            .setView(form.root)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.profile_save, null) // diganti di bawah agar tidak menutup saat tidak valid
            .create()

        dialog.setOnShowListener {
            val save = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
            save.setOnClickListener {
                val nama = form.etNama.text.toString().trim()
                val hp = form.etNoHp.text.toString().trim()

                val namaOk = nama.length >= 3
                val hpOk = hp.matches(Regex("^\\+?\\d{10,13}$"))
                form.tilNama.error = if (namaOk) null else getString(R.string.profile_err_nama)
                form.tilNoHp.error = if (hpOk) null else getString(R.string.profile_err_hp)
                if (!namaOk || !hpOk) return@setOnClickListener

                save.isEnabled = false
                UserRepository().updateProfile(nama, hp) { result ->
                    save.isEnabled = true
                    if (_binding == null) return@updateProfile
                    result.onSuccess {
                        dialog.dismiss()
                        toast(R.string.profile_saved)
                        loadProfile()
                    }.onFailure { toast(R.string.profile_failed) }
                }
            }
        }
        dialog.show()
    }

    // ---------- Foto profil ----------

    private fun showPhotoOptions() {
        val options = mutableListOf(
            getString(R.string.profile_photo_camera),
            getString(R.string.profile_photo_gallery)
        )
        if (currentUser.foto.isNotEmpty()) options += getString(R.string.profile_photo_remove)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_photo_title)
            .setItems(options.toTypedArray()) { _, which ->
                when (which) {
                    0 -> openCamera()
                    1 -> pickImage.launch("image/*")
                    else -> savePhoto("")
                }
            }
            .show()
    }

    private fun openCamera() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else askCamera.launch(Manifest.permission.CAMERA)
    }

    private fun launchCamera() {
        val ctx = requireContext()
        val dir = File(ctx.cacheDir, "photos").apply { mkdirs() }
        val file = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        photoUri = uri
        takePicture.launch(uri)
    }

    // Decode + kecilkan di thread terpisah supaya UI tidak tersendat.
    private fun processPhoto(uri: Uri) {
        val appContext = requireContext().applicationContext
        Thread {
            val bmp = ImageUtils.bitmapFromUri(appContext, uri, AVATAR_SIDE)
            val data = bmp?.let { ImageUtils.toBase64(it) }
            activity?.runOnUiThread {
                if (_binding != null) {
                    if (data == null) toast(R.string.profile_failed) else savePhoto(data)
                }
            }
        }.start()
    }

    private fun savePhoto(base64: String) {
        UserRepository().updateFoto(base64) { result ->
            if (_binding == null) return@updateFoto
            result.onSuccess {
                toast(R.string.profile_photo_saved)
                loadProfile()
            }.onFailure { toast(R.string.profile_failed) }
        }
    }

    private fun toast(@StringRes res: Int) {
        context?.let { Toast.makeText(it, res, Toast.LENGTH_SHORT).show() }
    }

    private fun themeName(mode: Int) = getString(
        when (mode) {
            ThemePrefs.DARK -> R.string.theme_dark
            ThemePrefs.SYSTEM -> R.string.theme_system
            else -> R.string.theme_light
        }
    )

    private fun updateThemeLabel() {
        binding.tvThemeValue.text = themeName(ThemePrefs.get(requireContext()))
    }

    private fun showThemeDialog() {
        val modes = intArrayOf(ThemePrefs.LIGHT, ThemePrefs.DARK, ThemePrefs.SYSTEM)
        val names = modes.map { themeName(it) }.toTypedArray()
        val current = modes.indexOf(ThemePrefs.get(requireContext())).coerceAtLeast(0)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.theme_label)
            .setSingleChoiceItems(names, current) { dialog, which ->
                dialog.dismiss()
                ThemePrefs.set(requireContext(), modes[which]) // layar dibuat ulang otomatis
            }
            .show()
    }

    private fun refresh(all: List<Item>) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        val mine = all.filter { it.userId == uid }
        val claimed = all.filter { it.diklaimOleh == uid && it.userId != uid }

        binding.tvStatReports.text = mine.size.toString()
        binding.tvStatActive.text = mine.count { it.status != Status.SELESAI }.toString()
        binding.tvStatReturned.text = mine.count { it.status == Status.SELESAI }.toString()

        binding.tvMineCount.text = getString(R.string.count_laporan, mine.size)
        mineAdapter.submitItems(mine)
        binding.rvMine.isVisible = mine.isNotEmpty()
        binding.tvMineEmpty.isVisible = mine.isEmpty()

        // Bagian "Klaim saya" hanya muncul kalau pengguna pernah mengklaim barang.
        binding.groupClaimed.isVisible = claimed.isNotEmpty()
        claimedAdapter.submitItems(claimed)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val AVATAR_SIDE = 400
    }
}