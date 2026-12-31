package com.example.data.audio

import android.content.Context
import com.example.data.model.ReciterOption
import com.example.data.remote.MuezzinOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

data class QuranBookmark(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumberInSurah: Int,
    val page: Int
)

/**
 * Manages real offline MP3 downloads for Quran Surahs & Muezzin Adhans
 * inside app-private storage (zero storage permissions needed),
 * plus persistent Quran reading bookmarks.
 */
object OfflineAudioCache {
    private const val PREFS_BOOKMARKS = "sakina_quran_bookmarks"
    private const val KEY_BM_SURAH = "bm_surah"
    private const val KEY_BM_NAME = "bm_name"
    private const val KEY_BM_AYAH = "bm_ayah"
    private const val KEY_BM_PAGE = "bm_page"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private val _downloadingKeys = MutableStateFlow<Set<String>>(emptySet())
    val downloadingKeys: StateFlow<Set<String>> = _downloadingKeys.asStateFlow()

    private val _downloadedKeys = MutableStateFlow<Set<String>>(emptySet())
    val downloadedKeys: StateFlow<Set<String>> = _downloadedKeys.asStateFlow()

    private val _bookmark = MutableStateFlow<QuranBookmark?>(null)
    val bookmark: StateFlow<QuranBookmark?> = _bookmark.asStateFlow()

    fun surahKey(reciterId: String, surahNumber: Int): String = "quran_${reciterId}_$surahNumber"
    fun adhanKey(muezzinId: String): String = "adhan_$muezzinId"

    fun refreshIndex(context: Context) {
        val quranDir = File(context.applicationContext.filesDir, "offline_audio/quran")
        val adhanDir = File(context.applicationContext.filesDir, "offline_audio/adhan")
        val found = mutableSetOf<String>()
        quranDir.listFiles()?.forEach { file ->
            if (file.isFile && file.length() > 1024L && file.name.endsWith(".mp3")) {
                found.add("quran_${file.name.removeSuffix(".mp3")}")
            }
        }
        adhanDir.listFiles()?.forEach { file ->
            if (file.isFile && file.length() > 1024L && file.name.endsWith(".mp3")) {
                found.add("adhan_${file.name.removeSuffix(".mp3")}")
            }
        }
        _downloadedKeys.value = found
        loadBookmark(context)
    }

    fun getLocalSurahFile(context: Context, reciterId: String, surahNumber: Int): File? {
        val dir = File(context.applicationContext.filesDir, "offline_audio/quran")
        val file = File(dir, "${reciterId}_${surahNumber}.mp3")
        return if (file.exists() && file.length() > 1024L) file else null
    }

    fun getLocalAdhanFile(context: Context, muezzinId: String): File? {
        val dir = File(context.applicationContext.filesDir, "offline_audio/adhan")
        val file = File(dir, "${muezzinId}.mp3")
        return if (file.exists() && file.length() > 1024L) file else null
    }

    suspend fun downloadSurah(
        context: Context,
        reciter: ReciterOption,
        surahNumber: Int
    ): Boolean {
        val key = surahKey(reciter.id, surahNumber)
        if (_downloadingKeys.value.contains(key)) return false
        val dir = File(context.applicationContext.filesDir, "offline_audio/quran").apply { mkdirs() }
        val target = File(dir, "${reciter.id}_${surahNumber}.mp3")
        return downloadFile(key, reciter.buildSurahUrl(surahNumber), target)
    }

    suspend fun downloadAdhan(
        context: Context,
        muezzin: MuezzinOption
    ): Boolean {
        val key = adhanKey(muezzin.id)
        if (_downloadingKeys.value.contains(key)) return false
        val dir = File(context.applicationContext.filesDir, "offline_audio/adhan").apply { mkdirs() }
        val target = File(dir, "${muezzin.id}.mp3")
        return downloadFile(key, muezzin.audioUrl, target)
    }

    private suspend fun downloadFile(key: String, url: String, target: File): Boolean {
        _downloadingKeys.update { it + key }
        val ok = withContext(Dispatchers.IO) {
            val tempFile = File(target.parentFile, "${target.name}.tmp")
            try {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext false
                    val body = response.body ?: return@withContext false
                    body.byteStream().use { input ->
                        tempFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                if (tempFile.length() > 1024L) {
                    if (target.exists()) target.delete()
                    tempFile.renameTo(target)
                } else {
                    tempFile.delete()
                    false
                }
            } catch (_: Exception) {
                tempFile.delete()
                false
            }
        }
        _downloadingKeys.update { it - key }
        if (ok) {
            _downloadedKeys.update { it + key }
        }
        return ok
    }

    fun loadBookmark(context: Context): QuranBookmark? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_BOOKMARKS, Context.MODE_PRIVATE)
        val surahNum = prefs.getInt(KEY_BM_SURAH, 0)
        if (surahNum <= 0) {
            _bookmark.value = null
            return null
        }
        val bm = QuranBookmark(
            surahNumber = surahNum,
            surahName = prefs.getString(KEY_BM_NAME, "سورة رقم $surahNum") ?: "سورة رقم $surahNum",
            ayahNumberInSurah = prefs.getInt(KEY_BM_AYAH, 1),
            page = prefs.getInt(KEY_BM_PAGE, 1)
        )
        _bookmark.value = bm
        return bm
    }

    fun saveBookmark(context: Context, bookmark: QuranBookmark) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_BOOKMARKS, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_BM_SURAH, bookmark.surahNumber)
            .putString(KEY_BM_NAME, bookmark.surahName)
            .putInt(KEY_BM_AYAH, bookmark.ayahNumberInSurah)
            .putInt(KEY_BM_PAGE, bookmark.page)
            .apply()
        _bookmark.value = bookmark
    }
}
