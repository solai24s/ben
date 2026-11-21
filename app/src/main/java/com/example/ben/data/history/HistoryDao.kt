package com.example.ben.data.history

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    /** Newest first. Updates automatically when history changes. */
    @Query("SELECT * FROM history ORDER BY lastVisited DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<HistoryEntry>>

    /** Pages whose address or title contains [text]. Newest first. */
    @Query(
        """SELECT * FROM history
           WHERE url LIKE '%' || :text || '%' ESCAPE '\' OR title LIKE '%' || :text || '%' ESCAPE '\'
           ORDER BY lastVisited DESC LIMIT :limit""",
    )
    suspend fun search(text: String, limit: Int): List<HistoryEntry>

    @Query("SELECT * FROM history WHERE url = :url")
    suspend fun get(url: String): HistoryEntry?

    @Upsert
    suspend fun upsert(entry: HistoryEntry)

    /** Clear Browsing Data → Clear History (SPEC_PART2 §7). */
    @Query("DELETE FROM history")
    suspend fun deleteAll()

    /** Records a visit. A blank [title] keeps the title already saved for that page. */
    @Transaction
    suspend fun recordVisit(url: String, title: String, time: Long) {
        val savedTitle = if (title.isBlank()) get(url)?.title.orEmpty() else title
        upsert(HistoryEntry(url = url, title = savedTitle, lastVisited = time))
    }
}
