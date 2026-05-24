package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vieron_memories")
data class MemoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val role: String, // "user" or "vieron"
    val textContent: String,
    val emotion: String, // "HAPPY", "SAD", "SURPRISED", "THINKING", "EXCITED", "SLEEP"
    val timestamp: Long = System.currentTimeMillis()
)
