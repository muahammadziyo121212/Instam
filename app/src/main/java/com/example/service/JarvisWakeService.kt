package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.JarvisPreferencesRepository
import com.example.domain.WakeWordMatcher
import com.example.model.CommandSource
import com.example.model.JarvisEngineState
import com.example.model.SpeechLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "JarvisWakeService"
private const val CHANNEL_ID = "jarvis_wake_channel"
private const val NOTIFICATION_ID = 7001

class JarvisWakeService : Service() {

    companion object {
        const val ACTION_START_WAKE = "com.example.action.START_WAKE"
        const val ACTION_STOP_WAKE = "com.example.action.STOP_WAKE"
        const val ACTION_TRIGGER_COMMAND = "com.example.action.TRIGGER_COMMAND"

        fun start(context: Context) {
            val intent = Intent(context, JarvisWakeService::class.java).apply {
                action = ACTION_START_WAKE
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, JarvisWakeService::class.java).apply {
                action = ACTION_STOP_WAKE
            }
            context.startService(intent)
        }

        fun triggerImmediateCommand(context: Context) {
            val intent = Intent(context, JarvisWakeService::class.java).apply {
                action = ACTION_TRIGGER_COMMAND
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private enum class ListenPhase {
        WAKE_WORD,
        COMMAND
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var speechRecognizer: SpeechRecognizer? = null
    private var listenPhase = ListenPhase.WAKE_WORD
    private var isListeningActive = false
    private var isDestroyed = false
    private var wakeWordMatchedInCycle = false
    private var currentLanguage = SpeechLanguage.UZBEK
    private lateinit var prefsRepo: JarvisPreferencesRepository

    override fun onCreate() {
        super.onCreate()
        JarvisBus.ensureInitialized(this)
        prefsRepo = JarvisPreferencesRepository(this)
        createNotificationChannel()
        observeLanguagePref()
    }

    private fun observeLanguagePref() {
        serviceScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                currentLanguage = prefs.speechLanguage
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_WAKE -> {
                CoroutineScope(Dispatchers.IO).launch {
                    prefsRepo.setBackgroundWakeEnabled(false)
                }
                stopWakeServiceCleanly()
                return START_NOT_STICKY
            }

            ACTION_TRIGGER_COMMAND -> {
                if (!hasMicPermission()) {
                    stopWakeServiceCleanly()
                    return START_NOT_STICKY
                }
                promoteToForeground(
                    title = getString(R.string.wake_notif_title_command),
                    text = getString(R.string.wake_notif_text_command)
                )
                JarvisBus.updateServiceRunning(true)
                triggerCommandCapture()
                return START_STICKY
            }

            else -> {
                if (!hasMicPermission()) {
                    Log.w(TAG, "RECORD_AUDIO permission missing; cannot run wake service")
                    stopWakeServiceCleanly()
                    return START_NOT_STICKY
                }
                promoteToForeground(
                    title = getString(R.string.wake_notif_title_listening),
                    text = getString(R.string.wake_notif_text_listening)
                )
                JarvisBus.updateServiceRunning(true)
                startWakeStandby()
                return START_STICKY
            }
        }
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun promoteToForeground(title: String, text: String) {
        val notification = buildNotification(title, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(title, text))
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val listenNowIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, JarvisWakeService::class.java).apply {
                action = ACTION_TRIGGER_COMMAND
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, JarvisWakeService::class.java).apply {
                action = ACTION_STOP_WAKE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.wake_notif_action_listen), listenNowIntent)
            .addAction(0, getString(R.string.wake_notif_action_stop), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.wake_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.wake_service_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun startWakeStandby() {
        listenPhase = ListenPhase.WAKE_WORD
        JarvisBus.updateEngineState(JarvisEngineState.WAKE_STANDBY)
        JarvisBus.updatePartialTranscript("")
        updateNotification(
            getString(R.string.wake_notif_title_listening),
            getString(R.string.wake_notif_text_listening)
        )
        scheduleRecognitionStart(delayMs = 200L)
    }

    private fun triggerCommandCapture() {
        listenPhase = ListenPhase.COMMAND
        JarvisBus.playWakeChime()
        JarvisBus.updateEngineState(JarvisEngineState.LISTENING_COMMAND)
        JarvisBus.updatePartialTranscript("")
        updateNotification(
            getString(R.string.wake_notif_title_command),
            getString(R.string.wake_notif_text_command)
        )
        cancelRecognizerNow()
        scheduleRecognitionStart(delayMs = 220L)
    }

    private fun scheduleRecognitionStart(delayMs: Long) {
        mainHandler.removeCallbacks(startRecognizerRunnable)
        if (!isDestroyed) {
            mainHandler.postDelayed(startRecognizerRunnable, delayMs)
        }
    }

    private val startRecognizerRunnable = Runnable {
        if (isDestroyed || !hasMicPermission()) return@Runnable
        val available = SpeechRecognizer.isRecognitionAvailable(this)
        JarvisBus.updateSpeechRecognizerAvailable(available)
        if (!available) {
            Log.w(TAG, "SpeechRecognizer is not available on this device/emulator")
            return@Runnable
        }
        startRecognitionCycle()
    }

    private fun cancelRecognizerNow() {
        mainHandler.removeCallbacks(startRecognizerRunnable)
        isListeningActive = false
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun ensureRecognizerCreated(): SpeechRecognizer {
        speechRecognizer?.let { return it }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(recognitionListener)
        speechRecognizer = recognizer
        return recognizer
    }

    private fun startRecognitionCycle() {
        if (isDestroyed) return
        wakeWordMatchedInCycle = false
        val state = JarvisBus.engineState.value
        if (state == JarvisEngineState.THINKING || state == JarvisEngineState.SPEAKING) {
            scheduleRecognitionStart(500L)
            return
        }

        try {
            val recognizer = ensureRecognizerCreated()
            val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage.bcp47Tag)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            }
            isListeningActive = true
            recognizer.startListening(recognizerIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            isListeningActive = false
            scheduleRecognitionStart(1200L)
        }
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            JarvisBus.updateEngineState(
                if (listenPhase == ListenPhase.WAKE_WORD) {
                    JarvisEngineState.WAKE_STANDBY
                } else {
                    JarvisEngineState.LISTENING_COMMAND
                }
            )
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            JarvisBus.updateSoundLevel(rmsdB)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            JarvisBus.updateSoundLevel(0f)
        }

        override fun onError(error: Int) {
            isListeningActive = false
            JarvisBus.updateSoundLevel(0f)
            if (isDestroyed) return

            // If we already triggered a wake-word handoff in onPartialResults, ignore abort errors
            if (wakeWordMatchedInCycle) return

            val delay = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    if (listenPhase == ListenPhase.COMMAND) {
                        // Timed out waiting for a command after "Jarvis" -> drop back to standby
                        listenPhase = ListenPhase.WAKE_WORD
                        JarvisBus.updateEngineState(JarvisEngineState.WAKE_STANDBY)
                        updateNotification(
                            getString(R.string.wake_notif_title_listening),
                            getString(R.string.wake_notif_text_listening)
                        )
                    }
                    350L
                }

                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    try {
                        speechRecognizer?.destroy()
                    } catch (_: Exception) {
                    }
                    speechRecognizer = null
                    900L
                }

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    stopWakeServiceCleanly()
                    return
                }

                else -> 1100L
            }
            scheduleRecognitionStart(delay)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (wakeWordMatchedInCycle) return
            val matches = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
            val top = matches.firstOrNull().orEmpty()
            if (top.isBlank()) return

            if (listenPhase == ListenPhase.COMMAND) {
                JarvisBus.updatePartialTranscript(top)
            } else {
                // Fast wake-word trigger on partial result when "Jarvis" alone is spoken
                val wakeMatch = matches.firstNotNullOfOrNull { candidate ->
                    WakeWordMatcher.match(candidate).takeIf { it.detected }
                }
                if (wakeMatch != null && wakeMatch.extractedCommand.isEmpty()) {
                    // Only switch on partial if user paused or spoke clearly "Jarvis";
                    // wait briefly for final result in case they say "Jarvis <command>" in one breath.
                    JarvisBus.updatePartialTranscript("Jarvis…")
                }
            }
        }

