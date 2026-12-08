package com.eventnote.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.eventnote.app.data.AppDatabase
import com.eventnote.app.data.EventRepository
import com.eventnote.app.data.SessionManager

class EventNoteApp : Application() {

    val database by lazy { AppDatabase.get(this) }
    val repository by lazy { EventRepository(database) }
    val session by lazy { SessionManager(this) }

    override fun onCreate() {
        super.onCreate()
        session.darkMode?.let { dark ->
            AppCompatDelegate.setDefaultNightMode(
                if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }
}
