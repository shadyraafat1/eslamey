package com.example.widget

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SakinaWidgetSnapshot(
    val theme: SakinaWidgetTheme = SakinaWidgetTheme.LIQUID_GLASS,
    val glassOpacityPercent: Int = 82,
    val showDhikrLine: Boolean = true,
    val cityNameAr: String = "القاهرة",
    val hijriDateAr: String = "مواقيت الصلاة والأذكار",
    val nextPrayerNameAr: String = "العصر",
    val nextPrayerTimeAr: String = "3:15 م",
    val fajr: String = "5:00 ص",
    val dhuhr: String = "12:00 م",
    val asr: String = "3:15 م",
    val maghrib: String = "5:45 م",
    val isha: String = "7:10 م",
    val dhikrIndex: Int = 0,
    val ayahIndex: Int = 0
)

/**
 * Lightweight synchronous device store backed by SharedPreferences so Android's
 * AppWidgetProvider can render live prayer times and selected glass themes instantly.
 */
object SakinaWidgetStore {
    private const val PREFS_NAME = "sakina_widget_prefs"
    private const val KEY_THEME = "widget_theme"
    private const val KEY_OPACITY = "widget_opacity"
    private const val KEY_SHOW_DHIKR = "widget_show_dhikr"
    private const val KEY_CITY = "widget_city"
    private const val KEY_HIJRI = "widget_hijri"
    private const val KEY_NEXT_NAME = "widget_next_name"
    private const val KEY_NEXT_TIME = "widget_next_time"
    private const val KEY_FAJR = "widget_fajr"
    private const val KEY_DHUHR = "widget_dhuhr"
    private const val KEY_ASR = "widget_asr"
    private const val KEY_MAGHRIB = "widget_maghrib"
    private const val KEY_ISHA = "widget_isha"
    private const val KEY_DHIKR_IDX = "widget_dhikr_idx"
    private const val KEY_AYAH_IDX = "widget_ayah_idx"

    val widgetDhikrLines: List<String> = listOf(
        "صلِّ على محمد ﷺ • سبحان الله وبحمده",
        "أستغفر الله العظيم وأتوب إليه",
        "لا حول ولا قوة إلا بالله العلي العظيم",
        "اللهم صلِّ وسلّم وبارك على نبينا محمد ﷺ",
        "سبحان الله والحمد لله ولا إله إلا الله والله أكبر"
    )

    val dailyAyahItems: List<Pair<String, String>> = listOf(
        "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾" to "سورة الرعد • آية 28",
        "﴿ فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾" to "سورة الشرح • آية 5-6",
        "﴿ وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ ﴾" to "سورة الضحى • آية 5",
        "﴿ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ﴾" to "سورة الطلاق • آية 3",
        "﴿ فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ ﴾" to "سورة البقرة • آية 152",
        "﴿ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا ﴾" to "سورة الزمر • آية 53",
        "﴿ وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ﴾" to "سورة البقرة • آية 45",
        "﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ ﴾" to "سورة البقرة • آية 201"
    )

    private val _snapshot = MutableStateFlow(SakinaWidgetSnapshot())
    val snapshot: StateFlow<SakinaWidgetSnapshot> = _snapshot.asStateFlow()

