package com.example.ben.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.ben.data.archive.ArchiveDao
import com.example.ben.data.archive.ArchiveEntry
import com.example.ben.data.history.HistoryDao
import com.example.ben.data.history.HistoryEntry
import com.example.ben.data.pins.PinDao
import com.example.ben.data.pins.PinEntity
import com.example.ben.data.tabs.TabDao
import com.example.ben.data.tabs.TabEntity

/**
 * Ben's on-device database (Room).
 * When tables change: bump `version` and add an AutoMigration (schemas are in app/schemas/).
 */
@Database(
    entities = [HistoryEntry::class, TabEntity::class, ArchiveEntry::class, PinEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // v2: tabs + archive tables
        AutoMigration(from = 2, to = 3), // v3: pins table
    ],
)
abstract class BenDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun tabDao(): TabDao
    abstract fun archiveDao(): ArchiveDao
    abstract fun pinDao(): PinDao

    companion object {
        @Volatile
        private var instance: BenDatabase? = null

        fun get(context: Context): BenDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, BenDatabase::class.java, "ben.db")
                    .build()
                    .also { instance = it }
            }
    }
}
