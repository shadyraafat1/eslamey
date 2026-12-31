package com.example.data.content

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdhkarFavoritesStore {
    private const val PREFS_NAME = "sakina_adhkar_favorites"
    private const val KEY_FAVORITE_IDS = "favorite_dhikr_ids"

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_FAVORITE_IDS, emptySet()) ?: emptySet()
        _favoriteIds.value = saved.toSet()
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
}
