package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import com.example.R
import com.example.data.remote.MuezzinOption
import com.example.data.remote.PrayerTimesClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AdhanPlaybackState(
    val playingMuezzinId: String? = null,
    val isLoadingAdhan: Boolean = false,
    val playingSalawatIndex: Int? = null,
    val isLoadingSalawat: Boolean = false,
    val statusMessage: String? = null
)

/**
 * Plays ONLY real human-recorded audio (Muezzin Adhan MP3s + bundled offline fallback,
 * and real human Salawat voices from Hisn al-Muslim & EveryAyah with bundled offline MP3s).
 * Manages AudioFocus cleanly and never uses synthetic Android TextToSpeech.
 */
object SakinaSoundController {
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var appContext: Context? = null

    private val _state = MutableStateFlow(AdhanPlaybackState())
    val state: StateFlow<AdhanPlaybackState> = _state.asStateFlow()

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            stopAllAudio()
        }
    }

    private fun acquireBriefWakeLock(context: Context) {
        try {
            releaseWakeLock()
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sakina:salawat_playback_lock").apply {
                setReferenceCounted(false)
                acquire(45_000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun requestAudioFocus(context: Context, usage: Int) {
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        appContext = context.applicationContext
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(usage)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(focusListener, AudioManager.STREAM_NOTIFICATION, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val ctx = appContext ?: return
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusListener)
            }
        } catch (_: Exception) {
        } finally {
            audioFocusRequest = null
        }
    }

    fun previewOrPlayAdhan(context: Context, muezzin: MuezzinOption) {
        val current = _state.value
        if (current.playingMuezzinId == muezzin.id && !current.isLoadingAdhan) {
            stopAllAudio()
            return
        }
        stopAllAudio()
        val appCtx = context.applicationContext
        requestAudioFocus(appCtx, AudioAttributes.USAGE_ALARM)
        _state.update {
            it.copy(
                playingMuezzinId = muezzin.id,
                isLoadingAdhan = true,
                statusMessage = "جاري تشغيل صوت ${muezzin.nameAr}..."
            )
        }

        try {
            val localFile = OfflineAudioCache.getLocalAdhanFile(appCtx, muezzin.id)
            val useBundledAlafasy = localFile == null && muezzin.id == "alafasy"
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                when {
                    localFile != null -> setDataSource(localFile.absolutePath)
                    useBundledAlafasy -> setDataSource(
                        appCtx,
                        Uri.parse("android.resource://${appCtx.packageName}/${R.raw.adhan_fallback}")
                    )
                    else -> setDataSource(muezzin.audioUrl)
                }
                setOnPreparedListener { player ->
                    player.start()
                    _state.update {
                        it.copy(
                            playingMuezzinId = muezzin.id,
                            isLoadingAdhan = false,
                            statusMessage = if (localFile != null || useBundledAlafasy) {
                                "جاري تشغيل الأذان المحفوظ (بدون إنترنت) • ${muezzin.nameAr}"
                            } else {
                                "جاري تشغيل الأذان بصوت ${muezzin.nameAr}"
                            }
                        )
                    }
                }
                setOnCompletionListener { stopAllAudio() }
                setOnErrorListener { _, _, _ ->
                    stopAllAudio()
                    _state.update {
                        it.copy(
                            statusMessage = "تعذر تشغيل صوت ${muezzin.nameAr} حالياً. تأكد من الإنترنت أو اختر العفاسي (مدمج أوفلاين)."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            stopAllAudio()
            _state.update {
                it.copy(
                    statusMessage = "تعذر تشغيل صوت الأذان حالياً. تحقق من اتصال الإنترنت وحاول مرة أخرى."
                )
            }
        }
    }

    fun playSalawatAudio(
        context: Context,
        reciterIndex: Int = 0,
        toggleIfPlaying: Boolean = false,
        onFinished: (() -> Unit)? = null
    ) {
        val safeIndex = reciterIndex.coerceIn(0, PrayerTimesClient.salawatReciters.lastIndex)
        val current = _state.value
        if (toggleIfPlaying && current.playingSalawatIndex == safeIndex && !current.isLoadingSalawat) {
            stopAllAudio()
            onFinished?.invoke()
            return
        }

        val appCtx = context.applicationContext
        val reciter = PrayerTimesClient.salawatByIndex(safeIndex)
        stopAllAudio()
        acquireBriefWakeLock(appCtx)
        requestAudioFocus(appCtx, AudioAttributes.USAGE_NOTIFICATION_EVENT)

        val localFile = OfflineAudioCache.getLocalSalawatFile(appCtx, reciter.id)
        val rawResId = reciter.bundledRawResId
        val isOffline = localFile != null || rawResId != null

        _state.update {
            it.copy(
                playingSalawatIndex = safeIndex,
                isLoadingSalawat = true,
                statusMessage = if (isOffline) {
                    "جاري تشغيل الصوت الحقيقي (بدون إنترنت) • ${reciter.reciterNameAr}"
                } else {
                    "جاري تحميل الصوت الحقيقي • ${reciter.reciterNameAr}..."
                }
            )
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setWakeMode(appCtx, PowerManager.PARTIAL_WAKE_LOCK)
                when {
                    localFile != null -> setDataSource(localFile.absolutePath)
                    rawResId != null -> setDataSource(
                        appCtx,
                        Uri.parse("android.resource://${appCtx.packageName}/$rawResId")
                    )
                    else -> setDataSource(reciter.audioUrl)
                }
                setOnPreparedListener { player ->
                    player.start()
                    _state.update {
                        it.copy(
                            playingSalawatIndex = safeIndex,
                            isLoadingSalawat = false,
                            statusMessage = if (isOffline) {
                                "يعمل الآن (بدون إنترنت) • ${reciter.reciterNameAr}"
                            } else {
                                "يعمل الآن • ${reciter.reciterNameAr}"
                            }
                        )
                    }
                }
                setOnCompletionListener {
                    stopAllAudio()
                    onFinished?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    // Fallback to bundled offline real Salawat if streaming failed offline
                    if (!isOffline) {
                        playBundledSalawatFallback(appCtx, safeIndex, onFinished)
                    } else {
                        stopAllAudio()
                        _state.update {
                            it.copy(statusMessage = "تعذر تشغيل التلاوة حالياً؛ وصل إشعار التذكير.")
                        }
                        onFinished?.invoke()
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            if (!isOffline) {
                playBundledSalawatFallback(appCtx, safeIndex, onFinished)
            } else {
                stopAllAudio()
                onFinished?.invoke()
            }
        }
    }

    private fun playBundledSalawatFallback(
        appCtx: Context,
        displayIndex: Int,
        onFinished: (() -> Unit)?
    ) {
        stopAllAudio()
        acquireBriefWakeLock(appCtx)
        requestAudioFocus(appCtx, AudioAttributes.USAGE_NOTIFICATION_EVENT)
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(
                    appCtx,
                    Uri.parse("android.resource://${appCtx.packageName}/${R.raw.salawat_short}")
                )
                setOnPreparedListener {
                    it.start()
                    _state.update { st ->
                        st.copy(
                            playingSalawatIndex = displayIndex,
                            isLoadingSalawat = false,
                            statusMessage = "تم تشغيل صوت «اللهم صل وسلم على نبينا محمد» المدمج أوفلاين."
                        )
                    }
                }
                setOnCompletionListener {
                    stopAllAudio()
                    onFinished?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    stopAllAudio()
                    onFinished?.invoke()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            stopAllAudio()
            onFinished?.invoke()
        }
    }

    fun stopAdhan() {
        stopAllAudio()
    }

    fun stopAllAudio() {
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
        abandonAudioFocus()
        releaseWakeLock()
        _state.update {
            it.copy(
                playingMuezzinId = null,
                isLoadingAdhan = false,
                playingSalawatIndex = null,
                isLoadingSalawat = false
            )
        }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }
}
