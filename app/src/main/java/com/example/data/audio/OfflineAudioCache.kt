package com.example.data.audio

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.model.ReciterOption
import com.example.data.remote.MuezzinOption
import com.example.data.remote.SalawatAudioOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
 * Manages real offline MP3 downloads for Quran Surahs, Muezzin Adhans, Salawat, & Adhkar
 * inside app-private storage (zero storage permissions needed), with disk-space checks,
 * byte-length integrity verification, background IO indexing, and persistent Quran bookmarks.
 */
object OfflineAudioCache {
    private const val PREFS_BOOKMARKS = "sakina_quran_bookmarks"
    private const val KEY_BM_SURAH = "bm_surah"
    private const val KEY_BM_NAME = "bm_name"
    private const val KEY_BM_AYAH = "bm_ayah"
    private const val KEY_BM_PAGE = "bm_page"
    private const val MIN_FREE_SPACE_BYTES = 5L * 1024L * 1024L // Keep at least 5 MB free

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    private val _downloadingKeys = MutableStateFlow<Set<String>>(emptySet())
    val downloadingKeys: StateFlow<Set<String>> = _downloadingKeys.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Int>> = _downloadProgress.asStateFlow()

    private val _downloadedKeys = MutableStateFlow<Set<String>>(emptySet())
    val downloadedKeys: StateFlow<Set<String>> = _downloadedKeys.asStateFlow()

    private val _offlineBytesTotal = MutableStateFlow(0L)
    val offlineBytesTotal: StateFlow<Long> = _offlineBytesTotal.asStateFlow()

    private val _bookmark = MutableStateFlow<QuranBookmark?>(null)
    val bookmark: StateFlow<QuranBookmark?> = _bookmark.asStateFlow()

    fun surahKey(reciterId: String, surahNumber: Int): String = "quran_${reciterId}_$surahNumber"
    fun adhanKey(muezzinId: String): String = "adhan_$muezzinId"
    fun salawatKey(salawatId: String): String = "salawat_$salawatId"
    fun adhkarKey(dhikrId: String): String = "adhkar_$dhikrId"

    /**
     * Asynchronously refreshes the local audio index off the Main Thread to avoid UI jank.
     */
    fun refreshIndex(context: Context) {
        val appCtx = context.applicationContext
        ioScope.launch {
            refreshIndexInternal(appCtx)
        }
    }

    suspend fun refreshIndexSuspend(context: Context) = withContext(Dispatchers.IO) {
        refreshIndexInternal(context.applicationContext)
    }

