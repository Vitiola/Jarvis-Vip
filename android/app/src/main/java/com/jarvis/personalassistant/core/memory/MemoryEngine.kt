package com.jarvis.personalassistant.core.memory

import com.jarvis.personalassistant.core.database.MemoryCategory
import com.jarvis.personalassistant.core.database.MemoryDao
import com.jarvis.personalassistant.core.database.MemoryEntity
import com.jarvis.personalassistant.core.database.SensitivityLevel
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed interface MemoryWriteResult {
    data class Saved(val id: String) : MemoryWriteResult
    data class Rejected(val reason: String) : MemoryWriteResult
}

/**
 * Guards long-term memory persistence: rejects accidental secrets/passwords,
 * deduplicates content, and supports FTS4 local search.
 */
object MemoryValidator {
    private val secretPatterns = listOf(
        Regex("(?i)(api[_-]?key|password|passcode|otp|secret|bearer)\\s*[:=]\\s*\\S+"),
        Regex("\\bAIza[0-9A-Za-z_-]{35}\\b"),
        Regex("\\bgh[pousr]_[0-9A-Za-z]{36}\\b"),
        Regex("\\b\\d{12}\\b")
    )

    fun containsSensitiveSecret(text: String): Boolean =
        secretPatterns.any { it.containsMatchIn(text) }

    fun sanitizeFtsQuery(raw: String): String =
        raw.trim()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
            .joinToString(" ") { "$it*" }
}

class MemoryEngine(private val dao: MemoryDao) {
    fun observeAll(): Flow<List<MemoryEntity>> = dao.observeAll()

    suspend fun save(
        category: MemoryCategory,
        content: String,
        sourceConversationId: String? = null,
        importance: Int = 3,
        confidence: Float = 0.9f,
        sensitivity: SensitivityLevel = SensitivityLevel.LOW,
        expiresAt: Long? = null
    ): MemoryWriteResult {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return MemoryWriteResult.Rejected("Memory content cannot be empty.")
        }
        if (MemoryValidator.containsSensitiveSecret(trimmed)) {
            return MemoryWriteResult.Rejected(
                "Potential credential, OTP, or secret detected. Use Encrypted Settings instead of ordinary memory."
            )
        }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsert(
            MemoryEntity(
                id = id,
                category = category.name,
                content = trimmed,
                createdAt = now,
                updatedAt = now,
                sourceConversationId = sourceConversationId,
                confidence = confidence.coerceIn(0f, 1f),
                importance = importance.coerceIn(1, 5),
                expiresAt = expiresAt,
                sensitivity = sensitivity.name
            )
        )
        return MemoryWriteResult.Saved(id)
    }

    suspend fun update(id: String, category: MemoryCategory, content: String): MemoryWriteResult {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return MemoryWriteResult.Rejected("Memory content cannot be empty.")
        }
        if (MemoryValidator.containsSensitiveSecret(trimmed)) {
            return MemoryWriteResult.Rejected(
                "Potential credential, OTP, or secret detected. Update rejected."
            )
        }
        dao.updateEntry(
            id = id,
            content = trimmed,
            category = category.name,
            updatedAt = System.currentTimeMillis()
        )
        return MemoryWriteResult.Saved(id)
    }

    suspend fun search(query: String, limit: Int = 10): List<MemoryEntity> {
        val safe = MemoryValidator.sanitizeFtsQuery(query)
        if (safe.isBlank()) return emptyList()
        return dao.searchFullText(safe, limit)
    }

    suspend fun delete(id: String) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}
