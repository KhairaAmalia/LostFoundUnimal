package com.example.lostfoundunimal.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.FragmentHistoryBinding
import com.example.lostfoundunimal.ui.detail.DetailActivity
import com.google.firebase.auth.FirebaseAuth

// Tab "Aktivitas": laporan yang dibuat dan barang yang diklaim.
class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val vm: FeedViewModel by activityViewModels()
    private lateinit var adapter: ItemAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = ItemAdapter { item ->
            startActivity(DetailActivity.intent(requireContext(), item.id))
        }
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter

        binding.chipGroupHistory.setOnCheckedStateChangeListener { _, _ -> refresh() }
        vm.all.observe(viewLifecycleOwner) { refresh() }
    }

    private fun refresh() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        val showMine = binding.chipMine.isChecked
        val list = vm.all.value.orEmpty().filter {
            if (showMine) it.userId == uid else it.diklaimOleh == uid
        }
        adapter.submitList(list)
        binding.rvHistory.isVisible = list.isNotEmpty()
        binding.tvHistoryEmpty.isVisible = list.isEmpty()
        binding.tvHistoryEmpty.setText(
            if (showMine) R.string.history_empty_mine else R.string.history_empty_claimed
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
