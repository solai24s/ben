package com.example.ben.data.archive

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A closed tab (SPEC §10). The Archive screen that lists these arrives in Phase 9. */
@Entity(tableName = "archive", indices = [Index("archivedAt")])
data class ArchiveEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val archivedAt: Long,
)
