package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlayerState
import com.example.data.audio.OfflineAudioCache
import com.example.data.audio.QuranAudioPlayer
import com.example.data.audio.QuranBookmark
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

    private val audioPlayer = QuranAudioPlayer(viewModelScope)
    val audioState: StateFlow<AudioPlayerState> = audioPlayer.state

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
    val downloadedKeys: StateFlow<Set<String>> = OfflineAudioCache.downloadedKeys
    val bookmark: StateFlow<QuranBookmark?> = OfflineAudioCache.bookmark

    init {
        loadSurahs()
        refreshReciters()
    }

    fun syncOfflineIndex(context: Context) {
        OfflineAudioCache.refreshIndex(context)
    }

    fun loadSurahs() {
        _surahsState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val response = QuranNetworkClient.alQuranApi.getAllSurahs()
                if (response.data.isNotEmpty()) {
                    _surahsState.value = UiState.Success(response.data)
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
            val currentId = audioState.value.selectedReciter.id
            liveList.firstOrNull { it.id == currentId }?.let { updated ->
                audioPlayer.updateReciter(updated, replayIfActive = false)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openSurah(surahNumber: Int) {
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
                } else {
                    _selectedSurahState.value = UiState.Error("تعذر تحميل آيات السورة.")
                }
            } catch (_: Exception) {
                _selectedSurahState.value = UiState.Error(
                    "تعذر تحميل نص السورة بالرسم العثماني. يرجى التحقق من اتصال الإنترنت والمحاولة مجدداً."
                )
            }
        }
    }

    fun ensureTafsirLoaded(surahNumber: Int) {
        if (tafsirLoadedForSurah == surahNumber && _tafsirByAyah.value.isNotEmpty()) return
        if (_isLoadingTafsir.value) return
        _isLoadingTafsir.value = true
        _tafsirError.value = null
        viewModelScope.launch {
            try {
                val resp = QuranNetworkClient.alQuranApi.getSurahTafsirMuyassar(surahNumber)
                val ayahs = resp.data?.ayahs.orEmpty()
                if (ayahs.isNotEmpty()) {
                    _tafsirByAyah.value = ayahs.associate { it.numberInSurah to it.text }
                    tafsirLoadedForSurah = surahNumber
                } else {
                    _tafsirError.value = "تعذر جلب التفسير الميسّر لهذه السورة حالياً."
                }
            } catch (_: Exception) {
                _tafsirError.value = "يتطلب التفسير الميسّر اتصالاً بالإنترنت."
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

    fun downloadSurahOffline(context: Context, surahNumber: Int) {
        val reciter = audioState.value.selectedReciter
        viewModelScope.launch {
            OfflineAudioCache.downloadSurah(context, reciter, surahNumber)
        }
    }

    fun closeSurahReader() {
        _selectedSurahState.value = null
    }

    fun selectReciter(reciter: ReciterOption) {
        audioPlayer.updateReciter(reciter, replayIfActive = audioState.value.isPlaying)
    }

    fun playSurah(context: Context, surahNumber: Int, surahName: String) {
        val reciter = audioState.value.selectedReciter
        val localFile = OfflineAudioCache.getLocalSurahFile(context, reciter.id, surahNumber)
        audioPlayer.playSurah(
            surahNumber = surahNumber,
            surahName = surahName,
            reciter = reciter,
            localFilePath = localFile?.absolutePath
        )
    }

    fun togglePlayPause() {
        audioPlayer.togglePlayPause()
    }

    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
    }

    fun playNextSurah(context: Context) {
        val current = audioState.value.currentSurahNumber
        val nextNum = if (current >= 114) 1 else current + 1
        val nextName = findSurahName(nextNum)
        playSurah(context, nextNum, nextName)
        if (_selectedSurahState.value != null) {
            openSurah(nextNum)
        }
    }

    fun playPreviousSurah(context: Context) {
        val current = audioState.value.currentSurahNumber
        val prevNum = if (current <= 1) 114 else current - 1
        val prevName = findSurahName(prevNum)
        playSurah(context, prevNum, prevName)
        if (_selectedSurahState.value != null) {
            openSurah(prevNum)
        }
    }

    private fun findSurahName(number: Int): String {
        val list = (_surahsState.value as? UiState.Success)?.data.orEmpty()
        return list.firstOrNull { it.number == number }?.name ?: "سورة رقم $number"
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

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
