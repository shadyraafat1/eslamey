package com.example.data.content

import android.content.Context
import android.icu.util.Calendar as IcuCalendar
import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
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
    val source: String,
    val audioUrl: String? = null
)

data class RamadanChecklistItem(
    val id: String,
    val title: String,
    val subtitle: String
)

object RamadanHub {

    private const val HISN_AUDIO = "https://www.hisnmuslim.com/audio/ar/"

    val dailyChecklistItems: List<RamadanChecklistItem> = listOf(
        RamadanChecklistItem("fast", "صيام اليوم بإخلاص", "احتساب الأجر عند الله تعالى"),
        RamadanChecklistItem("suhoor", "السحور والنية", "«تَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً» (متفق عليه)"),
        RamadanChecklistItem("juz", "قراءة ورد / جزء من القرآن", "مواكبة ختمة رمضان المباركة"),
        RamadanChecklistItem("tarawih", "صلاة التراويح / القيام", "«مَنْ قَامَ رَمَضَانَ إِيمَانًا وَاحْتِسَابًا غُفِرَ لَهُ مَا تَقَدَّمَ مِنْ ذَنْبِهِ» (متفق عليه)"),
        RamadanChecklistItem("iftar_dua", "الدعاء عند الإفطار", "اغتنم وقت الفطر بالتضرع والدعاء وسؤال الله من خيري الدنيا والآخرة"),
        RamadanChecklistItem("sadaqah", "صدقة أو إفطار صائم", "ولو بشق تمرة أو كلمة طيبة"),
        RamadanChecklistItem("adhkar", "أذكار الصباح والمساء", "حصن الصائم طوال اليوم")
    )

    val authenticRamadanDuas: List<RamadanDuaItem> = listOf(
        RamadanDuaItem(
            id = "iftar",
            title = "دعاء الإفطار المأثور",
            text = "ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ.",
            source = "سنن أبي داود (حسّنه الألباني والدارقطني)",
            audioUrl = "${HISN_AUDIO}176.mp3"
        ),
        RamadanDuaItem(
            id = "qadr",
            title = "دعاء ليلة القدر",
            text = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي.",
            source = "سنن الترمذي (صحيح)"
        ),
        RamadanDuaItem(
            id = "hilal",
            title = "دعاء رؤية الهلال (رمضان وكل شهر)",
            text = "اللَّهُ أَكْبَرُ، اللَّهُمَّ أَهِلَّهُ عَلَيْنَا بِالْأَمْنِ وَالْإِيمَانِ، وَالسَّلَامَةِ وَالْإِسْلَامِ، وَالتَّوْفِيقِ لِمَا تُحِبُّ وَتَرْضَى، رَبُّنَا وَرَبُّكَ اللَّهُ.",
            source = "سنن الترمذي والدارمي (صححه الألباني بمجموع طرقه)",
            audioUrl = "${HISN_AUDIO}175.mp3"
        ),
        RamadanDuaItem(
            id = "tahajjud",
            title = "دعاء قيام الليل (مختصر من الحديث)",
            text = "اللَّهُمَّ لَكَ الْحَمْدُ أَنْتَ نُورُ السَّمَاوَاتِ وَالْأَرْضِ وَمَنْ فِيهِنَّ، وَلَكَ الْحَمْدُ أَنْتَ قَيِّمُ السَّمَاوَاتِ وَالْأَرْضِ وَمَنْ فِيهِنَّ ... فَاغْفِرْ لِي مَا قَدَّمْتُ وَمَا أَخَّرْتُ، وَمَا أَسْرَرْتُ وَمَا أَعْلَنْتُ.",
            source = "متفق عليه (البخاري ومسلم — حديث ابن عباس رضي الله عنهما)",
            audioUrl = "${HISN_AUDIO}32.mp3"
        ),
        RamadanDuaItem(
            id = "iftar_host",
            title = "الدعاء لمن أفطرتَ عنده",
            text = "أَفْطَرَ عِنْدَكُمُ الصَّائِمُونَ، وَأَكَلَ طَعَامَكُمُ الْأَبْرَارُ، وَصَلَّتْ عَلَيْكُمُ الْمَلَائِكَةُ.",
            source = "سنن أبي داود (صحيح — صححه الألباني والنووي)",
            audioUrl = "${HISN_AUDIO}184.mp3"
        )
    )

