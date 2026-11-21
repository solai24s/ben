package com.example.ben.data.tabs

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One open tab, saved so tabs survive closing the app (SPEC §4.1). */
@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    /** GeckoView's saved state for the tab (its back/forward history), as JSON. */
    val sessionState: String?,
    /** Tabs are ordered by this in the switcher (new tabs on the right). */
    val createdAt: Long,
    /** The tab used most recently is reopened on launch. */
    val lastUsed: Long,
)
