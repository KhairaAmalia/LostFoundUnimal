package com.example.lostfoundunimal.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.ActivityMainBinding
import com.example.lostfoundunimal.ui.auth.LoginActivity
import com.example.lostfoundunimal.ui.form.FormFragment
import com.example.lostfoundunimal.ui.form.FormHost
import com.example.lostfoundunimal.ui.util.applyInsetsMargin
import com.example.lostfoundunimal.ui.util.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth

// Tiga tab: Beranda, Lapor (form), Profil. Navigasi bawah melayang sesuai desain.
class MainActivity : AppCompatActivity(), FormHost {

    private lateinit var binding: ActivityMainBinding
    private var currentTab = R.id.navHome

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge(darkHeader = true)

        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.navCard.applyInsetsMargin(bottom = true)

        // Dibuka dari tombol Edit di Detail: langsung tampilkan form edit dengan tab Lapor aktif.
        val editId = intent.getStringExtra(EXTRA_EDIT_ID)

        binding.navHome.setOnClickListener { selectTab(R.id.navHome) }
        binding.navForm.setOnClickListener { selectTab(R.id.navForm) }
        binding.navProfile.setOnClickListener { selectTab(R.id.navProfile) }

        if (savedInstanceState == null) {
            if (editId != null) {
                setSelectedTab(R.id.navForm)
                show(FormFragment.newInstance(editId))
            } else {
                selectTab(R.id.navHome)
            }
        } else {
            // Fragment dipulihkan sistem; cukup pulihkan tampilan tab yang aktif.
            setSelectedTab(savedInstanceState.getInt(STATE_TAB, R.id.navHome))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_TAB, currentTab)
    }

    private fun setSelectedTab(id: Int) {
        currentTab = id
        binding.navHome.isSelected = id == R.id.navHome
        binding.navForm.isSelected = id == R.id.navForm
        binding.navProfile.isSelected = id == R.id.navProfile
    }

    private fun selectTab(id: Int) {
        if (id == currentTab && supportFragmentManager.findFragmentById(R.id.fragmentContainer) != null) return
        setSelectedTab(id)
        show(
            when (id) {
                R.id.navHome -> HomeFragment()
                R.id.navForm -> FormFragment.newInstance(null)
                else -> ProfileFragment()
            }
        )
    }

    // Dipanggil FormFragment setelah laporan tersimpan.
    override fun onFormSaved(edited: Boolean) {
        if (edited) {
            finish()   // kembali ke halaman Detail
        } else {
            selectTab(R.id.navHome)
        }
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    companion object {
        private const val EXTRA_EDIT_ID = "edit_id"
        private const val STATE_TAB = "state_tab"

        fun editIntent(context: Context, itemId: String): Intent =
            Intent(context, MainActivity::class.java).putExtra(EXTRA_EDIT_ID, itemId)
    }
}