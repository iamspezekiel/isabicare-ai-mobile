package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.local.ChatMessageDao
import com.example.data.local.ChatMessageEntity
import com.example.domain.model.AiTool
import com.example.domain.model.ChatAttachment
import com.example.domain.model.ChatMessage
import com.example.domain.model.DailyActivityLog
import com.example.domain.model.WeeklyAnalysisResult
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.InputStream
import org.json.JSONObject

private const val TAG = "AiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_ATTACHMENT_BYTES = 15 * 1024 * 1024

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiRepository(
    private val context: Context,
    private val chatDao: ChatMessageDao
) {
    private val systemPrompt = content {
        text(
            "You are IsabiCare AI, a compassionate, medically responsible health and wellness companion tailored for users in Nigeria. " +
                "Provide clear, practical, culturally relevant guidance in plain language. Never diagnose definitively; always advise seeking urgent medical care " +
                "or dialing 112 for red-flag emergency symptoms (chest pain, difficulty breathing, severe bleeding, stroke signs, labour complications)."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val weeklySchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise 2-3 sentence overview of weekly distance and sleep trends."),
            "tip" to Schema.string(description = "One specific, actionable health and recovery tip for next week.")
        )
    )

    private fun weeklyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = weeklySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryWeeklyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = weeklyConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackWeeklyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = weeklyConfig(ThinkingLevel.MINIMAL)
        )
    }

    fun observeMessages(userId: String = "guest"): Flow<List<ChatMessage>> =
        chatDao.observeForUser(userId).map { list ->
            list.map { entity ->
                ChatMessage(
                    id = entity.id,
                    tool = AiTool.fromId(entity.toolId),
                    role = entity.role,
                    content = entity.content,
                    attachmentName = entity.attachmentName,
                    timestampMs = entity.timestampMs
                )
            }
        }

    suspend fun clearHistory(userId: String = "guest") {
        chatDao.clearForUser(userId)
    }

    suspend fun clearAllLocalCache() {
        chatDao.clearAll()
    }

    suspend fun sendMessageStream(
        userId: String = "guest",
        tool: AiTool,
        query: String,
        history: List<ChatMessage>,
        attachment: ChatAttachment?,
        onStreamingChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val toolPrefix = when (tool) {
                AiTool.GENERAL_QA -> "[Mode: General Health Q&A]"
                AiTool.SYMPTOM_CHECKER -> "[Mode: Symptom Checker — ask clarifying context & highlight red-flag warnings]"
                AiTool.PERSONALIZED_TIPS -> "[Mode: Personalized Wellness Tips]"
                AiTool.ACTIVITY_RECOMMENDATION -> "[Mode: Physical Activity & Recovery Advice]"
            }

            // Build & validate attachment BEFORE persisting user message
            val promptContent = buildAttachmentContent("$toolPrefix\n$query", attachment)

            // Ensure valid alternating history ending on model if possible
            val firebaseHistory: List<Content> = history.takeLast(10).map { msg ->
                content(role = if (msg.role == "user") "user" else "model") {
                    text(msg.content)
                }
            }

            val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val chat = model.startChat(history = firebaseHistory)
                val buffer = StringBuilder()
                chat.sendMessageStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamingChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }

            if (fullReply.isBlank()) {
                return Result.failure(IllegalStateException("IsabiCare AI returned an empty response. Please try again."))
            }

            // Persist user + model messages atomically after a valid reply
            val userTs = System.currentTimeMillis()
            chatDao.insert(
                ChatMessageEntity(
                    userId = userId,
                    toolId = tool.id,
                    role = "user",
                    content = query,
                    attachmentName = attachment?.displayName,
                    timestampMs = userTs
                )
            )
            chatDao.insert(
                ChatMessageEntity(
                    userId = userId,
                    toolId = tool.id,
                    role = "model",
                    content = fullReply,
                    timestampMs = userTs + 1L
                )
            )
            Result.success(fullReply)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI chat timed out after fallback attempt", e)
            Result.failure(IllegalStateException("Request timed out. Please check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI chat failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeWeeklyActivity(
        logs: List<DailyActivityLog>
    ): Result<WeeklyAnalysisResult> {
        return try {
            val summaryLines = logs.joinToString("\n") { day ->
                "${day.dateKey}: run=${"%.2f".format(day.runningMiles)}mi, walk=${"%.2f".format(day.walkingMiles)}mi, cycle=${"%.2f".format(day.cyclingMiles)}mi, sleep=${day.sleepMinutes}min"
            }.ifBlank { "No recorded activity in the past 7 days." }

            val prompt = "Analyze this user's 7-day fitness and sleep log and provide a supportive summary and one actionable tip:\n$summaryLines"

            val jsonString = runWithFallback(primaryWeeklyModel, fallbackWeeklyModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty activity analysis."))
            }

            val json = JSONObject(jsonString)
            val summary = json.optString("summary").ifBlank { "Your weekly movement and sleep log has been analyzed." }
            val tip = json.optString("tip").ifBlank { "Aim for 20-30 minutes of brisk walking and 7-8 hours of consistent sleep." }
            Result.success(WeeklyAnalysisResult(summary = summary, tip = tip))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Weekly activity analysis timed out", e)
            Result.failure(IllegalStateException("Analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Weekly activity analysis failed", e)
            Result.failure(e)
        }
    }

    private suspend fun buildAttachmentContent(textPrompt: String, attachment: ChatAttachment?): Content =
        withContext(Dispatchers.IO) {
            if (attachment == null) {
                return@withContext content { text(textPrompt) }
            }
            val uri = Uri.parse(attachment.uriString)
            val mime = attachment.mimeType
            if (mime.startsWith("image/")) {
                val bitmap = decodeScaledBitmap(uri)
                    ?: throw IllegalArgumentException("Could not read image attachment '${attachment.displayName}'.")
                return@withContext content {
                    image(bitmap)
                    text(textPrompt)
                }
            } else {
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    readStreamBounded(stream, MAX_ATTACHMENT_BYTES, attachment.displayName)
                } ?: throw IllegalArgumentException("Could not read file attachment '${attachment.displayName}'.")

                return@withContext content {
                    inlineData(bytes, mime.ifBlank { "application/pdf" })
                    text(textPrompt)
                }
            }
        }

    private fun readStreamBounded(
        stream: InputStream,
        maxBytes: Int,
        displayName: String
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Attachment '$displayName' exceeds the 15 MB limit.")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? = try {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return null
        val maxDim = 1024
        if (raw.width <= maxDim && raw.height <= maxDim) return raw
        val scale = maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat()
        Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1), true)
    } catch (_: Exception) {
        null
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
