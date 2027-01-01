package com.example.data.content

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AdhkarFavoritesStore {
    private const val PREFS_NAME = "sakina_adhkar_favorites"
    private const val KEY_FAVORITE_IDS = "favorite_dhikr_ids"
    private const val KEY_DAILY_DATE = "adhkar_daily_date"
    private const val KEY_DAILY_COUNTS = "adhkar_daily_counts_serialized"
    private const val KEY_CLAIMED_STORY_IDS = "claimed_kids_story_ids"

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private val _dailyCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val dailyCounts: StateFlow<Map<String, Int>> = _dailyCounts.asStateFlow()

    private val _claimedStoryIds = MutableStateFlow<Set<String>>(emptySet())
    val claimedStoryIds: StateFlow<Set<String>> = _claimedStoryIds.asStateFlow()

    @Volatile
    private var loadedDate: String = ""

    @Volatile
    private var loaded = false

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun ensureLoaded(context: Context) {
        val today = todayKey()
        if (loaded && loadedDate == today) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!loaded) {
            val savedFavs = prefs.getStringSet(KEY_FAVORITE_IDS, emptySet()) ?: emptySet()
            _favoriteIds.value = savedFavs.toSet()

            val savedStories = prefs.getStringSet(KEY_CLAIMED_STORY_IDS, emptySet()) ?: emptySet()
            _claimedStoryIds.value = savedStories.toSet()
        }

        val savedDate = prefs.getString(KEY_DAILY_DATE, "").orEmpty()
        if (savedDate == today) {
            val serialized = prefs.getString(KEY_DAILY_COUNTS, "").orEmpty()
            _dailyCounts.value = deserializeCounts(serialized)
        } else {
            _dailyCounts.value = emptyMap()
            prefs.edit()
                .putString(KEY_DAILY_DATE, today)
                .putString(KEY_DAILY_COUNTS, "")
                .apply()
        }
        loadedDate = today
        loaded = true
    }

    fun toggleFavorite(context: Context, dhikrId: String) {
        ensureLoaded(context)
        val next = _favoriteIds.value.toMutableSet()
        if (!next.add(dhikrId)) {
            next.remove(dhikrId)
        }
        _favoriteIds.value = next
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_FAVORITE_IDS, next).apply()
    }

    fun setDailyCount(context: Context, dhikrId: String, count: Int) {
        ensureLoaded(context)
        val next = _dailyCounts.value.toMutableMap()
        if (count <= 0) {
            next.remove(dhikrId)
        } else {
            next[dhikrId] = count
        }
        _dailyCounts.value = next
        persistDailyCounts(context, next)
    }

    fun resetDailyCounts(context: Context, dhikrIds: Collection<String>) {
        ensureLoaded(context)
        val next = _dailyCounts.value.toMutableMap()
        dhikrIds.forEach { next.remove(it) }
        _dailyCounts.value = next
        persistDailyCounts(context, next)
    }

    fun markStoryClaimed(context: Context, storyId: String) {
        ensureLoaded(context)
        if (storyId in _claimedStoryIds.value) return
        val next = _claimedStoryIds.value + storyId
        _claimedStoryIds.value = next
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_CLAIMED_STORY_IDS, next).apply()
    }

    private fun persistDailyCounts(context: Context, map: Map<String, Int>) {
        val today = todayKey()
        val serialized = map.entries.joinToString(";") { (k, v) -> "$k=$v" }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DAILY_DATE, today)
            .putString(KEY_DAILY_COUNTS, serialized)
            .apply()
        loadedDate = today
    }

    private fun deserializeCounts(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, Int>()
        raw.split(";").forEach { entry ->
            val idx = entry.lastIndexOf('=')
            if (idx > 0 && idx < entry.length - 1) {
                val key = entry.substring(0, idx)
                val value = entry.substring(idx + 1).toIntOrNull() ?: return@forEach
                if (value > 0) result[key] = value
            }
        }
        return result
    }

    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _favoriteIds.value = emptySet()
        _dailyCounts.value = emptyMap()
        _claimedStoryIds.value = emptySet()
        loaded = false
        loadedDate = ""
    }
}
