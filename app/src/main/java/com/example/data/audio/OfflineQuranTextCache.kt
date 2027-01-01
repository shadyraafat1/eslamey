package com.example.data.audio

import android.content.Context
import com.example.data.content.OfflineQuranCatalog
import com.example.data.model.SurahDetail
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

object OfflineQuranTextCache {
    private const val DIR_NAME = "offline_quran_text"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val surahAdapter by lazy { moshi.adapter(SurahDetail::class.java) }

    private val tafsirMapAdapter by lazy {
        val type = Types.newParameterizedType(
            Map::class.java,
            String::class.java,
            String::class.java
        )
        moshi.adapter<Map<String, String>>(type)
    }

    private val _cachedSurahNumbers = MutableStateFlow<Set<Int>>(emptySet())
    val cachedSurahNumbers: StateFlow<Set<Int>> = _cachedSurahNumbers.asStateFlow()

    private fun cacheDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    private fun surahFile(context: Context, surahNumber: Int): File =
        File(cacheDir(context), "surah_${surahNumber}.json")

    private fun tafsirFile(context: Context, surahNumber: Int): File =
        File(cacheDir(context), "tafsir_${surahNumber}.json")

    fun refreshIndex(context: Context) {
        val appCtx = context.applicationContext
        ioScope.launch {
            val files = cacheDir(appCtx).listFiles().orEmpty()
            val nums = files.mapNotNull { file ->
                val name = file.name
                if (name.startsWith("surah_") && name.endsWith(".json") && file.length() > 10L) {
                    name.removePrefix("surah_").removeSuffix(".json").toIntOrNull()
                } else {
                    null
                }
            }.toSet()
            _cachedSurahNumbers.value = nums
        }
    }

    fun isSurahTextCached(context: Context, surahNumber: Int): Boolean =
        surahFile(context, surahNumber).let { it.exists() && it.length() > 10L }

    suspend fun saveSurah(context: Context, detail: SurahDetail) = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = OfflineQuranCatalog.normalizeSurahDetail(detail)
            val json = surahAdapter.toJson(normalized)
            val target = surahFile(context, normalized.number)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(json, Charsets.UTF_8)
            tmp.renameTo(target)
            _cachedSurahNumbers.value = _cachedSurahNumbers.value + normalized.number
        }
    }

    suspend fun loadSurah(context: Context, surahNumber: Int): SurahDetail? =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = surahFile(context, surahNumber)
                if (!file.exists() || file.length() <= 10L) return@runCatching null
                surahAdapter.fromJson(file.readText(Charsets.UTF_8))
                    ?.let { OfflineQuranCatalog.normalizeSurahDetail(it) }
            }.getOrNull()
        }

    suspend fun saveTafsir(context: Context, surahNumber: Int, tafsir: Map<Int, String>) =
        withContext(Dispatchers.IO) {
            runCatching {
                val stringKeyed = tafsir.entries.associate { (k, v) -> k.toString() to v }
                val json = tafsirMapAdapter.toJson(stringKeyed)
                val target = tafsirFile(context, surahNumber)
                val tmp = File(target.parentFile, "${target.name}.tmp")
                tmp.writeText(json, Charsets.UTF_8)
                tmp.renameTo(target)
            }
        }

    suspend fun loadTafsir(context: Context, surahNumber: Int): Map<Int, String>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = tafsirFile(context, surahNumber)
                if (!file.exists() || file.length() <= 5L) return@runCatching null
                val raw = tafsirMapAdapter.fromJson(file.readText(Charsets.UTF_8)) ?: return@runCatching null
                raw.entries.mapNotNull { (k, v) ->
                    k.toIntOrNull()?.let { it to v }
                }.toMap().takeIf { it.isNotEmpty() }
            }.getOrNull()
        }
}
