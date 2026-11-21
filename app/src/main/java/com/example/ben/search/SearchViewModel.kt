package com.example.ben.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ben.data.BenDatabase
import com.example.ben.data.history.HistoryEntry
import com.example.ben.data.pins.PinEntity
import com.example.ben.data.settings.AppPrefs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

/** Data for the search card: the Pinned grid, the History list and the suggestions while typing. */
class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val historyDao = BenDatabase.get(application).historyDao()
    private val pinDao = BenDatabase.get(application).pinDao()
    private val appPrefs = AppPrefs.get(application)

    /** Pins, in grid order (SPEC §6). */
    val pins: StateFlow<List<PinEntity>> = pinDao.all()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val history: StateFlow<List<HistoryEntry>> = historyDao.recent(HISTORY_LIMIT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val query = MutableStateFlow("")

    /**
     * Matching pins and history first, then searches (what was typed, then the search engine's
     * suggestions). Local results show at once; the engine's arrive after a short pause in typing.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val suggestions: StateFlow<List<Suggestion>> = query
        .transformLatest { raw ->
            val text = raw.trim()
            if (text.isEmpty()) {
                emit(emptyList())
                return@transformLatest
            }
            val pattern = escapeLike(text)
            val pinned = pinDao.search(pattern, PAGE_LIMIT).map { Suggestion.Page(it.title, it.url) }
            val visited = historyDao.search(pattern, PAGE_LIMIT).map { Suggestion.Page(it.displayTitle, it.url) }
            val pages = (pinned + visited).distinctBy { it.url }.take(PAGE_LIMIT)
            val engine = appPrefs.current.searchEngine
            emit(pages + Suggestion.Search(text, engine.label))

            delay(TYPING_PAUSE_MS) // cancelled if another key is typed
            val searches = (listOf(text) + SearchSuggestions.fetch(engine, text))
                .distinctBy { it.lowercase() }
                .take(SEARCH_LIMIT)
                .map { Suggestion.Search(it, engine.label) }
            emit(pages + searches)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun removePin(url: String) {
        viewModelScope.launch { pinDao.delete(url) }
    }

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
