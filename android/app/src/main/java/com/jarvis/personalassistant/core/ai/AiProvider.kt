package com.jarvis.personalassistant.core.ai

data class AiMessage(val role: String, val content: String)

data class AiRequest(
    val messages: List<AiMessage>,
    val relevantMemories: List<String>,
    val systemPrompt: String,
    val temperature: Float = 0.4f
)

sealed interface AiResult {
    data class Success(val text: String, val providerId: String) : AiResult
    data class Unavailable(val providerId: String, val reason: String) : AiResult
    data class RateLimited(val providerId: String, val retryAfterSeconds: Int?) : AiResult
    data class Failure(val providerId: String, val message: String) : AiResult
}

/**
 * Provider-neutral AI contract. Any cloud or on-device provider implements
 * this interface without coupling conversation or UI logic to a vendor SDK.
 */
interface AiProvider {
    val providerId: String
    val requiresNetwork: Boolean
    val supportsStreaming: Boolean
    suspend fun generate(request: AiRequest): AiResult
}

/**
 * Deterministic zero-cost offline fallback. Ensures JARVIS stays truthful
 * and usable without an API key or active internet connection.
 */
class OfflineRuleProvider : AiProvider {
    override val providerId: String = "offline-local"
    override val requiresNetwork: Boolean = false
    override val supportsStreaming: Boolean = false

    override suspend fun generate(request: AiRequest): AiResult {
        val latest = request.messages.lastOrNull()?.content?.trim().orEmpty()
        val memoryCount = request.relevantMemories.size
        val reply = when {
            latest.isBlank() -> "No request received. Speak or type a command to continue."
            latest.contains("remember", ignoreCase = true) ->
                "Offline mode is active. I can store this note locally in Room memory without calling a cloud API."
            else ->
                "Cloud AI is currently unavailable or not configured. Local memory returned $memoryCount matching record(s). Configure a provider key in Settings for open-ended reasoning."
        }
        return AiResult.Success(reply, providerId)
    }
}
