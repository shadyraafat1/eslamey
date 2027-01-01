package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.content.AuthenticContent
import com.example.data.model.DailyPrayerLog
import com.example.data.model.MoodType
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.data.model.UserPersona
import com.example.data.model.UserProfile
import com.example.data.remote.PrayerTimesClient
import com.example.data.repository.SakinaRepository
import com.example.location.LocationQiblaHelper
import com.example.notifications.SakinaNotificationHelper
import com.example.ui.components.InAppReminderBanner
import com.example.ui.components.MiniQuranPlayerBar
import com.example.ui.components.MoodResponseDialog
import com.example.ui.components.ParentalLockDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.EmergencyRescueScreen
import com.example.ui.screens.HabitPlanScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KidsStoriesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrayerAdhanScreen
import com.example.ui.screens.QiblaCompassScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.RamadanScreen
import com.example.ui.screens.WeeklyInsightsScreen
import com.example.ui.screens.WhyWePrayScreen
import com.example.ui.screens.WidgetThemesScreen
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.SakinaTheme
import com.example.viewmodel.CommunityViewModel
import com.example.viewmodel.PrayerAdhanViewModel
import com.example.viewmodel.QuranViewModel
import com.example.viewmodel.SakinaViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SakinaNotificationHelper.ensureChannels(this)
        handleIncomingIntent(intent)
        setContent {
            SakinaRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val target = intent?.getStringExtra(EXTRA_OPEN_TAB)
        if (!target.isNullOrBlank()) {
            pendingOpenTab.value = target
            intent.removeExtra(EXTRA_OPEN_TAB)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        val pendingOpenTab = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    }
}

private enum class SakinaTab(val labelAr: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Rounded.Home),
    QURAN("القرآن", Icons.AutoMirrored.Rounded.MenuBook),
    HABIT("ثباتي", Icons.Rounded.Shield),
    KIDS_STORIES("القصص", Icons.Rounded.AutoStories),
    ADHKAR("الأذكار", Icons.Rounded.SelfImprovement),
    COMMUNITY("المجتمع", Icons.Rounded.Forum)
}

private const val GUEST_PREFS_NAME = "sakina_guest_prefs"
private const val KEY_IS_GUEST_MODE = "is_guest_mode"

