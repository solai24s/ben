package com.example.ben.data.pins

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A pinned page (SPEC §6). Shown as a tile in the search card's Pinned grid (Phase 6). */
@Entity(tableName = "pins")
data class PinEntity(
    @PrimaryKey val url: String,
    val title: String,
    /** Order in the Pinned grid (lowest first). */
    val position: Long,
)
