package com.eventnote.app.ui.groups

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eventnote.app.EventNoteApp
import com.eventnote.app.data.GroupItem
import com.eventnote.app.data.GroupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GroupListViewModel(app: Application) : AndroidViewModel(app) {

    private val session = (app as EventNoteApp).session
    private val repo = GroupRepository()

    val groups: StateFlow<List<GroupItem>> = repo.observeUserGroups(session.firebaseUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun createGroup(name: String, description: String) {
        if (name.isBlank()) {
            _message.value = "Nama grup wajib diisi."
            return
        }
        viewModelScope.launch {
            val result = repo.createGroup(
                name = name,
                description = description,
                uid = session.firebaseUid,
                userName = session.userName,
                userEmail = session.userEmail
            )
            _message.value = result.fold(
                onSuccess = { "Grup \"${it.name}\" dibuat. Kode: ${it.inviteCode}" },
                onFailure = { it.message ?: "Gagal membuat grup." }
            )
        }
    }

    fun joinGroup(inviteCode: String) {
        if (inviteCode.isBlank()) {
            _message.value = "Kode undangan wajib diisi."
            return
        }
        viewModelScope.launch {
            val result = repo.joinGroupByCode(
                inviteCode = inviteCode,
                uid = session.firebaseUid,
                userName = session.userName,
                userEmail = session.userEmail
            )
            _message.value = result.fold(
                onSuccess = { "Berhasil bergabung ke grup \"${it.name}\"." },
                onFailure = { it.message ?: "Gagal bergabung ke grup." }
            )
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
