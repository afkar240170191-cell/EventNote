package com.eventnote.app.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.commit
import com.eventnote.app.EventNoteApp
import com.eventnote.app.R
import com.eventnote.app.databinding.ActivityMainBinding
import com.eventnote.app.ui.auth.LoginActivity
import com.eventnote.app.ui.groups.GroupListFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!(application as EventNoteApp).session.isLoggedIn) {
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            val calendar = CalendarFragment()
            val groups = GroupListFragment()
            val history = HistoryFragment()
            val profile = ProfileFragment()
            supportFragmentManager.commit {
                add(R.id.fragmentContainer, EventListFragment(), TAG_EVENTS)
                add(R.id.fragmentContainer, calendar, TAG_CALENDAR)
                add(R.id.fragmentContainer, groups, TAG_GROUPS)
                add(R.id.fragmentContainer, history, TAG_HISTORY)
                add(R.id.fragmentContainer, profile, TAG_PROFILE)
                hide(calendar)
                hide(groups)
                hide(history)
                hide(profile)
            }
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            val events = supportFragmentManager.findFragmentByTag(TAG_EVENTS)
            val calendar = supportFragmentManager.findFragmentByTag(TAG_CALENDAR)
            val groups = supportFragmentManager.findFragmentByTag(TAG_GROUPS)
            val history = supportFragmentManager.findFragmentByTag(TAG_HISTORY)
            val profile = supportFragmentManager.findFragmentByTag(TAG_PROFILE)
            if (events != null && calendar != null && groups != null && history != null && profile != null) {
                supportFragmentManager.commit {
                    hide(events); hide(calendar); hide(groups); hide(history); hide(profile)
                    when (item.itemId) {
                        R.id.nav_events -> show(events)
                        R.id.nav_calendar -> show(calendar)
                        R.id.nav_groups -> show(groups)
                        R.id.nav_history -> show(history)
                        else -> show(profile)
                    }
                }
            }
            true
        }
    }

    private companion object {
        const val TAG_EVENTS = "events"
        const val TAG_CALENDAR = "calendar"
        const val TAG_GROUPS = "groups"
        const val TAG_HISTORY = "history"
        const val TAG_PROFILE = "profile"
    }
}
