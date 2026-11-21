package com.example.ben.data.history

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One visited page. One row per address; revisiting updates [lastVisited]. */
@Entity(tableName = "history", indices = [Index("lastVisited")])
data class HistoryEntry(
    @PrimaryKey val url: String,
    val title: String,
    /** Milliseconds since 1970 (System.currentTimeMillis). */
    val lastVisited: Long,
) {
    val displayTitle: String get() = title.ifBlank { url }
}
