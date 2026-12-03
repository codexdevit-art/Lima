package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LimaSettings
import com.example.model.LimaThemePreset
import com.example.model.VoiceLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.limaDataStore: DataStore<Preferences> by preferencesDataStore(name = "lima_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val CONTINUOUS_LISTENING = booleanPreferencesKey("continuous_listening")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val EMERGENCY_STOPPED = booleanPreferencesKey("emergency_stopped")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_GEMINI_API_KEY = stringPreferencesKey("custom_gemini_api_key")
    }

    val settingsFlow: Flow<LimaSettings> = context.limaDataStore.data.map { prefs ->
        val langName = prefs[Keys.VOICE_LANGUAGE] ?: VoiceLanguage.AUTO.name
        val lang = runCatching { VoiceLanguage.valueOf(langName) }.getOrDefault(VoiceLanguage.AUTO)
        val themeName = prefs[Keys.THEME_PRESET] ?: LimaThemePreset.JARVIS_CYAN.name
        val theme = runCatching { LimaThemePreset.valueOf(themeName) }
            .getOrDefault(LimaThemePreset.JARVIS_CYAN)
        LimaSettings(
            voiceLanguage = lang,
            continuousListening = prefs[Keys.CONTINUOUS_LISTENING] ?: false,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: true,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            ttsRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            emergencyStopped = prefs[Keys.EMERGENCY_STOPPED] ?: false,
            themePreset = theme,
            customGeminiApiKey = prefs[Keys.CUSTOM_GEMINI_API_KEY] ?: ""
        )
    }

    suspend fun setVoiceLanguage(language: VoiceLanguage) {
        context.limaDataStore.edit { it[Keys.VOICE_LANGUAGE] = language.name }
    }

    suspend fun setContinuousListening(enabled: Boolean) {
        context.limaDataStore.edit { it[Keys.CONTINUOUS_LISTENING] = enabled }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.limaDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.limaDataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setTtsRate(rate: Float) {
        context.limaDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.limaDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setEmergencyStopped(stopped: Boolean) {
        context.limaDataStore.edit { it[Keys.EMERGENCY_STOPPED] = stopped }
    }

    suspend fun setThemePreset(preset: LimaThemePreset) {
        context.limaDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setCustomGeminiApiKey(apiKey: String) {
        context.limaDataStore.edit { it[Keys.CUSTOM_GEMINI_API_KEY] = apiKey.trim() }
    }
}
