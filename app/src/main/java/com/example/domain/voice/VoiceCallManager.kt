package com.example.domain.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.model.SupportedLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Manages real on-device SpeechRecognizer and TextToSpeech for MindMitra Voice Call mode.
 * Reports honest availability if the device/emulator lacks a speech recognition service.
 */
class VoiceCallManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false
    private var currentLanguage: SupportedLanguage = SupportedLanguage.ENGLISH

    private val _speechAvailable = MutableStateFlow(SpeechRecognizer.isRecognitionAvailable(appContext))
    val speechAvailable: StateFlow<Boolean> = _speechAvailable.asStateFlow()

    private val _ttsAvailable = MutableStateFlow(false)
    val ttsAvailable: StateFlow<Boolean> = _ttsAvailable.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _statusMessage = MutableStateFlow("Tap Mic to speak with MindMitra")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var onFinalSpeechCallback: ((String) -> Unit)? = null
    private var onTtsDoneCallback: (() -> Unit)? = null

    init {
        textToSpeech = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        isTtsReady = status == TextToSpeech.SUCCESS
        _ttsAvailable.value = isTtsReady
        if (isTtsReady) {
            applyTtsLanguage(currentLanguage)
            textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    onTtsDoneCallback?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    onTtsDoneCallback?.invoke()
                }
            })
        }
    }

    fun setLanguage(language: SupportedLanguage) {
        currentLanguage = if (language == SupportedLanguage.AUTO) SupportedLanguage.ENGLISH else language
        applyTtsLanguage(currentLanguage)
    }

    private fun applyTtsLanguage(language: SupportedLanguage) {
        val tts = textToSpeech ?: return
        if (!isTtsReady) return
        val locale = Locale.forLanguageTag(language.bcp47Tag)
        val result = tts.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US)
        }
        tts.setSpeechRate(0.95f)
    }

    fun startListening(
        language: SupportedLanguage,
        onFinalResult: (String) -> Unit
    ) {
        val effectiveLang = if (language == SupportedLanguage.AUTO) SupportedLanguage.ENGLISH else language
        currentLanguage = effectiveLang
        onFinalSpeechCallback = onFinalResult

        val available = SpeechRecognizer.isRecognitionAvailable(appContext)
        _speechAvailable.value = available
        if (!available) {
            _isListening.value = false
            _statusMessage.value = "On-device speech recognition service isn't installed on this device. You can still type below during the call."
            return
        }

        stopSpeaking()
        _partialTranscript.value = ""
        _statusMessage.value = "Listening in ${effectiveLang.displayName}…"

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _statusMessage.value = "Listening (${effectiveLang.displayName})…"
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        _statusMessage.value = "Thinking with you…"
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        _statusMessage.value = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that clearly — tap Mic to try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — tap Mic when you're ready."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice."
                            else -> "Voice capture paused (code $error). Tap Mic to retry or type below."
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                            .trim()
                        _partialTranscript.value = text
                        if (text.isNotEmpty()) {
                            onFinalSpeechCallback?.invoke(text)
                        } else {
                            _statusMessage.value = "Didn't catch any words — tap Mic to speak again."
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, effectiveLang.bcp47Tag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, effectiveLang.bcp47Tag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            _statusMessage.value = "Unable to start microphone listener: ${e.message ?: "unavailable"}"
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun speak(
        text: String,
        language: SupportedLanguage,
        isMuted: Boolean,
        onComplete: () -> Unit = {}
    ) {
        onTtsDoneCallback = onComplete
        val cleanText = text
            .replace(Regex("\\[.*?\\]\\n?"), "")
            .trim()
        if (isMuted || !isTtsReady || cleanText.isBlank()) {
            _isSpeaking.value = false
            onComplete()
            return
        }

        val effectiveLang = if (language == SupportedLanguage.AUTO) SupportedLanguage.ENGLISH else language
        applyTtsLanguage(effectiveLang)
        _statusMessage.value = "MindMitra is speaking…"
        val utteranceId = UUID.randomUUID().toString()
        textToSpeech?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        }
        textToSpeech = null
    }
}
