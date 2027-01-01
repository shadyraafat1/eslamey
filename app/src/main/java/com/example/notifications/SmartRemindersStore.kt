package com.example.notifications

import android.content.Context
import com.example.data.remote.AlAdhanTimings
import com.example.data.remote.PrayerTimesClient
import com.example.location.AsrMadhab
import com.example.location.LocationQiblaHelper
import com.example.location.OfflinePrayerCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.TimeZone

data class SmartRemindersConfig(
    val prePrayerEnabled: Boolean = true,
    val morningAdhkarEnabled: Boolean = true,
    val eveningAdhkarEnabled: Boolean = true,
    val fridaySunnahEnabled: Boolean = true,
    val ramadanSuhoorEnabled: Boolean = false,
    val ramadanIftarEnabled: Boolean = false
)

data class SavedBootScheduleState(
    val adhanEnabled: Boolean,
    val muezzinId: String,
    val salawatEnabled: Boolean,
    val salawatIntervalMinutes: Int,
    val salawatVoiceEnabled: Boolean,
    val salawatPhraseIndex: Int,
    val timings: AlAdhanTimings,
    val timeZoneId: String,
    val latitude: Double,
    val longitude: Double,
    val calculationMethod: Int,
    val asrMadhab: AsrMadhab,
    val smartConfig: SmartRemindersConfig
)

/**
 * Persists Smart Sunnah reminder toggles and active alarm/location metadata in SharedPreferences
 * so alarms recalculate fresh exact daily timings offline even when the app stays closed for months.
 */
object SmartRemindersStore {
    private const val PREFS_NAME = "sakina_smart_reminders"
    private const val KEY_PRE_PRAYER = "pre_prayer_enabled"
    private const val KEY_MORNING_ADHKAR = "morning_adhkar_enabled"
    private const val KEY_EVENING_ADHKAR = "evening_adhkar_enabled"
    private const val KEY_FRIDAY_SUNNAH = "friday_sunnah_enabled"
    private const val KEY_RAMADAN_SUHOOR = "ramadan_suhoor_enabled"
    private const val KEY_RAMADAN_IFTAR = "ramadan_iftar_enabled"

    private const val KEY_ADHAN_ENABLED = "boot_adhan_enabled"
    private const val KEY_MUEZZIN_ID = "boot_muezzin_id"
    private const val KEY_SALAWAT_ENABLED = "boot_salawat_enabled"
    private const val KEY_SALAWAT_INTERVAL = "boot_salawat_interval"
    private const val KEY_SALAWAT_VOICE = "boot_salawat_voice"
    private const val KEY_SALAWAT_INDEX = "boot_salawat_index"

    private const val KEY_CITY_ID = "boot_city_id"
    private const val KEY_TZ_ID = "boot_tz_id"
    private const val KEY_FAJR = "boot_fajr"
    private const val KEY_DHUHR = "boot_dhuhr"
    private const val KEY_ASR = "boot_asr"
    private const val KEY_MAGHRIB = "boot_maghrib"
    private const val KEY_ISHA = "boot_isha"

    private val _config = MutableStateFlow(SmartRemindersConfig())
    val config: StateFlow<SmartRemindersConfig> = _config.asStateFlow()

