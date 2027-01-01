package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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

@OptIn(ExperimentalCoroutinesApi::class)
class SakinaViewModel(
    private val repository: SakinaRepository,
    val currentUserId: String
) : ViewModel() {

    private fun computeTodayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // Dynamic todayKey that rolls over cleanly past midnight!
    private val _todayKeyFlow = MutableStateFlow(computeTodayKey())
    val todayKey: String get() = _todayKeyFlow.value

    private val _retrySignal = MutableStateFlow(0)
    private val _bootstrapError = MutableStateFlow<String?>(null)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _selectedMoodForDialog = MutableStateFlow<MoodType?>(null)
    val selectedMoodForDialog: StateFlow<MoodType?> = _selectedMoodForDialog.asStateFlow()

    private val _inAppReminder = MutableStateFlow<String?>(null)
    val inAppReminder: StateFlow<String?> = _inAppReminder.asStateFlow()

    // Pending optimistic Tasbih counter so rapid taps are instant in UI & batched into 1 Firestore write!
    private val _pendingTasbihDelta = MutableStateFlow(0L)
    private var tasbihFlushJob: Job? = null

    private val rawProfileState: StateFlow<UiState<UserProfile>> = combine(
        _retrySignal.flatMapLatest {
            repository.observeUserProfile(currentUserId)
                .map<UserProfile?, UiState<UserProfile>> { profile ->
                    if (profile != null) UiState.Success(profile) else UiState.Loading
                }
                .catch { error ->
                    val root = unwrapFirestoreOrRethrow(error)
                    if (BuildConfig.DEBUG) Log.w(TAG, "Error observing profile", root)
                    emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل ملفك الشخصي"))
                }
        },
        _bootstrapError
    ) { observed, bootErr ->
        if (observed is UiState.Loading && bootErr != null) UiState.Error(bootErr) else observed
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    val profileState: StateFlow<UiState<UserProfile>> = combine(
        rawProfileState,
        _pendingTasbihDelta
    ) { state, pending ->
        if (state is UiState.Success && pending > 0L) {
            state.copy(
                data = state.data.copy(
                    tasbihTotalCount = (state.data.tasbihTotalCount + pending).coerceAtMost(10_000_000L)
                )
            )
        } else {
            state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    val prayerLogState: StateFlow<UiState<DailyPrayerLog>> = _todayKeyFlow
        .flatMapLatest { dateKey ->
            repository.observePrayerLog(currentUserId, dateKey)
                .map<DailyPrayerLog, UiState<DailyPrayerLog>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreOrRethrow(error)
                    if (BuildConfig.DEBUG) Log.w(TAG, "Error observing prayers", root)
                    emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل سجل الصلاة"))
                }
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
                if (BuildConfig.DEBUG) Log.w(TAG, "Error observing habit plans", root)
                emit(UiState.Error(root.localizedMessage ?: "تعذر تحميل خطة الـ 7 أيام"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        bootstrapProfile()
        startGentleInAppReminders()
    }

    private fun bootstrapProfile() {
        viewModelScope.launch {
            _bootstrapError.value = null
            val res = repository.ensureUserProfile(currentUserId)
            if (res.isFailure && rawProfileState.value is UiState.Loading) {
                _bootstrapError.value = "تعذر الاتصال بالسحابة لتهيئة حسابك. تحقق من الإنترنت وحاول مجدداً أو استخدم الوضع الأوفلاين."
            }
        }
    }

    fun retryProfileLoad() {
        _bootstrapError.value = null
        _retrySignal.value += 1
        bootstrapProfile()
    }

    fun refreshDateIfNeeded() {
        val current = computeTodayKey()
        if (_todayKeyFlow.value != current) {
            _todayKeyFlow.value = current
        }
    }

    private fun startGentleInAppReminders() {
        viewModelScope.launch {
            var index = 0
            delay(25_000L)
            while (isActive) {
                refreshDateIfNeeded()
                // Only show reminders while UI is actively visible in foreground
                if (_inAppReminder.subscriptionCount.value > 0) {
                    val profile = (profileState.value as? UiState.Success)?.data
                    if (profile == null || profile.remindersEnabled) {
                        _inAppReminder.value =
                            AuthenticContent.gentleInAppReminders[index % AuthenticContent.gentleInAppReminders.size]
                        index++
                        delay(7_000L)
                        _inAppReminder.value = null
                    }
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
                _statusBanner.value = "تم تحديث المدينة ومواقيت الصلاة بنجاح."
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
        val safeIndex = index.coerceIn(0, 10).toLong()
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf("salawatPhraseIndex" to safeIndex)
            )
        }
    }

    fun updatePrayerStatus(prayer: PrayerName, status: PrayerStatus, persona: UserPersona) {
        refreshDateIfNeeded()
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
        refreshDateIfNeeded()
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
        if (delta <= 0L) return
        viewModelScope.launch {
            repository.incrementProfileCounter(
                userId = currentUserId,
                field = "goodDeedsPoints",
                delta = delta,
                maxCap = 100_000L
            )
        }
    }

    /**
     * Batches rapid Tasbih taps in memory and flushes once after 1.5s of idle time using
     * an atomic Firestore transaction — eliminates write storms and lost counts!
     */
    fun incrementTasbihTotal(delta: Long = 1L) {
        if (delta <= 0L) return
        _pendingTasbihDelta.value += delta
        tasbihFlushJob?.cancel()
        tasbihFlushJob = viewModelScope.launch {
            delay(1500L)
            flushPendingTasbih()
        }
    }

    private suspend fun flushPendingTasbih() {
        val toFlush = _pendingTasbihDelta.value
        if (toFlush <= 0L) return
        _pendingTasbihDelta.value = 0L
        val res = repository.incrementProfileCounter(
            userId = currentUserId,
            field = "tasbihTotalCount",
            delta = toFlush,
            maxCap = 10_000_000L
        )
        if (res.isFailure) {
            // Restore pending count so nothing is lost on transient offline errors
            _pendingTasbihDelta.value += toFlush
        }
    }

    fun deleteAccount(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.deleteUserAccountAndData(currentUserId)
            if (res.isSuccess) {
                onSuccess()
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage
                    ?: "تعذر حذف الحساب. قد يتطلب الأمر إعادة تسجيل الدخول حديثاً ثم المحاولة مجدداً."
                _statusBanner.value = msg
                onError(msg)
            }
        }
    }

    override fun onCleared() {
        tasbihFlushJob?.cancel()
        super.onCleared()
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
