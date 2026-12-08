package com.eventnote.app.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eventnote.app.EventNoteApp
import com.eventnote.app.data.Event
import com.eventnote.app.notification.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class EventDetailViewModel(app: Application) : AndroidViewModel(app) {

    private val appRef = app as EventNoteApp
    private val repo = appRef.repository
    private val userId = appRef.session.userId

    /** Hanya event milik pengguna yang sedang login. */
    fun event(id: Long): Flow<Event?> =
        repo.observeEvent(id).map { e -> e?.takeIf { it.userId == userId } }

    fun delete(event: Event, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.delete(event)
            ReminderScheduler.cancel(getApplication(), event.id)
            onDone()
        }
    }
}
