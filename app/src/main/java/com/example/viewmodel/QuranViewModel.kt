package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlayerState
import com.example.data.audio.OfflineAudioCache
import com.example.data.audio.OfflineQuranTextCache
import com.example.data.audio.QuranBookmark
import com.example.data.audio.QuranPlaybackService
import com.example.data.content.OfflineQuranCatalog
import com.example.data.model.ReciterOption
import com.example.data.model.SurahDetail
import com.example.data.model.SurahSummary
import com.example.data.remote.QuranNetworkClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

data class KhatmProjection(
    val minutesPerDay: Int,
    val pagesPerDay: Int,
    val pagesRemaining: Int,
    val estimatedDays: Int,
    val expectedCompletionDateAr: String
)

class QuranViewModel : ViewModel() {

    val audioState: StateFlow<AudioPlayerState> = QuranPlaybackService.state

    // Seeded immediately from embedded 114-Surah catalog so Quran works 100% offline!
    private val _surahsState = MutableStateFlow<UiState<List<SurahSummary>>>(
        UiState.Success(OfflineQuranCatalog.allSurahs)
    )
    val surahsState: StateFlow<UiState<List<SurahSummary>>> = _surahsState.asStateFlow()

    private val _selectedSurahState = MutableStateFlow<UiState<SurahDetail>?>(null)
    val selectedSurahState: StateFlow<UiState<SurahDetail>?> = _selectedSurahState.asStateFlow()

    private val _lastOpenedSurahNumber = MutableStateFlow(1)
    val lastOpenedSurahNumber: StateFlow<Int> = _lastOpenedSurahNumber.asStateFlow()

    private val _tafsirByAyah = MutableStateFlow<Map<Int, String>>(emptyMap())
    val tafsirByAyah: StateFlow<Map<Int, String>> = _tafsirByAyah.asStateFlow()

    private val _isLoadingTafsir = MutableStateFlow(false)
    val isLoadingTafsir: StateFlow<Boolean> = _isLoadingTafsir.asStateFlow()

    private val _tafsirError = MutableStateFlow<String?>(null)
    val tafsirError: StateFlow<String?> = _tafsirError.asStateFlow()

    private var tafsirLoadedForSurah: Int? = null

    private val _reciters = MutableStateFlow(QuranNetworkClient.defaultReciters)
    val reciters: StateFlow<List<ReciterOption>> = _reciters.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val downloadingKeys: StateFlow<Set<String>> = OfflineAudioCache.downloadingKeys
    val downloadProgress: StateFlow<Map<String, Int>> = OfflineAudioCache.downloadProgress
    val downloadedKeys: StateFlow<Set<String>> = OfflineAudioCache.downloadedKeys
    val offlineBytesTotal: StateFlow<Long> = OfflineAudioCache.offlineBytesTotal
    val cachedTextSurahs: StateFlow<Set<Int>> = OfflineQuranTextCache.cachedSurahNumbers
    val bookmark: StateFlow<QuranBookmark?> = OfflineAudioCache.bookmark

    init {
        QuranPlaybackService.updateSurahNamesCatalog(OfflineQuranCatalog.surahNamesMap)
        refreshReciters()
    }

    fun syncOfflineIndex(context: Context) {
        OfflineAudioCache.refreshIndex(context)
        OfflineQuranTextCache.refreshIndex(context)
    }

    fun loadSurahs() {
        // Ensure offline catalog is always available; optionally refresh silently from API
        if (_surahsState.value !is UiState.Success) {
            _surahsState.value = UiState.Success(OfflineQuranCatalog.allSurahs)
        }
        viewModelScope.launch {
            try {
                val response = QuranNetworkClient.alQuranApi.getAllSurahs()
                if (response.data.size == 114) {
                    _surahsState.value = UiState.Success(response.data)
                    QuranPlaybackService.updateSurahNamesCatalog(
                        response.data.associate { it.number to it.name }
                    )
                }
            } catch (_: Exception) {
                // Keep embedded offline 114-Surah catalog cleanly without erroring
            }
        }
    }

