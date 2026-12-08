package com.eventnote.app.ui.form

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.eventnote.app.EventNoteApp
import com.eventnote.app.R
import com.eventnote.app.data.Event
import com.eventnote.app.databinding.ActivityEventFormBinding
import com.eventnote.app.util.DateUtils
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Calendar

class EventFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEventFormBinding
    private val viewModel: EventFormViewModel by viewModels()

    private var editId = 0L
    private val selected: Calendar = Calendar.getInstance().apply {
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    private var hasDate = false
    private var hasTime = false
    private var populating = false

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                // Izin ditolak: aplikasi tetap normal, hanya pengingat yang dimatikan.
                binding.switchReminder.isChecked = false
                Snackbar.make(binding.root, R.string.msg_notification_denied, Snackbar.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEventFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editId = intent.getLongExtra(EXTRA_ID, 0L)
        binding.toolbar.setTitle(if (editId == 0L) R.string.form_title_add else R.string.form_title_edit)
        binding.toolbar.setNavigationOnClickListener { finish() }

        if (savedInstanceState != null) {
            selected.timeInMillis = savedInstanceState.getLong(STATE_TIME)
            hasDate = savedInstanceState.getBoolean(STATE_HAS_DATE)
            hasTime = savedInstanceState.getBoolean(STATE_HAS_TIME)
        }
        updateDateTimeFields()

        binding.etTitle.doAfterTextChanged { binding.tilTitle.error = null }
        binding.etLocation.doAfterTextChanged { binding.tilLocation.error = null }
        binding.actCategory.setOnItemClickListener { _, _, _, _ -> binding.tilCategory.error = null }
        binding.etDate.setOnClickListener { pickDate() }
        binding.etTime.setOnClickListener { pickTime() }
        binding.switchReminder.setOnCheckedChangeListener { _, checked ->
            if (checked && !populating && needsNotificationPermission()) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        binding.btnSave.setOnClickListener { attemptSave() }

        if (editId != 0L && savedInstanceState == null) loadExisting()
    }

    override fun onResume() {
        super.onResume()
        // Dipasang ulang agar daftar kategori tidak ter-filter setelah rotasi layar.
        binding.actCategory.setSimpleItems(R.array.categories)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_TIME, selected.timeInMillis)
        outState.putBoolean(STATE_HAS_DATE, hasDate)
        outState.putBoolean(STATE_HAS_TIME, hasTime)
    }

    private fun loadExisting() {
        lifecycleScope.launch {
            val event = viewModel.load(editId)
            if (event == null) {
                Toast.makeText(this@EventFormActivity, R.string.msg_event_not_found, Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            populating = true
            binding.etTitle.setText(event.title)
            binding.actCategory.setText(event.category, false)
            binding.etLocation.setText(event.location)
            binding.etDescription.setText(event.description)
            selected.timeInMillis = event.dateTime
            hasDate = true
            hasTime = true
            binding.switchReminder.isChecked = event.reminder
            when (event.priority) {
                Event.PRIORITY_HIGH -> binding.chipHigh.isChecked = true
                Event.PRIORITY_LOW -> binding.chipLow.isChecked = true
                else -> binding.chipMedium.isChecked = true
            }
            when (event.reminderMinutes) {
                0 -> binding.chipRemindExact.isChecked = true
                30 -> binding.chipRemind30m.isChecked = true
                60 -> binding.chipRemind1h.isChecked = true
                1440 -> binding.chipRemind1d.isChecked = true
                else -> binding.chipRemind15m.isChecked = true
            }
            populating = false
            updateDateTimeFields()
        }
    }

    private fun pickDate() {
        DatePickerDialog(
            this,
            { _, y, m, d ->
                selected.set(y, m, d)
                hasDate = true
                updateDateTimeFields()
            },
            selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun pickTime() {
        TimePickerDialog(
            this,
            { _, h, min ->
                selected.set(Calendar.HOUR_OF_DAY, h)
                selected.set(Calendar.MINUTE, min)
                selected.set(Calendar.SECOND, 0)
                selected.set(Calendar.MILLISECOND, 0)
                hasTime = true
                updateDateTimeFields()
            },
            selected.get(Calendar.HOUR_OF_DAY), selected.get(Calendar.MINUTE), true
        ).show()
    }

    private fun updateDateTimeFields() {
        binding.etDate.setText(if (hasDate) DateUtils.formatDate(selected.timeInMillis) else "")
        binding.etTime.setText(if (hasTime) DateUtils.formatTime(selected.timeInMillis) else "")
        if (hasDate) binding.tilDate.error = null
        if (hasTime) binding.tilTime.error = null
    }

    private fun needsNotificationPermission() =
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    private fun attemptSave() {
        val title = binding.etTitle.text?.toString().orEmpty().trim()
        val category = binding.actCategory.text?.toString().orEmpty().trim()
        val location = binding.etLocation.text?.toString().orEmpty().trim()
        val description = binding.etDescription.text?.toString().orEmpty().trim()
        val reminder = binding.switchReminder.isChecked
        var valid = true

        if (title.isEmpty()) {
            binding.tilTitle.error = getString(R.string.error_title_required); valid = false
        } else if (title.length < 3) {
            binding.tilTitle.error = getString(R.string.error_title_short); valid = false
        }
        if (category.isEmpty()) {
            binding.tilCategory.error = getString(R.string.error_category_required); valid = false
        }
        if (location.isEmpty()) {
            binding.tilLocation.error = getString(R.string.error_location_required); valid = false
        }
        if (!hasDate) {
            binding.tilDate.error = getString(R.string.error_date_required); valid = false
        }
        if (!hasTime) {
            binding.tilTime.error = getString(R.string.error_time_required); valid = false
        }
        if (valid && reminder && selected.timeInMillis <= System.currentTimeMillis()) {
            binding.tilDate.error = getString(R.string.error_reminder_past); valid = false
        }
        if (!valid) return

        setSaving(true)
        val priority = when (binding.cgPriority.checkedChipId) {
            R.id.chipHigh -> Event.PRIORITY_HIGH
            R.id.chipLow -> Event.PRIORITY_LOW
            else -> Event.PRIORITY_MEDIUM
        }
        val reminderMinutes = when (binding.cgReminderLead.checkedChipId) {
            R.id.chipRemindExact -> 0
            R.id.chipRemind30m -> 30
            R.id.chipRemind1h -> 60
            R.id.chipRemind1d -> 1440
            else -> 15
        }
        val event = Event(
            id = editId,
            userId = (application as EventNoteApp).session.userId,
            title = title,
            description = description,
            category = category,
            location = location,
            dateTime = selected.timeInMillis,
            reminder = reminder,
            priority = priority,
            status = Event.STATUS_UPCOMING,
            reminderMinutes = reminderMinutes
        )
        viewModel.save(event) { ok ->
            if (ok) {
                Toast.makeText(this, R.string.msg_saved, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                setSaving(false)
                Snackbar.make(binding.root, R.string.msg_save_failed, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun setSaving(saving: Boolean) {
        binding.btnSave.isEnabled = !saving
        binding.progress.isVisible = saving
    }

    companion object {
        private const val EXTRA_ID = "extra_event_id"
        private const val STATE_TIME = "state_time"
        private const val STATE_HAS_DATE = "state_has_date"
        private const val STATE_HAS_TIME = "state_has_time"

        fun intent(context: Context, id: Long): Intent =
            Intent(context, EventFormActivity::class.java).putExtra(EXTRA_ID, id)
    }
}
