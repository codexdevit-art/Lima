package com.example.ai

import android.util.Log
import com.example.data.local.AiMemoryEntity
import com.example.data.local.ChatMessageEntity
import com.example.model.CommandActionType
import com.example.model.CommandPlan
import com.example.model.VoiceLanguage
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "LimaAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded"
)

class LimaAiRepository {

    private val commandPlanSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = CommandActionType.entries.map { it.name },
                description = "The Android device command or assistant action to perform, or NONE for pure conversation."
            ),
            "target" to Schema.string(
                description = "Target app name, UI element label, or setting name if applicable.",
                nullable = true
            ),
            "query" to Schema.string(
                description = "Search query (e.g. for YouTube) if applicable.",
                nullable = true
            ),
            "textInput" to Schema.string(
                description = "Text to type into a UI field if applicable.",
                nullable = true
            ),
            "directionOrMode" to Schema.string(
                description = "Direction/mode such as up, down, mute, max, on, off, play, pause, next, previous.",
                nullable = true
            ),
            "requiresConfirmation" to Schema.boolean(
                description = "True if the request involves sensitive actions like sending messages, deleting files, purchases, or calls."
            ),
            "confirmationPrompt" to Schema.string(
                description = "Human-readable confirmation question when requiresConfirmation is true.",
                nullable = true
            ),
            "spokenReply" to Schema.string(
                description = "Natural, concise response in the user's language (Bengali, Hindi, or English)."
            ),
            "replyLanguageTag" to Schema.string(
                description = "BCP-47 language tag for TTS matching spokenReply: bn-BD, hi-IN, or en-US."
            ),
            "memoryToSave" to Schema.string(
                description = "Short personal preference or fact to remember if the user explicitly asked to remember something, else empty.",
                nullable = true
            )
        ),
        optionalProperties = listOf(
            "target",
            "query",
            "textInput",
            "directionOrMode",
            "confirmationPrompt",
            "memoryToSave"
        )
    )

    private fun buildSystemInstructionText(
        memories: List<AiMemoryEntity>,
        preferredLanguage: VoiceLanguage,
        accessibilityEnabled: Boolean
    ): String {
        val memoryBlock = if (memories.isEmpty()) {
            "None saved."
        } else {
            memories.joinToString("\n") { "- [${it.category}] ${it.content}" }
        }
        return """
You are LIMA, an advanced JARVIS-inspired Android AI assistant.
You fluently understand and respond in Bengali (including Banglish like "Lima, YouTube kholo"), Hindi (including Hinglish like "YouTube par Arijit Singh songs search karo" or "Volume kam karo"), and English.
User preferred voice setting: ${preferredLanguage.label} (${preferredLanguage.localeTag}).
Accessibility Service authorized by user: $accessibilityEnabled.

User AI Memory context (use naturally when relevant):
$memoryBlock

SAFETY & HONESTY RULES:
1. Never claim an action succeeded if it is unsupported or requires confirmation.
2. For sensitive actions (sending messages/emails, deleting files/data, making purchases, placing calls, changing security settings), set actionType=SENSITIVE_CONFIRMATION and requiresConfirmation=true with a clear confirmationPrompt.
3. Never attempt to bypass lock screens, permission dialogs, passwords, or banking security; if asked, set actionType=UNSUPPORTED and politely explain why.
4. Keep spokenReply concise, intelligent, and helpful, matching the user's language (Bengali script for Bengali/Banglish or natural romanized if clearer—prefer Bengali script when user uses Bengali, Hindi Devanagari/natural Hindi for Hindi, English for English).
5. Map device commands cleanly:
   - "YouTube kholo" / "open YouTube" -> OPEN_YOUTUBE
   - "YouTube par X search karo" / "search X on YouTube" -> SEARCH_YOUTUBE with query="X"
   - "open Chrome" / "Chrome kholo" -> OPEN_CHROME
   - "open Settings" -> OPEN_SETTINGS
   - "open Camera" -> OPEN_CAMERA
   - "open Gallery" -> OPEN_GALLERY
   - "open <app>" -> OPEN_APP with target="<app>"
   - "volume up/down/mute/kam karo/barao" -> ADJUST_VOLUME with directionOrMode="up"|"down"|"mute"
   - "play/pause/next/previous music" -> MEDIA_CONTROL with directionOrMode="play"|"pause"|"next"|"previous"
   - "flashlight on/off" / "torch on/off" -> TOGGLE_FLASHLIGHT with directionOrMode="on"|"off"
   - "go home" -> ACCESSIBILITY_HOME
   - "go back" -> ACCESSIBILITY_BACK
   - "recent apps" -> ACCESSIBILITY_RECENTS
   - "scroll down/up" -> ACCESSIBILITY_SCROLL with directionOrMode="down"|"up"
   - "tap <label>" -> ACCESSIBILITY_TAP with target="<label>"
   - "type <text>" -> ACCESSIBILITY_TYPE with textInput="<text>"
   - "read screen" -> ACCESSIBILITY_READ_SCREEN
   - "read notifications" -> READ_NOTIFICATIONS
   - "remember that ..." -> SAVE_MEMORY with memoryToSave="..."
   - General conversation -> NONE
        """.trimIndent()
    }

    private fun createCommandModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = commandPlanSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemInstructionText) }
    )

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemInstructionText) }
    )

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
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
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
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun interpretCommand(
        userInput: String,
        recentHistory: List<ChatMessageEntity>,
        memories: List<AiMemoryEntity>,
        preferredLanguage: VoiceLanguage,
        accessibilityEnabled: Boolean
    ): CommandPlan {
        val sysText = buildSystemInstructionText(memories, preferredLanguage, accessibilityEnabled)
        val primary by lazy {
            createCommandModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysText)
        }
        val fallback by lazy {
            createCommandModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysText)
        }

        val historyContents: List<Content> = recentHistory.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        val jsonString = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = historyContents)
            val buffer = StringBuilder()
            chat.sendMessageStream(userInput).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("LIMA AI returned an empty command response.")
        }

        val json = JSONObject(jsonString)
        val actionStr = json.optString("actionType", CommandActionType.NONE.name)
        val actionType = runCatching { CommandActionType.valueOf(actionStr) }
            .getOrDefault(CommandActionType.NONE)

        return CommandPlan(
            actionType = actionType,
            target = json.optString("target", ""),
            query = json.optString("query", ""),
            textInput = json.optString("textInput", ""),
            directionOrMode = json.optString("directionOrMode", ""),
            requiresConfirmation = json.optBoolean("requiresConfirmation", false),
            confirmationPrompt = json.optString("confirmationPrompt", ""),
            spokenReply = json.optString("spokenReply", "Ready."),
            replyLanguageTag = json.optString("replyLanguageTag", "en-US"),
            memoryToSave = json.optString("memoryToSave", "")
        )
    }

    fun streamChatReply(
        userInput: String,
        recentHistory: List<ChatMessageEntity>,
        memories: List<AiMemoryEntity>,
        preferredLanguage: VoiceLanguage
    ): Flow<String> = flow {
        val memoryBlock = if (memories.isEmpty()) "None" else memories.joinToString("; ") { it.content }
        val sysText = """
You are LIMA AI, a brilliant, futuristic JARVIS-inspired Android companion.
Fluently converse in Bengali, Hindi, and English based on the user's language.
Preferred language setting: ${preferredLanguage.label}.
Remembered context: $memoryBlock.
Be concise, insightful, and honest about Android security boundaries.
        """.trimIndent()

        val primary by lazy {
            createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysText)
        }
        val fallback by lazy {
            createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysText)
        }

        val historyContents: List<Content> = recentHistory.takeLast(12).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        val fullReply = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = historyContents)
            val buffer = StringBuilder()
            chat.sendMessageStream(userInput).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullReply.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
    }
}
