package com.example.notifications

import android.content.Context
import com.example.data.remote.AlAdhanTimings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
    val smartConfig: SmartRemindersConfig
)

/**
 * Persists Smart Sunnah reminder toggles and last active alarm configuration
 * in device SharedPreferences so SakinaBootReceiver can reschedule all alarms
 * immediately after device reboot without waiting for Firestore.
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
        timings: AlAdhanTimings?
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putBoolean(KEY_ADHAN_ENABLED, adhanEnabled)
            .putString(KEY_MUEZZIN_ID, muezzinId)
            .putBoolean(KEY_SALAWAT_ENABLED, salawatEnabled)
            .putInt(KEY_SALAWAT_INTERVAL, salawatIntervalMinutes)
            .putBoolean(KEY_SALAWAT_VOICE, salawatVoiceEnabled)
            .putInt(KEY_SALAWAT_INDEX, salawatPhraseIndex)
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

    fun loadBootSnapshot(context: Context): SavedBootScheduleState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val timings = AlAdhanTimings(
            fajr = prefs.getString(KEY_FAJR, "05:00") ?: "05:00",
            dhuhr = prefs.getString(KEY_DHUHR, "12:00") ?: "12:00",
            asr = prefs.getString(KEY_ASR, "15:15") ?: "15:15",
            maghrib = prefs.getString(KEY_MAGHRIB, "17:45") ?: "17:45",
            isha = prefs.getString(KEY_ISHA, "19:10") ?: "19:10"
        )
        return SavedBootScheduleState(
            adhanEnabled = prefs.getBoolean(KEY_ADHAN_ENABLED, false),
            muezzinId = prefs.getString(KEY_MUEZZIN_ID, "alafasy") ?: "alafasy",
            salawatEnabled = prefs.getBoolean(KEY_SALAWAT_ENABLED, true),
            salawatIntervalMinutes = prefs.getInt(KEY_SALAWAT_INTERVAL, 30),
            salawatVoiceEnabled = prefs.getBoolean(KEY_SALAWAT_VOICE, true),
            salawatPhraseIndex = prefs.getInt(KEY_SALAWAT_INDEX, 0),
            timings = timings,
            smartConfig = loadConfig(context)
        )
    }
}
