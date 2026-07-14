package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PromptDao {
    @Query("SELECT * FROM prompts ORDER BY addedAt DESC")
    fun getAllPromptsFlow(): Flow<List<PromptEntity>>

    @Query("SELECT * FROM prompts WHERE status = :status ORDER BY addedAt ASC")
    suspend fun getPromptsByStatus(status: String): List<PromptEntity>

    @Query("SELECT * FROM prompts WHERE id = :id")
    suspend fun getPromptById(id: Int): PromptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrompt(prompt: PromptEntity): Long

    @Update
    suspend fun updatePrompt(prompt: PromptEntity)

    @Query("DELETE FROM prompts WHERE id = :id")
    suspend fun deletePromptById(id: Int)

    @Query("DELETE FROM prompts")
    suspend fun clearAllPrompts()

    @Query("UPDATE prompts SET status = 'PENDING' WHERE status = 'FAILED' OR status = 'GENERATING'")
    suspend fun resetFailedAndStuckPrompts()
}
