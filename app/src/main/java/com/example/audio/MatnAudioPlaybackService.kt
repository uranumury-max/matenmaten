package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AmbientPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

data class BackgroundAudioStatus(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val mode: String = "idle" // idle, narration, file, live, ambient
)

class MatnAudioPlaybackService : Service() {

    private var ambientEngine: AmbientSoundEngine? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingTtsText: String? = null
    private var currentTitle: String = "متن"
    private var currentSubtitle: String = "تشغيل صوتي مستمر"
    private var currentMode: String = "idle"
    private var activeSpokenText: String? = null
    private var activeFilePath: String? = null
    private var activeAmbient: AmbientPreset = AmbientPreset.SILENCE

    override fun onCreate() {
        super.onCreate()
        ambientEngine = AmbientSoundEngine()
        ensureChannel()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val arRes = tts?.setLanguage(Locale("ar"))
                if (arRes == TextToSpeech.LANG_MISSING_DATA || arRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.getDefault())
                }
                tts?.setSpeechRate(0.95f)
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (activeAmbient == AmbientPreset.SILENCE) {
                            _status.value = BackgroundAudioStatus(isActive = false)
                            stopForegroundCompat()
                            stopSelf()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {}
                })
                pendingTtsText?.let { text ->
                    pendingTtsText = null
                    speakTts(text)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_NARRATION -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "قراءة صوتية"
                val subtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: "متن"
                val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
                val filePath = intent.getStringExtra(EXTRA_FILE_PATH)
                val ambientKey = intent.getStringExtra(EXTRA_AMBIENT_KEY) ?: AmbientPreset.SILENCE.key
                val mode = intent.getStringExtra(EXTRA_MODE) ?: "narration"

                currentTitle = title
                currentSubtitle = subtitle
                currentMode = mode
                activeSpokenText = text
                activeFilePath = filePath
                activeAmbient = AmbientPreset.entries.firstOrNull { it.key == ambientKey } ?: AmbientPreset.SILENCE

                startForegroundCompat(buildNotification(title, subtitle, paused = false))
                playCurrentSources()
            }

            ACTION_TOGGLE_PAUSE -> {
                val wasPaused = _status.value.isPaused
                if (wasPaused) {
                    startForegroundCompat(buildNotification(currentTitle, currentSubtitle, paused = false))
                    playCurrentSources()
                } else {
                    pauseCurrentSources()
                    startForegroundCompat(buildNotification(currentTitle, currentSubtitle, paused = true))
                }
            }

            ACTION_STOP -> {
                stopAllSources()
                _status.value = BackgroundAudioStatus()
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun playCurrentSources() {
        ambientEngine?.updatePlayback(activeAmbient, activeAmbient != AmbientPreset.SILENCE)
        val file = activeFilePath
        if (!file.isNullOrBlank() && File(file).exists()) {
            runCatching {
                if (mediaPlayer == null) {
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(file)
                        prepare()
                        setOnCompletionListener {
                            if (activeAmbient == AmbientPreset.SILENCE) {
                                _status.value = BackgroundAudioStatus(isActive = false)
                                stopForegroundCompat()
                                stopSelf()
                            }
                        }
                    }
                }
                mediaPlayer?.start()
            }
        } else if (!activeSpokenText.isNullOrBlank()) {
            val txt = activeSpokenText.orEmpty().take(3500)
            if (ttsReady) speakTts(txt) else pendingTtsText = txt
        }

        _status.value = BackgroundAudioStatus(
            isActive = true,
            isPaused = false,
            title = currentTitle,
            subtitle = currentSubtitle,
            mode = currentMode
        )
    }

    private fun speakTts(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "matn_utterance_${System.currentTimeMillis()}")
    }

    private fun pauseCurrentSources() {
        ambientEngine?.stop()
        runCatching { if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause() }
        runCatching { tts?.stop() }
        _status.value = BackgroundAudioStatus(
            isActive = true,
            isPaused = true,
            title = currentTitle,
            subtitle = currentSubtitle,
            mode = currentMode
        )
    }

    private fun stopAllSources() {
        ambientEngine?.stop()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { tts?.stop() }
    }

    private fun buildNotification(title: String, subtitle: String, paused: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MatnAudioPlaybackService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, MatnAudioPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentPending)
            .setOngoing(!paused)
            .addAction(
                if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (paused) "متابعة" else "إيقاف مؤقت",
                pauseIntent
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تشغيل متن الصوتي في الخلفية",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopAllSources()
        runCatching { tts?.shutdown() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "matn_media_playback"
        private const val NOTIFICATION_ID = 4409
        const val ACTION_START_NARRATION = "com.example.audio.ACTION_START_NARRATION"
        const val ACTION_TOGGLE_PAUSE = "com.example.audio.ACTION_TOGGLE_PAUSE"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP"

        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_TEXT = "extra_text"
        private const val EXTRA_FILE_PATH = "extra_file_path"
        private const val EXTRA_AMBIENT_KEY = "extra_ambient_key"
        private const val EXTRA_MODE = "extra_mode"

        private val _status = MutableStateFlow(BackgroundAudioStatus())
        val status: StateFlow<BackgroundAudioStatus> = _status.asStateFlow()

        fun startPlayback(
            context: Context,
            title: String,
            subtitle: String,
            textToSpeak: String = "",
            filePath: String? = null,
            ambientPreset: AmbientPreset = AmbientPreset.SILENCE,
            mode: String = "narration"
        ) {
            val intent = Intent(context, MatnAudioPlaybackService::class.java).apply {
                action = ACTION_START_NARRATION
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_TEXT, textToSpeak)
                putExtra(EXTRA_FILE_PATH, filePath)
                putExtra(EXTRA_AMBIENT_KEY, ambientPreset.key)
                putExtra(EXTRA_MODE, mode)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun togglePause(context: Context) {
            val intent = Intent(context, MatnAudioPlaybackService::class.java).setAction(ACTION_TOGGLE_PAUSE)
            context.startService(intent)
        }

        fun stopPlayback(context: Context) {
            val intent = Intent(context, MatnAudioPlaybackService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
