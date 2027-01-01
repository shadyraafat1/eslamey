package com.example.data.content

import android.content.Context
import android.icu.util.IslamicCalendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CountdownBreakdown(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long
) {
    fun clockText(): String = "%02d:%02d:%02d".format(hours, minutes, seconds)
}

data class RamadanEidSnapshot(
    val isCurrentlyRamadan: Boolean,
    val ramadanDayNumber: Int,
    val hijriYear: Int,
    val ramadanCountdown: CountdownBreakdown,
    val upcomingEidNameAr: String,
    val eidCountdown: CountdownBreakdown
)

data class RamadanDuaItem(
    val id: String,
    val title: String,
    val text: String,
    val source: String
)

data class RamadanChecklistItem(
    val id: String,
    val title: String,
    val subtitle: String
)

object RamadanHub {

    val dailyChecklistItems: List<RamadanChecklistItem> = listOf(
        RamadanChecklistItem("fast", "صيام اليوم بإخلاص", "احتساب الأجر عند الله"),
        RamadanChecklistItem("suhoor", "السحور والنية", "«تسحّروا فإن في السحور بركة»"),
        RamadanChecklistItem("juz", "قراءة ورد / جزء من القرآن", "مواكبة ختمة رمضان المباركة"),
        RamadanChecklistItem("tarawih", "صلاة التراويح / القيام", "«من قام رمضان إيماناً واحتساباً...»"),
        RamadanChecklistItem("iftar_dua", "الدعاء قبل الإفطار", "للصائم عند فطره دعوة لا تُرد"),
        RamadanChecklistItem("sadaqah", "صدقة أو إفطار صائم", "ولو بشق تمرة أو كلمة طيبة"),
        RamadanChecklistItem("adhkar", "أذكار الصباح والمساء", "حصن الصائم طوال اليوم")
    )

    val authenticRamadanDuas: List<RamadanDuaItem> = listOf(
        RamadanDuaItem(
            id = "iftar",
            title = "دعاء الإفطار الصحيح",
            text = "ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ.",
            source = "سنن أبي داود (حسن صحيح)"
        ),
        RamadanDuaItem(
            id = "qadr",
            title = "دعاء ليلة القدر",
            text = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي.",
            source = "سنن الترمذي (صحيح)"
        ),
        RamadanDuaItem(
            id = "hilal",
            title = "دعاء رؤية هلال رمضان",
            text = "اللَّهُمَّ أَهْلِلْهُ عَلَيْنَا بِالْيُمْنِ وَالْإِيمَانِ، وَالسَّلَامَةِ وَالْإِسْلَامِ، رَبِّي وَرَبُّكَ اللَّهُ.",
            source = "سنن الترمذي (صحيح)"
        ),
        RamadanDuaItem(
            id = "tahajjud",
            title = "دعاء قيام الليل",
            text = "اللَّهُمَّ لَكَ الْحَمْدُ أَنْتَ نُورُ السَّمَاوَاتِ وَالْأَرْضِ وَمَنْ فِيهِنَّ، وَلَكَ الْحَمْدُ أَنْتَ قَيِّمُ السَّمَاوَاتِ وَالْأَرْضِ وَمَنْ فِيهِنَّ، فَاغْفِرْ لِي مَا قَدَّمْتُ وَمَا أَخَّرْتُ.",
            source = "متفق عليه (البخاري ومسلم)"
        ),
        RamadanDuaItem(
            id = "iftar_host",
            title = "الدعاء لمن أفطرتَ عنده",
            text = "أَفْطَرَ عِنْدَكُمُ الصَّائِمُونَ، وَأَكَلَ طَعَامَكُمُ الْأَبْرَارُ، وَصَلَّتْ عَلَيْكُمُ الْمَلَائِكَةُ.",
            source = "سنن أبي داود (صحيح)"
        )
    )

