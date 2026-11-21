package com.example.ben.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.ben.data.history.HistoryDao
import com.example.ben.data.history.HistoryEntry

/** Ben's on-device database (Room). Tabs, pins and archive tables arrive in later phases. */
@Database(entities = [HistoryEntry::class], version = 1, exportSchema = true)
abstract class BenDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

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
