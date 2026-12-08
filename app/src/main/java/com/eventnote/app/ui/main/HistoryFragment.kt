package com.eventnote.app.ui.main

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.eventnote.app.EventNoteApp
import com.eventnote.app.R
import com.eventnote.app.data.Event
import com.eventnote.app.databinding.FragmentHistoryBinding
import com.eventnote.app.notification.ReminderScheduler
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

class HistoryFragment : Fragment(R.layout.fragment_history) {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val queryFlow = MutableStateFlow("")
    private val statusFlow = MutableStateFlow("")

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHistoryBinding.bind(view)

        val app = requireActivity().application as EventNoteApp
        val adapter = EventAdapter { event ->
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(event.title)
                .setMessage("Pilih aksi untuk jadwal riwayat ini:")
                .setNeutralButton(R.string.action_cancel, null)
                .setNegativeButton("Hapus") { _, _ ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        ReminderScheduler.cancel(requireContext(), event.id)
                        app.repository.delete(event)
                        Toast.makeText(requireContext(), "Jadwal dihapus.", Toast.LENGTH_SHORT).show()
                    }
                }
                .setPositiveButton("Kembalikan") { _, _ ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        app.repository.updateEventStatus(event.id, Event.STATUS_UPCOMING)
                        Toast.makeText(requireContext(), "Jadwal dikembalikan.", Toast.LENGTH_SHORT).show()
                    }
                }
                .show()
        }

        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = adapter

        binding.etSearch.doAfterTextChanged { queryFlow.value = it?.toString().orEmpty() }
        binding.cgFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            statusFlow.value = when (checkedIds.firstOrNull()) {
                R.id.chipCompleted -> Event.STATUS_COMPLETED
                R.id.chipMissed -> Event.STATUS_MISSED
                else -> ""
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.repository.markMissedEvents(app.session.userId)
                combine(queryFlow, statusFlow) { q, s -> q to s }
                    .flatMapLatest { (q, s) ->
                        app.repository.observeHistory(app.session.userId, q, s)
                    }
                    .collect { list ->
                        adapter.submitList(list)
                        binding.tvEmpty.isVisible = list.isEmpty()
                    }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
