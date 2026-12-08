package com.eventnote.app.ui.form

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eventnote.app.EventNoteApp
import com.eventnote.app.data.Event
import com.eventnote.app.notification.ReminderScheduler
import kotlinx.coroutines.launch

class EventFormViewModel(app: Application) : AndroidViewModel(app) {

    private val appRef = app as EventNoteApp
    private val repo = appRef.repository

    suspend fun load(id: Long): Event? =
        repo.getEvent(id)?.takeIf { it.userId == appRef.session.userId }

    fun save(event: Event, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = try {
                val id = repo.save(event)
                if (event.reminder) {
                    ReminderScheduler.schedule(
                        getApplication(),
                        id,
                        event.title,
                        event.location,
                        event.dateTime,
                        event.reminderMinutes
                    )
                } else {
                    ReminderScheduler.cancel(getApplication(), id)
                }
                true
            } catch (e: Exception) {
                false
            }
            onDone(ok)
        }
    }
}
