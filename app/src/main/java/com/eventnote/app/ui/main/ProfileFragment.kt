package com.eventnote.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.eventnote.app.BuildConfig
import com.eventnote.app.EventNoteApp
import com.eventnote.app.R
import com.eventnote.app.data.Event
import com.eventnote.app.databinding.FragmentProfileBinding
import com.eventnote.app.ui.auth.LoginActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)
        val app = requireActivity().application as EventNoteApp
        val session = app.session

        binding.tvName.text = session.userName
        binding.tvEmail.text = session.userEmail
        binding.tvVersion.text = getString(R.string.profile_version, BuildConfig.VERSION_NAME)

        val initialBtn = when (session.darkMode) {
            true -> R.id.btnThemeDark
            false -> R.id.btnThemeLight
            null -> R.id.btnThemeSystem
        }
        binding.toggleTheme.check(initialBtn)
        binding.toggleTheme.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            when (checkedId) {
                R.id.btnThemeLight -> {
                    session.darkMode = false
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                }
                R.id.btnThemeDark -> {
                    session.darkMode = true
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                }
                R.id.btnThemeSystem -> {
                    session.darkMode = null
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.repository.markMissedEvents(session.userId)
                app.repository.observeAllEvents(session.userId).collect { list ->
                    val upcoming = list.count { it.status == Event.STATUS_UPCOMING }
                    val completed = list.count { it.status == Event.STATUS_COMPLETED }
                    val missed = list.count { it.status == Event.STATUS_MISSED }
                    binding.tvStatUpcoming.text = "$upcoming\nAkan Datang"
                    binding.tvStatCompleted.text = "$completed\nSelesai"
                    binding.tvStatMissed.text = "$missed\nTerlewat"
                }
            }
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_logout_title)
                .setMessage(R.string.dialog_logout_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_logout) { _, _ ->
                    FirebaseAuth.getInstance().signOut()
                    session.clear()
                    viewLifecycleOwner.lifecycleScope.launch {
                        runCatching {
                            CredentialManager.create(requireContext())
                                .clearCredentialState(ClearCredentialStateRequest())
                        }
                        startActivity(
                            Intent(requireContext(), LoginActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                        requireActivity().finish()
                    }
                }
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
