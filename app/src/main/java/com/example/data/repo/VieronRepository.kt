package com.example.data.repo

import com.example.data.db.MemoryDao
import com.example.data.model.MemoryItem
import kotlinx.coroutines.flow.Flow

class VieronRepository(private val memoryDao: MemoryDao) {
    val allMemories: Flow<List<MemoryItem>> = memoryDao.getAllMemoriesSorted()

    fun getRecentMemories(limit: Int): Flow<List<MemoryItem>> {
        return memoryDao.getRecentMemories(limit)
    }

    suspend fun saveMemory(role: String, textContent: String, emotion: String) {
        val item = MemoryItem(
            role = role,
            textContent = textContent,
            emotion = emotion
        )
        memoryDao.insertMemory(item)
    }

    suspend fun clearMemories() {
        memoryDao.clearAll()
    }
}
