package com.example.lostfoundunimal.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.databinding.FragmentHomeBinding
import com.example.lostfoundunimal.model.Kategori
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.detail.DetailActivity
import com.example.lostfoundunimal.ui.form.FormActivity
import com.google.android.material.chip.Chip

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val vm: FeedViewModel by activityViewModels()
    private lateinit var adapter: ItemAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = ItemAdapter { item ->
            startActivity(DetailActivity.intent(requireContext(), item.id))
        }
        binding.rvItems.layoutManager = LinearLayoutManager(requireContext())
        binding.rvItems.adapter = adapter

        setupSearch()
        setupTipeChips()
        setupKategoriChips()

        binding.fabLapor.setOnClickListener {
            startActivity(Intent(requireContext(), FormActivity::class.java))
        }
        binding.btnRetry.setOnClickListener { vm.start() }

        vm.state.observe(viewLifecycleOwner) { render(it) }
    }

    private fun setupSearch() {
        binding.searchView.setQuery(vm.query, false)
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                vm.setQuery(newText.orEmpty())
                return true
            }
        })
    }

    private fun setupTipeChips() {
        binding.chipGroupTipe.check(
            when (vm.tipe) {
                Tipe.HILANG -> R.id.chipHilang
                Tipe.DITEMUKAN -> R.id.chipDitemukan
                else -> R.id.chipSemua
            }
        )
        binding.chipGroupTipe.setOnCheckedStateChangeListener { _, ids ->
            vm.setTipe(
                when (ids.firstOrNull()) {
                    R.id.chipHilang -> Tipe.HILANG
                    R.id.chipDitemukan -> Tipe.DITEMUKAN
                    else -> null
                }
            )
        }
    }

    private fun setupKategoriChips() {
        val group = binding.chipGroupKategori
        group.removeAllViews()

        fun addChip(label: String, value: String?) {
            val chip = layoutInflater.inflate(R.layout.item_chip_filter, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = label
            chip.tag = value
            chip.isChecked = vm.kategori == value
            group.addView(chip)
        }

        addChip(getString(R.string.filter_semua_kategori), null)
        Kategori.semua.forEach { addChip(it, it) }

        group.setOnCheckedStateChangeListener { g, ids ->
            val chip = ids.firstOrNull()?.let { g.findViewById<Chip>(it) }
            vm.setKategori(chip?.tag as? String)
        }
    }

    private fun render(state: FeedState) {
        binding.progress.isVisible = state is FeedState.Loading
        binding.rvItems.isVisible = state is FeedState.Data
        binding.stateGroup.isVisible =
            state is FeedState.Empty || state is FeedState.NoResult || state is FeedState.Error
        binding.btnRetry.isVisible = state is FeedState.Error

        when (state) {
            is FeedState.Data -> adapter.submitList(state.items)
            is FeedState.Empty -> binding.tvState.setText(R.string.state_empty)
            is FeedState.NoResult -> binding.tvState.setText(R.string.state_no_result)
            is FeedState.Error -> binding.tvState.setText(R.string.state_error)
            else -> Unit
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
