package com.example.ben.data.tabs

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface TabDao {
    @Query("SELECT * FROM tabs ORDER BY createdAt")
    suspend fun all(): List<TabEntity>

    @Upsert
    suspend fun upsert(tab: TabEntity)

    @Query("DELETE FROM tabs WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM tabs")
    suspend fun deleteAll()
}
