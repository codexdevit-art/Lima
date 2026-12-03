package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.VoiceLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "VoiceAndTtsManager"

class VoiceAndTtsManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onFinalTranscript: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsInitialized = false
    private var speakingPulseJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _bengaliVoiceAvailable = MutableStateFlow(false)
    val bengaliVoiceAvailable: StateFlow<Boolean> = _bengaliVoiceAvailable.asStateFlow()

    init {
        textToSpeech = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsInitialized = true
            val tts = textToSpeech
            if (tts != null) {
                val bnSupport = tts.isLanguageAvailable(Locale("bn", "BD"))
                _bengaliVoiceAvailable.value = bnSupport >= TextToSpeech.LANG_AVAILABLE
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        startSpeakingAmplitudePulse()
                    }

                    override fun onDone(utteranceId: String?) {
                        stopSpeakingAmplitudePulse()
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        stopSpeakingAmplitudePulse()
                        _isSpeaking.value = false
                    }
                })
            }
        } else {
            Log.w(TAG, "TextToSpeech init failed with status=$status")
        }
    }

    fun startListening(language: VoiceLanguage) {
        _voiceError.value = null
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _voiceError.value = "Speech recognition service is unavailable on this device/emulator. Use text input in Core or AI Chat."
            return
        }
        interruptSpeaking()

        scope.launch(Dispatchers.Main) {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                _partialTranscript.value = ""
                _isListening.value = true
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                _isListening.value = false
                _voiceError.value = e.localizedMessage ?: "Failed to start microphone recognition."
            }
        }
    }

    fun stopListening() {
        scope.launch(Dispatchers.Main) {
            runCatching { speechRecognizer?.stopListening() }
            _isListening.value = false
            _amplitude.value = 0f
        }
    }

    fun cancelAll() {
        scope.launch(Dispatchers.Main) {
            runCatching { speechRecognizer?.cancel() }
            _isListening.value = false
            _partialTranscript.value = ""
            _amplitude.value = 0f
            interruptSpeaking()
        }
    }

    fun speak(text: String, preferredLanguageTag: String, speechRate: Float) {
        if (!ttsInitialized || text.isBlank()) return
        val tts = textToSpeech ?: return

        val locale = resolveBestLocale(text, preferredLanguageTag)
        val availability = tts.isLanguageAvailable(locale)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            tts.language = locale
        } else {
            tts.language = Locale.US
        }
        tts.setSpeechRate(speechRate)

        val params = Bundle()
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "lima_${System.currentTimeMillis()}")
    }

    fun interruptSpeaking() {
        runCatching { textToSpeech?.stop() }
        stopSpeakingAmplitudePulse()
        _isSpeaking.value = false
    }

    private fun resolveBestLocale(text: String, hintTag: String): Locale {
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        val hasHindi = text.any { it in '\u0900'..'\u097F' }
        return when {
            hasBengali || hintTag.startsWith("bn", ignoreCase = true) -> Locale("bn", "BD")
            hasHindi || hintTag.startsWith("hi", ignoreCase = true) -> Locale("hi", "IN")
            else -> Locale.US
        }
    }

    private fun startSpeakingAmplitudePulse() {
        speakingPulseJob?.cancel()
        speakingPulseJob = scope.launch {
            var tick = 0f
            while (_isSpeaking.value) {
                tick += 0.35f
                _amplitude.value = (0.45f + 0.4f * kotlin.math.abs(kotlin.math.sin(tick))).coerceIn(0.2f, 0.95f)
                delay(65L)
            }
        }
    }

    private fun stopSpeakingAmplitudePulse() {
        speakingPulseJob?.cancel()
        _amplitude.value = 0f
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            _amplitude.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _isListening.value = false
            _amplitude.value = 0f
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _amplitude.value = 0f
            _voiceError.value = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition network error."
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Try again."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                else -> "Speech recognition unavailable (code $error)."
            }
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _amplitude.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            _partialTranscript.value = ""
            if (transcript.isNotBlank()) {
                onFinalTranscript(transcript)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotBlank()) {
                _partialTranscript.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun release() {
        speakingPulseJob?.cancel()
        runCatching { speechRecognizer?.destroy() }
        runCatching { textToSpeech?.shutdown() }
    }
}