    private fun refreshIndexInternal(appCtx: Context) {
        val quranDir = File(appCtx.filesDir, "offline_audio/quran")
        val adhanDir = File(appCtx.filesDir, "offline_audio/adhan")
        val salawatDir = File(appCtx.filesDir, "offline_audio/salawat")
        val adhkarDir = File(appCtx.filesDir, "offline_audio/adhkar")
        val found = mutableSetOf<String>()
        var totalBytes = 0L

        fun scan(dir: File, prefix: String) {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.length() > 1024L && file.name.endsWith(".mp3")) {
                    found.add("${prefix}_${file.name.removeSuffix(".mp3")}")
                    totalBytes += file.length()
                }
            }
        }

        scan(quranDir, "quran")
        scan(adhanDir, "adhan")
        scan(salawatDir, "salawat")
        scan(adhkarDir, "adhkar")

        _downloadedKeys.value = found
        _offlineBytesTotal.value = totalBytes
        loadBookmark(appCtx)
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

    fun getLocalSalawatFile(context: Context, salawatId: String): File? {
        val dir = File(context.applicationContext.filesDir, "offline_audio/salawat")
        val file = File(dir, "${salawatId}.mp3")
        return if (file.exists() && file.length() > 1024L) file else null
    }

    fun getLocalAdhkarFile(context: Context, dhikrId: String): File? {
        val safeId = dhikrId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val dir = File(context.applicationContext.filesDir, "offline_audio/adhkar")
        val file = File(dir, "${safeId}.mp3")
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
        val ok = downloadFile(context.applicationContext, key, reciter.buildSurahUrl(surahNumber), target)
        if (ok) refreshIndexSuspend(context)
        return ok
    }

    suspend fun downloadAdhan(
        context: Context,
        muezzin: MuezzinOption
    ): Boolean {
        val key = adhanKey(muezzin.id)
        if (_downloadingKeys.value.contains(key)) return false
        val dir = File(context.applicationContext.filesDir, "offline_audio/adhan").apply { mkdirs() }
        val target = File(dir, "${muezzin.id}.mp3")
        val ok = downloadFile(context.applicationContext, key, muezzin.audioUrl, target)
        if (ok) refreshIndexSuspend(context)
        return ok
    }

    suspend fun downloadSalawat(
        context: Context,
        salawat: SalawatAudioOption
    ): Boolean {
        val key = salawatKey(salawat.id)
        if (_downloadingKeys.value.contains(key)) return false
        val dir = File(context.applicationContext.filesDir, "offline_audio/salawat").apply { mkdirs() }
        val target = File(dir, "${salawat.id}.mp3")
        val ok = downloadFile(context.applicationContext, key, salawat.audioUrl, target)
        if (ok) refreshIndexSuspend(context)
        return ok
    }

    suspend fun downloadAdhkarAudio(
        context: Context,
        dhikrId: String,
        audioUrl: String
    ): Boolean {
        val safeId = dhikrId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val key = adhkarKey(safeId)
        if (_downloadingKeys.value.contains(key)) return false
        val dir = File(context.applicationContext.filesDir, "offline_audio/adhkar").apply { mkdirs() }
        val target = File(dir, "${safeId}.mp3")
        val ok = downloadFile(context.applicationContext, key, audioUrl, target)
        if (ok) refreshIndexSuspend(context)
        return ok
    }

    fun deleteSurah(context: Context, reciterId: String, surahNumber: Int) {
        val appCtx = context.applicationContext
        ioScope.launch {
            getLocalSurahFile(appCtx, reciterId, surahNumber)?.delete()
            refreshIndexInternal(appCtx)
        }
    }

    fun deleteAdhan(context: Context, muezzinId: String) {
        val appCtx = context.applicationContext
        ioScope.launch {
            getLocalAdhanFile(appCtx, muezzinId)?.delete()
            refreshIndexInternal(appCtx)
        }
    }

    fun deleteSalawat(context: Context, salawatId: String) {
        val appCtx = context.applicationContext
        ioScope.launch {
            getLocalSalawatFile(appCtx, salawatId)?.delete()
            refreshIndexInternal(appCtx)
        }
    }

    /**
     * Exports a downloaded MP3 into the user's Downloads/Sakina folder using MediaStore
     * (API 29+) with zero storage permissions required.
     */
    suspend fun exportAudioToDeviceDownloads(
        context: Context,
        sourceFile: File,
        displayFileName: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || sourceFile.length() < 1024L) return@withContext false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
        return@withContext try {
            val safeName = displayFileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Sakina")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.applicationContext.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun downloadFile(appCtx: Context, key: String, url: String, target: File): Boolean {
        _downloadingKeys.update { it + key }
        _downloadProgress.update { it + (key to 0) }
        val ok = withContext(Dispatchers.IO) {
            val tempFile = File(target.parentFile, "${target.name}.tmp")
            try {
                if (appCtx.filesDir.usableSpace < MIN_FREE_SPACE_BYTES) {
                    return@withContext false
                }
                val request = Request.Builder().url(url).build()
                var expectedLength = -1L
                var downloaded = 0L
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext false
                    val body = response.body ?: return@withContext false
                    expectedLength = body.contentLength()
                    if (expectedLength > 0L && appCtx.filesDir.usableSpace < expectedLength + MIN_FREE_SPACE_BYTES) {
                        return@withContext false
                    }
                    var lastReportedPct = -1
                    val buffer = ByteArray(8192)
                    body.byteStream().use { input ->
                        tempFile.outputStream().use { output ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (expectedLength > 0L) {
                                    val pct = ((downloaded * 100L) / expectedLength).toInt().coerceIn(0, 100)
                                    if (pct != lastReportedPct && (pct - lastReportedPct >= 3 || pct == 100)) {
                                        lastReportedPct = pct
                                        _downloadProgress.update { map -> map + (key to pct) }
                                    }
                                }
                            }
                        }
                    }
                }
                // Verify download wasn't truncated mid-stream
                val integrityOk = downloaded > 1024L && (expectedLength <= 0L || downloaded == expectedLength)
                if (integrityOk && tempFile.length() > 1024L) {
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
        _downloadProgress.update { it - key }
        if (ok) {
            _downloadedKeys.update { it + key }
        }
        return ok
    }

    fun formatBytesLabelAr(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f ميجابايت", mb)
        else String.format(java.util.Locale.US, "%.0f كيلوبايت", (bytes / 1024.0).coerceAtLeast(0.0))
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

    fun clearBookmark(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_BOOKMARKS, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _bookmark.value = null
    }
}
