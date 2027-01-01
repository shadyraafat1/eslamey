package com.example.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.data.model.ReciterOption
import com.example.data.remote.QuranNetworkClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlayerState(
    val currentSurahNumber: Int = 1,
    val currentSurahName: String = "سُورَةُ ٱلْفَاتِحَةِ",
    val selectedReciter: ReciterOption = QuranNetworkClient.defaultReciters.first(),
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlayingOffline: Boolean = false,
    val sleepTimerRemainingSec: Int = 0,
    val stopAfterCurrentSurah: Boolean = false,
    val errorMessage: String? = null
)

class QuranAudioPlayer(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun updateReciter(reciter: ReciterOption, replayIfActive: Boolean = false) {
        val current = _state.value
        _state.update { it.copy(selectedReciter = reciter, errorMessage = null) }
        if (replayIfActive || current.isPlaying || current.isLoading) {
            playSurah(current.currentSurahNumber, current.currentSurahName, reciter)
        }
    }

    fun playSurah(
        surahNumber: Int,
        surahName: String,
        reciter: ReciterOption = _state.value.selectedReciter,
        localFilePath: String? = null
    ) {
        stopInternal()
        val dataSource = localFilePath ?: reciter.buildSurahUrl(surahNumber)
        _state.update {
            it.copy(
                currentSurahNumber = surahNumber,
                currentSurahName = surahName,
                selectedReciter = reciter,
                isLoading = true,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }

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
                    player.start()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isPlaying = true,
                            durationMs = player.duration.coerceAtLeast(0).toLong(),
                            errorMessage = null
                        )
                    }
                    startProgressPolling()
                }
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            positionMs = it.durationMs
                        )
                    }
                }
                setOnErrorListener { _, _, _ ->
                    progressJob?.cancel()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isPlaying = false,
                            errorMessage = "تعذر تشغيل التلاوة الآن. يرجى التأكد من اتصالك بالإنترنت أو تجربة قارئ آخر."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isLoading = false,
                    isPlaying = false,
                    errorMessage = "لا يوجد اتصال بالإنترنت لتشغيل التلاوة الصوتية حالياً."
                )
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        val current = _state.value
        if (current.isLoading) return
        if (mp == null) {
            playSurah(current.currentSurahNumber, current.currentSurahName, current.selectedReciter)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                progressJob?.cancel()
                _state.update { it.copy(isPlaying = false) }
            } else {
                mp.start()
                _state.update { it.copy(isPlaying = true, errorMessage = null) }
                startProgressPolling()
            }
        } catch (_: Exception) {
            playSurah(current.currentSurahNumber, current.currentSurahName, current.selectedReciter)
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            val target = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L)).toInt()
            mp.seekTo(target)
            _state.update { it.copy(positionMs = target.toLong()) }
        } catch (_: Exception) {
            // Ignore seek failure when player is not ready
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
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
                        }
                    } catch (_: Exception) {
                        break
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopInternal() {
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

    fun release() {
        stopInternal()
    }
}
