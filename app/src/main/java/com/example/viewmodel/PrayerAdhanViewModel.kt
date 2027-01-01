package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AdhanPlaybackState
import com.example.data.audio.OfflineAudioCache
import com.example.data.audio.SakinaSoundController
import com.example.data.content.RamadanPrefsStore
import com.example.data.remote.AlAdhanData
import com.example.data.remote.AlAdhanTimings
import com.example.data.remote.MuezzinOption
import com.example.data.remote.PrayerCityOption
import com.example.data.remote.PrayerTimesClient
import com.example.data.remote.SalawatAudioOption
import com.example.location.AsrMadhab
import com.example.location.LocationQiblaHelper
import com.example.location.OfflinePrayerCalculator
import com.example.notifications.SakinaAlarmScheduler
import com.example.notifications.SmartRemindersStore
import com.example.widget.SakinaWidgetStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

data class NextPrayerCountdown(
    val nextPrayerNameAr: String = "الفجر",
    val nextPrayerTimeFormatted: String = "--:--",
    val remainingText: String = "--:--:--"
)

class PrayerAdhanViewModel : ViewModel() {

    private val _timingsState = MutableStateFlow<UiState<AlAdhanData>>(UiState.Loading)
    val timingsState: StateFlow<UiState<AlAdhanData>> = _timingsState.asStateFlow()

    private val _countdown = MutableStateFlow(NextPrayerCountdown())
    val countdown: StateFlow<NextPrayerCountdown> = _countdown.asStateFlow()

    private val _gpsLocationLabel = MutableStateFlow<String?>(null)
    val gpsLocationLabel: StateFlow<String?> = _gpsLocationLabel.asStateFlow()

    private val _asrMadhab = MutableStateFlow(AsrMadhab.SHAFI)
    val asrMadhab: StateFlow<AsrMadhab> = _asrMadhab.asStateFlow()

    private val _customMethodId = MutableStateFlow<Int?>(null)
    val customMethodId: StateFlow<Int?> = _customMethodId.asStateFlow()

    private val _isOfflineCalculated = MutableStateFlow(false)
    val isOfflineCalculated: StateFlow<Boolean> = _isOfflineCalculated.asStateFlow()

    val soundState: StateFlow<AdhanPlaybackState> = SakinaSoundController.state
    val downloadingKeys: StateFlow<Set<String>> = OfflineAudioCache.downloadingKeys
    val downloadedKeys: StateFlow<Set<String>> = OfflineAudioCache.downloadedKeys

    private var loadedCityId: String? = null
    private var activeTimeZone: TimeZone = TimeZone.getDefault()
    private var activeLat: Double = 30.0444
    private var activeLng: Double = 31.2357
    private var activeMethodId: Int = 5
    private var activeLabelAr: String = "القاهرة"

    init {
        startCountdownTicker()
    }

    fun loadSavedCalculationPrefs(context: Context) {
        _asrMadhab.value = LocationQiblaHelper.loadAsrMadhab(context)
        _customMethodId.value = LocationQiblaHelper.loadCustomCalculationMethod(context)
    }

    fun updateAsrMadhab(
        context: Context,
        madhab: AsrMadhab,
        adhanEnabled: Boolean,
        muezzinId: String
    ) {
        LocationQiblaHelper.saveAsrMadhab(context, madhab)
        _asrMadhab.value = madhab
        reloadActiveLocation(context, adhanEnabled, muezzinId)
    }

    fun updateCustomCalculationMethod(
        context: Context,
        methodId: Int?,
        adhanEnabled: Boolean,
        muezzinId: String
    ) {
        LocationQiblaHelper.saveCustomCalculationMethod(context, methodId)
        _customMethodId.value = methodId
        reloadActiveLocation(context, adhanEnabled, muezzinId)
    }

    fun reloadActiveLocation(
        context: Context,
        adhanEnabled: Boolean,
        muezzinId: String
    ) {
        val savedGps = if (!LocationQiblaHelper.isManualCityPreferred(context)) {
            LocationQiblaHelper.loadSavedLocation(context)
        } else null

        if (savedGps != null) {
            loadTimingsForCoordinates(
                latitude = savedGps.latitude,
                longitude = savedGps.longitude,
                labelAr = savedGps.labelAr,
                context = context,
                adhanEnabled = adhanEnabled,
                muezzinId = muezzinId,
                method = savedGps.calculationMethod
            )
        } else {
            val city = PrayerTimesClient.cityById(loadedCityId ?: "cairo")
            loadTimingsForCity(
                city = city,
                context = context,
                adhanEnabled = adhanEnabled,
                muezzinId = muezzinId,
                forceRefresh = true
            )
        }
    }

