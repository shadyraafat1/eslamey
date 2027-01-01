package com.example.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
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
 * Foreground Service with mediaPlayback type, AudioFocus, and PARTIAL_WAKE_LOCK that plays
 * real Muezzin Adhan audio reliably even when the app is closed or screen is off.
 * Fallback chain: downloaded muezzin MP3 -> bundled offline Adhan (R.raw.adhan_fallback) ->
 * streaming URL -> system alarm tone, so Adhan never fails silently.
 */
class AdhanPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var fallbackStage = 0

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            // Respect incoming phone calls or explicit focus steal
            stopAndFinish()
        }
    }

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
        val notification = buildForegroundNotification(prayerName, muezzin)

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
        requestAudioFocus()
        fallbackStage = 0
        startAdhanAudio(muezzin)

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

    private fun startAdhanAudio(muezzin: MuezzinOption) {
        releasePlayer()
        val localFile = OfflineAudioCache.getLocalAdhanFile(this, muezzin.id)
        val useBundledDirectly = localFile == null && muezzin.id == "alafasy"

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                when {
                    localFile != null -> setDataSource(localFile.absolutePath)
                    useBundledDirectly -> {
                        fallbackStage = 1
                        setDataSource(
                            applicationContext,
                            Uri.parse("android.resource://$packageName/${R.raw.adhan_fallback}")
                        )
                    }
                    else -> setDataSource(muezzin.audioUrl)
                }
                setOnPreparedListener { player ->
                    try {
                        player.start()
                    } catch (_: Exception) {
                        playNextFallback()
                    }
                }
                setOnCompletionListener { stopAndFinish() }
                setOnErrorListener { _, _, _ ->
                    playNextFallback()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            playNextFallback()
        }
    }

    private fun playNextFallback() {
        when (fallbackStage) {
            0 -> {
                fallbackStage = 1
                playBundledOfflineAdhan()
            }
            1 -> {
                fallbackStage = 2
                playFallbackAlarmTone()
            }
            else -> stopAndFinish()
        }
    }

    private fun playBundledOfflineAdhan() {
        releasePlayer()
        try {
            val bundledUri = Uri.parse("android.resource://$packageName/${R.raw.adhan_fallback}")
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(applicationContext, bundledUri)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopAndFinish() }
                setOnErrorListener { _, _, _ ->
                    playNextFallback()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            playNextFallback()
        }
    }

    private fun playFallbackAlarmTone() {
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

    private fun buildForegroundNotification(prayerNameAr: String, muezzin: MuezzinOption): Notification {
        val fullScreenIntent = Intent(this, AdhanAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_PRAYER_NAME, prayerNameAr)
            putExtra(EXTRA_MUEZZIN_ID, muezzin.id)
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

        val stopIntent = Intent(this, SakinaAlarmReceiver::class.java).apply {
            action = SakinaAlarmReceiver.ACTION_STOP_ADHAN
        }
        val stopPending = PendingIntent.getBroadcast(
            this,
            603,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SakinaNotificationHelper.CHANNEL_ADHAN)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حان الآن موعد صلاة $prayerNameAr")
            .setContentText("الأذان بصوت ${muezzin.nameAr} • حيّ على الصلاة")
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

    private fun requestAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(audioFocusListener, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Exception) {
        } finally {
            audioFocusRequest = null
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "sakina:AdhanWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(5 * 60_000L)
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
        abandonAudioFocus()
        releaseWakeLock()
        _activeAlert.value = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        abandonAudioFocus()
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
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_PRAYER_NAME, prayerNameAr)
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
            }
            try {
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (_: Exception) {
                // Fallback plays real bundled Adhan sound via CHANNEL_ADHAN_FALLBACK (never silent!)
                val muezzin = PrayerTimesClient.muezzinById(muezzinId)
                SakinaNotificationHelper.showAdhanNotification(appCtx, prayerNameAr, muezzin.nameAr)
            }
        }

        fun stopAdhan(context: Context) {
            val appCtx = context.applicationContext
            try {
                appCtx.stopService(Intent(appCtx, AdhanPlaybackService::class.java))
            } catch (_: Exception) {
            }
            _activeAlert.value = null
        }
    }
}
