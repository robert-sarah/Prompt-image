package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prompts")
data class PromptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val prompt: String,
    val originalPrompt: String,
    val status: String, // "PENDING", "GENERATING", "SUCCESS", "FAILED"
    val addedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val errorMessage: String? = null,
    val localUri: String? = null, // URI string for the saved image file
    val fileName: String? = null,
    val width: Int = 1024,
    val height: Int = 1024,
    val seed: Long = 0L,
    val stylePreset: String = "None"
)