    fun loadConfig(context: Context): SmartRemindersConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = SmartRemindersConfig(
            prePrayerEnabled = prefs.getBoolean(KEY_PRE_PRAYER, true),
            morningAdhkarEnabled = prefs.getBoolean(KEY_MORNING_ADHKAR, true),
            eveningAdhkarEnabled = prefs.getBoolean(KEY_EVENING_ADHKAR, true),
            fridaySunnahEnabled = prefs.getBoolean(KEY_FRIDAY_SUNNAH, true),
            ramadanSuhoorEnabled = prefs.getBoolean(KEY_RAMADAN_SUHOOR, false),
            ramadanIftarEnabled = prefs.getBoolean(KEY_RAMADAN_IFTAR, false)
        )
        _config.value = loaded
        return loaded
    }

    fun updateConfig(context: Context, transform: (SmartRemindersConfig) -> SmartRemindersConfig) {
        val updated = transform(loadConfig(context))
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_PRE_PRAYER, updated.prePrayerEnabled)
            .putBoolean(KEY_MORNING_ADHKAR, updated.morningAdhkarEnabled)
            .putBoolean(KEY_EVENING_ADHKAR, updated.eveningAdhkarEnabled)
            .putBoolean(KEY_FRIDAY_SUNNAH, updated.fridaySunnahEnabled)
            .putBoolean(KEY_RAMADAN_SUHOOR, updated.ramadanSuhoorEnabled)
            .putBoolean(KEY_RAMADAN_IFTAR, updated.ramadanIftarEnabled)
            .apply()
        _config.value = updated
        SakinaAlarmScheduler.rescheduleAllFromSavedState(context)
    }

    fun saveBootSnapshot(
        context: Context,
        adhanEnabled: Boolean,
        muezzinId: String,
        salawatEnabled: Boolean,
        salawatIntervalMinutes: Int,
        salawatVoiceEnabled: Boolean,
        salawatPhraseIndex: Int,
        timings: AlAdhanTimings?,
        cityId: String? = null,
        timeZoneId: String? = null
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putBoolean(KEY_ADHAN_ENABLED, adhanEnabled)
            .putString(KEY_MUEZZIN_ID, muezzinId)
            .putBoolean(KEY_SALAWAT_ENABLED, salawatEnabled)
            .putInt(KEY_SALAWAT_INTERVAL, salawatIntervalMinutes)
            .putBoolean(KEY_SALAWAT_VOICE, salawatVoiceEnabled)
            .putInt(KEY_SALAWAT_INDEX, salawatPhraseIndex)
        if (!cityId.isNullOrBlank()) {
            editor.putString(KEY_CITY_ID, cityId)
        }
        if (!timeZoneId.isNullOrBlank()) {
            editor.putString(KEY_TZ_ID, timeZoneId)
        }
        if (timings != null) {
            editor
                .putString(KEY_FAJR, timings.fajr)
                .putString(KEY_DHUHR, timings.dhuhr)
                .putString(KEY_ASR, timings.asr)
                .putString(KEY_MAGHRIB, timings.maghrib)
                .putString(KEY_ISHA, timings.isha)
        }
        editor.apply()
    }

    /**
     * Loads the saved alarm settings and dynamically recomputes TODAY's exact astronomical
     * prayer timings offline for the active location/city, calculation method, and Asr madhab.
     */
    fun loadBootSnapshot(context: Context): SavedBootScheduleState {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedGps = if (!LocationQiblaHelper.isManualCityPreferred(appCtx)) {
            LocationQiblaHelper.loadSavedLocation(appCtx)
        } else null

        val city = PrayerTimesClient.cityById(prefs.getString(KEY_CITY_ID, "cairo"))
        val lat = savedGps?.latitude ?: city.latitude
        val lng = savedGps?.longitude ?: city.longitude
        val defaultMethod = savedGps?.calculationMethod ?: city.method
        val effectiveMethod = LocationQiblaHelper.loadCustomCalculationMethod(appCtx) ?: defaultMethod
        val madhab = LocationQiblaHelper.loadAsrMadhab(appCtx)
        val tzId = if (savedGps != null) {
            TimeZone.getDefault().id
        } else {
            prefs.getString(KEY_TZ_ID, city.timeZoneId) ?: city.timeZoneId
        }
        val tz = TimeZone.getTimeZone(tzId)

        // Fresh astronomical timings computed for TODAY — prevents prayer-time drift offline!
        val computedToday = OfflinePrayerCalculator.computeOfflineData(
            latitude = lat,
            longitude = lng,
            timeZone = tz,
            methodId = effectiveMethod,
            madhab = madhab,
            date = Calendar.getInstance(tz)
        ).timings

        return SavedBootScheduleState(
            adhanEnabled = prefs.getBoolean(KEY_ADHAN_ENABLED, false),
            muezzinId = prefs.getString(KEY_MUEZZIN_ID, "alafasy") ?: "alafasy",
            salawatEnabled = prefs.getBoolean(KEY_SALAWAT_ENABLED, true),
            salawatIntervalMinutes = prefs.getInt(KEY_SALAWAT_INTERVAL, 30),
            salawatVoiceEnabled = prefs.getBoolean(KEY_SALAWAT_VOICE, true),
            salawatPhraseIndex = prefs.getInt(KEY_SALAWAT_INDEX, 0),
            timings = computedToday,
            timeZoneId = tzId,
            latitude = lat,
            longitude = lng,
            calculationMethod = effectiveMethod,
            asrMadhab = madhab,
            smartConfig = loadConfig(appCtx)
        )
    }

    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _config.value = SmartRemindersConfig()
    }
}
