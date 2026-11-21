package com.example.ben.data.archive

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArchiveDao {
    @Insert
    suspend fun insertAll(entries: List<ArchiveEntry>)

    /** Every archived tab, newest first (SPEC_PART2 §5.1). */
    @Query("SELECT * FROM archive ORDER BY archivedAt DESC, id DESC")
    fun all(): Flow<List<ArchiveEntry>>

    @Query("DELETE FROM archive WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM archive")
    suspend fun deleteAll()
}
