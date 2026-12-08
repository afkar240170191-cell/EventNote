package com.eventnote.app.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eventnote.app.EventNoteApp
import com.eventnote.app.data.Event
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface ListState {
    object Loading : ListState
    data class Success(val events: List<Event>, val isFiltered: Boolean) : ListState
    object Error : ListState
}

@OptIn(ExperimentalCoroutinesApi::class)
class EventListViewModel(app: Application) : AndroidViewModel(app) {

    private val appRef = app as EventNoteApp
    private val repo = appRef.repository
    private val userId = appRef.session.userId

    val query = MutableStateFlow("")

    /** Kosong berarti semua kategori. */
    val category = MutableStateFlow("")

    private val retryTrigger = MutableStateFlow(0)

    val state: StateFlow<ListState> =
        combine(query, category, retryTrigger) { q, c, _ -> q to c }
            .flatMapLatest { (q, c) ->
                repo.observeEvents(userId, q, c)
                    .map<List<Event>, ListState> { ListState.Success(it, q.isNotBlank() || c.isNotEmpty()) }
                    .catch { emit(ListState.Error) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListState.Loading)

    fun retry() {
        retryTrigger.value += 1
    }
}
