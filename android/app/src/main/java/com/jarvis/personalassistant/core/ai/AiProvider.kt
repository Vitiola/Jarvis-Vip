package com.jarvis.personalassistant.core.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

data class AiMessage(val role: String, val content: String)

data class AiRequest(
    val messages: List<AiMessage>,
    val relevantMemories: List<String>,
    val systemPrompt: String,
    val temperature: Float = 0.4f,
    val languageTag: String = "en-IN"
)

sealed interface AiResult {
    data class Success(val text: String, val providerId: String) : AiResult
    data class Unavailable(val providerId: String, val reason: String) : AiResult
    data class RateLimited(val providerId: String, val retryAfterSeconds: Int?) : AiResult
    data class Failure(val providerId: String, val message: String) : AiResult
}

interface AiProvider {
    val providerId: String
    val requiresNetwork: Boolean
    val supportsStreaming: Boolean
    suspend fun generate(request: AiRequest): AiResult
}

/**
 * Pure JSON payload codec for the official Gemini REST API (generativelanguage.googleapis.com).
 * Kept Android-free so JUnit tests verify exact request/response formatting without an emulator.
 */
object GeminiPayloadCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun buildSystemInstruction(basePrompt: String, memories: List<String>, languageTag: String): String {
        val languageHint = when (languageTag) {
            "hi-IN" -> "Respond naturally in Hindi (Devanagari) unless the user asks in English."
            "en-US" -> "Respond concisely in clear English."
            else -> "Respond naturally in English, Hindi, or Hinglish matching the user's phrasing."
        }
        val memoryBlock = if (memories.isEmpty()) {
            ""
        } else {
            "\nRelevant user-approved local memories:\n" + memories.joinToString("\n") { "- $it" }
        }
        return "$basePrompt\n$languageHint$memoryBlock".trim()
    }

    fun buildRequestJson(request: AiRequest): String {
        val systemText = buildSystemInstruction(
            request.systemPrompt,
            request.relevantMemories,
            request.languageTag
        )
        val payload = buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemText) })
                })
            })
            put("contents", buildJsonArray {
                request.messages.forEach { msg ->
                    val geminiRole = if (msg.role.equals("assistant", ignoreCase = true) ||
                        msg.role.equals("model", ignoreCase = true)
                    ) {
                        "model"
                    } else {
                        "user"
                    }
                    add(buildJsonObject {
                        put("role", geminiRole)
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", msg.content) })
                        })
                    })
                }
            })
            put("generationConfig", buildJsonObject {
                put("temperature", request.temperature.coerceIn(0f, 1.5f))
                put("maxOutputTokens", 1024)
            })
        }
        return payload.toString()
    }

    fun parseResponseText(body: String): String? {
        return try {
            val root = json.parseToJsonElement(body).jsonObject
            val candidates = root["candidates"]?.jsonArray ?: return null
            if (candidates.isEmpty()) return null
            val content = candidates[0].jsonObject["content"]?.jsonObject ?: return null
            val parts = content["parts"]?.jsonArray ?: return null
            val text = parts.mapNotNull { part ->
                part.jsonObject["text"]?.jsonPrimitive?.contentOrNull
            }.joinToString("").trim()
            text.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    fun parseErrorMessage(body: String): String? {
        return try {
            val root = json.parseToJsonElement(body).jsonObject
            val errorObj: JsonObject? = root["error"]?.jsonObject
            errorObj?.get("message")?.jsonPrimitive?.contentOrNull
        } catch (_: Exception) {
            null
        }
    }

    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    fun sanitizeModelName(model: String): String {
        val cleaned = model.trim().removePrefix("models/")
        if (cleaned.isEmpty() || cleaned == "gemini-2.5-flash") return DEFAULT_MODEL
        return if (cleaned.matches(Regex("^[A-Za-z0-9._-]+$"))) cleaned else DEFAULT_MODEL
    }

    fun extractJsonArraySize(body: String): Int {
        return try {
            val el = json.parseToJsonElement(body)
            if (el is JsonArray) el.size else 0
        } catch (_: Exception) {
            0
        }
    }
}

/**
 * Real HTTPS client for the official Google Gemini REST API.
 * Reads the user's API key from Keystore (never hardcoded or logged).
 * Handles timeouts, transient retries, HTTP 429 rate limits, and clear error reporting.
 */
class GeminiApiProvider(
    private val apiKeyProvider: () -> String?,
    private val modelProvider: () -> String = { GeminiPayloadCodec.DEFAULT_MODEL },
    private val client: OkHttpClient = defaultClient()
) : AiProvider {
    override val providerId: String = "gemini"
    override val requiresNetwork: Boolean = true
    override val supportsStreaming: Boolean = false

    override suspend fun generate(request: AiRequest): AiResult = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider()?.trim().orEmpty()
        if (apiKey.isBlank()) {
            return@withContext AiResult.Unavailable(
                providerId = providerId,
                reason = "No Gemini API key configured. Open AI Settings to add your personal key."
            )
        }
        val model = GeminiPayloadCodec.sanitizeModelName(modelProvider())
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val jsonBody = GeminiPayloadCodec.buildRequestJson(request)
        val httpRequest = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        var lastError = "Unable to reach Gemini API."
        for (attempt in 0..1) {
            try {
                client.newCall(httpRequest).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val text = GeminiPayloadCodec.parseResponseText(rawBody)
                        return@withContext if (text != null) {
                            AiResult.Success(text = text, providerId = "$providerId:$model")
                        } else {
                            AiResult.Failure(
                                providerId = providerId,
                                message = "Gemini returned an empty or filtered response."
                            )
                        }
                    }

                    val serverMessage = GeminiPayloadCodec.parseErrorMessage(rawBody)
                    return@withContext when (response.code) {
                        429 -> {
                            val retryAfter = response.header("Retry-After")?.toIntOrNull()
                            AiResult.RateLimited(providerId = providerId, retryAfterSeconds = retryAfter)
                        }
                        400, 401, 403 -> AiResult.Failure(
                            providerId = providerId,
                            message = serverMessage
                                ?: "Gemini API key was rejected or lacks permission (HTTP ${response.code})."
                        )
                        404 -> AiResult.Failure(
                            providerId = providerId,
                            message = serverMessage ?: "Model '$model' was not found. Select another model in AI Settings."
                        )
                        in 500..599 -> {
                            lastError = serverMessage ?: "Gemini service temporarily unavailable (HTTP ${response.code})."
                            if (attempt == 0) {
                                delay(900)
                                return@use
                            }
                            AiResult.Failure(providerId = providerId, message = lastError)
                        }
                        else -> AiResult.Failure(
                            providerId = providerId,
                            message = serverMessage ?: "Gemini request failed (HTTP ${response.code})."
                        )
                    }
                }
            } catch (_: SocketTimeoutException) {
                lastError = "Connection to Gemini timed out. Check your internet connection and retry."
                if (attempt == 0) delay(700)
            } catch (e: IOException) {
                lastError = e.message ?: "Network error while contacting Gemini."
                if (attempt == 0) delay(700)
            }
        }
        AiResult.Failure(providerId = providerId, message = lastError)
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val DEFAULT_SYSTEM_PROMPT =
            "You are J.A.R.V.I.S., a calm, concise, privacy-first personal AI companion on Android. " +
                "Never pretend you executed a device action, never invent deadlines or notifications, " +
                "and be honest whenever information or permissions are unavailable."

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }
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
            latest.isBlank() -> "No request received. Speak or type a message to continue."
            latest.contains("remember", ignoreCase = true) ->
                "Offline mode is active. Use the Memory tab to save approved notes locally in Room SQLite."
            memoryCount > 0 ->
                "Offline mode is active (no Gemini API key or connection). I found $memoryCount matching local memory note(s): " +
                    request.relevantMemories.take(2).joinToString(" | ")
            else ->
                "Offline mode is active. No matching local memories were found. Add a personal Gemini API key in AI Settings for live conversational reasoning."
        }
        return AiResult.Success(reply, providerId)
    }
}
