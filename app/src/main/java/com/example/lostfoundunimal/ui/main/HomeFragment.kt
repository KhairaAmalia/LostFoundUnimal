package com.example.lostfoundunimal.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.example.lostfoundunimal.R
import com.example.lostfoundunimal.data.repository.UserRepository
import com.example.lostfoundunimal.databinding.FragmentHomeBinding
import com.example.lostfoundunimal.model.Kategori
import com.example.lostfoundunimal.model.Tipe
import com.example.lostfoundunimal.ui.detail.DetailActivity
import com.example.lostfoundunimal.ui.util.applyInsetsPadding
import com.example.lostfoundunimal.ui.util.initials
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val vm: FeedViewModel by activityViewModels()
    private lateinit var adapter: ItemAdapter

    private lateinit var segments: Map<MaterialButton, String?>
    private val kategoriChips = mutableListOf<Chip>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.applyInsetsPadding(top = true)

        // Dua laporan teratas tampil sebagai kartu grid (1 kolom), sisanya baris penuh (2 kolom).
        adapter = ItemAdapter { item ->
            startActivity(DetailActivity.intent(requireContext(), item.id))
        }
        val layoutManager = GridLayoutManager(requireContext(), 2)
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int =
                if (adapter.currentList.getOrNull(position)?.featured == true) 1 else 2
        }
        binding.rvItems.layoutManager = layoutManager
        binding.rvItems.adapter = adapter

        setupSearch()
        setupSegments()
        setupKategoriChips()

        binding.btnResetFilter.setOnClickListener {
            vm.reset()
            syncFiltersFromViewModel()
        }
        binding.btnRetry.setOnClickListener { vm.start() }

        loadAvatar()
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

    // Kontrol segmen Semua / Hilang / Ditemukan (satu terpilih = kuning).
    private fun setupSegments() {
        segments = mapOf(
            binding.btnSemua to null,
            binding.btnHilang to Tipe.HILANG,
            binding.btnDitemukan to Tipe.DITEMUKAN
        )
        segments.forEach { (button, tipe) ->
            button.setOnClickListener {
                markSegment(tipe)
                vm.setTipe(tipe)
            }
        }
        markSegment(vm.tipe)
    }

    private fun markSegment(selected: String?) {
        segments.forEach { (button, tipe) -> button.isChecked = tipe == selected }
    }

    private fun setupKategoriChips() {
        val group = binding.chipGroupKategori
        group.removeAllViews()
        kategoriChips.clear()

        fun addChip(label: String, value: String?) {
            val chip = layoutInflater.inflate(R.layout.item_chip_filter, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = label
            chip.tag = value
            chip.isChecked = vm.kategori == value
            group.addView(chip)
            kategoriChips.add(chip)
        }

        addChip(getString(R.string.filter_semua), null)
        Kategori.semua.forEach { addChip(it, it) }

        group.setOnCheckedStateChangeListener { g, ids ->
            val chip = ids.firstOrNull()?.let { g.findViewById<Chip>(it) }
            vm.setKategori(chip?.tag as? String)
        }
    }

    private fun syncFiltersFromViewModel() {
        binding.searchView.setQuery(vm.query, false)
        markSegment(vm.tipe)
        kategoriChips.firstOrNull { it.tag == vm.kategori }?.let { binding.chipGroupKategori.check(it.id) }
    }

    private fun loadAvatar() {
        UserRepository().getProfile { result ->
            val b = _binding ?: return@getProfile  // fragment sudah ditutup
            result.onSuccess { b.tvAvatar.text = initials(it.nama) }
        }
    }

    private fun render(state: FeedState) {
        binding.progress.isVisible = state is FeedState.Loading
        binding.rvItems.isVisible = state is FeedState.Data
        binding.stateGroup.isVisible =
            state is FeedState.Empty || state is FeedState.NoResult || state is FeedState.Error
        binding.btnRetry.isVisible = state is FeedState.Error

        when (state) {
            is FeedState.Data -> {
                adapter.submitItems(state.items, if (state.items.size >= 2) 2 else 0)
                binding.tvCount.text = getString(R.string.count_barang, state.items.size)
            }
            is FeedState.Empty -> {
                binding.tvState.setText(R.string.state_empty)
                binding.tvCount.text = getString(R.string.count_barang, 0)
            }
            is FeedState.NoResult -> {
                binding.tvState.setText(R.string.state_no_result)
                binding.tvCount.text = getString(R.string.count_barang, 0)
            }
            is FeedState.Error -> binding.tvState.setText(R.string.state_error)
            else -> Unit
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
