package com.eventnote.app.ui.groups

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eventnote.app.EventNoteApp
import com.eventnote.app.data.GroupEvent
import com.eventnote.app.data.GroupMember
import com.eventnote.app.data.GroupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GroupDetailViewModel(app: Application) : AndroidViewModel(app) {

    private val session = (app as EventNoteApp).session
    private val repo = GroupRepository()

    private val _events = MutableStateFlow<List<GroupEvent>>(emptyList())
    val events: StateFlow<List<GroupEvent>> = _events.asStateFlow()

    private val _members = MutableStateFlow<List<GroupMember>>(emptyList())
    val members: StateFlow<List<GroupMember>> = _members.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val currentUid: String get() = session.firebaseUid

    fun start(groupId: String) {
        viewModelScope.launch {
            repo.observeGroupEvents(groupId).collect { _events.value = it }
        }
        viewModelScope.launch {
            repo.observeGroupMembers(groupId).collect { _members.value = it }
        }
    }

    fun isAdmin(): Boolean =
        _members.value.any { it.userId == currentUid && it.role == GroupMember.ROLE_ADMIN }

    fun createEvent(
        groupId: String,
        title: String,
        description: String,
        location: String,
        dateTimeMillis: Long
    ) {
        if (title.isBlank()) {
            _message.value = "Judul jadwal wajib diisi."
            return
        }
        viewModelScope.launch {
            val res = repo.createGroupEvent(
                groupId = groupId,
                title = title,
                description = description,
                location = location,
                dateTimeMillis = dateTimeMillis,
                uid = session.firebaseUid,
                userName = session.userName
            )
            _message.value = res.fold(
                onSuccess = { "Jadwal bersama ditambahkan." },
                onFailure = { it.message ?: "Gagal menambahkan jadwal." }
            )
        }
    }

    fun updateEvent(
        eventId: String,
        title: String,
        description: String,
        location: String,
        dateTimeMillis: Long
    ) {
        if (title.isBlank()) {
            _message.value = "Judul jadwal wajib diisi."
            return
        }
        viewModelScope.launch {
            val res = repo.updateGroupEvent(eventId, title, description, location, dateTimeMillis)
            _message.value = res.fold(
                onSuccess = { "Jadwal bersama diperbarui." },
                onFailure = { it.message ?: "Gagal memperbarui jadwal." }
            )
        }
    }

    fun cancelEvent(eventId: String) {
        viewModelScope.launch {
            val res = repo.cancelGroupEvent(eventId)
            _message.value = res.fold(
                onSuccess = { "Jadwal bersama dibatalkan." },
                onFailure = { it.message ?: "Gagal membatalkan jadwal." }
            )
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
