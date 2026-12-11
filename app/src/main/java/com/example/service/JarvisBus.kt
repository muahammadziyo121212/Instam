package com.example.service

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.ai.JarvisAiEngine
import com.example.data.JarvisPreferencesRepository
import com.example.domain.PhoneActionExecutor
import com.example.domain.PrivacyViolation
import com.example.domain.WakeWordMatcher
import com.example.model.ActionExecutionOutcome
import com.example.model.CommandSource
import com.example.model.JarvisActionType
import com.example.model.JarvisAiDecision
import com.example.model.JarvisEngineState
import com.example.model.JarvisLogEntry
import com.example.model.SpeechLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private const val TAG = "JarvisBus"

object JarvisBus {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var appContext: Context? = null
    private var prefsRepo: JarvisPreferencesRepository? = null
    private var actionExecutor: PhoneActionExecutor? = null
    private val aiEngine by lazy { JarvisAiEngine() }

    private var tts: TextToSpeech? = null
    private var ttsInitialized = false
    private var pendingSpeechCallback: (() -> Unit)? = null

    private val _engineState = MutableStateFlow(JarvisEngineState.IDLE)
    val engineState: StateFlow<JarvisEngineState> = _engineState.asStateFlow()

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _soundLevelDb = MutableStateFlow(0f)
    val soundLevelDb: StateFlow<Float> = _soundLevelDb.asStateFlow()

    private val _speechRecognizerAvailable = MutableStateFlow(true)
    val speechRecognizerAvailable: StateFlow<Boolean> = _speechRecognizerAvailable.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _commandLogs = MutableStateFlow<List<JarvisLogEntry>>(emptyList())
    val commandLogs: StateFlow<List<JarvisLogEntry>> = _commandLogs.asStateFlow()

    fun ensureInitialized(context: Context) {
        val app = context.applicationContext
        if (appContext == null) {
            appContext = app
            prefsRepo = JarvisPreferencesRepository(app)
            actionExecutor = PhoneActionExecutor(app)
            initTts(app)
        }
    }

