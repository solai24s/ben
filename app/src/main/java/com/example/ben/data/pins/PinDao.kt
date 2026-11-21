package com.example.ben.data.pins

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PinDao {
    @Query("SELECT * FROM pins ORDER BY position")
    fun all(): Flow<List<PinEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM pins WHERE url = :url)")
    fun isPinned(url: String): Flow<Boolean>

    /** Pins whose address or title contains [text] (for suggestions while typing). */
    @Query(
        """SELECT * FROM pins
           WHERE url LIKE '%' || :text || '%' ESCAPE '\' OR title LIKE '%' || :text || '%' ESCAPE '\'
           ORDER BY position LIMIT :limit""",
    )
    suspend fun search(text: String, limit: Int): List<PinEntity>

    @Upsert
    suspend fun upsert(pin: PinEntity)

    @Query("DELETE FROM pins WHERE url = :url")
    suspend fun delete(url: String)
}
