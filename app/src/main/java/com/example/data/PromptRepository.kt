package com.example.data

import kotlinx.coroutines.flow.Flow

class PromptRepository(private val promptDao: PromptDao) {
    val allPrompts: Flow<List<PromptEntity>> = promptDao.getAllPromptsFlow()

    suspend fun getPromptsByStatus(status: String): List<PromptEntity> {
        return promptDao.getPromptsByStatus(status)
    }

    suspend fun getPromptById(id: Int): PromptEntity? {
        return promptDao.getPromptById(id)
    }

    suspend fun insert(prompt: PromptEntity): Long {
        return promptDao.insertPrompt(prompt)
    }

    suspend fun update(prompt: PromptEntity) {
        promptDao.updatePrompt(prompt)
    }

    suspend fun deleteById(id: Int) {
        promptDao.deletePromptById(id)
    }

    suspend fun clearAll() {
        promptDao.clearAllPrompts()
    }

    suspend fun resetPendingAndFailed() {
        promptDao.resetFailedAndStuckPrompts()
    }
}
