package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AdhkarAudioState(
    val playingId: String? = null,
    val playingTitle: String? = null,
    val playingReciterAr: String? = null,
    val isLoading: Boolean = false,
    val isPlayingOffline: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Plays real human-recorded Adhkar & Dua recitations (Sheikh Hamad Al-Durayhim / Hisn al-Muslim
 * and Sheikh Mishary Alafasy / EveryAyah for Quranic Duas). Prefers local offline cache,
 * manages AudioFocus cleanly, and never uses synthetic TextToSpeech.
 */
object AdhkarAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var appContext: Context? = null

    private val _state = MutableStateFlow(AdhkarAudioState())
    val state: StateFlow<AdhkarAudioState> = _state.asStateFlow()

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> stop()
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
            }
        }
    }

    fun togglePlay(
        context: Context,
        id: String,
        title: String,
        audioUrl: String,
        reciterAr: String = "الشيخ حمد الدريهم — حصن المسلم"
    ) {
        val current = _state.value
        if (current.playingId == id && (current.isLoading || mediaPlayer?.isPlaying == true)) {
            stop()
            return
        }
        playInternal(context.applicationContext, id, title, audioUrl, reciterAr)
    }

    private fun playInternal(
        context: Context,
        id: String,
        title: String,
        audioUrl: String,
        reciterAr: String
    ) {
        stop()
        appContext = context
        requestAudioFocus(context)

        val localFile = OfflineAudioCache.getLocalAdhkarFile(context, id)
        val dataSource = localFile?.absolutePath ?: audioUrl

        _state.value = AdhkarAudioState(
            playingId = id,
            playingTitle = title,
            playingReciterAr = reciterAr,
            isLoading = true,
            isPlayingOffline = localFile != null,
            errorMessage = null
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(dataSource)
                setOnPreparedListener { player ->
                    try {
                        player.start()
                        _state.update { it.copy(isLoading = false, errorMessage = null) }
                    } catch (_: Exception) {
                        failWithMessage("تعذر تشغيل صوت الذكر حالياً.")
                    }
                }
                setOnCompletionListener {
                    stop()
                }
                setOnErrorListener { _, _, _ ->
                    failWithMessage("تعذر تشغيل الصوت. تحقق من الإنترنت أو احفظ صوت الذكر للاستماع أوفلاين.")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            failWithMessage("لا يوجد اتصال بالإنترنت لتشغيل صوت الذكر حالياً.")
        }
    }

    private fun failWithMessage(msg: String) {
        releasePlayer()
        abandonAudioFocus()
        _state.value = AdhkarAudioState(errorMessage = msg)
    }

    fun stop() {
        releasePlayer()
        abandonAudioFocus()
        _state.value = AdhkarAudioState()
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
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

    private fun requestAudioFocus(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusListener)
                    .build()
                    .also { audioFocusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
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
        }
    }
}
