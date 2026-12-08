package com.eventnote.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.eventnote.app.EventNoteApp
import com.eventnote.app.R
import com.eventnote.app.data.Event
import com.eventnote.app.databinding.FragmentCalendarBinding
import com.eventnote.app.ui.detail.EventDetailActivity
import kotlinx.coroutines.launch
import java.util.Calendar

class CalendarFragment : Fragment(R.layout.fragment_calendar) {

    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!
    private var allEvents: List<Event> = emptyList()
    private val selectedCal: Calendar = Calendar.getInstance()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCalendarBinding.bind(view)

        val adapter = EventAdapter { event ->
            startActivity(
                Intent(requireContext(), EventDetailActivity::class.java)
                    .putExtra("extra_event_id", event.id)
            )
        }
        binding.rvDayEvents.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDayEvents.adapter = adapter

        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedCal.set(year, month, dayOfMonth)
            filterBySelectedDay(adapter)
        }

        val app = requireActivity().application as EventNoteApp
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.repository.observeAllEvents(app.session.userId).collect { events ->
                    allEvents = events
                    filterBySelectedDay(adapter)
                }
            }
        }
    }

    private fun filterBySelectedDay(adapter: EventAdapter) {
        val targetYear = selectedCal.get(Calendar.YEAR)
        val targetDay = selectedCal.get(Calendar.DAY_OF_YEAR)
        val filtered = allEvents.filter { ev ->
            val c = Calendar.getInstance().apply { timeInMillis = ev.dateTime }
            c.get(Calendar.YEAR) == targetYear && c.get(Calendar.DAY_OF_YEAR) == targetDay
        }
        adapter.submitList(filtered)
        binding.tvEmptyDay.isVisible = filtered.isEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
