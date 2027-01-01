package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.PowerManager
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
 * Plays ONLY real human-recorded audio (Muezzin Adhan MP3s from AlAdhan CDN
 * and real Qari recitations of Surah Al-Ahzab Ayah 56 from EveryAyah).
 * Android TextToSpeech is strictly avoided so sacred Islamic phrases and the
 * name of Prophet Muhammad (PBUH) are never mispronounced.
 */
object SakinaSoundController {
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val _state = MutableStateFlow(AdhanPlaybackState())
    val state: StateFlow<AdhanPlaybackState> = _state.asStateFlow()

    private fun acquireBriefWakeLock(context: Context) {
        try {
            if (wakeLock == null) {
                val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sakina:salawat_playback_lock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(45_000L)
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

    fun previewOrPlayAdhan(context: Context, muezzin: MuezzinOption) {
        val current = _state.value
        if (current.playingMuezzinId == muezzin.id && !current.isLoadingAdhan) {
            stopAllAudio()
            return
        }
        stopAllAudio()
        _state.update {
            it.copy(
                playingMuezzinId = muezzin.id,
                isLoadingAdhan = true,
                statusMessage = "جاري تحميل صوت ${muezzin.nameAr}..."
            )
        }

        try {
            val localFile = OfflineAudioCache.getLocalAdhanFile(context, muezzin.id)
            val dataSource = localFile?.absolutePath ?: muezzin.audioUrl
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(dataSource)
                setOnPreparedListener { player ->
                    player.start()
                    _state.update {
                        it.copy(
                            playingMuezzinId = muezzin.id,
                            isLoadingAdhan = false,
                            statusMessage = if (localFile != null) {
                                "جاري تشغيل الأذان المحفوظ (بدون إنترنت) • ${muezzin.nameAr}"
                            } else {
                                "جاري تشغيل الأذان بصوت ${muezzin.nameAr}"
                            }
                        )
                    }
                }
                setOnCompletionListener {
                    stopAllAudio()
                }
                setOnErrorListener { _, _, _ ->
                    stopAllAudio()
                    _state.update {
                        it.copy(
                            statusMessage = "تعذر تشغيل صوت الأذان حالياً. تحقق من اتصال الإنترنت وحاول مرة أخرى."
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

    fun playSalawatAudio(context: Context, reciterIndex: Int = 0, toggleIfPlaying: Boolean = false) {
        val safeIndex = reciterIndex.coerceIn(0, PrayerTimesClient.salawatReciters.lastIndex)
        val current = _state.value
        if (toggleIfPlaying && current.playingSalawatIndex == safeIndex && !current.isLoadingSalawat) {
            stopAllAudio()
            return
        }

        val reciter = PrayerTimesClient.salawatByIndex(safeIndex)
        stopAllAudio()
        acquireBriefWakeLock(context)
        val localFile = OfflineAudioCache.getLocalSalawatFile(context, reciter.id)
        val dataSource = localFile?.absolutePath ?: reciter.audioUrl

        _state.update {
            it.copy(
                playingSalawatIndex = safeIndex,
                isLoadingSalawat = true,
                statusMessage = if (localFile != null) {
                    "جاري تشغيل تلاوة آية الصلاة على النبي ﷺ (بدون إنترنت) • ${reciter.reciterNameAr}"
                } else {
                    "جاري تحميل تلاوة آية الصلاة على النبي ﷺ بصوت ${reciter.reciterNameAr}..."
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
                setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(dataSource)
                setOnPreparedListener { player ->
                    player.start()
                    _state.update {
                        it.copy(
                            playingSalawatIndex = safeIndex,
                            isLoadingSalawat = false,
                            statusMessage = if (localFile != null) {
                                "تلاوة آية الصلاة على النبي ﷺ (بدون إنترنت) • ${reciter.reciterNameAr}"
                            } else {
                                "تلاوة آية الصلاة على النبي ﷺ • ${reciter.reciterNameAr}"
                            }
                        )
                    }
                }
                setOnCompletionListener {
                    stopAllAudio()
                }
                setOnErrorListener { _, _, _ ->
                    stopAllAudio()
                    _state.update {
                        it.copy(
                            statusMessage = "تعذر تشغيل التلاوة حالياً؛ وصل إشعار التذكير بدون صوت لعدم توفر الإنترنت. احفظ الصوت محلياً ليعمل أوفلاين!"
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
                    statusMessage = "تعذر تشغيل التلاوة حالياً؛ وصل إشعار التذكير بدون صوت."
                )
            }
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