    /**
     * Computes live Hijri-accurate countdowns to the next Ramadan (1/9) and
     * the nearest upcoming Eid (1/10 Eid al-Fitr or 10/12 Eid al-Adha)
     * using Android's built-in ICU IslamicCalendar (API 24+).
     */
    fun computeSnapshot(
        nowMillis: Long = System.currentTimeMillis(),
        offsetDays: Int = 0
    ): RamadanEidSnapshot {
        val safeOffset = offsetDays.coerceIn(-2, 2)
        val adjustedNowMillis = nowMillis + safeOffset * 86_400_000L
        val hijri = IslamicCalendar().apply { timeInMillis = adjustedNowMillis }
        val hijriYear = hijri.get(IslamicCalendar.YEAR)
        val hijriMonth = hijri.get(IslamicCalendar.MONTH) // 0-indexed: 8 = Ramadan, 9 = Shawwal, 11 = Dhu al-Hijjah
        val hijriDay = hijri.get(IslamicCalendar.DAY_OF_MONTH)

        val isRamadan = hijriMonth == IslamicCalendar.RAMADAN

        // Next 1 Ramadan
        val nextRamadanStart = IslamicCalendar().apply {
            clear()
            set(IslamicCalendar.YEAR, if (hijriMonth < IslamicCalendar.RAMADAN) hijriYear else hijriYear + 1)
            set(IslamicCalendar.MONTH, IslamicCalendar.RAMADAN)
            set(IslamicCalendar.DAY_OF_MONTH, 1)
            set(IslamicCalendar.HOUR_OF_DAY, 0)
            set(IslamicCalendar.MINUTE, 0)
            set(IslamicCalendar.SECOND, 0)
        }.timeInMillis

        // Next Eid al-Fitr (1 Shawwal)
        val fitrYear = if (hijriMonth < IslamicCalendar.SHAWWAL || (hijriMonth == IslamicCalendar.SHAWWAL && hijriDay < 1)) hijriYear else hijriYear + 1
        val nextFitrMillis = IslamicCalendar().apply {
            clear()
            set(IslamicCalendar.YEAR, fitrYear)
            set(IslamicCalendar.MONTH, IslamicCalendar.SHAWWAL)
            set(IslamicCalendar.DAY_OF_MONTH, 1)
            set(IslamicCalendar.HOUR_OF_DAY, 0)
            set(IslamicCalendar.MINUTE, 0)
            set(IslamicCalendar.SECOND, 0)
        }.timeInMillis

        // Next Eid al-Adha (10 Dhu al-Hijjah)
        val adhaYear = if (hijriMonth < IslamicCalendar.DHU_AL_HIJJAH || (hijriMonth == IslamicCalendar.DHU_AL_HIJJAH && hijriDay < 10)) hijriYear else hijriYear + 1
        val nextAdhaMillis = IslamicCalendar().apply {
            clear()
            set(IslamicCalendar.YEAR, adhaYear)
            set(IslamicCalendar.MONTH, IslamicCalendar.DHU_AL_HIJJAH)
            set(IslamicCalendar.DAY_OF_MONTH, 10)
            set(IslamicCalendar.HOUR_OF_DAY, 0)
            set(IslamicCalendar.MINUTE, 0)
            set(IslamicCalendar.SECOND, 0)
        }.timeInMillis

        val useFitr = (nextFitrMillis - adjustedNowMillis) <= (nextAdhaMillis - adjustedNowMillis)
        val targetEidMillis = if (useFitr) nextFitrMillis else nextAdhaMillis
        val targetEidName = if (useFitr) "عيد الفطر المبارك" else "عيد الأضحى المبارك"

        return RamadanEidSnapshot(
            isCurrentlyRamadan = isRamadan,
            ramadanDayNumber = if (isRamadan) hijriDay else 0,
            hijriYear = hijriYear,
            ramadanCountdown = breakdown(nextRamadanStart - adjustedNowMillis),
            upcomingEidNameAr = targetEidName,
            eidCountdown = breakdown(targetEidMillis - adjustedNowMillis)
        )
    }

    private fun breakdown(diffMillis: Long): CountdownBreakdown {
        val safe = diffMillis.coerceAtLeast(0L) / 1000L
        val days = safe / 86_400L
        val hours = (safe % 86_400L) / 3_600L
        val minutes = (safe % 3_600L) / 60L
        val seconds = safe % 60L
        return CountdownBreakdown(days, hours, minutes, seconds)
    }

    fun formatImsakTime(fajrRaw: String): String {
        val clean = fajrRaw.substringBefore(" ").trim()
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return "--:--"
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return "--:--"
        val total = (h * 60 + m - 10 + 1440) % 1440
        val hh = total / 60
        val mm = total % 60
        val amPm = if (hh < 12) "ص" else "م"
        val h12 = when {
            hh == 0 -> 12
            hh > 12 -> hh - 12
            else -> hh
        }
        return "%d:%02d %s".format(h12, mm, amPm)
    }
}

object RamadanPrefsStore {
    private const val PREFS_NAME = "sakina_ramadan_prefs"
    private const val KEY_JUZ_DONE = "ramadan_juz_done"
    private const val KEY_HIJRI_OFFSET_DAYS = "hijri_offset_days"

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun loadHijriOffset(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_HIJRI_OFFSET_DAYS, 0).coerceIn(-2, 2)
    }

    fun saveHijriOffset(context: Context, offsetDays: Int) {
        val safe = offsetDays.coerceIn(-2, 2)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_HIJRI_OFFSET_DAYS, safe).apply()
        com.example.widget.SakinaRamadanWidgetProvider.updateAllWidgets(context.applicationContext)
    }

    fun loadCompletedChecklist(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "checklist_${todayKey()}"
        return prefs.getStringSet(key, emptySet())?.toSet().orEmpty()
    }

    fun toggleChecklistItem(context: Context, itemId: String): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "checklist_${todayKey()}"
        val next = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!next.add(itemId)) next.remove(itemId)
        prefs.edit().putStringSet(key, next).apply()
        return next.toSet()
    }

    fun loadCompletedJuz(context: Context): Set<Int> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_JUZ_DONE, emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            .orEmpty()
    }

    fun toggleJuz(context: Context, juzNumber: Int): Set<Int> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = loadCompletedJuz(context).toMutableSet()
        if (!current.add(juzNumber)) current.remove(juzNumber)
        prefs.edit().putStringSet(KEY_JUZ_DONE, current.map { it.toString() }.toSet()).apply()
        return current.toSet()
    }
}
