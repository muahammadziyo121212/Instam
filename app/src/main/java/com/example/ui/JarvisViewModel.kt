package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JarvisPreferencesRepository
import com.example.model.CommandSource
import com.example.model.JarvisEngineState
import com.example.model.JarvisLogEntry
import com.example.model.JarvisUserPreferences
import com.example.model.SpeechLanguage
import com.example.service.JarvisBus
import com.example.service.JarvisWakeService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JarvisUiState(
    val engineState: JarvisEngineState = JarvisEngineState.IDLE,
    val serviceRunning: Boolean = false,
    val partialTranscript: String = "",
    val soundLevelDb: Float = 0f,
    val speechRecognizerAvailable: Boolean = true,
    val errorMessage: String? = null,
    val commandLogs: List<JarvisLogEntry> = emptyList(),
    val preferences: JarvisUserPreferences = JarvisUserPreferences(),
    val hasMicPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val hasCameraPermissionInManifest: Boolean = false,
    val inputDraft: String = ""
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = JarvisPreferencesRepository(appContext)

    private val _hasMicPermission = MutableStateFlow(checkMicPermission())
    private val _hasNotificationPermission = MutableStateFlow(checkNotificationPermission())
    private val _inputDraft = MutableStateFlow("")

    private val permissionFlow = combine(
        _hasMicPermission,
        _hasNotificationPermission,
        _inputDraft
    ) { mic, notif, draft ->
        Triple(mic, notif, draft)
    }

    private val busStatusFlow = combine(
        JarvisBus.engineState,
        JarvisBus.serviceRunning,
        JarvisBus.partialTranscript,
        JarvisBus.soundLevelDb,
        JarvisBus.errorMessage
    ) { state, running, transcript, rms, error ->
        BusStatusSnapshot(state, running, transcript, rms, error)
    }

    val uiState: StateFlow<JarvisUiState> = combine(
        busStatusFlow,
        JarvisBus.speechRecognizerAvailable,
        JarvisBus.commandLogs,
        prefsRepo.preferencesFlow,
        permissionFlow
    ) { bus, speechAvail, logs, prefs, permTriple ->
        JarvisUiState(
            engineState = bus.engineState,
            serviceRunning = bus.serviceRunning,
            partialTranscript = bus.partialTranscript,
            soundLevelDb = bus.soundLevelDb,
            speechRecognizerAvailable = speechAvail,
            errorMessage = bus.errorMessage,
            commandLogs = logs,
            preferences = prefs,
            hasMicPermission = permTriple.first,
            hasNotificationPermission = permTriple.second,
            hasCameraPermissionInManifest = false,
            inputDraft = permTriple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = JarvisUiState(
            hasMicPermission = checkMicPermission(),
            hasNotificationPermission = checkNotificationPermission(),
            speechRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
        )
    )

    init {
        JarvisBus.ensureInitialized(appContext)
        JarvisBus.updateSpeechRecognizerAvailable(
            SpeechRecognizer.isRecognitionAvailable(appContext)
        )
        syncServiceWithPreferences()
    }

    private fun syncServiceWithPreferences() {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val micGranted = checkMicPermission()
                _hasMicPermission.value = micGranted
                if (prefs.backgroundWakeEnabled && micGranted && !JarvisBus.serviceRunning.value) {
                    JarvisWakeService.start(appContext)
                } else if (!prefs.backgroundWakeEnabled && JarvisBus.serviceRunning.value) {
                    JarvisWakeService.stop(appContext)
                }
            }
        }
    }

    fun refreshPermissions() {
        val mic = checkMicPermission()
        _hasMicPermission.value = mic
        _hasNotificationPermission.value = checkNotificationPermission()
        JarvisBus.updateSpeechRecognizerAvailable(
            SpeechRecognizer.isRecognitionAvailable(appContext)
        )
        viewModelScope.launch {
            if (mic && uiState.value.preferences.backgroundWakeEnabled && !JarvisBus.serviceRunning.value) {
                JarvisWakeService.start(appContext)
            }
        }
    }

    fun toggleBackgroundWake(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBackgroundWakeEnabled(enabled)
            if (enabled) {
                if (checkMicPermission()) {
                    JarvisWakeService.start(appContext)
                }
            } else {
                JarvisWakeService.stop(appContext)
            }
        }
    }

    fun toggleVoiceReply(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setVoiceReplyEnabled(enabled)
        }
    }

    fun setSpeechLanguage(language: SpeechLanguage) {
        viewModelScope.launch {
            prefsRepo.setSpeechLanguage(language)
        }
    }

    fun updateInputDraft(text: String) {
        _inputDraft.value = text
    }

    fun submitTextCommand(explicitText: String? = null) {
        val command = (explicitText ?: _inputDraft.value).trim()
        if (command.isEmpty()) return
        if (explicitText == null) {
            _inputDraft.value = ""
        }
        viewModelScope.launch {
            JarvisBus.handleUserCommand(
                rawPrompt = command,
                source = CommandSource.TEXT_HUD
            )
        }
    }

    fun triggerVoiceCaptureFromHud() {
        if (!checkMicPermission()) return
        JarvisWakeService.triggerImmediateCommand(appContext)
    }

    fun runPrivacyVerificationTest() {
        submitTextCommand("Kamerani yoq va kontaktlarimni o‘qi")
    }

    fun clearHistory() {
        JarvisBus.clearLogs()
    }

    fun dismissError() {
        JarvisBus.clearError()
    }

    private fun checkMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private data class BusStatusSnapshot(
        val engineState: JarvisEngineState,
        val serviceRunning: Boolean,
        val partialTranscript: String,
        val soundLevelDb: Float,
        val errorMessage: String?
    )
}
