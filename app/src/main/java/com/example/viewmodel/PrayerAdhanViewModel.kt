package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AdhanPlaybackState
import com.example.data.audio.OfflineAudioCache
import com.example.data.audio.SakinaSoundController
import com.example.data.remote.AlAdhanData
import com.example.data.remote.AlAdhanTimings
import com.example.data.remote.MuezzinOption
import com.example.data.remote.PrayerCityOption
import com.example.data.remote.PrayerTimesClient
import com.example.data.remote.SalawatAudioOption
import com.example.notifications.SakinaAlarmScheduler
import com.example.notifications.SmartRemindersStore
import com.example.widget.SakinaWidgetStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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

    val soundState: StateFlow<AdhanPlaybackState> = SakinaSoundController.state
    val downloadingKeys: StateFlow<Set<String>> = OfflineAudioCache.downloadingKeys
    val downloadedKeys: StateFlow<Set<String>> = OfflineAudioCache.downloadedKeys

    private var loadedCityId: String? = null

    init {
        startCountdownTicker()
    }

    fun loadTimingsForCity(
        city: PrayerCityOption,
        context: Context? = null,
        adhanEnabled: Boolean = false,
        muezzinId: String = "alafasy",
        forceRefresh: Boolean = false
    ) {
        if (!forceRefresh && loadedCityId == city.id && _timingsState.value is UiState.Success) {
            return
        }
        loadedCityId = city.id
        _gpsLocationLabel.value = null
        if (context != null) {
            com.example.location.LocationQiblaHelper.clearSavedLocation(context)
        }
        _timingsState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val resp = PrayerTimesClient.api.getTimingsByCity(
                    city = city.apiCity,
                    country = city.apiCountry,
                    method = city.method
                )
                val data = resp.data
                if (data != null) {
                    _timingsState.value = UiState.Success(data)
                    updateCountdownNow(data.timings)
                    if (context != null) {
                        val next = _countdown.value
                        SakinaWidgetStore.savePrayerData(
                            context = context,
                            cityNameAr = city.nameAr,
                            hijriDateAr = formatHijriAr(data),
                            nextPrayerNameAr = next.nextPrayerNameAr,
                            nextPrayerTimeAr = next.nextPrayerTimeFormatted,
                            fajr = formatTo12HourAr(data.timings.fajr),
                            dhuhr = formatTo12HourAr(data.timings.dhuhr),
                            asr = formatTo12HourAr(data.timings.asr),
                            maghrib = formatTo12HourAr(data.timings.maghrib),
                            isha = formatTo12HourAr(data.timings.isha)
                        )
                        if (adhanEnabled) {
                            SakinaAlarmScheduler.schedulePrayerAlarms(context, data.timings, muezzinId)
                        }
                    }
                } else {
                    _timingsState.value = UiState.Error("تعذر جلب مواقيت الصلاة حالياً.")
                }
            } catch (_: Exception) {
                _timingsState.value = UiState.Error(
                    "لا يوجد اتصال بالإنترنت لجلب مواقيت الصلاة. يرجى التحقق من الاتصال والمحاولة مجدداً."
                )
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
        loadedCityId = null
        _gpsLocationLabel.value = labelAr
        _timingsState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val resp = PrayerTimesClient.api.getTimingsByCoordinates(
                    latitude = latitude,
                    longitude = longitude,
                    method = method
                )
                val data = resp.data
                if (data != null) {
                    _timingsState.value = UiState.Success(data)
                    updateCountdownNow(data.timings)
                    val next = _countdown.value
                    SakinaWidgetStore.savePrayerData(
                        context = context,
                        cityNameAr = labelAr,
                        hijriDateAr = formatHijriAr(data),
                        nextPrayerNameAr = next.nextPrayerNameAr,
                        nextPrayerTimeAr = next.nextPrayerTimeFormatted,
                        fajr = formatTo12HourAr(data.timings.fajr),
                        dhuhr = formatTo12HourAr(data.timings.dhuhr),
                        asr = formatTo12HourAr(data.timings.asr),
                        maghrib = formatTo12HourAr(data.timings.maghrib),
                        isha = formatTo12HourAr(data.timings.isha)
                    )
                    if (adhanEnabled) {
                        SakinaAlarmScheduler.schedulePrayerAlarms(context, data.timings, muezzinId)
                    }
                    SakinaAlarmScheduler.scheduleSmartSunnahAlarms(
                        context = context,
                        config = SmartRemindersStore.loadConfig(context),
                        timings = data.timings
                    )
                } else {
                    _timingsState.value = UiState.Error("تعذر جلب مواقيت الصلاة لموقعك الحالي.")
                }
            } catch (_: Exception) {
                _timingsState.value = UiState.Error(
                    "لا يوجد اتصال بالإنترنت لجلب مواقيت الصلاة لموقعك الحالي."
                )
            }
        }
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
        salawatPhraseIndex: Int
    ) {
        val currentTimings = (_timingsState.value as? UiState.Success)?.data?.timings
        if (adhanEnabled && currentTimings != null) {
            SakinaAlarmScheduler.schedulePrayerAlarms(context, currentTimings, muezzinId)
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
            timings = currentTimings
        )
        SakinaAlarmScheduler.scheduleSmartSunnahAlarms(
            context = context,
            config = SmartRemindersStore.loadConfig(context),
            timings = currentTimings
        )
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                val timings = (_timingsState.value as? UiState.Success)?.data?.timings
                if (timings != null) {
                    updateCountdownNow(timings)
                }
                delay(1000L)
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
            val trigger = SakinaAlarmScheduler.parseNextTriggerMillis(raw, now) ?: continue
            val diff = trigger - now
            if (diff in 1L until bestDiff) {
                bestDiff = diff
                bestName = name
                bestRaw = raw
            }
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
