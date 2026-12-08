package com.eventnote.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.eventnote.app.R
import com.eventnote.app.databinding.FragmentEventListBinding
import com.eventnote.app.ui.detail.EventDetailActivity
import com.eventnote.app.ui.form.EventFormActivity
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class EventListFragment : Fragment(R.layout.fragment_event_list) {

    private val viewModel: EventListViewModel by viewModels()
    private var _binding: FragmentEventListBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentEventListBinding.bind(view)

        val adapter = EventAdapter { event ->
            startActivity(EventDetailActivity.intent(requireContext(), event.id))
        }
        binding.rvEvents.adapter = adapter
        binding.rvEvents.setHasFixedSize(true)
        binding.rvEvents.setItemViewCacheSize(8)

        setupSearch()
        setupChips()

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(requireContext(), EventFormActivity::class.java))
        }
        binding.btnRetry.setOnClickListener { viewModel.retry() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it, adapter) }
            }
        }
    }

    private fun setupSearch() {
        binding.searchView.setQuery(viewModel.query.value, false)
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.query.value = newText.orEmpty()
                return true
            }
        })
    }

    private fun setupChips() {
        addChip(getString(R.string.filter_all), "")
        resources.getStringArray(R.array.categories).forEach { addChip(it, it) }
        binding.chipGroup.setOnCheckedStateChangeListener { group, ids ->
            val chip = ids.firstOrNull()?.let { group.findViewById<Chip>(it) }
            viewModel.category.value = chip?.tag as? String ?: ""
        }
    }

    private fun addChip(label: String, value: String) {
        val chip = layoutInflater.inflate(R.layout.item_chip_filter, binding.chipGroup, false) as Chip
        chip.id = View.generateViewId()
        chip.text = label
        chip.tag = value
        binding.chipGroup.addView(chip)
        if (viewModel.category.value == value) chip.isChecked = true
    }

    private fun render(state: ListState, adapter: EventAdapter) {
        val success = state as? ListState.Success
        binding.progress.isVisible = state is ListState.Loading
        binding.errorState.isVisible = state is ListState.Error
        binding.rvEvents.isVisible = success != null && success.events.isNotEmpty()
        binding.emptyState.isVisible = success != null && success.events.isEmpty()

        if (success != null) {
            adapter.submitList(success.events)
            if (success.isFiltered) {
                binding.tvEmptyTitle.setText(R.string.empty_search_title)
                binding.tvEmptyMessage.setText(R.string.empty_search_message)
            } else {
                binding.tvEmptyTitle.setText(R.string.empty_events_title)
                binding.tvEmptyMessage.setText(R.string.empty_events_message)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