    fun loadTimingsForCity(
        city: PrayerCityOption,
        context: Context? = null,
        adhanEnabled: Boolean = false,
        muezzinId: String = "alafasy",
        forceRefresh: Boolean = false
    ) {
        if (!forceRefresh && loadedCityId == city.id && _gpsLocationLabel.value == null && _timingsState.value is UiState.Success) {
            return
        }
        if (context != null) {
            loadSavedCalculationPrefs(context)
            LocationQiblaHelper.clearSavedLocation(context)
        }
        loadedCityId = city.id
        _gpsLocationLabel.value = null
        activeLat = city.latitude
        activeLng = city.longitude
        activeLabelAr = city.nameAr
        activeTimeZone = TimeZone.getTimeZone(city.timeZoneId)

        val effectiveMethod = _customMethodId.value ?: city.method
        val madhab = _asrMadhab.value
        activeMethodId = effectiveMethod

        // Immediately compute accurate offline timings so UI never hangs or errors without internet
        val hijriOffset = context?.let { RamadanPrefsStore.loadHijriOffset(it) } ?: 0
        val offlineData = OfflinePrayerCalculator.computeOfflineData(
            latitude = city.latitude,
            longitude = city.longitude,
            timeZone = activeTimeZone,
            methodId = effectiveMethod,
            madhab = madhab,
            date = Calendar.getInstance(activeTimeZone),
            hijriOffsetDays = hijriOffset
        )
        _timingsState.value = UiState.Success(offlineData)
        _isOfflineCalculated.value = true
        updateCountdownNow(offlineData.timings)
        if (context != null) {
            persistAndSchedule(context, offlineData, city.nameAr, city.id, adhanEnabled, muezzinId)
        }

        // Refresh silently from AlAdhan API when internet is available
        viewModelScope.launch {
            try {
                val resp = PrayerTimesClient.api.getTimingsByCity(
                    city = city.apiCity,
                    country = city.apiCountry,
                    method = effectiveMethod,
                    school = madhab.schoolId
                )
                val data = resp.data
                if (data != null) {
                    _timingsState.value = UiState.Success(data)
                    _isOfflineCalculated.value = false
                    updateCountdownNow(data.timings)
                    if (context != null) {
                        persistAndSchedule(context, data, city.nameAr, city.id, adhanEnabled, muezzinId)
                    }
                }
            } catch (_: Exception) {
                // Offline astronomical timings are already displayed and scheduled cleanly!
            }
        }
    }

    fun loadTimingsForCoordinates(
        latitude: Double,
        longitude: Double,
        labelAr: String,
        context: Context,
        adhanEnabled: Boolean,
        muezzinId: String,
        method: Int = 5
    ) {
        loadSavedCalculationPrefs(context)
        LocationQiblaHelper.setManualCityPreferred(context, false)
        loadedCityId = null
        _gpsLocationLabel.value = labelAr
        activeLat = latitude
        activeLng = longitude
        activeLabelAr = labelAr
        activeTimeZone = TimeZone.getDefault()

        val effectiveMethod = _customMethodId.value ?: method
        val madhab = _asrMadhab.value
        activeMethodId = effectiveMethod

        // Immediate accurate offline calculation for GPS coordinates
        val hijriOffset = RamadanPrefsStore.loadHijriOffset(context)
        val offlineData = OfflinePrayerCalculator.computeOfflineData(
            latitude = latitude,
            longitude = longitude,
            timeZone = activeTimeZone,
            methodId = effectiveMethod,
            madhab = madhab,
            date = Calendar.getInstance(activeTimeZone),
            hijriOffsetDays = hijriOffset
        )
        _timingsState.value = UiState.Success(offlineData)
        _isOfflineCalculated.value = true
        updateCountdownNow(offlineData.timings)
        persistAndSchedule(context, offlineData, labelAr, null, adhanEnabled, muezzinId)

        // Silently sync with AlAdhan API when online
        viewModelScope.launch {
            try {
                val resp = PrayerTimesClient.api.getTimingsByCoordinates(
                    latitude = latitude,
                    longitude = longitude,
                    method = effectiveMethod,
                    school = madhab.schoolId
                )
                val data = resp.data
                if (data != null) {
                    _timingsState.value = UiState.Success(data)
                    _isOfflineCalculated.value = false
                    updateCountdownNow(data.timings)
                    persistAndSchedule(context, data, labelAr, null, adhanEnabled, muezzinId)
                }
            } catch (_: Exception) {
                // Keep offline astronomical calculation seamlessly
            }
        }
    }

