package com.eventnote.app.ui.groups

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.eventnote.app.R
import com.eventnote.app.databinding.FragmentGroupListBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class GroupListFragment : Fragment(R.layout.fragment_group_list) {

    private var _binding: FragmentGroupListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: GroupListViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentGroupListBinding.bind(view)

        val adapter = GroupAdapter { group ->
            startActivity(
                Intent(requireContext(), GroupDetailActivity::class.java)
                    .putExtra(GroupDetailActivity.EXTRA_GROUP_ID, group.id)
                    .putExtra(GroupDetailActivity.EXTRA_GROUP_NAME, group.name)
                    .putExtra(GroupDetailActivity.EXTRA_GROUP_DESC, group.description)
                    .putExtra(GroupDetailActivity.EXTRA_INVITE_CODE, group.inviteCode)
            )
        }
        binding.rvGroups.layoutManager = LinearLayoutManager(requireContext())
        binding.rvGroups.adapter = adapter

        binding.btnCreateGroup.setOnClickListener { showCreateGroupDialog() }
        binding.btnJoinGroup.setOnClickListener { showJoinGroupDialog() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.groups.collect { list ->
                        adapter.submitList(list)
                        binding.tvEmpty.isVisible = list.isEmpty()
                    }
                }
                launch {
                    viewModel.message.collect { msg ->
                        if (msg != null) {
                            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                            viewModel.clearMessage()
                        }
                    }
                }
            }
        }
    }

    private fun showCreateGroupDialog() {
        val ctx = requireContext()
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etName = TextInputEditText(ctx).apply { hint = getString(R.string.hint_group_name) }
        val etDesc = TextInputEditText(ctx).apply { hint = getString(R.string.hint_group_desc) }
        container.addView(etName)
        container.addView(etDesc)

        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.action_create_group)
            .setView(container)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_create_group) { _, _ ->
                viewModel.createGroup(
                    etName.text?.toString().orEmpty(),
                    etDesc.text?.toString().orEmpty()
                )
            }
            .show()
    }

    private fun showJoinGroupDialog() {
        val ctx = requireContext()
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etCode = TextInputEditText(ctx).apply { hint = getString(R.string.hint_invite_code) }
        container.addView(etCode)

        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.action_join_group)
            .setView(container)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_join_group) { _, _ ->
                viewModel.joinGroup(etCode.text?.toString().orEmpty())
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
