package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlayerState
import com.example.data.audio.OfflineAudioCache
import com.example.data.audio.OfflineQuranTextCache
import com.example.data.audio.QuranBookmark
import com.example.data.audio.QuranPlaybackService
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

    // Directly mirrors the foreground QuranPlaybackService so playback continues
    // smoothly with the screen off or app minimized.
    val audioState: StateFlow<AudioPlayerState> = QuranPlaybackService.state

    private val _surahsState = MutableStateFlow<UiState<List<SurahSummary>>>(UiState.Loading)
    val surahsState: StateFlow<UiState<List<SurahSummary>>> = _surahsState.asStateFlow()

    private val _selectedSurahState = MutableStateFlow<UiState<SurahDetail>?>(null)
    val selectedSurahState: StateFlow<UiState<SurahDetail>?> = _selectedSurahState.asStateFlow()

    // Tafsir Al-Muyassar map keyed by ayah numberInSurah for the currently open Surah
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
        loadSurahs()
        refreshReciters()
    }

    fun syncOfflineIndex(context: Context) {
        OfflineAudioCache.refreshIndex(context)
        OfflineQuranTextCache.refreshIndex(context)
    }

    fun loadSurahs() {
        _surahsState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val response = QuranNetworkClient.alQuranApi.getAllSurahs()
                if (response.data.isNotEmpty()) {
                    _surahsState.value = UiState.Success(response.data)
                    QuranPlaybackService.updateSurahNamesCatalog(
                        response.data.associate { it.number to it.name }
                    )
                } else {
                    _surahsState.value = UiState.Error("لم يتم العثور على قائمة السور حالياً.")
                }
            } catch (_: Exception) {
                _surahsState.value = UiState.Error(
                    "لا يوجد اتصال بالإنترنت لجلب قائمة السور من AlQuran Cloud. تأكد من اتصالك وأعد المحاولة."
                )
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

    fun openSurah(surahNumber: Int, context: Context? = null) {
        _selectedSurahState.value = UiState.Loading
        if (tafsirLoadedForSurah != surahNumber) {
            _tafsirByAyah.value = emptyMap()
            _tafsirError.value = null
            tafsirLoadedForSurah = null
        }
        viewModelScope.launch {
            try {
                val response = QuranNetworkClient.alQuranApi.getSurahUthmani(surahNumber)
                val detail = response.data
                if (detail != null) {
                    _selectedSurahState.value = UiState.Success(detail)
                    context?.let { OfflineQuranTextCache.saveSurah(it.applicationContext, detail) }
                } else {
                    val cached = context?.let { OfflineQuranTextCache.loadSurah(it.applicationContext, surahNumber) }
                    if (cached != null) {
                        _selectedSurahState.value = UiState.Success(cached)
                    } else {
                        _selectedSurahState.value = UiState.Error("تعذر تحميل آيات السورة.")
                    }
                }
            } catch (_: Exception) {
                val cached = context?.let { OfflineQuranTextCache.loadSurah(it.applicationContext, surahNumber) }
                if (cached != null) {
                    _selectedSurahState.value = UiState.Success(cached)
                } else {
                    _selectedSurahState.value = UiState.Error(
                        "تعذر تحميل نص السورة بالرسم العثماني. يرجى التحقق من اتصال الإنترنت والمحاولة مجدداً."
                    )
                }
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
                val resp = QuranNetworkClient.alQuranApi.getSurahTafsirMuyassar(surahNumber)
                val ayahs = resp.data?.ayahs.orEmpty()
                if (ayahs.isNotEmpty()) {
                    val map = ayahs.associate { it.numberInSurah to it.text }
                    _tafsirByAyah.value = map
                    tafsirLoadedForSurah = surahNumber
                    context?.let { OfflineQuranTextCache.saveTafsir(it.applicationContext, surahNumber, map) }
                } else {
                    val cached = context?.let { OfflineQuranTextCache.loadTafsir(it.applicationContext, surahNumber) }
                    if (cached != null) {
                        _tafsirByAyah.value = cached
                        tafsirLoadedForSurah = surahNumber
                    } else {
                        _tafsirError.value = "تعذر جلب التفسير الميسّر لهذه السورة حالياً."
                    }
                }
            } catch (_: Exception) {
                val cached = context?.let { OfflineQuranTextCache.loadTafsir(it.applicationContext, surahNumber) }
                if (cached != null) {
                    _tafsirByAyah.value = cached
                    tafsirLoadedForSurah = surahNumber
                } else {
                    _tafsirError.value = "يتطلب التفسير الميسّر اتصالاً بالإنترنت (سيُحفظ تلقائياً بعد أول فتح)."
                }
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
        val formatter = SimpleDateFormat("d MMMM yyyy", Locale("ar"))
        return KhatmProjection(
            minutesPerDay = minutesPerDay,
            pagesPerDay = pagesPerDay,
            pagesRemaining = remaining,
            estimatedDays = daysNeeded,
            expectedCompletionDateAr = if (remaining == 0) "أتممت الختمة بحمد الله!" else formatter.format(cal.time)
        )
    }
}