    private fun persistAndSchedule(
        context: Context,
        data: AlAdhanData,
        cityLabelAr: String,
        cityId: String?,
        adhanEnabled: Boolean,
        muezzinId: String
    ) {
        val next = _countdown.value
        SakinaWidgetStore.savePrayerData(
            context = context,
            cityNameAr = cityLabelAr,
            hijriDateAr = formatHijriAr(data),
            nextPrayerNameAr = next.nextPrayerNameAr,
            nextPrayerTimeAr = next.nextPrayerTimeFormatted,
            fajr = formatTo12HourAr(data.timings.fajr),
            dhuhr = formatTo12HourAr(data.timings.dhuhr),
            asr = formatTo12HourAr(data.timings.asr),
            maghrib = formatTo12HourAr(data.timings.maghrib),
            isha = formatTo12HourAr(data.timings.isha)
        )
        val existingSnap = SmartRemindersStore.loadBootSnapshot(context)
        SmartRemindersStore.saveBootSnapshot(
            context = context,
            adhanEnabled = adhanEnabled,
            muezzinId = muezzinId,
            salawatEnabled = existingSnap.salawatEnabled,
            salawatIntervalMinutes = existingSnap.salawatIntervalMinutes,
            salawatVoiceEnabled = existingSnap.salawatVoiceEnabled,
            salawatPhraseIndex = existingSnap.salawatPhraseIndex,
            timings = data.timings,
            cityId = cityId,
            timeZoneId = activeTimeZone.id
        )
        val tomorrowCal = Calendar.getInstance(activeTimeZone).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowTimings = OfflinePrayerCalculator.computeOfflineData(
            latitude = activeLat,
            longitude = activeLng,
            timeZone = activeTimeZone,
            methodId = activeMethodId,
            madhab = _asrMadhab.value,
            date = tomorrowCal
        ).timings

        if (adhanEnabled) {
            SakinaAlarmScheduler.schedulePrayerAlarms(context, data.timings, muezzinId, activeTimeZone, tomorrowTimings)
        }
        SakinaAlarmScheduler.scheduleSmartSunnahAlarms(
            context = context,
            config = SmartRemindersStore.loadConfig(context),
            timings = data.timings,
            timeZone = activeTimeZone,
            tomorrowTimings = tomorrowTimings
        )
    }

    fun syncOfflineIndex(context: Context) {
        OfflineAudioCache.refreshIndex(context)
    }

    fun downloadMuezzinOffline(context: Context, muezzin: MuezzinOption) {
        viewModelScope.launch {
            OfflineAudioCache.downloadAdhan(context, muezzin)
        }
    }