@Composable
private fun SakinaRoot() {
    val context = LocalContext.current
    val guestPrefs = remember(context) {
        context.applicationContext.getSharedPreferences(GUEST_PREFS_NAME, Context.MODE_PRIVATE)
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable {
        mutableStateOf(guestPrefs.getBoolean(KEY_IS_GUEST_MODE, false))
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null && !isGuestMode -> {
            key(user.uid) {
                SakinaAuthenticatedApp(
                    currentUserId = user.uid,
                    onEnterGuestMode = {
                        guestPrefs.edit().putBoolean(KEY_IS_GUEST_MODE, true).apply()
                        isGuestMode = true
                    }
                )
            }
        }

        isGuestMode -> {
            SakinaGuestApp(
                onRequestSignIn = {
                    guestPrefs.edit().putBoolean(KEY_IS_GUEST_MODE, false).apply()
                    isGuestMode = false
                }
            )
        }

        else -> {
            SakinaTheme(persona = UserPersona.YOUTH, darkTheme = true) {
                AuthScreen(
                    onAuthSuccess = {
                        guestPrefs.edit().putBoolean(KEY_IS_GUEST_MODE, false).apply()
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onContinueAsGuest = {
                        guestPrefs.edit().putBoolean(KEY_IS_GUEST_MODE, true).apply()
                        isGuestMode = true
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SakinaAuthenticatedApp(
    currentUserId: String,
    onEnterGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sakinaViewModel: SakinaViewModel = viewModel(
        key = "sakina_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SakinaViewModel(SakinaRepository(db), currentUserId)
            }
        }
    )

    val communityViewModel: CommunityViewModel = viewModel(
        key = "community_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                CommunityViewModel(SakinaRepository(db), currentUserId)
            }
        }
    )

    val quranViewModel: QuranViewModel = viewModel(key = "quran_$currentUserId")
    val prayerAdhanViewModel: PrayerAdhanViewModel = viewModel(key = "prayer_adhan_$currentUserId")

    val profileState by sakinaViewModel.profileState.collectAsStateWithLifecycle()
    val prayerLogState by sakinaViewModel.prayerLogState.collectAsStateWithLifecycle()
    val recentPrayerLogs by sakinaViewModel.recentPrayerLogsState.collectAsStateWithLifecycle()
    val moods by sakinaViewModel.moodsState.collectAsStateWithLifecycle()
    val habitPlansState by sakinaViewModel.habitPlansState.collectAsStateWithLifecycle()
    val selectedMood by sakinaViewModel.selectedMoodForDialog.collectAsStateWithLifecycle()
    val statusBanner by sakinaViewModel.statusBanner.collectAsStateWithLifecycle()
    val inAppReminder by sakinaViewModel.inAppReminder.collectAsStateWithLifecycle()
    val communityFeedback by communityViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val nextPrayerCountdown by prayerAdhanViewModel.countdown.collectAsStateWithLifecycle()
    val prayerTimingsState by prayerAdhanViewModel.timingsState.collectAsStateWithLifecycle()
    val gpsLocationLabel by prayerAdhanViewModel.gpsLocationLabel.collectAsStateWithLifecycle()
    val quranAudioState by quranViewModel.audioState.collectAsStateWithLifecycle()
    val requestedTab by MainActivity.pendingOpenTab.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                sakinaViewModel.refreshDateIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            sakinaViewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(communityFeedback) {
        communityFeedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            communityViewModel.clearFeedback()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            SakinaTheme(persona = UserPersona.YOUTH, darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        is UiState.Error -> {
            SakinaTheme(persona = UserPersona.YOUTH, darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = "تعذر الاتصال",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "تعذر تحميل حسابك السحابي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = pState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { sakinaViewModel.retryProfileLoad() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_retry_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("إعادة المحاولة")
                            }
                            OutlinedButton(
                                onClick = onEnterGuestMode,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_offline_fallback_button")
                            ) {
                                Text("المتابعة بالوضع الأوفلاين")
                            }
                        }
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile: UserProfile = pState.data
            if (!profile.onboardingCompleted) {
                OnboardingScreen(
                    onComplete = { persona -> sakinaViewModel.completeOnboarding(persona) }
                )
            } else {
                val persona = profile.personaEnum()
                val tabs = remember(persona) {
                    if (persona == UserPersona.KIDS) {
                        listOf(SakinaTab.HOME, SakinaTab.QURAN, SakinaTab.KIDS_STORIES, SakinaTab.ADHKAR)
                    } else {
                        listOf(
                            SakinaTab.HOME,
                            SakinaTab.QURAN,
                            SakinaTab.HABIT,
                            SakinaTab.ADHKAR,
                            SakinaTab.COMMUNITY
                        )
                    }
                }

                var currentTabName by rememberSaveable { mutableStateOf(SakinaTab.HOME.name) }
                val currentTab = remember(currentTabName) {
                    SakinaTab.entries.firstOrNull { it.name == currentTabName } ?: SakinaTab.HOME
                }
                fun selectTab(tab: SakinaTab) { currentTabName = tab.name }

                var showEmergencyRescue by rememberSaveable { mutableStateOf(false) }
                var showWhyWePray by rememberSaveable { mutableStateOf(false) }
                var showPrayerAdhan by rememberSaveable { mutableStateOf(false) }
                var showWidgetThemes by rememberSaveable { mutableStateOf(false) }
                var showQiblaCompass by rememberSaveable { mutableStateOf(false) }
                var showWeeklyInsights by rememberSaveable { mutableStateOf(false) }
                var showRamadanHub by rememberSaveable { mutableStateOf(false) }
                var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
                var showParentalLock by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(persona) {
                    if (currentTab !in tabs) {
                        selectTab(SakinaTab.HOME)
                    }
                }

                LaunchedEffect(requestedTab) {
                    when (requestedTab) {
                        "quran" -> {
                            showEmergencyRescue = false
                            showWhyWePray = false
                            showPrayerAdhan = false
                            showWidgetThemes = false
                            showQiblaCompass = false
                            showWeeklyInsights = false
                            showRamadanHub = false
                            selectTab(SakinaTab.QURAN)
                            MainActivity.pendingOpenTab.value = null
                        }
                        "ramadan" -> {
                            showEmergencyRescue = false
                            showWhyWePray = false
                            showPrayerAdhan = false
                            showWidgetThemes = false
                            showQiblaCompass = false
                            showWeeklyInsights = false
                            showRamadanHub = true
                            MainActivity.pendingOpenTab.value = null
                        }
                    }
                }

                // Respect manual city preference; otherwise restore saved GPS or detect once.
                LaunchedEffect(profile.prayerCityId) {
                    prayerAdhanViewModel.loadSavedCalculationPrefs(context)
                    val preferManual = LocationQiblaHelper.isManualCityPreferred(context)
                    val savedGps = if (!preferManual) LocationQiblaHelper.loadSavedLocation(context) else null
                    if (savedGps != null) {
                        prayerAdhanViewModel.loadTimingsForCoordinates(
                            latitude = savedGps.latitude,
                            longitude = savedGps.longitude,
                            labelAr = savedGps.labelAr,
                            context = context,
                            adhanEnabled = profile.adhanNotificationsEnabled,
                            muezzinId = profile.selectedMuezzinId,
                            method = savedGps.calculationMethod
                        )
                    } else if (!preferManual && LocationQiblaHelper.hasLocationPermission(context)) {
                        val detected = LocationQiblaHelper.fetchCurrentLocation(context)
                        if (detected != null) {
                            prayerAdhanViewModel.loadTimingsForCoordinates(
                                latitude = detected.latitude,
                                longitude = detected.longitude,
                                labelAr = detected.labelAr,
                                context = context,
                                adhanEnabled = profile.adhanNotificationsEnabled,
                                muezzinId = profile.selectedMuezzinId,
                                method = detected.calculationMethod
                            )
                        } else {
                            val city = PrayerTimesClient.cityById(profile.prayerCityId)
                            prayerAdhanViewModel.loadTimingsForCity(
                                city = city,
                                context = context,
                                adhanEnabled = profile.adhanNotificationsEnabled,
                                muezzinId = profile.selectedMuezzinId
                            )
                        }
                    } else {
                        val city = PrayerTimesClient.cityById(profile.prayerCityId)
                        prayerAdhanViewModel.loadTimingsForCity(
                            city = city,
                            context = context,
                            adhanEnabled = profile.adhanNotificationsEnabled,
                            muezzinId = profile.selectedMuezzinId
                        )
                    }
                }

                // Automatically keep device AlarmManager schedules synced with user preferences
                LaunchedEffect(
                    prayerTimingsState,
                    profile.prayerCityId,
                    profile.adhanNotificationsEnabled,
                    profile.selectedMuezzinId,
                    profile.salawatEnabled,
                    profile.salawatIntervalMinutes,
                    profile.salawatVoiceEnabled,
                    profile.salawatPhraseIndex
                ) {
                    prayerAdhanViewModel.syncAlarmsWithDevice(
                        context = context,
                        adhanEnabled = profile.adhanNotificationsEnabled,
                        muezzinId = profile.selectedMuezzinId,
                        salawatEnabled = profile.salawatEnabled,
                        salawatIntervalMinutes = profile.salawatIntervalMinutes.toInt(),
                        salawatVoiceEnabled = profile.salawatVoiceEnabled,
                        salawatPhraseIndex = profile.salawatPhraseIndex.toInt(),
                        cityId = profile.prayerCityId
                    )
                }

                val prayerLog = (prayerLogState as? UiState.Success)?.data ?: DailyPrayerLog()
                val habitPlans = (habitPlansState as? UiState.Success)?.data.orEmpty()
                val activeHabitPlan = habitPlans.firstOrNull { it.active } ?: habitPlans.firstOrNull()

                SakinaTheme(persona = persona, darkTheme = profile.darkMode) {
                    when {
                        showEmergencyRescue -> {
                            EmergencyRescueScreen(
                                streakDays = activeHabitPlan?.streakDays?.toInt() ?: 0,
                                onRescueCompleted = {
                                    sakinaViewModel.recordEmergencyRescueSuccess()
                                    showEmergencyRescue = false
                                },
                                onClose = { showEmergencyRescue = false }
                            )
                        }

                        showWhyWePray -> {
                            WhyWePrayScreen(onBack = { showWhyWePray = false })
                        }

                        showPrayerAdhan -> {
                            PrayerAdhanScreen(
                                profile = profile,
                                prayerAdhanViewModel = prayerAdhanViewModel,
                                onSelectCity = { sakinaViewModel.updatePrayerCity(it) },
                                onToggleAdhanNotifications = { sakinaViewModel.setAdhanNotificationsEnabled(it) },
                                onSelectMuezzin = { id, name -> sakinaViewModel.selectMuezzin(id, name) },
                                onToggleSalawat = { sakinaViewModel.setSalawatEnabled(it) },
                                onSelectSalawatInterval = { sakinaViewModel.setSalawatIntervalMinutes(it) },
                                onToggleSalawatVoice = { sakinaViewModel.setSalawatVoiceEnabled(it) },
                                onSelectSalawatPhrase = { sakinaViewModel.setSalawatPhraseIndex(it) },
                                onOpenQiblaCompass = {
                                    showPrayerAdhan = false
                                    showQiblaCompass = true
                                },
                                onBack = { showPrayerAdhan = false }
                            )
                        }

                        showWidgetThemes -> {
                            WidgetThemesScreen(onBack = { showWidgetThemes = false })
                        }

                        showQiblaCompass -> {
                            QiblaCompassScreen(
                                onApplyGpsToPrayerTimes = { loc ->
                                    prayerAdhanViewModel.loadTimingsForCoordinates(
                                        latitude = loc.latitude,
                                        longitude = loc.longitude,
                                        labelAr = loc.labelAr,
                                        context = context,
                                        adhanEnabled = profile.adhanNotificationsEnabled,
                                        muezzinId = profile.selectedMuezzinId,
                                        method = loc.calculationMethod
                                    )
                                },
                                onBack = { showQiblaCompass = false }
                            )
                        }

                        showWeeklyInsights -> {
                            WeeklyInsightsScreen(
                                profile = profile,
                                recentPrayerLogs = recentPrayerLogs,
                                moods = moods,
                                habitPlans = habitPlans,
                                onBack = { showWeeklyInsights = false }
                            )
                        }

                        showRamadanHub -> {
                            val city = remember(profile.prayerCityId) {
                                PrayerTimesClient.cityById(profile.prayerCityId)
                            }
                            RamadanScreen(
                                timings = (prayerTimingsState as? UiState.Success)?.data?.timings,
                                cityNameAr = gpsLocationLabel ?: city.nameAr,
                                onBack = { showRamadanHub = false }
                            )
                        }

                        else -> {
                            Scaffold(
                                topBar = {
                                    TopAppBar(
                                        title = {
                                            Column {
                                                Text(
                                                    text = "سكينة",
                                                    fontFamily = AmiriFontFamily,
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "وضع: ${persona.labelAr}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        actions = {
                                            IconButton(
                                                onClick = { showWidgetThemes = true },
                                                modifier = Modifier.testTag("top_bar_widget_themes_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Widgets,
                                                    contentDescription = "ثيمات ويدجت الشاشة الرئيسية"
                                                )
                                            }
                                            IconButton(
                                                onClick = { showPrayerAdhan = true },
                                                modifier = Modifier.testTag("top_bar_adhan_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NotificationsActive,
                                                    contentDescription = "مواقيت الصلاة والأذان والتنبيهات"
                                                )
                                            }
                                            IconButton(
                                                onClick = { sakinaViewModel.setDarkMode(!profile.darkMode) },
                                                modifier = Modifier.testTag("top_bar_theme_toggle")
                                            ) {
                                                Icon(
                                                    imageVector = if (profile.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                    contentDescription = "تبديل الوضع الليلي"
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (persona == UserPersona.KIDS) {
                                                        showParentalLock = true
                                                    } else {
                                                        showSettingsDialog = true
                                                    }
                                                },
                                                modifier = Modifier.testTag("top_bar_settings_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (persona == UserPersona.KIDS) Icons.Rounded.Lock else Icons.Rounded.Settings,
                                                    contentDescription = if (persona == UserPersona.KIDS) "القفل الأبوي والإعدادات" else "الإعدادات"
                                                )
                                            }
                                        }
                                    )
                                },
                                bottomBar = {
                                    Column {
                                        MiniQuranPlayerBar(
                                            audioState = quranAudioState,
                                            visible = currentTab != SakinaTab.QURAN,
                                            onOpenQuranTab = { selectTab(SakinaTab.QURAN) },
                                            onTogglePlayPause = { quranViewModel.togglePlayPause(context) },
                                            onNextSurah = { quranViewModel.playNextSurah(context) },
                                            onPrevSurah = { quranViewModel.playPreviousSurah(context) },
                                            onClose = { quranViewModel.stopBackgroundPlayback(context) }
                                        )
                                        NavigationBar {
                                            tabs.forEach { tab ->
                                                val label = if (tab == SakinaTab.HOME && persona == UserPersona.KIDS) "شجرتي" else tab.labelAr
                                                val icon = if (tab == SakinaTab.HOME && persona == UserPersona.KIDS) Icons.Rounded.Park else tab.icon
                                                NavigationBarItem(
                                                    selected = currentTab == tab,
                                                    onClick = { selectTab(tab) },
                                                    icon = { Icon(icon, contentDescription = label) },
                                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                },
                                snackbarHost = { SnackbarHost(snackbarHostState) }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    when (currentTab) {
                                        SakinaTab.HOME -> HomeScreen(
                                            profile = profile,
                                            prayerLog = prayerLog,
                                            activeHabitPlan = activeHabitPlan,
                                            nextPrayerCountdown = nextPrayerCountdown,
                                            gpsLocationLabel = gpsLocationLabel,
                                            onSelectMood = { sakinaViewModel.selectMood(it) },
                                            onUpdatePrayer = { prayer, status ->
                                                sakinaViewModel.updatePrayerStatus(prayer, status, persona)
                                            },
                                            onOpenEmergencyRescue = { showEmergencyRescue = true },
                                            onOpenWhyWePray = { showWhyWePray = true },
                                            onOpenPrayerAdhan = { showPrayerAdhan = true },
                                            onOpenWidgetThemes = { showWidgetThemes = true },
                                            onOpenQiblaCompass = { showQiblaCompass = true },
                                            onOpenWeeklyInsights = { showWeeklyInsights = true },
                                            onOpenRamadanHub = { showRamadanHub = true },
                                            onAwardKidsDeed = { pts ->
                                                sakinaViewModel.awardGoodDeedPoints(pts)
                                            }
                                        )

                                        SakinaTab.QURAN -> QuranScreen(
                                            profile = profile,
                                            quranViewModel = quranViewModel,
                                            onUpdateDailyMinutes = { sakinaViewModel.updateQuranMinutes(it) },
                                            onLogDailyWird = { sakinaViewModel.addQuranPagesRead(it) },
                                            onSurahOpened = { sakinaViewModel.saveLastReadSurah(it) }
                                        )

                                        SakinaTab.HABIT -> HabitPlanScreen(
                                            plans = habitPlans,
                                            onCreatePlan = { sakinaViewModel.createHabitPlan(it) },
                                            onToggleDay = { plan, day -> sakinaViewModel.toggleHabitDay(plan, day) },
                                            onDeletePlan = { sakinaViewModel.deleteHabitPlan(it) },
                                            onOpenEmergencyRescue = { showEmergencyRescue = true }
                                        )

                                        SakinaTab.KIDS_STORIES -> KidsStoriesScreen(
                                            onClaimStoryReward = { pts ->
                                                sakinaViewModel.awardGoodDeedPoints(pts)
                                            }
                                        )

                                        SakinaTab.ADHKAR -> AdhkarScreen(
                                            tasbihLifetimeCount = profile.tasbihTotalCount,
                                            onTasbihIncrement = {
                                                sakinaViewModel.incrementTasbihTotal(1L)
                                                if (persona == UserPersona.KIDS) {
                                                    sakinaViewModel.awardGoodDeedPoints(2L)
                                                }
                                            },
                                            onDhikrCompleted = {
                                                sakinaViewModel.awardGoodDeedPoints(10L)
                                            }
                                        )

                                        SakinaTab.COMMUNITY -> CommunityScreen(
                                            persona = persona,
                                            communityViewModel = communityViewModel
                                        )
                                    }

                                    // Periodic In-App Gentle Reminder Banner
                                    InAppReminderBanner(
                                        message = inAppReminder,
                                        onDismiss = { sakinaViewModel.dismissReminder() },
                                        modifier = Modifier.align(Alignment.TopCenter)
                                    )
                                }
                            }
                        }
                    }

                    // Mood Response Dialog
                    selectedMood?.let { mood ->
                        MoodResponseDialog(
                            mood = mood,
                            persona = persona,
                            onDismiss = { sakinaViewModel.dismissMoodDialog() }
                        )
                    }

                    // Parental Lock Dialog (Protects Kids Mode Exit / Settings)
                    if (showParentalLock) {
                        ParentalLockDialog(
                            onUnlocked = {
                                showParentalLock = false
                                showSettingsDialog = true
                            },
                            onDismiss = { showParentalLock = false }
                        )
                    }

                    // Settings & Persona Switch Dialog
                    if (showSettingsDialog) {
                        SettingsDialog(
                            profile = profile,
                            onSelectPersona = { newPersona ->
                                sakinaViewModel.changePersona(newPersona)
                                showSettingsDialog = false
                            },
                            onToggleDarkMode = { sakinaViewModel.setDarkMode(it) },
                            onToggleReminders = { sakinaViewModel.setRemindersEnabled(it) },
                            onOpenPrayerAdhan = {
                                showSettingsDialog = false
                                showPrayerAdhan = true
                            },
                            onOpenWidgetThemes = {
                                showSettingsDialog = false
                                showWidgetThemes = true
                            },
                            onSignOut = {
                                showSettingsDialog = false
                                signOutUser(context, credentialManager, scope)
                            },
                            onDeleteAccount = {
                                showSettingsDialog = false
                                sakinaViewModel.deleteAccount(
                                    onSuccess = {
                                        signOutUser(context, credentialManager, scope)
                                    },
                                    onError = {}
                                )
                            },
                            onDismiss = { showSettingsDialog = false }
                        )
                    }
                }
            }
        }
    }
}

private fun loadGuestProfile(prefs: android.content.SharedPreferences): UserProfile = UserProfile(
    persona = prefs.getString("guest_persona", UserPersona.YOUTH.name) ?: UserPersona.YOUTH.name,
    onboardingCompleted = prefs.getBoolean("guest_onboarding_done", false),
    darkMode = prefs.getBoolean("guest_dark_mode", false),
    remindersEnabled = prefs.getBoolean("guest_reminders", true),
    goodDeedsPoints = prefs.getLong("guest_good_deeds", 0L),
    quranMinutesPerDay = prefs.getLong("guest_quran_minutes", 15L),
    quranPagesCompleted = prefs.getLong("guest_quran_pages", 0L),
    lastReadSurah = prefs.getLong("guest_last_surah", 1L),
    tasbihTotalCount = prefs.getLong("guest_tasbih_total", 0L),
    prayerCityId = prefs.getString("guest_city_id", "cairo") ?: "cairo",
    adhanNotificationsEnabled = prefs.getBoolean("guest_adhan_enabled", false),
    selectedMuezzinId = prefs.getString("guest_muezzin_id", "alafasy") ?: "alafasy",
    salawatEnabled = prefs.getBoolean("guest_salawat_enabled", false),
    salawatIntervalMinutes = prefs.getLong("guest_salawat_interval", 30L),
    salawatVoiceEnabled = prefs.getBoolean("guest_salawat_voice", true),
    salawatPhraseIndex = prefs.getLong("guest_salawat_phrase", 0L)
)

private fun loadGuestPrayerLog(prefs: android.content.SharedPreferences, dateKey: String): DailyPrayerLog =
    DailyPrayerLog(
        id = dateKey,
        fajr = prefs.getString("guest_p_${dateKey}_fajr", PrayerStatus.NONE.name) ?: PrayerStatus.NONE.name,
        dhuhr = prefs.getString("guest_p_${dateKey}_dhuhr", PrayerStatus.NONE.name) ?: PrayerStatus.NONE.name,
        asr = prefs.getString("guest_p_${dateKey}_asr", PrayerStatus.NONE.name) ?: PrayerStatus.NONE.name,
        maghrib = prefs.getString("guest_p_${dateKey}_maghrib", PrayerStatus.NONE.name) ?: PrayerStatus.NONE.name,
        isha = prefs.getString("guest_p_${dateKey}_isha", PrayerStatus.NONE.name) ?: PrayerStatus.NONE.name
    )

/**
 * Full offline-first Guest Mode so users can access Prayer Times, Adhan, Qibla, Quran,
 * Adhkar with real voices, Tasbih, Ramadan Hub, and Widgets without mandatory sign-in.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SakinaGuestApp(onRequestSignIn: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val guestPrefs = remember(context) {
        context.applicationContext.getSharedPreferences(GUEST_PREFS_NAME, Context.MODE_PRIVATE)
    }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var profile by remember { mutableStateOf(loadGuestProfile(guestPrefs)) }
    var prayerLog by remember { mutableStateOf(loadGuestPrayerLog(guestPrefs, todayKey)) }
    var selectedMood by remember { mutableStateOf<MoodType?>(null) }

    val quranViewModel: QuranViewModel = viewModel(key = "quran_guest")
    val prayerAdhanViewModel: PrayerAdhanViewModel = viewModel(key = "prayer_adhan_guest")

    val nextPrayerCountdown by prayerAdhanViewModel.countdown.collectAsStateWithLifecycle()
    val prayerTimingsState by prayerAdhanViewModel.timingsState.collectAsStateWithLifecycle()
    val gpsLocationLabel by prayerAdhanViewModel.gpsLocationLabel.collectAsStateWithLifecycle()
    val quranAudioState by quranViewModel.audioState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    fun updateProfile(transform: (UserProfile) -> UserProfile) {
        val next = transform(profile)
        profile = next
        guestPrefs.edit()
            .putString("guest_persona", next.persona)
            .putBoolean("guest_onboarding_done", next.onboardingCompleted)
            .putBoolean("guest_dark_mode", next.darkMode)
            .putBoolean("guest_reminders", next.remindersEnabled)
            .putLong("guest_good_deeds", next.goodDeedsPoints)
            .putLong("guest_quran_minutes", next.quranMinutesPerDay)
            .putLong("guest_quran_pages", next.quranPagesCompleted)
            .putLong("guest_last_surah", next.lastReadSurah)
            .putLong("guest_tasbih_total", next.tasbihTotalCount)
            .putString("guest_city_id", next.prayerCityId)
            .putBoolean("guest_adhan_enabled", next.adhanNotificationsEnabled)
            .putString("guest_muezzin_id", next.selectedMuezzinId)
            .putBoolean("guest_salawat_enabled", next.salawatEnabled)
            .putLong("guest_salawat_interval", next.salawatIntervalMinutes)
            .putBoolean("guest_salawat_voice", next.salawatVoiceEnabled)
            .putLong("guest_salawat_phrase", next.salawatPhraseIndex)
            .apply()
    }

    if (!profile.onboardingCompleted) {
        OnboardingScreen(
            onComplete = { chosen ->
                updateProfile { it.copy(persona = chosen.name, onboardingCompleted = true) }
            }
        )
        return
    }

    val persona = profile.personaEnum()
    val tabs = remember(persona) {
        if (persona == UserPersona.KIDS) {
            listOf(SakinaTab.HOME, SakinaTab.QURAN, SakinaTab.KIDS_STORIES, SakinaTab.ADHKAR)
        } else {
            listOf(SakinaTab.HOME, SakinaTab.QURAN, SakinaTab.ADHKAR, SakinaTab.COMMUNITY)
        }
    }

    var currentTabName by rememberSaveable { mutableStateOf(SakinaTab.HOME.name) }
    val currentTab = remember(currentTabName) {
        SakinaTab.entries.firstOrNull { it.name == currentTabName } ?: SakinaTab.HOME
    }
    fun selectTab(tab: SakinaTab) { currentTabName = tab.name }

    var showEmergencyRescue by rememberSaveable { mutableStateOf(false) }
    var showWhyWePray by rememberSaveable { mutableStateOf(false) }
    var showPrayerAdhan by rememberSaveable { mutableStateOf(false) }
    var showWidgetThemes by rememberSaveable { mutableStateOf(false) }
    var showQiblaCompass by rememberSaveable { mutableStateOf(false) }
    var showRamadanHub by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showParentalLock by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(persona) {
        if (currentTab !in tabs) selectTab(SakinaTab.HOME)
    }

    LaunchedEffect(profile.prayerCityId) {
        prayerAdhanViewModel.loadSavedCalculationPrefs(context)
        val preferManual = LocationQiblaHelper.isManualCityPreferred(context)
        val savedGps = if (!preferManual) LocationQiblaHelper.loadSavedLocation(context) else null
        if (savedGps != null) {
            prayerAdhanViewModel.loadTimingsForCoordinates(
                latitude = savedGps.latitude,
                longitude = savedGps.longitude,
                labelAr = savedGps.labelAr,
                context = context,
                adhanEnabled = profile.adhanNotificationsEnabled,
                muezzinId = profile.selectedMuezzinId,
                method = savedGps.calculationMethod
            )
        } else {
            val city = PrayerTimesClient.cityById(profile.prayerCityId)
            prayerAdhanViewModel.loadTimingsForCity(
                city = city,
                context = context,
                adhanEnabled = profile.adhanNotificationsEnabled,
                muezzinId = profile.selectedMuezzinId
            )
        }
    }

    LaunchedEffect(
        prayerTimingsState,
        profile.prayerCityId,
        profile.adhanNotificationsEnabled,
        profile.selectedMuezzinId,
        profile.salawatEnabled,
        profile.salawatIntervalMinutes,
        profile.salawatVoiceEnabled,
        profile.salawatPhraseIndex
    ) {
        prayerAdhanViewModel.syncAlarmsWithDevice(
            context = context,
            adhanEnabled = profile.adhanNotificationsEnabled,
            muezzinId = profile.selectedMuezzinId,
            salawatEnabled = profile.salawatEnabled,
            salawatIntervalMinutes = profile.salawatIntervalMinutes.toInt(),
            salawatVoiceEnabled = profile.salawatVoiceEnabled,
            salawatPhraseIndex = profile.salawatPhraseIndex.toInt(),
            cityId = profile.prayerCityId
        )
    }

    SakinaTheme(persona = persona, darkTheme = profile.darkMode) {
        when {
            showEmergencyRescue -> EmergencyRescueScreen(
                streakDays = 0,
                onRescueCompleted = {
                    updateProfile { it.copy(goodDeedsPoints = it.goodDeedsPoints + 15L) }
                    showEmergencyRescue = false
                },
                onClose = { showEmergencyRescue = false }
            )

            showWhyWePray -> WhyWePrayScreen(onBack = { showWhyWePray = false })

            showPrayerAdhan -> PrayerAdhanScreen(
                profile = profile,
                prayerAdhanViewModel = prayerAdhanViewModel,
                onSelectCity = { id -> updateProfile { it.copy(prayerCityId = id) } },
                onToggleAdhanNotifications = { enabled -> updateProfile { it.copy(adhanNotificationsEnabled = enabled) } },
                onSelectMuezzin = { id, _ -> updateProfile { it.copy(selectedMuezzinId = id) } },
                onToggleSalawat = { enabled -> updateProfile { it.copy(salawatEnabled = enabled) } },
                onSelectSalawatInterval = { mins -> updateProfile { it.copy(salawatIntervalMinutes = mins.toLong()) } },
                onToggleSalawatVoice = { enabled -> updateProfile { it.copy(salawatVoiceEnabled = enabled) } },
                onSelectSalawatPhrase = { idx -> updateProfile { it.copy(salawatPhraseIndex = idx.toLong()) } },
                onOpenQiblaCompass = {
                    showPrayerAdhan = false
                    showQiblaCompass = true
                },
                onBack = { showPrayerAdhan = false }
            )

            showWidgetThemes -> WidgetThemesScreen(onBack = { showWidgetThemes = false })

            showQiblaCompass -> QiblaCompassScreen(
                onApplyGpsToPrayerTimes = { loc ->
                    prayerAdhanViewModel.loadTimingsForCoordinates(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        labelAr = loc.labelAr,
                        context = context,
                        adhanEnabled = profile.adhanNotificationsEnabled,
                        muezzinId = profile.selectedMuezzinId,
                        method = loc.calculationMethod
                    )
                },
                onBack = { showQiblaCompass = false }
            )

            showRamadanHub -> {
                val city = remember(profile.prayerCityId) { PrayerTimesClient.cityById(profile.prayerCityId) }
                RamadanScreen(
                    timings = (prayerTimingsState as? UiState.Success)?.data?.timings,
                    cityNameAr = gpsLocationLabel ?: city.nameAr,
                    onBack = { showRamadanHub = false }
                )
            }

            else -> {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = "سكينة",
                                        fontFamily = AmiriFontFamily,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "وضع أوفلاين • ${persona.labelAr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { showWidgetThemes = true }) {
                                    Icon(Icons.Rounded.Widgets, contentDescription = "ويدجت الشاشة الرئيسية")
                                }
                                IconButton(onClick = { showPrayerAdhan = true }) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "مواقيت الصلاة والأذان")
                                }
                                IconButton(onClick = { updateProfile { it.copy(darkMode = !it.darkMode) } }) {
                                    Icon(
                                        imageVector = if (profile.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "الوضع الليلي"
                                    )
                                }
                                IconButton(onClick = {
                                    if (persona == UserPersona.KIDS) showParentalLock = true
                                    else showSettingsDialog = true
                                }) {
                                    Icon(
                                        imageVector = if (persona == UserPersona.KIDS) Icons.Rounded.Lock else Icons.Rounded.Settings,
                                        contentDescription = "الإعدادات"
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        Column {
                            MiniQuranPlayerBar(
                                audioState = quranAudioState,
                                visible = currentTab != SakinaTab.QURAN,
                                onOpenQuranTab = { selectTab(SakinaTab.QURAN) },
                                onTogglePlayPause = { quranViewModel.togglePlayPause(context) },
                                onNextSurah = { quranViewModel.playNextSurah(context) },
                                onPrevSurah = { quranViewModel.playPreviousSurah(context) },
                                onClose = { quranViewModel.stopBackgroundPlayback(context) }
                            )
                            NavigationBar {
                                tabs.forEach { tab ->
                                    val label = if (tab == SakinaTab.HOME && persona == UserPersona.KIDS) "شجرتي" else tab.labelAr
                                    val icon = if (tab == SakinaTab.HOME && persona == UserPersona.KIDS) Icons.Rounded.Park else tab.icon
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = { selectTab(tab) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            SakinaTab.HOME -> HomeScreen(
                                profile = profile,
                                prayerLog = prayerLog,
                                activeHabitPlan = null,
                                nextPrayerCountdown = nextPrayerCountdown,
                                gpsLocationLabel = gpsLocationLabel,
                                onSelectMood = { selectedMood = it },
                                onUpdatePrayer = { prayer, status ->
                                    guestPrefs.edit().putString("guest_p_${todayKey}_${prayer.fieldKey}", status.name).apply()
                                    prayerLog = loadGuestPrayerLog(guestPrefs, todayKey)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(AuthenticContent.prayerMercyFeedback(status, persona))
                                    }
                                },
                                onOpenEmergencyRescue = { showEmergencyRescue = true },
                                onOpenWhyWePray = { showWhyWePray = true },
                                onOpenPrayerAdhan = { showPrayerAdhan = true },
                                onOpenWidgetThemes = { showWidgetThemes = true },
                                onOpenQiblaCompass = { showQiblaCompass = true },
                                onOpenWeeklyInsights = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("سجّل دخولك بحساب Google لحفظ ومزامنة ملخصك الأسبوعي.")
                                    }
                                },
                                onOpenRamadanHub = { showRamadanHub = true },
                                onAwardKidsDeed = { pts ->
                                    updateProfile { it.copy(goodDeedsPoints = it.goodDeedsPoints + pts) }
                                }
                            )

                            SakinaTab.QURAN -> QuranScreen(
                                profile = profile,
                                quranViewModel = quranViewModel,
                                onUpdateDailyMinutes = { mins -> updateProfile { it.copy(quranMinutesPerDay = mins.toLong()) } },
                                onLogDailyWird = { pages ->
                                    updateProfile {
                                        it.copy(quranPagesCompleted = (it.quranPagesCompleted + pages).coerceAtMost(604L))
                                    }
                                },
                                onSurahOpened = { s -> updateProfile { it.copy(lastReadSurah = s.toLong()) } }
                            )

                            SakinaTab.KIDS_STORIES -> KidsStoriesScreen(
                                onClaimStoryReward = { pts ->
                                    updateProfile { it.copy(goodDeedsPoints = it.goodDeedsPoints + pts) }
                                }
                            )

                            SakinaTab.ADHKAR -> AdhkarScreen(
                                tasbihLifetimeCount = profile.tasbihTotalCount,
                                onTasbihIncrement = {
                                    updateProfile { it.copy(tasbihTotalCount = it.tasbihTotalCount + 1L) }
                                },
                                onDhikrCompleted = {
                                    updateProfile { it.copy(goodDeedsPoints = it.goodDeedsPoints + 10L) }
                                }
                            )

                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Card(
                                        shape = RoundedCornerShape(24.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Forum,
                                                contentDescription = "المجتمع",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Text(
                                                text = "المجتمع وحائط الدعوات (بهوية مجهولة)",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "للمشاركة في غرفة الفضفضة الموحّدة وحائط الدعوات بهوية مجهولة تماماً وحماية المجتمع من الإساءة، يرجى تسجيل الدخول بحساب Google.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            Button(
                                                onClick = onRequestSignIn,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("guest_community_sign_in_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("تسجيل الدخول بحساب Google")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedMood?.let { mood ->
            MoodResponseDialog(
                mood = mood,
                persona = persona,
                onDismiss = { selectedMood = null }
            )
        }

        if (showParentalLock) {
            ParentalLockDialog(
                onUnlocked = {
                    showParentalLock = false
                    showSettingsDialog = true
                },
                onDismiss = { showParentalLock = false }
            )
        }

        if (showSettingsDialog) {
            SettingsDialog(
                profile = profile,
                onSelectPersona = { newPersona ->
                    updateProfile { it.copy(persona = newPersona.name) }
                    showSettingsDialog = false
                },
                onToggleDarkMode = { dark -> updateProfile { it.copy(darkMode = dark) } },
                onToggleReminders = { rem -> updateProfile { it.copy(remindersEnabled = rem) } },
                onOpenPrayerAdhan = {
                    showSettingsDialog = false
                    showPrayerAdhan = true
                },
                onOpenWidgetThemes = {
                    showSettingsDialog = false
                    showWidgetThemes = true
                },
                onSignOut = {},
                onDismiss = { showSettingsDialog = false },
                isGuestMode = true,
                onSignInFromGuest = {
                    showSettingsDialog = false
                    onRequestSignIn()
                }
            )
        }
    }
}
