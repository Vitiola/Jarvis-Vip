package com.jarvis.personalassistant.core.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.jarvis.personalassistant.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class SupportedLanguage(val localeTag: String, val displayLabel: String) {
    ENGLISH_INDIA("en-IN", "English / Hinglish (IN)"),
    HINDI("hi-IN", "Hindi (HI)"),
    ENGLISH_US("en-US", "English (US)")
}

/**
 * Wake-word contract. Always requires an explicit user toggle and an active
 * Android foreground service notification; never hides microphone usage.
 */
interface WakeWordDetector {
    val activePhrase: String
    fun start(onDetected: () -> Unit)
    fun stop()
}

data class VoiceCallbacks(
    val onListeningStarted: () -> Unit,
    val onPartialTranscript: (String) -> Unit,
    val onFinalTranscript: (String) -> Unit,
    val onAudioLevel: (Float) -> Unit,
    val onSpeakingChanged: (Boolean) -> Unit,
    val onError: (String) -> Unit
)

/**
 * Real Android voice pipeline connecting SpeechRecognizer (STT) and TextToSpeech (TTS).
 * Runs all SpeechRecognizer operations safely on the main Looper to prevent Android crashes.
 */
class JarvisVoiceEngine(
    context: Context,
    private val callbacks: VoiceCallbacks
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isListening = false
    private var currentLocaleTag: String = SupportedLanguage.ENGLISH_INDIA.localeTag

    init {
        initTts()
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }

    fun setLanguage(localeTag: String) {
        currentLocaleTag = localeTag
        mainHandler.post {
            if (ttsReady) {
                applyTtsLocale(localeTag)
            }
        }
    }

    private fun initTts() {
        mainHandler.post {
            try {
                tts = TextToSpeech(appContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        applyTtsLocale(currentLocaleTag)
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                mainHandler.post { callbacks.onSpeakingChanged(true) }
                            }

                            override fun onDone(utteranceId: String?) {
                                mainHandler.post { callbacks.onSpeakingChanged(false) }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post {
                                    callbacks.onSpeakingChanged(false)
                                    callbacks.onError("Speech synthesis encountered an error.")
                                }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                mainHandler.post {
                                    callbacks.onSpeakingChanged(false)
                                    callbacks.onError("Speech synthesis error (code $errorCode).")
                                }
                            }
                        })
                    } else {
                        ttsReady = false
                    }
                }
            } catch (_: Exception) {
                ttsReady = false
            }
        }
    }

    private fun applyTtsLocale(localeTag: String) {
        val locale = Locale.forLanguageTag(localeTag)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.ENGLISH)
        }
    }

    fun startListening() {
        mainHandler.post {
            if (!isSpeechRecognitionAvailable()) {
                callbacks.onError(
                    "Android Speech Recognition service is unavailable on this device. Install or enable Google Speech Services."
                )
                return@post
            }
            stopSpeaking()
            destroyRecognizer()

            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                        callbacks.onListeningStarted()
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        callbacks.onAudioLevel(normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        isListening = false
                        callbacks.onAudioLevel(0f)
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        callbacks.onAudioLevel(0f)
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check microphone availability."
                            SpeechRecognizer.ERROR_CLIENT -> "Voice session cancelled."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Network error during speech recognition. Check connection or download offline speech pack."
                            SpeechRecognizer.ERROR_NO_MATCH -> "No clear speech detected. Tap the mic to retry."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Wait a second and retry."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Silence timeout — tap the mic and speak again."
                            else -> "Speech recognition error (code $error)."
                        }
                        if (error != SpeechRecognizer.ERROR_CLIENT) {
                            callbacks.onError(message)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        callbacks.onAudioLevel(0f)
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (text.isNotEmpty()) {
                            callbacks.onFinalTranscript(text)
                        } else {
                            callbacks.onError("No speech captured. Tap the mic to retry.")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            callbacks.onPartialTranscript(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                isListening = false
                callbacks.onError(e.message ?: "Failed to start microphone recognition.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                if (isListening) {
                    speechRecognizer?.stopListening()
                }
            } catch (_: Exception) {
                destroyRecognizer()
            }
            isListening = false
            callbacks.onAudioLevel(0f)
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        mainHandler.post {
            if (!ttsReady || tts == null) {
                callbacks.onSpeakingChanged(false)
                return@post
            }
            try {
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
            } catch (_: Exception) {
                callbacks.onSpeakingChanged(false)
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            try {
                tts?.stop()
            } catch (_: Exception) {
                // Ignore transient TTS stop errors
            }
            callbacks.onSpeakingChanged(false)
        }
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
            // Safe teardown
        }
        speechRecognizer = null
    }

    fun release() {
        mainHandler.post {
            destroyRecognizer()
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
                // Safe teardown
            }
            tts = null
            ttsReady = false
        }
    }
}

/**
 * Explicit user-started foreground service for wake-word readiness.
 * Android 14+ (targetSdk 35) strictly requires FOREGROUND_SERVICE_TYPE_MICROPHONE
 * and RECORD_AUDIO permission granted before startForeground().
 * Note: Full offline continuous hotword detection requires bundling a dedicated
 * wake-word model (e.g., openWakeWord / Porcupine); this service never simulates detection.
 */
class WakeWordForegroundService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopServiceCleanly()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val phrase = intent?.getStringExtra(EXTRA_WAKE_PHRASE) ?: "Hey JARVIS"
        val notification = buildNotification(phrase)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            _isRunning.value = true
        } catch (_: SecurityException) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        super.onDestroy()
    }

    private fun stopServiceCleanly() {
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(phrase: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, WakeWordForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("JARVIS foreground voice mode active")
                .setContentText("Wake phrase: \"$phrase\" · Offline hotword model not bundled; tap to speak.")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(openPending)
                .addAction(
                    Notification.Action.Builder(
                        null as android.graphics.drawable.Icon?,
                        "Stop",
                        stopPending
                    ).build()
                )
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("JARVIS foreground voice mode active")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(openPending)
                .build()
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Voice Listener",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_STOP = "com.jarvis.personalassistant.ACTION_STOP_WAKE_WORD"
        const val EXTRA_WAKE_PHRASE = "extra_wake_phrase"
        private const val CHANNEL_ID = "jarvis_wake_word"
        private const val NOTIFICATION_ID = 4102

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context, wakePhrase: String) {
            val intent = Intent(context, WakeWordForegroundService::class.java).apply {
                putExtra(EXTRA_WAKE_PHRASE, wakePhrase)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WakeWordForegroundService::class.java))
            _isRunning.value = false
        }
    }
}
