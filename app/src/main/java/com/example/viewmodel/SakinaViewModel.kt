package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.content.AuthenticContent
import com.example.data.model.DailyPrayerLog
import com.example.data.model.HabitPlan
import com.example.data.model.MoodCheckIn
import com.example.data.model.MoodType
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.data.model.UserPersona
import com.example.data.model.UserProfile
import com.example.data.repository.SakinaRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class SakinaViewModel(
    private val repository: SakinaRepository,
    val currentUserId: String
) : ViewModel() {

    val todayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _selectedMoodForDialog = MutableStateFlow<MoodType?>(null)
    val selectedMoodForDialog: StateFlow<MoodType?> = _selectedMoodForDialog.asStateFlow()

    private val _inAppReminder = MutableStateFlow<String?>(null)
    val inAppReminder: StateFlow<String?> = _inAppReminder.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val root = unwrapFirestoreOrRethrow(error)
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل ملفك الشخصي"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val prayerLogState: StateFlow<UiState<DailyPrayerLog>> =
        repository.observePrayerLog(currentUserId, todayKey)
            .map<DailyPrayerLog, UiState<DailyPrayerLog>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing prayers", root)
                emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل سجل الصلاة"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val recentPrayerLogsState: StateFlow<List<DailyPrayerLog>> =
        repository.observeRecentPrayerLogs(currentUserId)
            .catch { error ->
                unwrapFirestoreOrRethrow(error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val moodsState: StateFlow<List<MoodCheckIn>> = repository.observeMoodCheckIns(currentUserId)
        .catch { error ->
            unwrapFirestoreOrRethrow(error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val habitPlansState: StateFlow<UiState<List<HabitPlan>>> =
        repository.observeHabitPlans(currentUserId)
            .map<List<HabitPlan>, UiState<List<HabitPlan>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing habit plans", root)
                emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل خطة الـ 7 أيام"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId)
        }
        startGentleInAppReminders()
    }

    private fun startGentleInAppReminders() {
        viewModelScope.launch {
            var index = 0
            delay(25_000L)
            while (isActive) {
                val profile = (profileState.value as? UiState.Success)?.data
                if (profile == null || profile.remindersEnabled) {
                    _inAppReminder.value =
                        AuthenticContent.gentleInAppReminders[index % AuthenticContent.gentleInAppReminders.size]
                    index++
                    delay(7_000L)
                    _inAppReminder.value = null
                }
                delay(75_000L)
            }
        }
    }

    fun dismissReminder() {
        _inAppReminder.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun completeOnboarding(persona: UserPersona) {
        viewModelScope.launch {
            val result = repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "persona" to persona.name,
                    "onboardingCompleted" to true
                )
            )
            if (result.isFailure) {
                _statusBanner.value = "تعذر حفظ اختيارك، يرجى المحاولة مرة أخرى."
            }
        }
    }

    fun changePersona(persona: UserPersona) {
        viewModelScope.launch {
            val result = repository.updateProfileFields(
                currentUserId,
                mapOf("persona" to persona.name)
            )
            if (result.isSuccess) {
                _statusBanner.value = "تم التبديل إلى وضع: ${persona.labelAr}"
            } else {
                _statusBanner.value = "تعذر تغيير الفئة حالياً."
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("darkMode" to enabled))
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("remindersEnabled" to enabled))
            if (!enabled) _inAppReminder.value = null
        }
    }

    fun updatePrayerCity(cityId: String) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf("prayerCityId" to cityId.take(40))
            )
            if (res.isSuccess) {
                _statusBanner.value = "تم تحديث المدينة وجلب مواقيت الصلاة."
            }
        }
    }

    fun setAdhanNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf("adhanNotificationsEnabled" to enabled)
            )
            if (res.isSuccess) {
                _statusBanner.value = if (enabled) {
                    "تم تفعيل إشعارات الأذان على جهازك."
                } else {
                    "تم إيقاف تنبيهات الأذان المجدولة."
                }
            }
        }
    }

    fun selectMuezzin(muezzinId: String, muezzinNameAr: String) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf("selectedMuezzinId" to muezzinId.take(40))
            )
            if (res.isSuccess) {
                _statusBanner.value = "تم اعتماد صوت الأذان: $muezzinNameAr"
            }
        }
    }

    fun setSalawatEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf("salawatEnabled" to enabled)
            )
            if (res.isSuccess) {
                _statusBanner.value = if (enabled) {
                    "تم تفعيل تنبيه الصلاة على النبي ﷺ على الجهاز."
                } else {
                    "تم إيقاف تنبيه الصلاة على النبي ﷺ."
                }
            }
        }
    }

    fun setSalawatIntervalMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 240).toLong()
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf("salawatIntervalMinutes" to safeMinutes)
            )
            if (res.isSuccess) {
                _statusBanner.value = "سيصلك تذكير «صلِّ على محمد ﷺ» كل $safeMinutes دقيقة."
            }
        }
    }

    fun setSalawatVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf("salawatVoiceEnabled" to enabled)
            )
        }
    }

    fun setSalawatPhraseIndex(index: Int) {
        val safeIndex = index.coerceIn(0, 5).toLong()
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf("salawatPhraseIndex" to safeIndex)
            )
        }
    }

    fun updatePrayerStatus(prayer: PrayerName, status: PrayerStatus, persona: UserPersona) {
        viewModelScope.launch {
            val prevLog = (prayerLogState.value as? UiState.Success)?.data
            val prevStatus = prevLog?.statusFor(prayer) ?: PrayerStatus.NONE
            val res = repository.updatePrayerStatus(currentUserId, todayKey, prayer, status)
            if (res.isSuccess) {
                _statusBanner.value = AuthenticContent.prayerMercyFeedback(status, persona)
                if (prevStatus == PrayerStatus.NONE &&
                    (status == PrayerStatus.ON_TIME || status == PrayerStatus.LATE)
                ) {
                    awardGoodDeedPoints(10L)
                }
            } else {
                _statusBanner.value = "تعذر حفظ حالة الصلاة، تحقق من اتصالك بالإنترنت."
            }
        }
    }

    fun selectMood(mood: MoodType) {
        _selectedMoodForDialog.value = mood
        viewModelScope.launch {
            repository.recordMoodCheckIn(currentUserId, todayKey, mood)
        }
    }

    fun dismissMoodDialog() {
        _selectedMoodForDialog.value = null
    }

    fun createHabitPlan(habitName: String) {
        val trimmed = habitName.trim()
        if (trimmed.length < 2) {
            _statusBanner.value = "اكتب اسم العادة (حرفان على الأقل)."
            return
        }
        viewModelScope.launch {
            val res = repository.createHabitPlan(currentUserId, trimmed.take(100))
            if (res.isSuccess) {
                _statusBanner.value = "تم إنشاء خطة الـ 7 أيام بنجاح! استعن بالله وابدأ اليوم الأول."
            } else {
                _statusBanner.value = "تعذر حفظ الخطة، حاول مرة أخرى."
            }
        }
    }

    fun toggleHabitDay(plan: HabitPlan, day: Int) {
        viewModelScope.launch {
            val res = repository.toggleHabitDay(currentUserId, plan, day.toLong())
            if (res.isSuccess) {
                if (!plan.completedDays.contains(day.toLong())) {
                    _statusBanner.value = "مبارك لك ثباتك في اليوم $day! استمر، الله معك."
                }
            }
        }
    }

    fun deleteHabitPlan(planId: String) {
        viewModelScope.launch {
            repository.deleteHabitPlan(currentUserId, planId)
        }
    }

    fun recordEmergencyRescueSuccess() {
        viewModelScope.launch {
            val plans = (habitPlansState.value as? UiState.Success)?.data.orEmpty()
            val activePlan = plans.firstOrNull { it.active } ?: plans.firstOrNull()
            if (activePlan != null) {
                repository.incrementRescueCount(currentUserId, activePlan)
            }
            awardGoodDeedPoints(15L)
            _statusBanner.value = "أحسنت! تجاوزت لحظة الضعف بثبات، تقبّل الله مجاهدتك."
        }
    }

    fun updateQuranMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 180).toLong()
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("quranMinutesPerDay" to safeMinutes))
        }
    }

    fun addQuranPagesRead(deltaPages: Int) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        val updated = (current.quranPagesCompleted + deltaPages).coerceIn(0L, 604L)
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                currentUserId,
                mapOf("quranPagesCompleted" to updated)
            )
            if (res.isSuccess && deltaPages > 0) {
                awardGoodDeedPoints(10L)
                _statusBanner.value = "تقبّل الله وردك اليومي! أتممت $updated من 604 صفحة."
            }
        }
    }

    fun saveLastReadSurah(surahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114).toLong()
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("lastReadSurah" to safeSurah))
        }
    }

    fun awardGoodDeedPoints(delta: Long) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        val updated = (current.goodDeedsPoints + delta).coerceIn(0L, 100000L)
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("goodDeedsPoints" to updated))
        }
    }

    fun incrementTasbihTotal(delta: Long = 1L) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        val updated = (current.tasbihTotalCount + delta).coerceIn(0L, 10000000L)
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("tasbihTotalCount" to updated))
        }
    }

    private fun unwrapFirestoreOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private companion object {
        const val TAG = "SakinaViewModel"
    }
}
