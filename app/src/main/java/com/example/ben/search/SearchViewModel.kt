package com.example.ben.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ben.data.BenDatabase
import com.example.ben.data.history.HistoryEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

/** Data for the search card: the History list and the suggestions while typing. */
class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val historyDao = BenDatabase.get(application).historyDao()

    val history: StateFlow<List<HistoryEntry>> = historyDao.recent(HISTORY_LIMIT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val query = MutableStateFlow("")

    /**
     * Matching history first, then searches (what was typed, then Google's suggestions).
     * Local results show at once; Google's arrive after a short pause in typing.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val suggestions: StateFlow<List<Suggestion>> = query
        .transformLatest { raw ->
            val text = raw.trim()
            if (text.isEmpty()) {
                emit(emptyList())
                return@transformLatest
            }
            val pages = historyDao.search(escapeLike(text), PAGE_LIMIT)
                .map { Suggestion.Page(it.displayTitle, it.url) }
            emit(pages + Suggestion.Search(text))

            delay(TYPING_PAUSE_MS) // cancelled if another key is typed
            val searches = (listOf(text) + GoogleSuggestions.fetch(text))
                .distinctBy { it.lowercase() }
                .take(SEARCH_LIMIT)
                .map(Suggestion::Search)
            emit(pages + searches)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(text: String) {
        query.value = text
    }

    /** Makes %, _ and \ in typed text match literally in SQL LIKE. */
    private fun escapeLike(text: String) =
        text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    private companion object {
        const val HISTORY_LIMIT = 200
        const val PAGE_LIMIT = 4
        const val SEARCH_LIMIT = 6
        const val TYPING_PAUSE_MS = 150L
    }
}
