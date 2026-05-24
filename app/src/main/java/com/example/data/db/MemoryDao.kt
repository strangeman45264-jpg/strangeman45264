package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MemoryItem
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM vieron_memories ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentMemories(limit: Int): Flow<List<MemoryItem>>

    @Query("SELECT * FROM vieron_memories ORDER BY timestamp ASC")
    fun getAllMemoriesSorted(): Flow<List<MemoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(item: MemoryItem)

    @Query("DELETE FROM vieron_memories")
    suspend fun clearAll()
}
