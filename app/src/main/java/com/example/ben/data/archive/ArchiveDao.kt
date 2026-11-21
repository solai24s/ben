package com.example.ben.data.archive

import androidx.room.Dao
import androidx.room.Insert

@Dao
interface ArchiveDao {
    @Insert
    suspend fun insertAll(entries: List<ArchiveEntry>)
}
