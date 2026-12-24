package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "RumivoStudioAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
const val MAX_INLINE_DOC_BYTES = 18 * 1024 * 1024 // Keep safely under 20 MB limit

private val STUDIO_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val STUDIO_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val STUDIO_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class StudioChatMode(val label: String) {
    GENERAL("Hydrogen"),
    REASONING("Deep Think"),
    FAST("Fast Lite")
}

data class StudioChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

data class StudioScoreResult(
    val score: Int,
    val decision: String,
    val category: String,
    val summary: String,
    val tips: List<String>
)

/**
 * Android-native Gemini AI suite powered strictly by Firebase AI Logic (no client API key).
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW / MEDIUM) with split-timeout failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
class RumivoStudioAiService {

    private val systemPromptText =
        "You are RUMIVO Studio Assistant inside the RUMIVO Royal Voice Party Android app. " +
            "Respond clearly, warmly, and concisely in the same language the user writes in (Hindi, Hinglish, Bengali, or English). " +
            "Help hosts with room ideas, moderation, captions, event planning, and general questions."

    private fun buildChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPromptText) }
        )

    private val generalModel by lazy { buildChatModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val reasoningModel by lazy { buildChatModel("gemini-4-hydrogen", ThinkingLevel.MEDIUM) }
    private val fastModel by lazy { buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val docPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are a precise document and media analyst. Answer strictly grounded in the provided file or image. " +
                        "Respond clearly using short sections or bullet points."
                )
            }
        )
    }

    private val docFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are a precise document and media analyst. Answer strictly grounded in the provided file or image. " +
                        "Respond clearly using short sections or bullet points."
                )
            }
        )
    }

    private val scoreSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Quality/safety score from 0 to 100"),
            "decision" to Schema.enumeration(
                values = listOf("YES", "NEEDS_EDIT", "NO"),
                description = "Overall calibrated decision"
            ),
            "category" to Schema.string(description = "Short category label (e.g., Party Room, Bio, Promo, Moderation)"),
            "summary" to Schema.string(description = "One concise sentence explaining the score"),
            "tips" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 short, practical improvement tips"
            )
        )
    )

    private fun buildScoreModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scoreSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You evaluate room titles, bios, captions, event pitches, or chat messages for clarity, safety, and engagement."
                )
            }
        )

    private val scorePrimaryModel by lazy { buildScoreModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val scoreFallbackModel by lazy { buildScoreModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || STUDIO_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return STUDIO_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                STUDIO_TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (primary === fallback) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendChatTurnStream(
        historyMessages: List<StudioChatMessage>,
        userPrompt: String,
        mode: StudioChatMode,
        onPartial: (String) -> Unit
    ): Result<String> {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty()) return Result.failure(IllegalArgumentException("Enter a message first."))

        val primary = when (mode) {
            StudioChatMode.GENERAL -> generalModel
            StudioChatMode.REASONING -> reasoningModel
            StudioChatMode.FAST -> fastModel
        }

        val chatHistory: List<Content> = historyMessages.takeLast(14).map { msg ->
            content(role = if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        return try {
            val reply = runWithFallback(primary = primary, fallback = fastModel) { model ->
                val chat = model.startChat(history = chatHistory)
                val buffer = StringBuilder()
                chat.sendMessageStream(cleanPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartial(buffer.toString())
                    }
                }
                buffer.toString().trim()
            }
            if (reply.isNotBlank()) Result.success(reply)
            else Result.failure(IllegalStateException("Model returned an empty response."))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat timed out", e)
            Result.failure(IllegalStateException("Request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeDocumentStream(
        fileBytes: ByteArray,
        mimeType: String,
        fileName: String,
        question: String,
        onPartial: (String) -> Unit
    ): Result<String> {
        if (fileBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selected file is empty."))
        }
        if (fileBytes.size > MAX_INLINE_DOC_BYTES) {
            return Result.failure(IllegalArgumentException("File exceeds 18 MB limit."))
        }
        val cleanQuestion = question.trim().ifBlank {
            "Summarize key points, important details, and action items from this file."
        }
        val safeMime = mimeType.trim().ifBlank { "application/octet-stream" }

        val promptContent = content {
            if (safeMime.startsWith("text/")) {
                val docText = String(fileBytes, Charsets.UTF_8).take(120_000)
                text("File: $fileName\n\n$docText\n\nTask: $cleanQuestion")
            } else {
                inlineData(fileBytes, safeMime)
                text("File: $fileName\nTask: $cleanQuestion")
            }
        }

        return try {
            val analysis = runWithFallback(primary = docPrimaryModel, fallback = docFallbackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartial(buffer.toString())
                    }
                }
                buffer.toString().trim()
            }
            if (analysis.isNotBlank()) Result.success(analysis)
            else Result.failure(IllegalStateException("Model returned an empty analysis."))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Document analysis timed out", e)
            Result.failure(IllegalStateException("Analysis timed out. Please try a smaller file or retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Document analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun scoreAndCategorize(inputText: String): Result<StudioScoreResult> {
        val clean = inputText.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Paste text to evaluate."))
        }
        return try {
            val rawJson = runWithFallback(primary = scorePrimaryModel, fallback = scoreFallbackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream("Evaluate and categorize this RUMIVO text:\n\n$clean").collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Model returned empty JSON."))
            }
            val json = JSONObject(rawJson)
            val tipsArr = json.optJSONArray("tips")
            val tips = buildList {
                if (tipsArr != null) {
                    for (i in 0 until tipsArr.length()) {
                        val t = tipsArr.optString(i).trim()
                        if (t.isNotEmpty()) add(t)
                    }
                }
            }
            Result.success(
                StudioScoreResult(
                    score = json.optInt("score", 0).coerceIn(0, 100),
                    decision = json.optString("decision", "NEEDS_EDIT"),
                    category = json.optString("category", "General"),
                    summary = json.optString("summary", ""),
                    tips = tips
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Scoring timed out", e)
            Result.failure(IllegalStateException("Scoring timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scoring failed", e)
            Result.failure(e)
        }
    }
}
