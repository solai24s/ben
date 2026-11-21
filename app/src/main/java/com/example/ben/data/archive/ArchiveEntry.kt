package com.example.ben.data.archive

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A closed or auto-archived tab (SPEC_PART2 §5). The domain and favicon come from [url]
 * (favicons are cached by host), so they aren't stored here.
 */
@Entity(tableName = "archive", indices = [Index("archivedAt")])
data class ArchiveEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val archivedAt: Long,
)
