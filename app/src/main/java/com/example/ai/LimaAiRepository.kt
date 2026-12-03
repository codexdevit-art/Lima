package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.AiMemoryEntity
import com.example.data.local.ChatMessageEntity
import com.example.model.CommandActionType
import com.example.model.CommandPlan
import com.example.model.VoiceLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

private const val TAG = "LimaAiRepository"
private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
private const val PRIMARY_MODEL = "gemini-2.5-flash"
private const val FALLBACK_MODEL = "gemini-2.5-flash-lite"

class LimaAiRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun resolveApiKey(customKey: String): String {
        val cleanedCustom = customKey.trim()
        if (cleanedCustom.isNotEmpty()) return cleanedCustom

        val buildKey = BuildConfig.GEMINI_API_KEY.trim()
        if (buildKey.isNotEmpty() && buildKey != "MY_GEMINI_API_KEY") {
            return buildKey
        }
        throw IllegalStateException(
            "Gemini API key not configured. Add GEMINI_API_KEY in AI Studio Secrets or enter your key in Settings > AI Engine."
        )
    }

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
4. Keep spokenReply concise, intelligent, and helpful, matching the user's language (Bengali script for Bengali/Banglish, Hindi Devanagari/natural Hindi for Hindi, English for English).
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

    private fun buildCommandResponseSchemaJson(): JSONObject {
        val actionEnum = JSONArray(CommandActionType.entries.map { it.name })
        val properties = JSONObject().apply {
            put("actionType", JSONObject().apply {
                put("type", "STRING")
                put("enum", actionEnum)
                put("description", "Android command or NONE for conversation")
            })
            put("target", JSONObject().apply { put("type", "STRING"); put("nullable", true) })
            put("query", JSONObject().apply { put("type", "STRING"); put("nullable", true) })
            put("textInput", JSONObject().apply { put("type", "STRING"); put("nullable", true) })
            put("directionOrMode", JSONObject().apply { put("type", "STRING"); put("nullable", true) })
            put("requiresConfirmation", JSONObject().apply { put("type", "BOOLEAN") })
            put("confirmationPrompt", JSONObject().apply { put("type", "STRING"); put("nullable", true) })
            put("spokenReply", JSONObject().apply { put("type", "STRING") })
            put("replyLanguageTag", JSONObject().apply { put("type", "STRING") })
            put("memoryToSave", JSONObject().apply { put("type", "STRING"); put("nullable", true) })
        }
        val required = JSONArray(listOf("actionType", "requiresConfirmation", "spokenReply", "replyLanguageTag"))
        return JSONObject().apply {
            put("type", "OBJECT")
            put("properties", properties)
            put("required", required)
        }
    }

    private fun buildRequestBody(
        userInput: String,
        recentHistory: List<ChatMessageEntity>,
        systemInstruction: String,
        structuredCommand: Boolean
    ): String {
        val contents = JSONArray()
        for (msg in recentHistory) {
            contents.put(JSONObject().apply {
                put("role", if (msg.isUser) "user" else "model")
                put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
            })
        }
        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", userInput)))
        })

        val generationConfig = JSONObject().apply {
            put("maxOutputTokens", 4096)
            if (structuredCommand) {
                put("responseMimeType", "application/json")
                put("responseSchema", buildCommandResponseSchemaJson())
            }
        }

        return JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            })
            put("contents", contents)
            put("generationConfig", generationConfig)
        }.toString()
    }

    private fun isTransientHttpCode(code: Int): Boolean = code == 429 || code == 503 || code == 504

    private fun executeUnaryWithFallback(apiKey: String, payloadJson: String): String {
        val models = listOf(PRIMARY_MODEL, FALLBACK_MODEL)
        var lastError: Exception? = null
        for ((index, model) in models.withIndex()) {
            val url = "$GEMINI_BASE_URL/$model:generateContent"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val msg = parseApiErrorMessage(raw, response.code)
                        if (isTransientHttpCode(response.code) && index == 0) {
                            Log.w(TAG, "Primary model $model failed transiently (${response.code}); falling back")
                            lastError = IllegalStateException(msg)
                            return@use
                        }
                        throw IllegalStateException(msg)
                    }
                    val text = extractTextFromCandidateJson(raw)
                    if (text.isNotBlank()) return text
                    throw IllegalStateException("Gemini returned an empty response.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (index == 0 && e !is IllegalStateException) {
                    Log.w(TAG, "Primary model $model network failure; trying fallback", e)
                } else if (index == models.lastIndex || (e is IllegalStateException && !e.message.orEmpty().contains("429") && !e.message.orEmpty().contains("503"))) {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("Gemini API request failed.")
    }

    suspend fun interpretCommand(
        userInput: String,
        recentHistory: List<ChatMessageEntity>,
        memories: List<AiMemoryEntity>,
        preferredLanguage: VoiceLanguage,
        accessibilityEnabled: Boolean,
        customApiKey: String
    ): CommandPlan = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customApiKey)
        val sysText = buildSystemInstructionText(memories, preferredLanguage, accessibilityEnabled)
        val payload = buildRequestBody(
            userInput = userInput,
            recentHistory = recentHistory.takeLast(8),
            systemInstruction = sysText,
            structuredCommand = true
        )

        val jsonString = executeUnaryWithFallback(apiKey, payload)
        val json = JSONObject(jsonString)
        val actionStr = json.optString("actionType", CommandActionType.NONE.name)
        val actionType = runCatching { CommandActionType.valueOf(actionStr) }
            .getOrDefault(CommandActionType.NONE)

        CommandPlan(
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
        preferredLanguage: VoiceLanguage,
        customApiKey: String
    ): Flow<String> = flow {
        val apiKey = resolveApiKey(customApiKey)
        val memoryBlock = if (memories.isEmpty()) "None" else memories.joinToString("; ") { it.content }
        val sysText = """
You are LIMA AI, a brilliant, futuristic JARVIS-inspired Android companion.
Fluently converse in Bengali, Hindi, and English based on the user's language.
Preferred language setting: ${preferredLanguage.label}.
Remembered context: $memoryBlock.
Be concise, insightful, and honest about Android security boundaries.
        """.trimIndent()

        val payload = buildRequestBody(
            userInput = userInput,
            recentHistory = recentHistory.takeLast(12),
            systemInstruction = sysText,
            structuredCommand = false
        )

        val models = listOf(PRIMARY_MODEL, FALLBACK_MODEL)
        var succeeded = false
        var lastException: Exception? = null

        for ((idx, model) in models.withIndex()) {
            val url = "$GEMINI_BASE_URL/$model:streamGenerateContent?alt=sse"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", apiKey)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        val msg = parseApiErrorMessage(errBody, response.code)
                        if (isTransientHttpCode(response.code) && idx == 0) {
                            lastException = IllegalStateException(msg)
                            return@use
                        }
                        throw IllegalStateException(msg)
                    }

                    val body = response.body ?: throw IllegalStateException("Empty stream body from Gemini.")
                    val buffer = StringBuilder()
                    BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            currentCoroutineContext().ensureActive()
                            val trimmed = line?.trim().orEmpty()
                            if (trimmed.startsWith("data:")) {
                                val dataPayload = trimmed.removePrefix("data:").trim()
                                if (dataPayload.isNotEmpty() && dataPayload != "[DONE]") {
                                    val delta = extractTextFromCandidateJson(dataPayload)
                                    if (delta.isNotEmpty()) {
                                        buffer.append(delta)
                                        emit(buffer.toString())
                                    }
                                }
                            }
                        }
                    }

                    if (buffer.isBlank()) {
                        throw IllegalStateException("Gemini stream returned no text.")
                    }
                    succeeded = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastException = e
                if (idx == models.lastIndex || (e is IllegalStateException && !isTransientMessage(e.message))) {
                    throw e
                }
            }

            if (succeeded) break
        }

        if (!succeeded) {
            throw lastException ?: IllegalStateException("Gemini streaming failed.")
        }
    }.flowOn(Dispatchers.IO)

    private fun isTransientMessage(message: String?): Boolean {
        val m = message.orEmpty()
        return "429" in m || "503" in m || "504" in m
    }

    private fun parseApiErrorMessage(rawBody: String, code: Int): String {
        val parsed = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull()
        return if (!parsed.isNullOrBlank()) {
            "Gemini API ($code): $parsed"
        } else {
            "Gemini API request failed with HTTP $code."
        }
    }

    private fun extractTextFromCandidateJson(rawJson: String): String {
        return runCatching {
            val root = JSONObject(rawJson)
            val candidates = root.optJSONArray("candidates") ?: return@runCatching ""
            if (candidates.length() == 0) return@runCatching ""
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return@runCatching ""
            buildString {
                for (i in 0 until parts.length()) {
                    val t = parts.getJSONObject(i).optString("text", "")
                    if (t.isNotEmpty()) append(t)
                }
            }
        }.getOrDefault("")
    }
}
