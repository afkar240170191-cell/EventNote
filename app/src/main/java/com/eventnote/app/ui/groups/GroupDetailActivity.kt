package com.eventnote.app.ui.groups

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.eventnote.app.R
import com.eventnote.app.data.GroupEvent
import com.eventnote.app.databinding.ActivityGroupDetailBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.util.Calendar

class GroupDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupDetailBinding
    private val viewModel: GroupDetailViewModel by viewModels()
    private lateinit var groupId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        groupId = intent.getStringExtra(EXTRA_GROUP_ID).orEmpty()
        val groupName = intent.getStringExtra(EXTRA_GROUP_NAME).orEmpty()
        val groupDesc = intent.getStringExtra(EXTRA_GROUP_DESC).orEmpty()
        val inviteCode = intent.getStringExtra(EXTRA_INVITE_CODE).orEmpty()

        binding.toolbar.title = groupName
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvGroupDesc.text = groupDesc.ifBlank { "-" }
        binding.tvInviteCode.text = getString(R.string.group_invite_code_label, inviteCode)
        binding.tvInviteCode.setOnClickListener {
            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("invite_code", inviteCode))
            Toast.makeText(this, R.string.group_invite_copied, Toast.LENGTH_SHORT).show()
        }

        val adapter = GroupEventAdapter(
            canManage = { event ->
                event.createdBy == viewModel.currentUid || viewModel.isAdmin()
            },
            onEdit = { event -> showEventDialog(event) },
            onCancel = { event -> viewModel.cancelEvent(event.id) }
        )
        binding.rvGroupEvents.layoutManager = LinearLayoutManager(this)
        binding.rvGroupEvents.adapter = adapter

        binding.fabAddEvent.setOnClickListener { showEventDialog(null) }
        binding.btnMembers.setOnClickListener { showMembersDialog() }

        viewModel.start(groupId)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.events.collect { list ->
                        adapter.submitList(list)
                        binding.tvEmpty.isVisible = list.isEmpty()
                    }
                }
                launch {
                    viewModel.members.collect { members ->
                        binding.btnMembers.text = getString(R.string.group_members_count, members.size)
                    }
                }
                launch {
                    viewModel.message.collect { msg ->
                        if (msg != null) {
                            Toast.makeText(this@GroupDetailActivity, msg, Toast.LENGTH_SHORT).show()
                            viewModel.clearMessage()
                        }
                    }
                }
            }
        }
    }

    private fun showMembersDialog() {
        val items = viewModel.members.value.map { "${it.userName} (${it.role})" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.group_members_title)
            .setItems(items, null)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun showEventDialog(existing: GroupEvent?) {
        val cal = Calendar.getInstance().apply {
            if (existing != null) timeInMillis = existing.dateTimeMillis
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etTitle = TextInputEditText(this).apply {
            hint = "Judul kegiatan"
            setText(existing?.title.orEmpty())
        }
        val etLocation = TextInputEditText(this).apply {
            hint = "Lokasi"
            setText(existing?.location.orEmpty())
        }
        val etDesc = TextInputEditText(this).apply {
            hint = "Deskripsi"
            setText(existing?.description.orEmpty())
        }
        container.addView(etTitle)
        container.addView(etLocation)
        container.addView(etDesc)

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) R.string.action_add_group_event else R.string.action_edit_group_event)
            .setView(container)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton("Pilih Waktu") { _, _ ->
                DatePickerDialog(
                    this,
                    { _, y, m, d ->
                        cal.set(Calendar.YEAR, y)
                        cal.set(Calendar.MONTH, m)
                        cal.set(Calendar.DAY_OF_MONTH, d)
                        TimePickerDialog(
                            this,
                            { _, h, min ->
                                cal.set(Calendar.HOUR_OF_DAY, h)
                                cal.set(Calendar.MINUTE, min)
                                cal.set(Calendar.SECOND, 0)
                                val title = etTitle.text?.toString().orEmpty()
                                val loc = etLocation.text?.toString().orEmpty()
                                val desc = etDesc.text?.toString().orEmpty()
                                if (existing == null) {
                                    viewModel.createEvent(groupId, title, desc, loc, cal.timeInMillis)
                                } else {
                                    viewModel.updateEvent(existing.id, title, desc, loc, cal.timeInMillis)
                                }
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            true
                        ).show()
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
            .show()
    }

    companion object {
        const val EXTRA_GROUP_ID = "extra_group_id"
        const val EXTRA_GROUP_NAME = "extra_group_name"
        const val EXTRA_GROUP_DESC = "extra_group_desc"
        const val EXTRA_INVITE_CODE = "extra_invite_code"
    }
}