        override fun onResults(results: Bundle?) {
            isListeningActive = false
            JarvisBus.updateSoundLevel(0f)
            val matches = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
            val bestText = matches.firstOrNull().orEmpty().trim()

            if (listenPhase == ListenPhase.WAKE_WORD) {
                val wakeMatch = matches.firstNotNullOfOrNull { candidate ->
                    WakeWordMatcher.match(candidate).takeIf { it.detected }
                }
                if (wakeMatch != null) {
                    wakeWordMatchedInCycle = true
                    if (wakeMatch.extractedCommand.isNotBlank()) {
                        // User spoke "Jarvis <command>" in one sentence!
                        executeCapturedCommand(
                            command = wakeMatch.extractedCommand,
                            source = CommandSource.WAKE_WORD_BACKGROUND
                        )
                    } else {
                        // User said just "Jarvis" -> chime + prompt + listen for command
                        JarvisBus.playWakeChime()
                        serviceScope.launch {
                            val prefs = prefsRepo.preferencesFlow.first()
                            if (prefs.voiceReplyEnabled) {
                                JarvisBus.updateEngineState(JarvisEngineState.SPEAKING)
                                JarvisBus.speak("Eshitaman", prefs.speechLanguage) {
                                    listenPhase = ListenPhase.COMMAND
                                    JarvisBus.updateEngineState(JarvisEngineState.LISTENING_COMMAND)
                                    updateNotification(
                                        getString(R.string.wake_notif_title_command),
                                        getString(R.string.wake_notif_text_command)
                                    )
                                    scheduleRecognitionStart(180L)
                                }
                            } else {
                                listenPhase = ListenPhase.COMMAND
                                JarvisBus.updateEngineState(JarvisEngineState.LISTENING_COMMAND)
                                updateNotification(
                                    getString(R.string.wake_notif_title_command),
                                    getString(R.string.wake_notif_text_command)
                                )
                                scheduleRecognitionStart(180L)
                            }
                        }
                    }
                } else {
                    scheduleRecognitionStart(250L)
                }
            } else {
                // COMMAND phase
                if (bestText.isNotBlank()) {
                    // Strip accidental repeated "Jarvis" prefix if user repeated it
                    val cleaned = WakeWordMatcher.match(bestText)
                        .takeIf { it.detected && it.extractedCommand.isNotBlank() }
                        ?.extractedCommand ?: bestText
                    executeCapturedCommand(cleaned, CommandSource.WAKE_WORD_BACKGROUND)
                } else {
                    startWakeStandby()
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun executeCapturedCommand(command: String, source: CommandSource) {
        listenPhase = ListenPhase.WAKE_WORD
        updateNotification(
            getString(R.string.wake_notif_title_thinking),
            command
        )
        serviceScope.launch {
            JarvisBus.handleUserCommand(command, source) {
                if (!isDestroyed && JarvisBus.serviceRunning.value) {
                    startWakeStandby()
                }
            }
        }
    }

    private fun stopWakeServiceCleanly() {
        isDestroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        JarvisBus.updateServiceRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        isDestroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        JarvisBus.updateServiceRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
