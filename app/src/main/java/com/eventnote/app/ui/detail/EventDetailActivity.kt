package com.eventnote.app.ui.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.eventnote.app.R
import com.eventnote.app.data.Event
import com.eventnote.app.databinding.ActivityEventDetailBinding
import com.eventnote.app.ui.form.EventFormActivity
import com.eventnote.app.util.DateUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class EventDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEventDetailBinding
    private val viewModel: EventDetailViewModel by viewModels()
    private var current: Event? = null
    private var isDeleting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEventDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val id = intent.getLongExtra(EXTRA_ID, -1L)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.inflateMenu(R.menu.menu_detail)
        binding.toolbar.setOnMenuItemClickListener { item ->
            val event = current
            when {
                event == null -> false
                item.itemId == R.id.action_edit -> {
                    startActivity(EventFormActivity.intent(this, event.id)); true
                }
                item.itemId == R.id.action_delete -> {
                    confirmDelete(event); true
                }
                else -> false
            }
        }
        binding.btnMap.setOnClickListener { current?.let { openMap(it.location) } }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.event(id)
                    .catch { showNotFound() }
                    .collect { render(it) }
            }
        }
    }

    private fun render(event: Event?) {
        binding.progress.isVisible = false
        if (event == null) {
            if (!isDeleting) showNotFound()
            return
        }
        current = event
        binding.content.isVisible = true
        binding.tvNotFound.isVisible = false
        binding.chipCategory.text = event.category
        binding.tvTitle.text = event.title
        binding.tvDate.text = DateUtils.formatDate(event.dateTime)
        binding.tvTime.text = DateUtils.formatTime(event.dateTime)
        binding.tvLocation.text = event.location
        binding.tvReminder.setText(if (event.reminder) R.string.reminder_on else R.string.reminder_off)
        binding.tvDescription.text =
            event.description.ifBlank { getString(R.string.no_description) }
    }

    private fun showNotFound() {
        current = null
        binding.progress.isVisible = false
        binding.content.isVisible = false
        binding.tvNotFound.isVisible = true
    }

    private fun confirmDelete(event: Event) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(getString(R.string.dialog_delete_message, event.title))
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                isDeleting = true
                viewModel.delete(event) { finish() }
            }
            .show()
    }

    private fun openMap(location: String) {
        val uri = Uri.parse("geo:0,0?q=" + Uri.encode(location))
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(binding.root, R.string.msg_no_map_app, Snackbar.LENGTH_LONG).show()
        }
    }

    companion object {
        private const val EXTRA_ID = "extra_event_id"

        fun intent(context: Context, id: Long): Intent =
            Intent(context, EventDetailActivity::class.java).putExtra(EXTRA_ID, id)
    }
}
