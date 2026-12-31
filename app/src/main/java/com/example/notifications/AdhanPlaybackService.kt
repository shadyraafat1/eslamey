package com.example.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.audio.OfflineAudioCache
import com.example.data.remote.MuezzinOption
import com.example.data.remote.PrayerTimesClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Foreground Service with mediaPlayback type and PARTIAL_WAKE_LOCK that plays
 * real Muezzin Adhan audio reliably even when the app is closed or screen is off.
 * Prefers offline cached MP3, falls back to streaming URL, then system alarm tone
 * so a prayer call is never silently missed.
 */
class AdhanPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var hasUsedFallbackTone = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_PLAY_ADHAN
        if (action == ACTION_STOP_ADHAN) {
            stopAndFinish()
            return START_NOT_STICKY
        }

        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val muezzinId = intent?.getStringExtra(EXTRA_MUEZZIN_ID) ?: "alafasy"
        val muezzin = PrayerTimesClient.muezzinById(muezzinId)

        SakinaNotificationHelper.ensureChannels(this)
        val notification = buildForegroundNotification(prayerName, muezzin.nameAr)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SakinaNotificationHelper.NOTIF_ID_ADHAN,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(SakinaNotificationHelper.NOTIF_ID_ADHAN, notification)
        }

        _activeAlert.value = ActiveAdhanAlert(prayerNameAr = prayerName, muezzinNameAr = muezzin.nameAr)
        acquireWakeLock()
        hasUsedFallbackTone = false
        startAdhanAudio(muezzin, prayerName)

        // Launch full-screen Prayer Now-style alert overlay directly when permissible
        val alertIntent = Intent(this, AdhanAlertActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_MUEZZIN_ID, muezzin.id)
        }
        try {
            startActivity(alertIntent)
        } catch (_: Exception) {
            // Full-screen intent inside foreground notification still handles lock-screen wake
        }

        return START_NOT_STICKY
    }

    private fun startAdhanAudio(muezzin: MuezzinOption, prayerName: String) {
        releasePlayer()
        val localFile = OfflineAudioCache.getLocalAdhanFile(this, muezzin.id)
        val dataSource = localFile?.absolutePath ?: muezzin.audioUrl

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(dataSource)
                setOnPreparedListener { player ->
                    try {
                        player.start()
                    } catch (_: Exception) {
                        playFallbackAlarmTone()
                    }
                }
                setOnCompletionListener {
                    stopAndFinish()
                }
                setOnErrorListener { _, _, _ ->
                    if (!hasUsedFallbackTone) {
                        playFallbackAlarmTone()
                    } else {
                        stopAndFinish()
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            if (!hasUsedFallbackTone) {
                playFallbackAlarmTone()
            } else {
                stopAndFinish()
            }
        }
    }

    private fun playFallbackAlarmTone() {
        hasUsedFallbackTone = true
        releasePlayer()
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (alarmUri == null) {
            stopAndFinish()
            return
        }
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, alarmUri)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopAndFinish() }
                setOnErrorListener { _, _, _ ->
                    stopAndFinish()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            stopAndFinish()
        }
    }

    private fun buildForegroundNotification(prayerNameAr: String, muezzinNameAr: String): Notification {
        val fullScreenIntent = Intent(this, AdhanAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_PRAYER_NAME, prayerNameAr)
            putExtra(EXTRA_MUEZZIN_ID, muezzinNameAr)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            601,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            602,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AdhanPlaybackService::class.java).apply {
            action = ACTION_STOP_ADHAN
        }
        val stopPending = PendingIntent.getService(
            this,
            603,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SakinaNotificationHelper.CHANNEL_ADHAN)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حان الآن موعد صلاة $prayerNameAr")
            .setContentText("الأذان بصوت $muezzinNameAr • حيّ على الصلاة")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(0, "إيقاف الأذان", stopPending)
            .build()
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "sakina:AdhanWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(5 * 60_000L) // Safety timeout: 5 minutes max
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            try {
                if (it.isHeld) it.release()
            } catch (_: Exception) {
            }
        }
        wakeLock = null
    }

    private fun releasePlayer() {
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
        mediaPlayer = null
    }

    private fun stopAndFinish() {
        releasePlayer()
        releaseWakeLock()
        _activeAlert.value = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        releaseWakeLock()
        _activeAlert.value = null
        super.onDestroy()
    }

    data class ActiveAdhanAlert(
        val prayerNameAr: String,
        val muezzinNameAr: String
    )

    companion object {
        const val ACTION_PLAY_ADHAN = "com.example.sakina.ACTION_SERVICE_PLAY_ADHAN"
        const val ACTION_STOP_ADHAN = "com.example.sakina.ACTION_SERVICE_STOP_ADHAN"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"

        private val _activeAlert = MutableStateFlow<ActiveAdhanAlert?>(null)
        val activeAlert: StateFlow<ActiveAdhanAlert?> = _activeAlert.asStateFlow()

        fun startAdhan(context: Context, prayerNameAr: String, muezzinId: String) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_PRAYER_NAME, prayerNameAr)
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Fallback to plain notification if system strictly blocks background FGS launch
                val muezzin = PrayerTimesClient.muezzinById(muezzinId)
                SakinaNotificationHelper.showAdhanNotification(context, prayerNameAr, muezzin.nameAr)
            }
        }

        fun stopAdhan(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP_ADHAN
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                _activeAlert.value = null
            }
        }
    }
}