    fun downloadSalawatOffline(
        context: Context,
        reciter: SalawatAudioOption,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val ok = OfflineAudioCache.downloadSalawat(context, reciter)
            onComplete?.invoke(ok)
        }
    }

    fun exportMuezzinToDeviceDownloads(
        context: Context,
        muezzin: MuezzinOption,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val file = OfflineAudioCache.getLocalAdhanFile(context, muezzin.id)
                ?: run {
                    val ok = OfflineAudioCache.downloadAdhan(context, muezzin)
                    if (!ok) {
                        onResult(false)
                        return@launch
                    }
                    OfflineAudioCache.getLocalAdhanFile(context, muezzin.id)
                }
            if (file == null) {
                onResult(false)
                return@launch
            }
            val fileName = "adhan_${muezzin.id}.mp3"
            val exported = OfflineAudioCache.exportAudioToDeviceDownloads(context, file, fileName)
            onResult(exported)
        }
    }

    fun previewMuezzin(context: Context, muezzin: MuezzinOption) {
        SakinaSoundController.previewOrPlayAdhan(context, muezzin)
    }

    fun previewSalawatReciter(context: Context, reciterIndex: Int) {
        SakinaSoundController.playSalawatAudio(
            context = context,
            reciterIndex = reciterIndex,
            toggleIfPlaying = true
        )
    }

    fun stopAdhan() {
        SakinaSoundController.stopAllAudio()
    }

    fun testSalawatVoiceAndNotification(context: Context, voiceEnabled: Boolean, phraseIndex: Int) {
        SakinaAlarmScheduler.triggerTestSalawatNow(context, voiceEnabled, phraseIndex)
    }

    fun testAdhanNow(context: Context, muezzinId: String) {
        SakinaAlarmScheduler.triggerTestAdhanNow(context, muezzinId)
    }

    fun syncAlarmsWithDevice(
        context: Context,
        adhanEnabled: Boolean,
        muezzinId: String,
        salawatEnabled: Boolean,
        salawatIntervalMinutes: Int,
        salawatVoiceEnabled: Boolean,
        salawatPhraseIndex: Int,
        cityId: String? = null
    ) {
        val currentTimings = (_timingsState.value as? UiState.Success)?.data?.timings
        val tomorrowCal = Calendar.getInstance(activeTimeZone).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowTimings = OfflinePrayerCalculator.computeOfflineData(
            latitude = activeLat,
            longitude = activeLng,
            timeZone = activeTimeZone,
            methodId = activeMethodId,
            madhab = _asrMadhab.value,
            date = tomorrowCal
        ).timings

        if (adhanEnabled && currentTimings != null) {
            SakinaAlarmScheduler.schedulePrayerAlarms(context, currentTimings, muezzinId, activeTimeZone, tomorrowTimings)
        } else if (!adhanEnabled) {
            SakinaAlarmScheduler.cancelPrayerAlarms(context)
        }

        if (salawatEnabled) {
            SakinaAlarmScheduler.scheduleSalawatAlarm(
                context = context,
                intervalMinutes = salawatIntervalMinutes,
                voiceEnabled = salawatVoiceEnabled,
                phraseIndex = salawatPhraseIndex
            )
        } else {
            SakinaAlarmScheduler.cancelSalawatAlarm(context)
        }

        SmartRemindersStore.saveBootSnapshot(
            context = context,
            adhanEnabled = adhanEnabled,
            muezzinId = muezzinId,
            salawatEnabled = salawatEnabled,
            salawatIntervalMinutes = salawatIntervalMinutes,
            salawatVoiceEnabled = salawatVoiceEnabled,
            salawatPhraseIndex = salawatPhraseIndex,
            timings = currentTimings,
            cityId = cityId,
            timeZoneId = activeTimeZone.id
        )
        SakinaAlarmScheduler.scheduleSmartSunnahAlarms(
            context = context,
            config = SmartRemindersStore.loadConfig(context),
            timings = currentTimings,
            timeZone = activeTimeZone,
            tomorrowTimings = tomorrowTimings
        )
    }

    /**
     * Ticks once per second ONLY while at least one UI collector is actively observing countdown
     * (collectAsStateWithLifecycle stops collecting in background -> saves CPU & battery!).
     */
    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                if (_countdown.subscriptionCount.value > 0) {
                    val timings = (_timingsState.value as? UiState.Success)?.data?.timings
                    if (timings != null) {
                        updateCountdownNow(timings)
                    }
                    delay(1000L)
                } else {
                    delay(2000L)
                }
            }
        }
    }

    private fun updateCountdownNow(timings: AlAdhanTimings) {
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
            val trigger = SakinaAlarmScheduler.parseNextTriggerMillis(raw, now, activeTimeZone) ?: continue
            val diff = trigger - now
            if (diff in 1L until bestDiff) {
                bestDiff = diff
                bestName = name
                bestRaw = raw
            }
        }

        if (bestDiff == Long.MAX_VALUE) {
            _countdown.value = NextPrayerCountdown(
                nextPrayerNameAr = bestName,
                nextPrayerTimeFormatted = formatTo12HourAr(bestRaw),
                remainingText = "--:--:--"
            )
            return
        }

        val totalSec = (bestDiff / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L

        _countdown.value = NextPrayerCountdown(
            nextPrayerNameAr = bestName,
            nextPrayerTimeFormatted = formatTo12HourAr(bestRaw),
            remainingText = "%02d:%02d:%02d".format(hours, mins, secs)
        )
    }

    companion object {
        fun formatTo12HourAr(rawTime: String): String {
            val clean = rawTime.substringBefore(" ").trim()
            val parts = clean.split(":")
            if (parts.size < 2) return clean
            val hour24 = parts[0].toIntOrNull() ?: return clean
            val min = parts[1].toIntOrNull() ?: return clean
            val suffix = if (hour24 >= 12) "م" else "ص"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            return "%d:%02d %s".format(hour12, min, suffix)
        }

        fun formatHijriAr(data: AlAdhanData): String {
            val h = data.date.hijri
            if (h.day.isBlank()) return data.date.readable
            val weekday = h.weekday.ar.ifBlank { "" }
            val month = h.month.ar.ifBlank { "" }
            return listOf(weekday, h.day, month, "${h.year} هـ").filter { it.isNotBlank() }.joinToString(" ")
        }
    }
}