    private fun newUmmAlQuraCalendar(): IcuCalendar {
        return try {
            IcuCalendar.getInstance(ULocale("ar@calendar=islamic-umalqura"))
        } catch (_: Exception) {
            IslamicCalendar()
        }
    }

    /**
     * Computes Hijri countdowns to the next Ramadan (1/9) and nearest upcoming Eid
     * (1/10 Eid al-Fitr or 10/12 Eid al-Adha) using ICU Umm al-Qura Hijri calendar (API 24+).
     */
    fun computeSnapshot(
        nowMillis: Long = System.currentTimeMillis(),
        offsetDays: Int = 0
    ): RamadanEidSnapshot {
        val safeOffset = offsetDays.coerceIn(-2, 2)
        val adjustedNowMillis = nowMillis + safeOffset * 86_400_000L
        val hijri = newUmmAlQuraCalendar().apply { timeInMillis = adjustedNowMillis }
        val hijriYear = hijri.get(IcuCalendar.YEAR)
        val hijriMonth = hijri.get(IcuCalendar.MONTH) // 0-indexed: 8 = Ramadan, 9 = Shawwal, 11 = Dhu al-Hijjah
        val hijriDay = hijri.get(IcuCalendar.DAY_OF_MONTH)

        val isRamadan = hijriMonth == IslamicCalendar.RAMADAN

        val nextRamadanStart = newUmmAlQuraCalendar().apply {
            clear()
            set(IcuCalendar.YEAR, if (hijriMonth < IslamicCalendar.RAMADAN) hijriYear else hijriYear + 1)
            set(IcuCalendar.MONTH, IslamicCalendar.RAMADAN)
            set(IcuCalendar.DAY_OF_MONTH, 1)
            set(IcuCalendar.HOUR_OF_DAY, 0)
            set(IcuCalendar.MINUTE, 0)
            set(IcuCalendar.SECOND, 0)
        }.timeInMillis

        val fitrYear = if (hijriMonth < IslamicCalendar.SHAWWAL) hijriYear else hijriYear + 1
        val nextFitrMillis = newUmmAlQuraCalendar().apply {
            clear()
            set(IcuCalendar.YEAR, fitrYear)
            set(IcuCalendar.MONTH, IslamicCalendar.SHAWWAL)
            set(IcuCalendar.DAY_OF_MONTH, 1)
            set(IcuCalendar.HOUR_OF_DAY, 0)
            set(IcuCalendar.MINUTE, 0)
            set(IcuCalendar.SECOND, 0)
        }.timeInMillis

        val adhaYear = if (
            hijriMonth < IslamicCalendar.DHU_AL_HIJJAH ||
            (hijriMonth == IslamicCalendar.DHU_AL_HIJJAH && hijriDay < 10)
        ) hijriYear else hijriYear + 1
        val nextAdhaMillis = newUmmAlQuraCalendar().apply {
            clear()
            set(IcuCalendar.YEAR, adhaYear)
            set(IcuCalendar.MONTH, IslamicCalendar.DHU_AL_HIJJAH)
            set(IcuCalendar.DAY_OF_MONTH, 10)
            set(IcuCalendar.HOUR_OF_DAY, 0)
            set(IcuCalendar.MINUTE, 0)
            set(IcuCalendar.SECOND, 0)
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
    private const val KEY_CHECKLIST_DATE = "checklist_active_date"
    private const val KEY_CHECKLIST_ITEMS = "checklist_active_items"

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
        val today = todayKey()
        val savedDate = prefs.getString(KEY_CHECKLIST_DATE, "")
        if (savedDate != today) {
            return emptySet()
        }
        return prefs.getStringSet(KEY_CHECKLIST_ITEMS, emptySet())?.toSet().orEmpty()
    }

    fun toggleChecklistItem(context: Context, itemId: String): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = todayKey()
        val current = loadCompletedChecklist(context).toMutableSet()
        if (!current.add(itemId)) current.remove(itemId)
        prefs.edit()
            .putString(KEY_CHECKLIST_DATE, today)
            .putStringSet(KEY_CHECKLIST_ITEMS, current.toSet())
            .apply()
        return current.toSet()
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

    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}
