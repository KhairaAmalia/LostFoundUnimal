package com.example.lostfoundunimal.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.AuthRepository
import com.example.lostfoundunimal.data.repository.UserRepository
import com.example.lostfoundunimal.databinding.FragmentProfileBinding
import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.example.lostfoundunimal.ui.auth.LoginActivity
import com.example.lostfoundunimal.ui.detail.DetailActivity
import com.example.lostfoundunimal.ui.util.DateFormats
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.initials
import com.google.firebase.auth.FirebaseAuth

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val vm: FeedViewModel by activityViewModels()

    private lateinit var mineAdapter: ItemAdapter
    private lateinit var claimedAdapter: ItemAdapter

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
                b.tvNama.text = it.nama
                b.tvAvatar.text = initials(it.nama)
                b.tvNoHp.text = it.noHp
                b.tvSince.text = getString(R.string.member_since, DateFormats.monthYear(it.createdAt))
            }
        }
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
}
