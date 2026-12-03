package com.example.model

enum class AssistantMood {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    EMERGENCY_STOPPED
}

enum class LimaThemePreset(
    val displayName: String,
    val subtitle: String
) {
    JARVIS_CYAN("JARVIS Cyan", "Classic Stark Arc HUD"),
    CYBER_ROSE("Cyber Rose", "Neon Magenta Pulse"),
    QUANTUM_EMERALD("Quantum Emerald", "Bio-Matrix Core"),
    STARK_MARK("Stark Gold", "Titanium & Gold Armor"),
    SOLARIS_VIOLET("Solaris Violet", "Deep Plasma Nebula")
}

enum class VoiceLanguage(
    val label: String,
    val nativeLabel: String,
    val localeTag: String
) {
    AUTO("Auto (BN/HI/EN)", "Multi", "en-IN"),
    BENGALI("Bengali", "বাংলা", "bn-BD"),
    HINDI("Hindi", "हिन्दी", "hi-IN"),
    ENGLISH("English", "English", "en-US")
}

enum class CommandActionType {
    NONE,
    OPEN_APP,
    OPEN_YOUTUBE,
    SEARCH_YOUTUBE,
    OPEN_CHROME,
    OPEN_SETTINGS,
    OPEN_CAMERA,
    OPEN_GALLERY,
    ADJUST_VOLUME,
    MEDIA_CONTROL,
    TOGGLE_FLASHLIGHT,
    ACCESSIBILITY_HOME,
    ACCESSIBILITY_BACK,
    ACCESSIBILITY_RECENTS,
    ACCESSIBILITY_SCROLL,
    ACCESSIBILITY_TAP,
    ACCESSIBILITY_TYPE,
    ACCESSIBILITY_READ_SCREEN,
    READ_NOTIFICATIONS,
    SAVE_MEMORY,
    SENSITIVE_CONFIRMATION,
    UNSUPPORTED
}

data class CommandPlan(
    val actionType: CommandActionType = CommandActionType.NONE,
    val target: String = "",
    val query: String = "",
    val textInput: String = "",
    val directionOrMode: String = "",
    val requiresConfirmation: Boolean = false,
    val confirmationPrompt: String = "",
    val spokenReply: String = "",
    val replyLanguageTag: String = "en-US",
    val memoryToSave: String = ""
)

data class PendingConfirmation(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val description: String,
    val plan: CommandPlan
)

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val networkStatus: String = "Online",
    val torchOn: Boolean = false,
    val torchSupported: Boolean = true,
    val volumePercent: Int = 50,
    val accessibilityEnabled: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val activeMediaTitle: String = "Idle"
)

data class InstalledAppInfo(
    val appName: String,
    val packageName: String
)

data class LimaSettings(
    val voiceLanguage: VoiceLanguage = VoiceLanguage.AUTO,
    val continuousListening: Boolean = false,
    val wakeWordEnabled: Boolean = true,
    val ttsEnabled: Boolean = true,
    val ttsRate: Float = 1.0f,
    val memoryEnabled: Boolean = true,
    val emergencyStopped: Boolean = false,
    val themePreset: LimaThemePreset = LimaThemePreset.JARVIS_CYAN,
    val customGeminiApiKey: String = ""
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val text: String) : AiResponseState
    data class Success(val plan: CommandPlan) : AiResponseState
    data class Error(val message: String) : AiResponseState
}
