package com.example.data.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ReciterOption
import com.example.data.remote.QuranNetworkClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground MediaPlayback Service that keeps Quran recitation playing seamlessly
 * when the user switches apps, minimizes Sakina, or locks the device screen.
 * Includes framework MediaSession for Bluetooth/headset/lock-screen controls,
 * notification tap directly opening the Quran tab, Sleep Timer (15/30/60m or end of Surah),
 * PARTIAL_WAKE_LOCK, Audio Focus handling, and auto-advance.
 */
class QuranPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var mediaSession: MediaSession? = null
    private var wasPlayingBeforeFocusLoss = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                wasPlayingBeforeFocusLoss = _state.value.isPlaying
                pauseInternal()
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                wasPlayingBeforeFocusLoss = false
                pauseInternal()
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try {
                    mediaPlayer?.setVolume(0.25f, 0.25f)
                } catch (_: Exception) {
                }
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    mediaPlayer?.setVolume(1f, 1f)
                } catch (_: Exception) {
                }
                if (wasPlayingBeforeFocusLoss) {
                    wasPlayingBeforeFocusLoss = false
                    resumeInternal()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
        initMediaSession()
    }

    private fun initMediaSession() {
        if (mediaSession != null) return
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "quran")
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            5199,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession(this, "SakinaQuranSession").apply {
            setSessionActivity(sessionActivity)
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    val cur = _state.value
                    if (mediaPlayer == null) {
                        playSurahInternal(cur.currentSurahNumber, cur.currentSurahName, cur.selectedReciter)
                    } else {
                        resumeInternal()
                    }
                }

                override fun onPause() {
                    pauseInternal()
                }

                override fun onSkipToNext() {
                    skipToNextInternal()
                }

                override fun onSkipToPrevious() {
                    skipToPreviousInternal()
                }

                override fun onSeekTo(pos: Long) {
                    seekToInternal(pos)
                }

                override fun onStop() {
                    stopAndShutdown()
                }
            })
            isActive = true
        }
        updateMediaSessionState()
    }

    private fun updateMediaSessionMetadata() {
        val session = mediaSession ?: return
        val cur = _state.value
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, cur.currentSurahName)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, cur.selectedReciter.nameAr)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "تلاوة القرآن الكريم • سكينة")
            .putLong(MediaMetadata.METADATA_KEY_DURATION, cur.durationMs.coerceAtLeast(0L))
            .build()
        session.setMetadata(metadata)
    }

    private fun updateMediaSessionState() {
        val session = mediaSession ?: return
        val cur = _state.value
        val pbState = when {
            cur.isLoading -> PlaybackState.STATE_BUFFERING
            cur.isPlaying -> PlaybackState.STATE_PLAYING
            cur.positionMs > 0L -> PlaybackState.STATE_PAUSED
            else -> PlaybackState.STATE_STOPPED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP
        val stateObj = PlaybackState.Builder()
            .setActions(actions)
            .setState(pbState, cur.positionMs.coerceAtLeast(0L), if (cur.isPlaying) 1f else 0f)
            .build()
        session.setPlaybackState(stateObj)
        session.isActive = cur.isPlaying || cur.isLoading || cur.positionMs > 0L
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel(this)
        initMediaSession()
        when (intent?.action) {
            ACTION_PLAY -> {
                val surahNum = intent.getIntExtra(EXTRA_SURAH_NUMBER, _state.value.currentSurahNumber)
                val surahName = intent.getStringExtra(EXTRA_SURAH_NAME) ?: _state.value.currentSurahName
                val reciterId = intent.getStringExtra(EXTRA_RECITER_ID)
                val reciter = availableReciters.firstOrNull { it.id == reciterId }
                    ?: _state.value.selectedReciter
                startForegroundSafe(buildNotification(surahName, reciter.nameAr, isPlaying = false, isLoading = true))
                playSurahInternal(surahNum, surahName, reciter)
            }

            ACTION_TOGGLE -> {
                startForegroundSafe(
                    buildNotification(
                        _state.value.currentSurahName,
                        _state.value.selectedReciter.nameAr,
                        _state.value.isPlaying,
                        _state.value.isLoading
                    )
                )
                togglePlayPauseInternal()
            }

            ACTION_SEEK -> {
                val posMs = intent.getLongExtra(EXTRA_SEEK_POSITION_MS, 0L)
                seekToInternal(posMs)
            }

            ACTION_NEXT -> {
                skipToNextInternal()
            }

            ACTION_PREV -> {
                skipToPreviousInternal()
            }

            ACTION_SET_SLEEP_TIMER -> {
                val minutes = intent.getIntExtra(EXTRA_SLEEP_MINUTES, 0)
                setSleepTimerInternal(minutes)
            }

            ACTION_STOP -> {
                stopAndShutdown()
            }
        }
        return START_NOT_STICKY
    }

    private fun skipToNextInternal() {
        val current = _state.value.currentSurahNumber
        val nextNum = if (current >= 114) 1 else current + 1
        val nextName = surahNamesMap[nextNum] ?: "سورة رقم $nextNum"
        val reciter = _state.value.selectedReciter
        startForegroundSafe(buildNotification(nextName, reciter.nameAr, isPlaying = false, isLoading = true))
        playSurahInternal(nextNum, nextName, reciter)
    }

    private fun skipToPreviousInternal() {
        val current = _state.value.currentSurahNumber
        val prevNum = if (current <= 1) 114 else current - 1
        val prevName = surahNamesMap[prevNum] ?: "سورة رقم $prevNum"
        val reciter = _state.value.selectedReciter
        startForegroundSafe(buildNotification(prevName, reciter.nameAr, isPlaying = false, isLoading = true))
        playSurahInternal(prevNum, prevName, reciter)
    }

    private fun setSleepTimerInternal(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        when {
            minutes == 0 -> {
                _state.update { it.copy(sleepTimerRemainingSec = 0, stopAfterCurrentSurah = false) }
            }

            minutes < 0 -> {
                // End of current Surah
                _state.update { it.copy(sleepTimerRemainingSec = 0, stopAfterCurrentSurah = true) }
            }

            else -> {
                val totalSeconds = minutes * 60
                _state.update { it.copy(sleepTimerRemainingSec = totalSeconds, stopAfterCurrentSurah = false) }
                sleepTimerJob = serviceScope.launch {
                    var remaining = totalSeconds
                    while (isActive && remaining > 0) {
                        delay(1000L)
                        remaining -= 1
                        _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                    }
                    if (isActive && remaining <= 0) {
                        stopAndShutdown()
                    }
                }
            }
        }
        if (_state.value.isPlaying || _state.value.isLoading || _state.value.positionMs > 0L) {
            updateNotification()
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (_: Exception) {
        }
    }

    private fun playSurahInternal(surahNumber: Int, surahName: String, reciter: ReciterOption) {
        stopPlayerOnly()
        acquireWakeLock()
        requestAudioFocus()

        val localFile = OfflineAudioCache.getLocalSurahFile(this, reciter.id, surahNumber)
        val dataSource = localFile?.absolutePath ?: reciter.buildSurahUrl(surahNumber)

        _state.update {
            it.copy(
                currentSurahNumber = surahNumber,
                currentSurahName = surahName,
                selectedReciter = reciter,
                isLoading = true,
                isPlaying = false,
                isPlayingOffline = localFile != null,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }
        updateMediaSessionMetadata()
        updateMediaSessionState()

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(dataSource)
                setOnPreparedListener { player ->
                    player.start()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isPlaying = true,
                            durationMs = player.duration.coerceAtLeast(0).toLong(),
                            errorMessage = null
                        )
                    }
                    updateMediaSessionMetadata()
                    updateMediaSessionState()
                    updateNotification()
                    startProgressPolling()
                }
                setOnCompletionListener {
                    progressJob?.cancel()
                    if (_state.value.stopAfterCurrentSurah) {
                        _state.update { it.copy(stopAfterCurrentSurah = false) }
                        stopAndShutdown()
                    } else {
                        val nextNum = if (surahNumber >= 114) 1 else surahNumber + 1
                        val nextName = surahNamesMap[nextNum] ?: "سورة رقم $nextNum"
                        playSurahInternal(nextNum, nextName, reciter)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    progressJob?.cancel()
                    releaseWakeLock()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isPlaying = false,
                            errorMessage = "تعذر تشغيل التلاوة الآن. تأكد من الاتصال بالإنترنت أو حمّل السورة للاستماع أوفلاين."
                        )
                    }
                    updateMediaSessionState()
                    updateNotification()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            releaseWakeLock()
            _state.update {
                it.copy(
                    isLoading = false,
                    isPlaying = false,
                    errorMessage = "لا يوجد اتصال بالإنترنت لتشغيل التلاوة الصوتية حالياً."
                )
            }
            updateMediaSessionState()
            updateNotification()
        }
    }

    private fun togglePlayPauseInternal() {
        val mp = mediaPlayer
        val cur = _state.value
        if (cur.isLoading) return
        if (mp == null) {
            playSurahInternal(cur.currentSurahNumber, cur.currentSurahName, cur.selectedReciter)
            return
        }
        try {
            if (mp.isPlaying) {
                pauseInternal()
            } else {
                resumeInternal()
            }
        } catch (_: Exception) {
            playSurahInternal(cur.currentSurahNumber, cur.currentSurahName, cur.selectedReciter)
        }
    }

    private fun pauseInternal() {
        try {
            mediaPlayer?.let { if (it.isPlaying) it.pause() }
        } catch (_: Exception) {
        }
        progressJob?.cancel()
        releaseWakeLock()
        _state.update { it.copy(isPlaying = false) }
        updateMediaSessionState()
        updateNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_DETACH)
        }
    }

    private fun resumeInternal() {
        requestAudioFocus()
        acquireWakeLock()
        try {
            mediaPlayer?.start()
            _state.update { it.copy(isPlaying = true, errorMessage = null) }
            updateMediaSessionState()
            startForegroundSafe(
                buildNotification(
                    _state.value.currentSurahName,
                    _state.value.selectedReciter.nameAr,
                    isPlaying = true,
                    isLoading = false
                )
            )
            startProgressPolling()
        } catch (_: Exception) {
            val cur = _state.value
            playSurahInternal(cur.currentSurahNumber, cur.currentSurahName, cur.selectedReciter)
        }
    }

    private fun seekToInternal(positionMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            val target = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L)).toInt()
            mp.seekTo(target)
            _state.update { it.copy(positionMs = target.toLong()) }
            updateMediaSessionState()
        } catch (_: Exception) {
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        if (mp.isPlaying) {
                            _state.update {
                                it.copy(
                                    positionMs = mp.currentPosition.coerceAtLeast(0).toLong(),
                                    durationMs = mp.duration.coerceAtLeast(0).toLong()
                                )
                            }
                            updateMediaSessionState()
                        }
                    } catch (_: Exception) {
                        break
                    }
                }
                delay(500L)
            }
        }
    }

    private fun updateNotification() {
        val cur = _state.value
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify(
            NOTIF_ID,
            buildNotification(cur.currentSurahName, cur.selectedReciter.nameAr, cur.isPlaying, cur.isLoading)
        )
    }

    private fun buildNotification(
        surahName: String,
        reciterName: String,
        isPlaying: Boolean,
        isLoading: Boolean
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "quran")
        }
        val openPending = PendingIntent.getActivity(
            this,
            5100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = serviceActionPending(ACTION_PREV, 5101)
        val togglePending = serviceActionPending(ACTION_TOGGLE, 5102)
        val nextPending = serviceActionPending(ACTION_NEXT, 5103)
        val stopPending = serviceActionPending(ACTION_STOP, 5104)

        val cur = _state.value
        val subtitle = buildString {
            append(reciterName)
            when {
                isLoading -> append(" • جاري التحميل...")
                cur.isPlayingOffline -> append(" • أوفلاين من جهازك")
                isPlaying -> append(" • يعمل في الخلفية")
                else -> append(" • متوقف مؤقتاً")
            }
            if (cur.stopAfterCurrentSurah) {
                append(" • يتوقف بنهاية السورة")
            } else if (cur.sleepTimerRemainingSec > 0) {
                val mins = (cur.sleepTimerRemainingSec + 59) / 60
                append(" • مؤقت ${mins} د")
            }
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(surahName)
            .setContentText(subtitle)
            .setSubText("تلاوة القرآن الكريم")
            .setOngoing(isPlaying || isLoading)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_media_previous, "السابقة", prevPending)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "إيقاف" else "تشغيل",
                togglePending
            )
            .addAction(android.R.drawable.ic_media_next, "التالية", nextPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إغلاق", stopPending)
            .build()
    }

    private fun serviceActionPending(action: String, reqCode: Int): PendingIntent {
        val intent = Intent(this, QuranPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestAudioFocus() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { audioFocusRequest = it }
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Exception) {
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sakina:quran_playback_lock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(3 * 60 * 60_000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
    }

    private fun stopPlayerOnly() {
        progressJob?.cancel()
        progressJob = null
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

    private fun stopAndShutdown() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        stopPlayerOnly()
        abandonAudioFocus()
        releaseWakeLock()
        _state.update {
            it.copy(
                isPlaying = false,
                isLoading = false,
                positionMs = 0L,
                sleepTimerRemainingSec = 0,
                stopAfterCurrentSurah = false
            )
        }
        updateMediaSessionState()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        sleepTimerJob?.cancel()
        stopPlayerOnly()
        abandonAudioFocus()
        releaseWakeLock()
        mediaSession?.run {
            isActive = false
            release()
        }
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "sakina_quran_playback_channel"
        private const val NOTIF_ID = 2010

        const val ACTION_PLAY = "com.example.sakina.QURAN_ACTION_PLAY"
        const val ACTION_TOGGLE = "com.example.sakina.QURAN_ACTION_TOGGLE"
        const val ACTION_SEEK = "com.example.sakina.QURAN_ACTION_SEEK"
        const val ACTION_NEXT = "com.example.sakina.QURAN_ACTION_NEXT"
        const val ACTION_PREV = "com.example.sakina.QURAN_ACTION_PREV"
        const val ACTION_SET_SLEEP_TIMER = "com.example.sakina.QURAN_ACTION_SLEEP_TIMER"
        const val ACTION_STOP = "com.example.sakina.QURAN_ACTION_STOP"

        const val EXTRA_SURAH_NUMBER = "extra_surah_number"
        const val EXTRA_SURAH_NAME = "extra_surah_name"
        const val EXTRA_RECITER_ID = "extra_reciter_id"
        const val EXTRA_SEEK_POSITION_MS = "extra_seek_position_ms"
        const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"

        private val _state = MutableStateFlow(AudioPlayerState())
        val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

        @Volatile
        var availableReciters: List<ReciterOption> = QuranNetworkClient.defaultReciters

        @Volatile
        var surahNamesMap: Map<Int, String> = mapOf(1 to "سُورَةُ ٱلْفَاتِحَةِ")

        fun updateRecitersCatalog(reciters: List<ReciterOption>) {
            availableReciters = reciters
        }

        fun updateSurahNamesCatalog(map: Map<Int, String>) {
            surahNamesMap = map
        }

        fun selectReciter(context: Context, reciter: ReciterOption, replayIfActive: Boolean) {
            val current = _state.value
            _state.update { it.copy(selectedReciter = reciter, errorMessage = null) }
            if (replayIfActive || current.isPlaying || current.isLoading) {
                playSurah(context, current.currentSurahNumber, current.currentSurahName, reciter.id)
            }
        }

        fun playSurah(context: Context, surahNumber: Int, surahName: String, reciterId: String) {
            val intent = Intent(context.applicationContext, QuranPlaybackService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_SURAH_NUMBER, surahNumber)
                putExtra(EXTRA_SURAH_NAME, surahName)
                putExtra(EXTRA_RECITER_ID, reciterId)
            }
            dispatchServiceIntent(context, intent)
        }

        fun togglePlayPause(context: Context) {
            val intent = Intent(context.applicationContext, QuranPlaybackService::class.java).apply {
                action = ACTION_TOGGLE
            }
            dispatchServiceIntent(context, intent)
        }

        fun seekTo(context: Context, positionMs: Long) {
            val intent = Intent(context.applicationContext, QuranPlaybackService::class.java).apply {
                action = ACTION_SEEK
                putExtra(EXTRA_SEEK_POSITION_MS, positionMs)
            }
            try {
                context.applicationContext.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun playNext(context: Context) {
            val intent = Intent(context.applicationContext, QuranPlaybackService::class.java).apply {
                action = ACTION_NEXT
            }
            dispatchServiceIntent(context, intent)
        }

        fun playPrevious(context: Context) {
            val intent = Intent(context.applicationContext, QuranPlaybackService::class.java).apply {
                action = ACTION_PREV
            }
            dispatchServiceIntent(context, intent)
        }

        /**
         * minutes: 0 = Off, -1 = Stop at end of current Surah, >0 = Stop after N minutes.
         */
        fun setSleepTimer(context: Context, minutes: Int) {
            val cur = _state.value
            val isRunning = cur.isPlaying || cur.isLoading || cur.positionMs > 0L
            if (!isRunning) {
                // Update desired mode locally without starting an idle foreground service
                when {
                    minutes == 0 -> _state.update { it.copy(sleepTimerRemainingSec = 0, stopAfterCurrentSurah = false) }
                    minutes < 0 -> _state.update { it.copy(sleepTimerRemainingSec = 0, stopAfterCurrentSurah = true) }
                    else -> _state.update { it.copy(sleepTimerRemainingSec = minutes * 60, stopAfterCurrentSurah = false) }
                }
                return
            }
            val intent = Intent(context.applicationContext, QuranPlaybackService::class.java).apply {
                action = ACTION_SET_SLEEP_TIMER
                putExtra(EXTRA_SLEEP_MINUTES, minutes)
            }
            try {
                context.applicationContext.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context.applicationContext, QuranPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.applicationContext.startService(intent)
            } catch (_: Exception) {
            }
        }

        private fun dispatchServiceIntent(context: Context, intent: Intent) {
            val appCtx = context.applicationContext
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            } catch (_: Exception) {
                try {
                    appCtx.startService(intent)
                } catch (_: Exception) {
                }
            }
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تلاوة القرآن في الخلفية",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "أدوات التحكم في تلاوة القرآن الكريم عند إغلاق الشاشة أو استخدام تطبيق آخر"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