    private fun refreshReciters() {
        viewModelScope.launch {
            val liveList = QuranNetworkClient.fetchLiveReciters()
            _reciters.value = liveList
            QuranPlaybackService.updateRecitersCatalog(liveList)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Cache-first Surah loader: opens instantly from local storage when cached (zero offline delay),
     * strips AlQuran Cloud's duplicate Basmalah cleanly, and fetches from network only if not cached.
     */
    fun openSurah(surahNumber: Int, context: Context? = null) {
        _lastOpenedSurahNumber.value = surahNumber
        _selectedSurahState.value = UiState.Loading
        if (tafsirLoadedForSurah != surahNumber) {
            _tafsirByAyah.value = emptyMap()
            _tafsirError.value = null
            tafsirLoadedForSurah = null
        }
        viewModelScope.launch {
            // 1. Check local offline cache first for instant opening
            val cached = context?.let { OfflineQuranTextCache.loadSurah(it.applicationContext, surahNumber) }
            if (cached != null) {
                _selectedSurahState.value = UiState.Success(
                    OfflineQuranCatalog.normalizeSurahDetail(cached)
                )
                return@launch
            }

            // 2. Not cached yet -> fetch Uthmani text from AlQuran Cloud & cache locally
            try {
                val response = QuranNetworkClient.alQuranApi.getSurahUthmani(surahNumber)
                val detail = response.data
                if (detail != null) {
                    val normalized = OfflineQuranCatalog.normalizeSurahDetail(detail)
                    _selectedSurahState.value = UiState.Success(normalized)
                    context?.let { OfflineQuranTextCache.saveSurah(it.applicationContext, normalized) }
                } else {
                    _selectedSurahState.value = UiState.Error("تعذر تحميل آيات السورة.")
                }
            } catch (_: Exception) {
                _selectedSurahState.value = UiState.Error(
                    "هذه السورة لم تُحفظ بعد على جهازك؛ يرجى الاتصال بالإنترنت لفتحها أول مرة وستُحفظ تلقائياً للقراءة أوفلاين."
                )
            }
        }
    }

    fun ensureTafsirLoaded(surahNumber: Int, context: Context? = null) {
        if (tafsirLoadedForSurah == surahNumber && _tafsirByAyah.value.isNotEmpty()) return
        if (_isLoadingTafsir.value) return
        _isLoadingTafsir.value = true
        _tafsirError.value = null
        viewModelScope.launch {
            try {
                // Cache-first for instant offline tafsir
                val cached = context?.let { OfflineQuranTextCache.loadTafsir(it.applicationContext, surahNumber) }
                if (cached != null) {
                    _tafsirByAyah.value = cached
                    tafsirLoadedForSurah = surahNumber
                    return@launch
                }
                val resp = QuranNetworkClient.alQuranApi.getSurahTafsirMuyassar(surahNumber)
                val ayahs = resp.data?.ayahs.orEmpty()
                if (ayahs.isNotEmpty()) {
                    val map = ayahs.associate { it.numberInSurah to it.text }
                    _tafsirByAyah.value = map
                    tafsirLoadedForSurah = surahNumber
                    context?.let { OfflineQuranTextCache.saveTafsir(it.applicationContext, surahNumber, map) }
                } else {
                    _tafsirError.value = "تعذر جلب التفسير الميسّر لهذه السورة حالياً."
                }
            } catch (_: Exception) {
                _tafsirError.value = "يتطلب التفسير الميسّر اتصالاً بالإنترنت لأول مرة فقط ثم يُحفظ تلقائياً أوفلاين."
            } finally {
                _isLoadingTafsir.value = false
            }
        }
    }

    fun saveBookmark(context: Context, surahNumber: Int, surahName: String, ayahNum: Int, page: Int) {
        OfflineAudioCache.saveBookmark(
            context = context,
            bookmark = QuranBookmark(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumberInSurah = ayahNum,
                page = page
            )
        )
    }

    fun downloadSurahOffline(
        context: Context,
        surahNumber: Int,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val reciter = audioState.value.selectedReciter
        viewModelScope.launch {
            val ok = OfflineAudioCache.downloadSurah(context, reciter, surahNumber)
            onComplete?.invoke(ok)
        }
    }

    fun deleteDownloadedSurah(context: Context, surahNumber: Int) {
        val reciter = audioState.value.selectedReciter
        OfflineAudioCache.deleteSurah(context, reciter.id, surahNumber)
    }

    fun exportSurahToDeviceDownloads(
        context: Context,
        surahNumber: Int,
        surahName: String,
        onResult: (Boolean) -> Unit
    ) {
        val reciter = audioState.value.selectedReciter
        viewModelScope.launch {
            val file = OfflineAudioCache.getLocalSurahFile(context, reciter.id, surahNumber)
                ?: run {
                    val ok = OfflineAudioCache.downloadSurah(context, reciter, surahNumber)
                    if (!ok) {
                        onResult(false)
                        return@launch
                    }
                    OfflineAudioCache.getLocalSurahFile(context, reciter.id, surahNumber)
                }
            if (file == null) {
                onResult(false)
                return@launch
            }
            val fileName = "${surahNumber.toString().padStart(3, '0')}_${reciter.id}.mp3"
            val exported = OfflineAudioCache.exportAudioToDeviceDownloads(context, file, fileName)
            onResult(exported)
        }
    }

    fun closeSurahReader() {
        _selectedSurahState.value = null
    }

    fun selectReciter(context: Context, reciter: ReciterOption) {
        QuranPlaybackService.selectReciter(context, reciter, replayIfActive = audioState.value.isPlaying)
    }

    fun playSurah(context: Context, surahNumber: Int, surahName: String) {
        val reciter = audioState.value.selectedReciter
        QuranPlaybackService.playSurah(context, surahNumber, surahName, reciter.id)
    }

    fun togglePlayPause(context: Context) {
        QuranPlaybackService.togglePlayPause(context)
    }

    fun seekTo(context: Context, positionMs: Long) {
        QuranPlaybackService.seekTo(context, positionMs)
    }

    fun playNextSurah(context: Context) {
        QuranPlaybackService.playNext(context)
    }

    fun playPreviousSurah(context: Context) {
        QuranPlaybackService.playPrevious(context)
    }

    fun setSleepTimer(context: Context, minutes: Int) {
        QuranPlaybackService.setSleepTimer(context, minutes)
    }

    fun stopBackgroundPlayback(context: Context) {
        QuranPlaybackService.stop(context)
    }

    fun calculateKhatmProjection(minutesPerDay: Int, pagesCompleted: Int): KhatmProjection {
        val pagesPerDay = (minutesPerDay / 5).coerceAtLeast(1)
        val remaining = (604 - pagesCompleted).coerceAtLeast(0)
        val daysNeeded = if (remaining == 0) 0 else ceil(remaining.toDouble() / pagesPerDay.toDouble()).toInt()
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysNeeded) }
        val formatter = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar"))
        return KhatmProjection(
            minutesPerDay = minutesPerDay,
            pagesPerDay = pagesPerDay,
            pagesRemaining = remaining,
            estimatedDays = daysNeeded,
            expectedCompletionDateAr = if (remaining == 0) "أتممت الختمة بحمد الله!" else formatter.format(cal.time)
        )
    }
}