    fun load(context: Context): SakinaWidgetSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = SakinaWidgetSnapshot(
            theme = SakinaWidgetTheme.fromId(prefs.getString(KEY_THEME, SakinaWidgetTheme.LIQUID_GLASS.id)),
            glassOpacityPercent = prefs.getInt(KEY_OPACITY, 82).coerceIn(45, 100),
            showDhikrLine = prefs.getBoolean(KEY_SHOW_DHIKR, true),
            cityNameAr = prefs.getString(KEY_CITY, "القاهرة") ?: "القاهرة",
            hijriDateAr = prefs.getString(KEY_HIJRI, "مواقيت الصلاة والأذكار") ?: "مواقيت الصلاة والأذكار",
            nextPrayerNameAr = prefs.getString(KEY_NEXT_NAME, "العصر") ?: "العصر",
            nextPrayerTimeAr = prefs.getString(KEY_NEXT_TIME, "3:15 م") ?: "3:15 م",
            fajr = prefs.getString(KEY_FAJR, "5:00 ص") ?: "5:00 ص",
            dhuhr = prefs.getString(KEY_DHUHR, "12:00 م") ?: "12:00 م",
            asr = prefs.getString(KEY_ASR, "3:15 م") ?: "3:15 م",
            maghrib = prefs.getString(KEY_MAGHRIB, "5:45 م") ?: "5:45 م",
            isha = prefs.getString(KEY_ISHA, "7:10 م") ?: "7:10 م",
            dhikrIndex = prefs.getInt(KEY_DHIKR_IDX, 0),
            ayahIndex = prefs.getInt(KEY_AYAH_IDX, 0)
        )
        _snapshot.value = loaded
        return loaded
    }

    fun setTheme(context: Context, theme: SakinaWidgetTheme) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME, theme.id).apply()
        load(context)
        SakinaHomeWidgetProvider.updateAllWidgets(context)
    }

    fun setGlassOpacityPercent(context: Context, percent: Int) {
        val safe = percent.coerceIn(45, 100)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_OPACITY, safe).apply()
        load(context)
        SakinaHomeWidgetProvider.updateAllWidgets(context)
    }

    fun setShowDhikrLine(context: Context, show: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SHOW_DHIKR, show).apply()
        load(context)
        SakinaHomeWidgetProvider.updateAllWidgets(context)
    }

    fun cycleDhikr(context: Context) {
        val current = load(context)
        val nextIdx = (current.dhikrIndex + 1) % widgetDhikrLines.size
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_DHIKR_IDX, nextIdx).apply()
        load(context)
    }

    fun cycleAyah(context: Context) {
        val current = load(context)
        val nextIdx = (current.ayahIndex + 1) % dailyAyahItems.size
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_AYAH_IDX, nextIdx).apply()
        load(context)
    }

    fun savePrayerData(
        context: Context,
        cityNameAr: String,
        hijriDateAr: String,
        nextPrayerNameAr: String,
        nextPrayerTimeAr: String,
        fajr: String,
        dhuhr: String,
        asr: String,
        maghrib: String,
        isha: String
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CITY, cityNameAr)
            .putString(KEY_HIJRI, hijriDateAr)
            .putString(KEY_NEXT_NAME, nextPrayerNameAr)
            .putString(KEY_NEXT_TIME, nextPrayerTimeAr)
            .putString(KEY_FAJR, fajr)
            .putString(KEY_DHUHR, dhuhr)
            .putString(KEY_ASR, asr)
            .putString(KEY_MAGHRIB, maghrib)
            .putString(KEY_ISHA, isha)
            .apply()
        load(context)
        SakinaHomeWidgetProvider.updateAllWidgets(context)
    }

    /**
     * Recomputes the next upcoming prayer from saved boot timings and updates all home widgets.
     */
    fun refreshNextPrayerFromSavedTimings(context: Context) {
        val boot = com.example.notifications.SmartRemindersStore.loadBootSnapshot(context)
        val timings = boot.timings
        val tz = java.util.TimeZone.getTimeZone(boot.timeZoneId)
        val now = System.currentTimeMillis()
        val entries = listOf(
            "الفجر" to timings.fajr,
            "الظهر" to timings.dhuhr,
            "العصر" to timings.asr,
            "المغرب" to timings.maghrib,
            "العشاء" to timings.isha
        )

        var bestName = "الفجر"
        var bestRaw = timings.fajr
        var bestDiff = Long.MAX_VALUE

        for ((name, raw) in entries) {
            val trigger = com.example.notifications.SakinaAlarmScheduler.parseNextTriggerMillis(raw, now, tz) ?: continue
            val diff = trigger - now
            if (diff in 1L until bestDiff) {
                bestDiff = diff
                bestName = name
                bestRaw = raw
            }
        }

        val formattedNext = com.example.viewmodel.PrayerAdhanViewModel.formatTo12HourAr(bestRaw)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_NEXT_NAME, bestName)
            .putString(KEY_NEXT_TIME, formattedNext)
            .putString(KEY_FAJR, com.example.viewmodel.PrayerAdhanViewModel.formatTo12HourAr(timings.fajr))
            .putString(KEY_DHUHR, com.example.viewmodel.PrayerAdhanViewModel.formatTo12HourAr(timings.dhuhr))
            .putString(KEY_ASR, com.example.viewmodel.PrayerAdhanViewModel.formatTo12HourAr(timings.asr))
            .putString(KEY_MAGHRIB, com.example.viewmodel.PrayerAdhanViewModel.formatTo12HourAr(timings.maghrib))
            .putString(KEY_ISHA, com.example.viewmodel.PrayerAdhanViewModel.formatTo12HourAr(timings.isha))
            .apply()
        load(context)
        SakinaHomeWidgetProvider.updateAllWidgets(context)
    }

    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _snapshot.value = SakinaWidgetSnapshot()
    }
}
