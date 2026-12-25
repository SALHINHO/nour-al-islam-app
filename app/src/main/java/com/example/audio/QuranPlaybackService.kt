package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.toArabicDigits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class QuranPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: QuranAudioPlayer

    override fun onCreate() {
        super.onCreate()
        player = QuranAudioPlayer.getInstance(applicationContext)
        ensureChannel()
        observePlayerState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> player.togglePlayPause()
            ACTION_NEXT -> player.skipAyah(1)
            ACTION_PREV -> player.skipAyah(-1)
            ACTION_STOP -> {
                player.stopAndHide()
                stopSelfCleanly()
                return START_NOT_STICKY
            }
        }

        val currentState = player.state.value
        startForegroundSafely(buildNotification(currentState))
        return START_STICKY
    }

    private fun observePlayerState() {
        serviceScope.launch {
            player.state.collectLatest { state ->
                if (!state.isVisible) {
                    stopSelfCleanly()
                } else {
                    val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    mgr?.notify(NOTIFICATION_ID, buildNotification(state))
                }
            }
        }
    }

    private fun startForegroundSafely(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            // Fallback to plain startForeground if needed
            runCatching { startForeground(NOTIFICATION_ID, notification) }
        }
    }

    private fun stopSelfCleanly() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = mgr.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تلاوة القرآن الكريم في الخلفية",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "تشغيل تلاوة السور في الخلفية بشكل مستمر"
                    setShowBadge(false)
                    setSound(null, null)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(state: AudioPlayerState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, QuranPlaybackService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, QuranPlaybackService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            103,
            Intent(this, QuranPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            state.surahName.isNotBlank() && state.isContinuousSurahPlayback ->
                "${state.surahName} • تلاوة متصلة"
            state.surahName.isNotBlank() ->
                "${state.surahName} • آية ${state.ayahNumber.toArabicDigits()} من ${state.totalAyahs.toArabicDigits()}"
            else ->
                getString(R.string.app_name)
        }

        val qualityLabel = when {
            state.isBuffering -> "جاري التحميل..."
            state.isHighQuality && !state.isOfflinePlayback -> "جودة عالية"
            state.isOfflinePlayback -> "تشغيل محلي"
            else -> "تشغيل متصل"
        }
        val body = buildString {
            append(state.reciterName.ifBlank { "القارئ" })
            append(" • ")
            append(qualityLabel)
        }

        val pauseOrPlayLabel = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentPendingIntent)
            .setOngoing(state.isPlaying || state.isBuffering)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, pauseOrPlayLabel, toggleIntent)
            .addAction(0, "التالية", nextIntent)
            .addAction(0, "إيقاف", stopIntent)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep playing in background if user swipes or exits while recitation is active!
        if (!player.state.value.isPlaying && !player.state.value.isBuffering) {
            stopSelfCleanly()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "quran_playback_channel"
        private const val NOTIFICATION_ID = 7001

        const val ACTION_START = "com.example.audio.ACTION_START"
        const val ACTION_TOGGLE_PAUSE = "com.example.audio.ACTION_TOGGLE_PAUSE"
        const val ACTION_NEXT = "com.example.audio.ACTION_NEXT"
        const val ACTION_PREV = "com.example.audio.ACTION_PREV"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, QuranPlaybackService::class.java).setAction(ACTION_START)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, QuranPlaybackService::class.java)
            context.stopService(intent)
        }
    }
}