    private fun initTts(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            ttsInitialized = (status == TextToSpeech.SUCCESS)
            if (ttsInitialized) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        scope.launch {
                            pendingSpeechCallback?.invoke()
                            pendingSpeechCallback = null
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        scope.launch {
                            pendingSpeechCallback?.invoke()
                            pendingSpeechCallback = null
                        }
                    }
                })
            }
        }
    }

    fun updateServiceRunning(running: Boolean) {
        _serviceRunning.value = running
        if (!running && (_engineState.value == JarvisEngineState.WAKE_STANDBY ||
                _engineState.value == JarvisEngineState.LISTENING_COMMAND)
        ) {
            _engineState.value = JarvisEngineState.IDLE
            _partialTranscript.value = ""
            _soundLevelDb.value = 0f
        }
    }

    fun updateEngineState(state: JarvisEngineState) {
        _engineState.value = state
    }

    fun updatePartialTranscript(text: String) {
        _partialTranscript.value = text
    }

    fun updateSoundLevel(rmsdB: Float) {
        _soundLevelDb.value = rmsdB.coerceIn(0f, 12f)
    }

    fun updateSpeechRecognizerAvailable(available: Boolean) {
        _speechRecognizerAvailable.value = available
    }

    fun clearError() {
        _errorMessage.value = null
        if (_engineState.value == JarvisEngineState.ERROR) {
            _engineState.value = if (_serviceRunning.value) {
                JarvisEngineState.WAKE_STANDBY
            } else {
                JarvisEngineState.IDLE
            }
        }
    }

    fun clearLogs() {
        _commandLogs.value = emptyList()
        scope.launch {
            aiEngine.clearMemory()
        }
    }

    fun playWakeChime() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 160)
            scope.launch {
                kotlinx.coroutines.delay(220)
                tone.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wake chime unavailable", e)
        }
    }

    fun speak(text: String, language: SpeechLanguage, onFinished: (() -> Unit)? = null) {
        val engine = tts
        if (!ttsInitialized || engine == null || text.isBlank()) {
            onFinished?.invoke()
            return
        }
        try {
            val targetLocale = Locale.forLanguageTag(language.bcp47Tag)
            val availability = engine.isLanguageAvailable(targetLocale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = targetLocale
            } else {
                // Fallback safely if device lacks uz-UZ TTS voice pack
                val ru = Locale.forLanguageTag("ru-RU")
                if (language == SpeechLanguage.UZBEK &&
                    engine.isLanguageAvailable(ru) >= TextToSpeech.LANG_AVAILABLE
                ) {
                    engine.language = Locale.getDefault()
                } else {
                    engine.language = Locale.US
                }
            }
            pendingSpeechCallback = onFinished
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, UUID.randomUUID().toString())
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, params.getString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID))
        } catch (e: Exception) {
            Log.w(TAG, "TTS failed", e)
            pendingSpeechCallback = null
            onFinished?.invoke()
        }
    }

    suspend fun handleUserCommand(
        rawPrompt: String,
        source: CommandSource,
        onComplete: (() -> Unit)? = null
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) {
            onComplete?.invoke()
            return
        }

        val context = appContext ?: run {
            onComplete?.invoke()
            return
        }
        val executor = actionExecutor ?: PhoneActionExecutor(context)
        val prefs = prefsRepo?.preferencesFlow?.first() ?: com.example.model.JarvisUserPreferences()

        _errorMessage.value = null
        _partialTranscript.value = prompt
        _engineState.value = JarvisEngineState.THINKING

        // Immediate local privacy check before even calling cloud AI
        val localViolation = WakeWordMatcher.detectLocalPrivacyViolation(prompt)
        if (localViolation != null) {
            val blockedType = if (localViolation == PrivacyViolation.CAMERA_FORBIDDEN) {
                JarvisActionType.BLOCKED_CAMERA
            } else {
                JarvisActionType.BLOCKED_PRIVATE_DATA
            }
            val refusal = if (localViolation == PrivacyViolation.CAMERA_FORBIDDEN) {
                "Kechirasiz, xavfsizlik qoidasi bo‘yicha kamera va chiroqni boshqarish taqiqlangan."
            } else {
                "Kechirasiz, shaxsiy maʼlumotlaringiz (kontakt, SMS, fayl, joylashuv)ga kirish taqiqlangan."
            }
            val outcome = executor.execute(
                JarvisAiDecision(spokenReply = refusal, actionType = blockedType),
                prompt
            )
            recordLog(prompt, refusal, blockedType, outcome, source)
            finishWithSpeech(refusal, prefs.voiceReplyEnabled, prefs.speechLanguage, onComplete)
            return
        }

        try {
            val decision = aiEngine.decideAndReply(prompt, prefs.speechLanguage)
            val outcome = executor.execute(decision, prompt)

            val finalReply = when {
                outcome.blockedForPrivacy -> outcome.detailMessage
                decision.actionType == JarvisActionType.GET_BATTERY_STATUS ||
                    decision.actionType == JarvisActionType.GET_TIME_DATE -> outcome.detailMessage
                !outcome.executed && outcome.detailMessage.isNotBlank() ->
                    "${decision.spokenReply} (${outcome.detailMessage})"
                else -> decision.spokenReply
            }

            recordLog(prompt, finalReply, decision.actionType, outcome, source)
            finishWithSpeech(finalReply, prefs.voiceReplyEnabled, prefs.speechLanguage, onComplete)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI request timed out", e)
            val msg = "Jarvis javob berishga ulgurmadi (vaqt tugadi). Qayta urinib ko‘ring."
            _errorMessage.value = msg
            _engineState.value = JarvisEngineState.ERROR
            onComplete?.invoke()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI execution failed", e)
            val msg = e.localizedMessage ?: "AI xizmatida xatolik yuz berdi."
            _errorMessage.value = msg
            _engineState.value = JarvisEngineState.ERROR
            onComplete?.invoke()
        }
    }

    private fun recordLog(
        prompt: String,
        reply: String,
        actionType: JarvisActionType,
        outcome: ActionExecutionOutcome,
        source: CommandSource
    ) {
        val entry = JarvisLogEntry(
            id = UUID.randomUUID().toString(),
            timestampMillis = System.currentTimeMillis(),
            userPrompt = prompt,
            jarvisReply = reply,
            actionType = actionType,
            actionOutcome = outcome,
            source = source
        )
        _commandLogs.value = listOf(entry) + _commandLogs.value.take(39)
    }

    private fun finishWithSpeech(
        reply: String,
        voiceReplyEnabled: Boolean,
        language: SpeechLanguage,
        onComplete: (() -> Unit)?
    ) {
        if (voiceReplyEnabled) {
            _engineState.value = JarvisEngineState.SPEAKING
            speak(reply, language) {
                _partialTranscript.value = ""
                _engineState.value = if (_serviceRunning.value) {
                    JarvisEngineState.WAKE_STANDBY
                } else {
                    JarvisEngineState.IDLE
                }
                onComplete?.invoke()
            }
        } else {
            _partialTranscript.value = ""
            _engineState.value = if (_serviceRunning.value) {
                JarvisEngineState.WAKE_STANDBY
            } else {
                JarvisEngineState.IDLE
            }
            onComplete?.invoke()
        }
    }
}
