package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LimaAiRepository
import com.example.automation.LimaAccessibilityService
import com.example.automation.LimaNotificationListenerService
import com.example.data.local.AiMemoryEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.LimaDatabase
import com.example.data.local.SettingsDataStore
import com.example.device.DeviceController
import com.example.device.DeviceExecutionResult
import com.example.model.AssistantMood
import com.example.model.CommandActionType
import com.example.model.CommandPlan
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LimaSettings
import com.example.model.LimaThemePreset
import com.example.model.PendingConfirmation
import com.example.model.VoiceLanguage
import com.example.voice.VoiceAndTtsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "LimaViewModel"

class LimaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LimaDatabase.getInstance(application)
    private val chatDao = database.chatMessageDao()
    private val memoryDao = database.aiMemoryDao()
    private val settingsStore = SettingsDataStore(application)
    private val aiRepository = LimaAiRepository()
    private val deviceController = DeviceController(application)

    private val voiceManager = VoiceAndTtsManager(
        context = application,
        scope = viewModelScope,
        onFinalTranscript = { transcript ->
            handleVoiceTranscript(transcript)
        }
    )

    val settings: StateFlow<LimaSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LimaSettings())

    val messages: StateFlow<List<ChatMessageEntity>> = chatDao.observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memories: StateFlow<List<AiMemoryEntity>> = memoryDao.observeMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isListening: StateFlow<Boolean> = voiceManager.isListening
    val isSpeaking: StateFlow<Boolean> = voiceManager.isSpeaking
    val voiceAmplitude: StateFlow<Float> = voiceManager.amplitude
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val voiceError: StateFlow<String?> = voiceManager.voiceError
    val bengaliVoiceAvailable: StateFlow<Boolean> = voiceManager.bengaliVoiceAvailable
    val notificationSummaries: StateFlow<List<String>> = LimaNotificationListenerService.summaries

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _statusLine = MutableStateFlow("Core Online • Ready for command")
    val statusLine: StateFlow<String> = _statusLine.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _telemetry = MutableStateFlow(deviceController.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _clockTime = MutableStateFlow("")
    val clockTime: StateFlow<String> = _clockTime.asStateFlow()

    private val _clockDate = MutableStateFlow("")
    val clockDate: StateFlow<String> = _clockDate.asStateFlow()

    val mood: StateFlow<AssistantMood> = combine(
        settings,
        isListening,
        _isThinking,
        isSpeaking
    ) { currentSettings, listening, thinking, speaking ->
        when {
            currentSettings.emergencyStopped -> AssistantMood.EMERGENCY_STOPPED
            listening -> AssistantMood.LISTENING
            thinking -> AssistantMood.THINKING
            speaking -> AssistantMood.SPEAKING
            else -> AssistantMood.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AssistantMood.IDLE)

    private var activeAiJob: Job? = null

    init {
        startTelemetryAndClockLoop()
        refreshInstalledApps()
    }

    private fun startTelemetryAndClockLoop() {
        viewModelScope.launch {
            val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val dateFmt = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
            while (true) {
                val now = Date()
                _clockTime.value = timeFmt.format(now)
                _clockDate.value = dateFmt.format(now).uppercase()
                _telemetry.value = deviceController.readTelemetry()
                delay(1_000L)
            }
        }
    }

    fun refreshTelemetry() {
        _telemetry.value = deviceController.readTelemetry()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                deviceController.getInstalledLaunchableApps()
            }
            _installedApps.value = apps
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun startVoiceListening() {
        if (settings.value.emergencyStopped) {
            _statusLine.value = "Emergency Stop active. Resume system before listening."
            return
        }
        _errorMessage.value = null
        _statusLine.value = "Listening (${settings.value.voiceLanguage.label})..."
        voiceManager.startListening(settings.value.voiceLanguage)
    }

    fun stopVoiceListening() {
        voiceManager.stopListening()
        _statusLine.value = "Voice capture paused"
    }

    fun interruptSpeaking() {
        voiceManager.interruptSpeaking()
        _statusLine.value = "Speech interrupted"
    }

    fun triggerEmergencyStop() {
        activeAiJob?.cancel()
        activeAiJob = null
        _isThinking.value = false
        _streamingReply.value = ""
        _pendingConfirmation.value = null
        voiceManager.cancelAll()
        viewModelScope.launch {
            settingsStore.setEmergencyStopped(true)
            settingsStore.setContinuousListening(false)
        }
        _statusLine.value = "EMERGENCY STOP ENGAGED — All automation & audio halted"
    }

    fun resumeFromEmergencyStop() {
        viewModelScope.launch {
            settingsStore.setEmergencyStopped(false)
        }
        _statusLine.value = "Core Reactivated • Ready"
    }

    private fun handleVoiceTranscript(transcript: String) {
        val currentSettings = settings.value
        if (currentSettings.emergencyStopped) return

        // If continuous mode + wake word filter is enabled, check for "lima" / "লিমা" / "लीमा"
        val lower = transcript.lowercase()
        val containsWakeWord = lower.contains("lima") ||
            transcript.contains("লিমা") ||
            transcript.contains("लीमा")

        if (currentSettings.continuousListening && currentSettings.wakeWordEnabled && !containsWakeWord) {
            _statusLine.value = "Wake word \"Lima\" not heard — awaiting command"
            scheduleContinuousRestartIfNeeded()
            return
        }

        val cleanedCommand = transcript
            .replace(Regex("(?i)^(hey\\s+)?lima[,:\\s]*"), "")
            .replace("লিমা", "")
            .replace("लीमा", "")
            .trim()
            .ifBlank { transcript }

        submitCommandOrQuery(cleanedCommand, isVoiceInitiated = true)
    }

    fun submitCommandOrQuery(input: String, isVoiceInitiated: Boolean = false) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return
        if (settings.value.emergencyStopped) {
            _errorMessage.value = "Emergency Stop is active. Tap Resume System to re-enable LIMA."
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _errorMessage.value = null
            _isThinking.value = true
            _statusLine.value = "Processing: \"$trimmed\""

            try {
                val recentHistory = chatDao.getRecentMessages(10).reversed()
                val activeMemories = if (settings.value.memoryEnabled) {
                    memoryDao.getActiveMemories()
                } else {
                    emptyList()
                }

                chatDao.insertMessage(
                    ChatMessageEntity(
                        isUser = true,
                        text = trimmed,
                        languageTag = settings.value.voiceLanguage.localeTag
                    )
                )

                val plan = aiRepository.interpretCommand(
                    userInput = trimmed,
                    recentHistory = recentHistory,
                    memories = activeMemories,
                    preferredLanguage = settings.value.voiceLanguage,
                    accessibilityEnabled = deviceController.isAccessibilityServiceEnabled(),
                    customApiKey = settings.value.customGeminiApiKey
                )

                // Save memory if requested by user and memory is enabled
                if (plan.memoryToSave.isNotBlank() && settings.value.memoryEnabled) {
                    memoryDao.insertMemory(
                        AiMemoryEntity(
                            category = "User Note",
                            content = plan.memoryToSave.trim()
                        )
                    )
                }

                if (plan.requiresConfirmation || plan.actionType == CommandActionType.SENSITIVE_CONFIRMATION) {
                    _pendingConfirmation.value = PendingConfirmation(
                        title = "Authorization Required",
                        description = plan.confirmationPrompt.ifBlank {
                            "Confirm sensitive action requested: \"$trimmed\""
                        },
                        plan = plan
                    )
                    val promptText = plan.spokenReply.ifBlank {
                        "Please confirm this sensitive action on screen before I proceed."
                    }
                    chatDao.insertMessage(
                        ChatMessageEntity(
                            isUser = false,
                            text = promptText,
                            languageTag = plan.replyLanguageTag,
                            actionBadge = "CONFIRMATION"
                        )
                    )
                    if (settings.value.ttsEnabled) {
                        voiceManager.speak(promptText, plan.replyLanguageTag, settings.value.ttsRate)
                    }
                    _statusLine.value = "Awaiting user authorization"
                } else {
                    val execResult = executePlan(plan)
                    val finalReply = if (plan.actionType == CommandActionType.NONE) {
                        plan.spokenReply
                    } else if (execResult.success) {
                        "${plan.spokenReply}\n[${execResult.message}]"
                    } else {
                        "${execResult.message}"
                    }

                    val spokenText = if (plan.actionType == CommandActionType.NONE || execResult.success) {
                        plan.spokenReply
                    } else {
                        execResult.message
                    }

                    chatDao.insertMessage(
                        ChatMessageEntity(
                            isUser = false,
                            text = finalReply,
                            languageTag = plan.replyLanguageTag,
                            actionBadge = if (plan.actionType == CommandActionType.NONE) "" else plan.actionType.name
                        )
                    )
                    _statusLine.value = execResult.message.ifBlank { "Ready" }

                    if (settings.value.ttsEnabled) {
                        voiceManager.speak(spokenText, plan.replyLanguageTag, settings.value.ttsRate)
                    }
                }

                if (isVoiceInitiated) {
                    scheduleContinuousRestartIfNeeded()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command interpretation failed", e)
                val errMsg = e.localizedMessage ?: "AI Brain request failed."
                _errorMessage.value = errMsg
                _statusLine.value = "AI Error"
            } finally {
                _isThinking.value = false
                refreshTelemetry()
            }
        }
    }

    fun sendStreamingChat(input: String) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return
        if (settings.value.emergencyStopped) {
            _errorMessage.value = "Emergency Stop is active. Resume system first."
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _errorMessage.value = null
            _isThinking.value = true
            _streamingReply.value = ""
            _statusLine.value = "Streaming neural response..."

            try {
                val recentHistory = chatDao.getRecentMessages(12).reversed()
                val activeMemories = if (settings.value.memoryEnabled) {
                    memoryDao.getActiveMemories()
                } else {
                    emptyList()
                }

                chatDao.insertMessage(
                    ChatMessageEntity(
                        isUser = true,
                        text = trimmed,
                        languageTag = settings.value.voiceLanguage.localeTag
                    )
                )

                val buffer = StringBuilder()
                aiRepository.streamChatReply(
                    userInput = trimmed,
                    recentHistory = recentHistory,
                    memories = activeMemories,
                    preferredLanguage = settings.value.voiceLanguage,
                    customApiKey = settings.value.customGeminiApiKey
                ).collect { accumulated ->
                    buffer.clear()
                    buffer.append(accumulated)
                    _streamingReply.value = accumulated
                }

                val finalReply = buffer.toString().trim()
                if (finalReply.isNotBlank()) {
                    chatDao.insertMessage(
                        ChatMessageEntity(
                            isUser = false,
                            text = finalReply,
                            languageTag = settings.value.voiceLanguage.localeTag
                        )
                    )
                    if (settings.value.ttsEnabled) {
                        voiceManager.speak(finalReply, settings.value.voiceLanguage.localeTag, settings.value.ttsRate)
                    }
                }
                _streamingReply.value = ""
                _statusLine.value = "Ready"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Streaming chat failed", e)
                _streamingReply.value = ""
                _errorMessage.value = e.localizedMessage ?: "AI Chat failed."
                _statusLine.value = "AI Error"
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            val result = executePlan(pending.plan.copy(requiresConfirmation = false))
            chatDao.insertMessage(
                ChatMessageEntity(
                    isUser = false,
                    text = "Authorized: ${result.message}",
                    actionBadge = "AUTHORIZED"
                )
            )
            _statusLine.value = result.message
        }
    }

    fun cancelPendingAction() {
        _pendingConfirmation.value = null
        viewModelScope.launch {
            chatDao.insertMessage(
                ChatMessageEntity(
                    isUser = false,
                    text = "Action cancelled by user.",
                    actionBadge = "CANCELLED"
                )
            )
        }
        _statusLine.value = "Action cancelled"
    }

    private fun executePlan(plan: CommandPlan): DeviceExecutionResult {
        if (settings.value.emergencyStopped) {
            return DeviceExecutionResult(false, "Blocked: Emergency Stop is engaged.")
        }
        return when (plan.actionType) {
            CommandActionType.NONE -> DeviceExecutionResult(true, "Conversation response ready.")
            CommandActionType.OPEN_YOUTUBE -> deviceController.openYouTube()
            CommandActionType.SEARCH_YOUTUBE -> deviceController.searchYouTube(plan.query.ifBlank { plan.target })
            CommandActionType.OPEN_CHROME -> deviceController.openChrome()
            CommandActionType.OPEN_SETTINGS -> deviceController.openSettings()
            CommandActionType.OPEN_CAMERA -> deviceController.openCamera()
            CommandActionType.OPEN_GALLERY -> deviceController.openGallery()
            CommandActionType.OPEN_APP -> deviceController.openAppByName(plan.target)
            CommandActionType.ADJUST_VOLUME -> deviceController.adjustVolume(plan.directionOrMode)
            CommandActionType.MEDIA_CONTROL -> deviceController.controlMedia(plan.directionOrMode)
            CommandActionType.TOGGLE_FLASHLIGHT -> {
                val on = when (plan.directionOrMode.lowercase()) {
                    "on", "enable", "true" -> true
                    "off", "disable", "false" -> false
                    else -> null
                }
                deviceController.toggleFlashlight(on)
            }
            CommandActionType.ACCESSIBILITY_HOME -> runAccessibilityAction { it.performHome() }
            CommandActionType.ACCESSIBILITY_BACK -> runAccessibilityAction { it.performBack() }
            CommandActionType.ACCESSIBILITY_RECENTS -> runAccessibilityAction { it.performRecents() }
            CommandActionType.ACCESSIBILITY_SCROLL -> {
                val forward = !plan.directionOrMode.lowercase().contains("up")
                runAccessibilityAction { it.scrollScreen(forward) }
            }
            CommandActionType.ACCESSIBILITY_TAP -> runAccessibilityAction { it.tapElementByLabel(plan.target) }
            CommandActionType.ACCESSIBILITY_TYPE -> runAccessibilityAction {
                it.enterTextIntoField(plan.textInput.ifBlank { plan.query }, plan.target)
            }
            CommandActionType.ACCESSIBILITY_READ_SCREEN -> runAccessibilityAction { it.readVisibleScreenText() }
            CommandActionType.READ_NOTIFICATIONS -> {
                if (!deviceController.isNotificationListenerEnabled()) {
                    DeviceExecutionResult(
                        false,
                        "Notification Listener access is not enabled. Enable it in Settings > Device Control."
                    )
                } else {
                    val items = LimaNotificationListenerService.summaries.value
                    if (items.isEmpty()) {
                        DeviceExecutionResult(true, "No active notifications right now.")
                    } else {
                        DeviceExecutionResult(true, "Active notifications: ${items.joinToString(" | ")}")
                    }
                }
            }
            CommandActionType.SAVE_MEMORY -> DeviceExecutionResult(true, "Saved to LIMA AI Memory.")
            CommandActionType.SENSITIVE_CONFIRMATION -> DeviceExecutionResult(false, "Requires explicit user confirmation.")
            CommandActionType.UNSUPPORTED -> DeviceExecutionResult(
                false,
                plan.spokenReply.ifBlank { "This operation is restricted or unsupported on Android." }
            )
        }
    }

    private fun runAccessibilityAction(
        block: (LimaAccessibilityService) -> com.example.automation.AutomationResult
    ): DeviceExecutionResult {
        val service = LimaAccessibilityService.instance
        if (service == null || !deviceController.isAccessibilityServiceEnabled()) {
            return DeviceExecutionResult(
                false,
                "Accessibility Service is disabled. Enable \"LIMA AI Device Automation\" in Settings to use screen automation."
            )
        }
        val res = block(service)
        return DeviceExecutionResult(res.success, res.message)
    }

    private fun scheduleContinuousRestartIfNeeded() {
        viewModelScope.launch {
            if (!settings.value.continuousListening || settings.value.emergencyStopped) return@launch
            // Wait for TTS playback to finish before re-opening microphone
            var waitCycles = 0
            while (voiceManager.isSpeaking.value && waitCycles < 60) {
                delay(250L)
                waitCycles++
            }
            delay(400L)
            if (settings.value.continuousListening && !settings.value.emergencyStopped && !voiceManager.isListening.value) {
                startVoiceListening()
            }
        }
    }

    // Direct Device Control Actions from Dashboard
    fun toggleFlashlightManual() {
        val res = deviceController.toggleFlashlight()
        _statusLine.value = res.message
        refreshTelemetry()
    }

    fun setVolumeManual(percent: Int) {
        val res = deviceController.setVolumePercent(percent)
        _statusLine.value = res.message
        refreshTelemetry()
    }

    fun mediaControlManual(action: String) {
        val res = deviceController.controlMedia(action)
        _statusLine.value = res.message
        refreshTelemetry()
    }

    fun launchInstalledApp(app: InstalledAppInfo) {
        val res = deviceController.launchPackage(app.packageName, app.appName)
        _statusLine.value = res.message
    }

    fun executeDirectAccessibilityTest(type: CommandActionType, arg: String = "") {
        val plan = CommandPlan(
            actionType = type,
            target = arg,
            textInput = arg,
            directionOrMode = arg
        )
        val res = executePlan(plan)
        _statusLine.value = res.message
        refreshTelemetry()
    }

    fun openAccessibilitySettings() = deviceController.openAccessibilitySettings()
    fun openNotificationListenerSettings() = deviceController.openNotificationListenerSettings()

    // Settings & Memory controls
    fun setVoiceLanguage(language: VoiceLanguage) = viewModelScope.launch {
        settingsStore.setVoiceLanguage(language)
    }

    fun setContinuousListening(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setContinuousListening(enabled)
        if (!enabled) voiceManager.stopListening()
    }

    fun setWakeWordEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setWakeWordEnabled(enabled)
    }

    fun setTtsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setTtsEnabled(enabled)
        if (!enabled) voiceManager.interruptSpeaking()
    }

    fun setTtsRate(rate: Float) = viewModelScope.launch {
        settingsStore.setTtsRate(rate)
    }

    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setMemoryEnabled(enabled)
    }

    fun setThemePreset(preset: LimaThemePreset) = viewModelScope.launch {
        settingsStore.setThemePreset(preset)
        _statusLine.value = "Theme switched to ${preset.displayName}"
    }

    fun cycleThemePreset() {
        val entries = LimaThemePreset.entries
        val nextIndex = (entries.indexOf(settings.value.themePreset) + 1) % entries.size
        setThemePreset(entries[nextIndex])
    }

    fun setCustomGeminiApiKey(apiKey: String) = viewModelScope.launch {
        settingsStore.setCustomGeminiApiKey(apiKey)
        _statusLine.value = if (apiKey.isBlank()) "Cleared custom Gemini key" else "Saved custom Gemini key"
    }

    fun addMemory(category: String, content: String) = viewModelScope.launch {
        if (content.isNotBlank()) {
            memoryDao.insertMemory(AiMemoryEntity(category = category.ifBlank { "Note" }, content = content.trim()))
        }
    }

    fun toggleMemoryItem(id: Long, enabled: Boolean) = viewModelScope.launch {
        memoryDao.setMemoryEnabled(id, enabled)
    }

    fun deleteMemoryItem(id: Long) = viewModelScope.launch {
        memoryDao.deleteMemoryById(id)
    }

    fun clearAllMemories() = viewModelScope.launch {
        memoryDao.clearAll()
    }

    fun clearChatHistory() = viewModelScope.launch {
        chatDao.clearAll()
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
