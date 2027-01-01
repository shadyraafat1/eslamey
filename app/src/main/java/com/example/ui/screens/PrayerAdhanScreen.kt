package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.audio.OfflineAudioCache
import com.example.data.model.UserProfile
import com.example.data.remote.AlAdhanData
import com.example.data.remote.MuezzinOption
import com.example.data.remote.PrayerTimesClient
import com.example.location.AsrMadhab
import com.example.location.LocationQiblaHelper
import com.example.location.OfflinePrayerCalculator
import com.example.notifications.SakinaAlarmScheduler
import com.example.notifications.SakinaNotificationHelper
import com.example.notifications.SmartRemindersStore
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.StatusOnTimeGreen
import com.example.viewmodel.PrayerAdhanViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch

private val SalawatIntervalPresets: List<Pair<Int, String>> = listOf(
    5 to "كل 5 د",
    10 to "كل 10 د",
    15 to "كل 15 د",
    30 to "كل 30 د",
    60 to "كل ساعة",
    120 to "كل ساعتين"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerAdhanScreen(
    profile: UserProfile,
    prayerAdhanViewModel: PrayerAdhanViewModel,
    onSelectCity: (String) -> Unit,
    onToggleAdhanNotifications: (Boolean) -> Unit,
    onSelectMuezzin: (String, String) -> Unit,
    onToggleSalawat: (Boolean) -> Unit,
    onSelectSalawatInterval: (Int) -> Unit,
    onToggleSalawatVoice: (Boolean) -> Unit,
    onSelectSalawatPhrase: (Int) -> Unit,
    onOpenQiblaCompass: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val timingsState by prayerAdhanViewModel.timingsState.collectAsStateWithLifecycle()
    val countdown by prayerAdhanViewModel.countdown.collectAsStateWithLifecycle()
    val soundState by prayerAdhanViewModel.soundState.collectAsStateWithLifecycle()
    val gpsLocationLabel by prayerAdhanViewModel.gpsLocationLabel.collectAsStateWithLifecycle()
    val downloadingKeys by prayerAdhanViewModel.downloadingKeys.collectAsStateWithLifecycle()
    val downloadedKeys by prayerAdhanViewModel.downloadedKeys.collectAsStateWithLifecycle()
    val asrMadhab by prayerAdhanViewModel.asrMadhab.collectAsStateWithLifecycle()
    val customMethodId by prayerAdhanViewModel.customMethodId.collectAsStateWithLifecycle()
    val isOfflineCalculated by prayerAdhanViewModel.isOfflineCalculated.collectAsStateWithLifecycle()
    val smartConfig by SmartRemindersStore.config.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        prayerAdhanViewModel.loadSavedCalculationPrefs(context)
        prayerAdhanViewModel.syncOfflineIndex(context)
        SmartRemindersStore.loadConfig(context)
    }

    DisposableEffect(Unit) {
        onDispose {
            prayerAdhanViewModel.stopAdhan()
        }
    }

    val selectedCity = remember(profile.prayerCityId) {
        PrayerTimesClient.cityById(profile.prayerCityId)
    }
    val selectedMuezzin = remember(profile.selectedMuezzinId) {
        PrayerTimesClient.muezzinById(profile.selectedMuezzinId)
    }
    val activeCityTitle = gpsLocationLabel ?: "${selectedCity.nameAr}، ${selectedCity.countryAr}"

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotifPermission by remember {
        mutableStateOf(SakinaNotificationHelper.hasNotificationPermission(context))
    }
    var canExactAlarm by remember {
        mutableStateOf(SakinaAlarmScheduler.canScheduleExactAlarms(context))
    }
    var ignoringBattery by remember {
        mutableStateOf(SakinaAlarmScheduler.isIgnoringBatteryOptimizations(context))
    }
    var canFullScreenIntent by remember {
        mutableStateOf(SakinaAlarmScheduler.canUseFullScreenIntent(context))
    }
    var bgTestStatus by remember { mutableStateOf<String?>(null) }
    var pendingActionAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = SakinaNotificationHelper.hasNotificationPermission(context)
                canExactAlarm = SakinaAlarmScheduler.canScheduleExactAlarms(context)
                ignoringBattery = SakinaAlarmScheduler.isIgnoringBatteryOptimizations(context)
                canFullScreenIntent = SakinaAlarmScheduler.canUseFullScreenIntent(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun fetchGpsTimingsNow() {
        scope.launch {
            isDetectingGps = true
            gpsStatusMessage = null
            val resolved = LocationQiblaHelper.fetchCurrentLocation(context)
            isDetectingGps = false
            if (resolved != null) {
                gpsStatusMessage = "تم تحديد بلدك وموقعك تلقائياً: ${resolved.labelAr}"
                prayerAdhanViewModel.loadTimingsForCoordinates(
                    latitude = resolved.latitude,
                    longitude = resolved.longitude,
                    labelAr = resolved.labelAr,
                    context = context,
                    adhanEnabled = profile.adhanNotificationsEnabled,
                    muezzinId = profile.selectedMuezzinId,
                    method = resolved.calculationMethod
                )
            } else {
                gpsStatusMessage = "تعذر قراءة الموقع من الـ GPS حالياً. تأكد من تفعيل الموقع أو اختر مدينتك من القائمة."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsTimingsNow()
        } else {
            gpsStatusMessage = "لم يتم منح إذن الموقع، يمكنك اختيار مدينتك يدوياً من القائمة."
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || SakinaNotificationHelper.hasNotificationPermission(context)
        if (hasNotifPermission) {
            SakinaNotificationHelper.ensureChannels(context)
            pendingActionAfterPermission?.invoke()
        }
        pendingActionAfterPermission = null
    }

    fun requestNotificationPermissionIfNeeded(onGranted: () -> Unit) {
        if (SakinaNotificationHelper.hasNotificationPermission(context)) {
            hasNotifPermission = true
            onGranted()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingActionAfterPermission = onGranted
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotifPermission = true
            onGranted()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "مواقيت الصلاة والأذان",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${gpsLocationLabel ?: selectedCity.nameAr} • ${selectedMuezzin.nameAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("prayer_adhan_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            prayerAdhanViewModel.reloadActiveLocation(
                                context = context,
                                adhanEnabled = profile.adhanNotificationsEnabled,
                                muezzinId = profile.selectedMuezzinId
                            )
                        },
                        modifier = Modifier.testTag("prayer_adhan_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "تحديث مواقيت الصلاة"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Runtime Device Notification Permission Banner (Android 13+)
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsOff,
                                    contentDescription = "إذن الإشعارات",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "تفعيل إشعارات الجهاز مطلوب للأذان والتذكير",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "اسمح لتطبيق سكينة بإرسال إشعارات النظام حتى يصلك الأذان وتنبيه «صلِّ على محمد ﷺ» في وقتها.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                            )
                            Button(
                                onClick = { requestNotificationPermissionIfNeeded {} },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("request_notifications_permission_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("السماح بالإشعارات على الجهاز")
                            }
                        }
                    }
                }
            }

            // 2. Hero Next Prayer Countdown Card
            item {
                val hijriText = (timingsState as? UiState.Success)?.data?.let {
                    PrayerAdhanViewModel.formatHijriAr(it)
                } ?: "مواقيت الصلاة المباشرة"

                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_prayer_hero_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = "المدينة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$activeCityTitle • $hijriText",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }

                            if (isOfflineCalculated) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusOnTimeGreen.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "محسوب فلكياً أوفلاين • يعمل بدون إنترنت",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusOnTimeGreen,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "الصلاة القادمة: ${countdown.nextPrayerNameAr}",
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                                ) {
                                    Text(
                                        text = "الأذان ${countdown.nextPrayerTimeFormatted}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = "الوقت المتبقي",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "متبقي ${countdown.remainingText}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. GPS Auto-Detect & Qibla Compass Quick Actions + City Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (LocationQiblaHelper.hasLocationPermission(context)) {
                                    fetchGpsTimingsNow()
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            enabled = !isDetectingGps,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("prayer_detect_gps_button")
                        ) {
                            if (isDetectingGps) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "تحديد الموقع تلقائياً",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("تحديد بلدي تلقائياً", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onOpenQiblaCompass,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("prayer_open_qibla_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = "بوصلة القبلة",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("بوصلة القبلة", maxLines = 1)
                        }
                    }

                    gpsStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "أو اختر مدينتك من القائمة:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PrayerTimesClient.cities, key = { it.id }) { city ->
                            val isSelected = gpsLocationLabel == null && city.id == selectedCity.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    gpsStatusMessage = null
                                    LocationQiblaHelper.clearSavedLocation(context)
                                    prayerAdhanViewModel.loadTimingsForCity(
                                        city = city,
                                        context = context,
                                        adhanEnabled = profile.adhanNotificationsEnabled,
                                        muezzinId = profile.selectedMuezzinId,
                                        forceRefresh = true
                                    )
                                    onSelectCity(city.id)
                                },
                                label = { Text("${city.nameAr} (${city.countryAr})") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("prayer_city_${city.id}")
                            )
                        }
                    }
                }
            }

            // 4. Today's 6 Prayer Times Grid
            item {
                when (val state = timingsState) {
                    is UiState.Loading -> {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        prayerAdhanViewModel.loadTimingsForCity(
                                            city = selectedCity,
                                            context = context,
                                            adhanEnabled = profile.adhanNotificationsEnabled,
                                            muezzinId = profile.selectedMuezzinId,
                                            forceRefresh = true
                                        )
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("prayer_timings_retry_button")
                                ) {
                                    Text("إعادة المحاولة")
                                }
                            }
                        }
                    }

                    is UiState.Success -> {
                        PrayerTimingsScheduleCard(
                            data = state.data,
                            nextPrayerNameAr = countdown.nextPrayerNameAr
                        )
                    }
                }
            }

            // 4.5 Jurisprudence (Asr Madhab) & Calculation Method Selector
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "إعدادات الحساب الفقهي",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "مذهب صلاة العصر وطريقة الحساب الفلكي",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsrMadhab.entries.forEach { madhab ->
                                FilterChip(
                                    selected = asrMadhab == madhab,
                                    onClick = {
                                        prayerAdhanViewModel.updateAsrMadhab(
                                            context = context,
                                            madhab = madhab,
                                            adhanEnabled = profile.adhanNotificationsEnabled,
                                            muezzinId = profile.selectedMuezzinId
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (madhab == AsrMadhab.SHAFI) "الجمهور (شافعي/مالكي/حنبلي)" else "المذهب الحنفي",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("asr_madhab_${madhab.schoolId}")
                                )
                            }
                        }
                        Text(
                            text = "طريقة الحساب (الفجر والعشاء):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item(key = "auto") {
                                FilterChip(
                                    selected = customMethodId == null,
                                    onClick = {
                                        prayerAdhanViewModel.updateCustomCalculationMethod(
                                            context = context,
                                            methodId = null,
                                            adhanEnabled = profile.adhanNotificationsEnabled,
                                            muezzinId = profile.selectedMuezzinId
                                        )
                                    },
                                    label = { Text("تلقائي حسب البلد", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("calc_method_auto")
                                )
                            }
                            items(OfflinePrayerCalculator.methods, key = { it.id }) { m ->
                                FilterChip(
                                    selected = customMethodId == m.id,
                                    onClick = {
                                        prayerAdhanViewModel.updateCustomCalculationMethod(
                                            context = context,
                                            methodId = m.id,
                                            adhanEnabled = profile.adhanNotificationsEnabled,
                                            muezzinId = profile.selectedMuezzinId
                                        )
                                    },
                                    label = { Text(m.nameAr, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("calc_method_${m.id}")
                                )
                            }
                        }
                    }
                }
            }

            // 5. Adhan Device Alerts & Muezzin Voice Picker
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mosque,
                                    contentDescription = "الأذان",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "تفعيل تنبيهات الأذان مع الجهاز",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "إشعار فوري وتشغيل صوت المؤذن المختار عند كل صلاة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = profile.adhanNotificationsEnabled,
                                onCheckedChange = { wantEnabled ->
                                    if (wantEnabled) {
                                        requestNotificationPermissionIfNeeded {
                                            onToggleAdhanNotifications(true)
                                        }
                                    } else {
                                        onToggleAdhanNotifications(false)
                                    }
                                },
                                modifier = Modifier.testTag("adhan_notifications_switch")
                            )
                        }

                        HorizontalDivider()

                        Text(
                            text = "اختر صوت المؤذن للأذان:",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        PrayerTimesClient.muezzins.forEach { muezzin ->
                            val adhanOfflineKey = OfflineAudioCache.adhanKey(muezzin.id)
                            val isBundledOrCached = muezzin.id == "alafasy" || adhanOfflineKey in downloadedKeys
                            MuezzinChoiceRow(
                                muezzin = muezzin,
                                isSelected = muezzin.id == selectedMuezzin.id,
                                isPlaying = soundState.playingMuezzinId == muezzin.id && !soundState.isLoadingAdhan,
                                isLoading = soundState.playingMuezzinId == muezzin.id && soundState.isLoadingAdhan,
                                isDownloadingOffline = adhanOfflineKey in downloadingKeys,
                                isDownloadedOffline = isBundledOrCached,
                                onSelect = { onSelectMuezzin(muezzin.id, muezzin.nameAr) },
                                onPreviewToggle = {
                                    prayerAdhanViewModel.previewMuezzin(context, muezzin)
                                },
                                onDownloadOffline = {
                                    prayerAdhanViewModel.downloadMuezzinOffline(context, muezzin)
                                }
                            )
                        }

                        soundState.statusMessage?.let { statusMsg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = statusMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    requestNotificationPermissionIfNeeded {
                                        prayerAdhanViewModel.testAdhanNow(context, selectedMuezzin.id)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_adhan_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("جرّب الأذان + الإشعار")
                            }

                            if (soundState.playingMuezzinId != null) {
                                OutlinedButton(
                                    onClick = { prayerAdhanViewModel.stopAdhan() },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("stop_adhan_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "إيقاف الأذان",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("إيقاف")
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                    Toast.makeText(
                                        context,
                                        "ميزة التصدير إلى ملفات الهاتف تتطلب أندرويد 10 أو أحدث؛ تم حفظ الصوت داخل التطبيق للعمل أوفلاين.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    prayerAdhanViewModel.downloadMuezzinOffline(context, selectedMuezzin)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "جاري حفظ أذان ${selectedMuezzin.nameAr} في Downloads/Sakina...",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    prayerAdhanViewModel.exportMuezzinToDeviceDownloads(context, selectedMuezzin) { ok ->
                                        val msg = if (ok) {
                                            "تم حفظ الأذان في مجلد Downloads/Sakina بنجاح!"
                                        } else {
                                            "تعذر تصدير الأذان حالياً. تأكد من اتصالك بالإنترنت."
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_adhan_downloads_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "حفظ الأذان في ملفات الهاتف",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ أذان ${selectedMuezzin.nameAr} في ملفات الهاتف")
                        }
                    }
                }
            }

            // 5.5 Background Adhan Reliability Center (Prayer Now style)
            item {
                val muezzinOfflineKey = OfflineAudioCache.adhanKey(selectedMuezzin.id)
                val isMuezzinCached = selectedMuezzin.id == "alafasy" || muezzinOfflineKey in downloadedKeys
                val isMuezzinDownloading = muezzinOfflineKey in downloadingKeys
                val isAndroid14Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                val checks = buildList {
                    add(hasNotifPermission)
                    add(canExactAlarm)
                    add(ignoringBattery)
                    add(isMuezzinCached)
                    if (isAndroid14Plus) add(canFullScreenIntent)
                }
                val readyChecks = checks.count { it }
                val totalChecks = checks.size

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (readyChecks >= totalChecks - 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adhan_reliability_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "ضمان عمل الأذان في الخلفية",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "مركز ضمان عمل الأذان في الخلفية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "جاهزية الجهاز: $readyChecks / $totalChecks — يعمل حتى لو التطبيق مغلق أو الشاشة مقفولة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        ReliabilityCheckRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "إشعارات النظام",
                            subtitle = if (hasNotifPermission) "مفعّلة وجاهزة لإطلاق الأذان" else "اضغط للسماح بالإشعارات",
                            isReady = hasNotifPermission,
                            actionLabel = "تفعيل",
                            testTag = "reliability_notif_btn",
                            onAction = { requestNotificationPermissionIfNeeded {} }
                        )

                        ReliabilityCheckRow(
                            icon = Icons.Rounded.Alarm,
                            title = "المنبّه الدقيق (Exact Alarm)",
                            subtitle = if (canExactAlarm) "يؤذن في نفس الثانية بدقة حتى مع وضع السكون" else "فعّل إذن المنبّه الدقيق لتجنب تأخر الأذان",
                            isReady = canExactAlarm,
                            actionLabel = "ضبط",
                            testTag = "reliability_exact_alarm_btn",
                            onAction = { SakinaAlarmScheduler.openExactAlarmSettings(context) }
                        )

                        ReliabilityCheckRow(
                            icon = Icons.Rounded.BatteryChargingFull,
                            title = "استثناء توفير البطارية",
                            subtitle = if (ignoringBattery) "النظام لن يوقف خدمة الأذان في الخلفية" else "مهم جداً لهواتف سامسونج وشاومي وأوبو",
                            isReady = ignoringBattery,
                            actionLabel = "استثناء",
                            testTag = "reliability_battery_btn",
                            onAction = { SakinaAlarmScheduler.requestIgnoreBatteryOptimizations(context) }
                        )

                        ReliabilityCheckRow(
                            icon = if (isMuezzinCached) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                            title = "صوت ${selectedMuezzin.nameAr} بدون إنترنت",
                            subtitle = when {
                                isMuezzinCached -> "محفوظ محلياً — يؤذن فوراً حتى بدون شبكة"
                                isMuezzinDownloading -> "جاري تحميل صوت المؤذن الآن..."
                                else -> "يُنصح بحفظه ليؤذن حتى لو انقطع الإنترنت"
                            },
                            isReady = isMuezzinCached,
                            actionLabel = if (isMuezzinDownloading) "تحميل..." else "حفظ",
                            testTag = "reliability_cache_adhan_btn",
                            onAction = {
                                if (!isMuezzinDownloading && !isMuezzinCached) {
                                    prayerAdhanViewModel.downloadMuezzinOffline(context, selectedMuezzin)
                                }
                            }
                        )

                        if (isAndroid14Plus) {
                            ReliabilityCheckRow(
                                icon = Icons.Rounded.OpenInFull,
                                title = "الظهور على شاشة القفل (أندرويد 14+)",
                                subtitle = if (canFullScreenIntent) "مسموح — تظهر شاشة الأذان حتى مع قفل الهاتف" else "اسمح بالظهور الكامل لتعرض شاشة الأذان فوق القفل",
                                isReady = canFullScreenIntent,
                                actionLabel = "ضبط",
                                testTag = "reliability_fullscreen_btn",
                                onAction = { SakinaAlarmScheduler.openFullScreenIntentSettings(context) }
                            )
                        }

                        Button(
                            onClick = {
                                requestNotificationPermissionIfNeeded {
                                    SakinaAlarmScheduler.scheduleTestBackgroundAdhanIn10Seconds(
                                        context = context,
                                        muezzinId = selectedMuezzin.id
                                    )
                                    bgTestStatus = "تمت جدولة التجربة! أغلق التطبيق أو اقفل الشاشة الآن، وسيؤذن خلال 10 ثوانٍ."
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_background_adhan_10s_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("اختبار الأذان في الخلفية بعد 10 ثوانٍ")
                        }

                        if (!bgTestStatus.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = bgTestStatus.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 6. Salawat Reminder ("صلِّ على محمد ﷺ") Interval & Real Qari Audio Card
            item {
                val activeInterval = profile.salawatIntervalMinutes.toInt()
                val activeReciterIdx = profile.salawatPhraseIndex.toInt()
                    .coerceIn(0, PrayerTimesClient.salawatReciters.lastIndex)

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "الصلاة على النبي",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "تنبيه «صلِّ على محمد ﷺ» (صوت بشري حقيقي)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "تذكير بصوت بشري حقيقي للذكر أو تلاوة الآية — مدمج أوفلاين بدون صوت آلي",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = profile.salawatEnabled,
                                onCheckedChange = { wantEnabled ->
                                    if (wantEnabled) {
                                        requestNotificationPermissionIfNeeded {
                                            onToggleSalawat(true)
                                        }
                                    } else {
                                        onToggleSalawat(false)
                                    }
                                },
                                modifier = Modifier.testTag("salawat_enabled_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = "تشغيل التلاوة الصوتية",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "تشغيل صوت بشري حقيقي عند التنبيه (بدون صوت آلي)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = profile.salawatVoiceEnabled,
                                onCheckedChange = onToggleSalawatVoice,
                                modifier = Modifier.testTag("salawat_voice_switch")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "﴿إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا﴾",
                                    fontFamily = AmiriFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "(سورة الأحزاب • الآية ٥٦)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "التذكير كل قد إيه؟ (حالياً كل $activeInterval دقيقة):",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SalawatIntervalPresets, key = { it.first }) { (minutes, label) ->
                                FilterChip(
                                    selected = activeInterval == minutes,
                                    onClick = { onSelectSalawatInterval(minutes) },
                                    label = { Text(label) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("salawat_interval_$minutes")
                                )
                            }
                        }

                        Text(
                            text = "اختر صوت القارئ الحقيقي للتنبيه:",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrayerTimesClient.salawatReciters.forEachIndexed { idx, reciter ->
                                val selected = idx == activeReciterIdx
                                val isPlayingThis = soundState.playingSalawatIndex == idx && !soundState.isLoadingSalawat
                                val isLoadingThis = soundState.playingSalawatIndex == idx && soundState.isLoadingSalawat
                                val salawatOfflineKey = OfflineAudioCache.salawatKey(reciter.id)
                                val isSalawatBundled = reciter.bundledRawResId != null
                                val isSalawatCached = isSalawatBundled || salawatOfflineKey in downloadedKeys
                                val isSalawatDownloading = salawatOfflineKey in downloadingKeys
                                Surface(
                                    onClick = { onSelectSalawatPhrase(idx) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("salawat_phrase_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.VolumeUp,
                                                contentDescription = if (selected) "القارئ المختار" else "صوت القارئ",
                                                tint = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = reciter.reciterNameAr,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = when {
                                                    isSalawatBundled -> "${reciter.subtitleAr} • مدمج أوفلاين ✓"
                                                    isSalawatCached -> "${reciter.subtitleAr} • محفوظ بدون إنترنت ✓"
                                                    else -> reciter.subtitleAr
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (!isSalawatDownloading && !isSalawatCached) {
                                                    prayerAdhanViewModel.downloadSalawatOffline(context, reciter) { ok ->
                                                        Toast.makeText(
                                                            context,
                                                            if (ok) "تم حفظ صوت التذكير ليعمل بدون إنترنت!" else "تعذر تحميل الصوت حالياً.",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            },
                                            modifier = Modifier.testTag("salawat_download_$idx")
                                        ) {
                                            when {
                                                isSalawatDownloading -> CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )

                                                isSalawatCached -> Icon(
                                                    imageVector = Icons.Rounded.DownloadDone,
                                                    contentDescription = "محفوظ بدون إنترنت",
                                                    tint = StatusOnTimeGreen
                                                )

                                                else -> Icon(
                                                    imageVector = Icons.Rounded.Download,
                                                    contentDescription = "حفظ صوت التذكير بدون إنترنت",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { prayerAdhanViewModel.previewSalawatReciter(context, idx) },
                                            modifier = Modifier.testTag("salawat_preview_$idx")
                                        ) {
                                            when {
                                                isLoadingThis -> CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(20.dp)
                                                )

                                                isPlayingThis -> Icon(
                                                    imageVector = Icons.Rounded.Stop,
                                                    contentDescription = "إيقاف التلاوة",
                                                    tint = MaterialTheme.colorScheme.error
                                                )

                                                else -> Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "استماع بصوت ${reciter.reciterNameAr}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val activeSalawat = PrayerTimesClient.salawatByIndex(activeReciterIdx)
                        val isActiveSalawatCached = activeSalawat.bundledRawResId != null ||
                            OfflineAudioCache.salawatKey(activeSalawat.id) in downloadedKeys
                        val isActiveSalawatDownloading = OfflineAudioCache.salawatKey(activeSalawat.id) in downloadingKeys
                        if (!isActiveSalawatCached) {
                            OutlinedButton(
                                onClick = {
                                    if (!isActiveSalawatDownloading) {
                                        prayerAdhanViewModel.downloadSalawatOffline(context, activeSalawat) { ok ->
                                            Toast.makeText(
                                                context,
                                                if (ok) "تم حفظ تلاوة الصلاة على النبي ﷺ ليعمل بدون إنترنت!" else "تعذر تحميل الصوت حالياً.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                enabled = !isActiveSalawatDownloading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("salawat_cache_selected_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "حفظ صوت التذكير بدون إنترنت",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isActiveSalawatDownloading) "جاري الحفظ أوفلاين..." else "حفظ صوت التذكير بدون إنترنت"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    requestNotificationPermissionIfNeeded {
                                        prayerAdhanViewModel.testSalawatVoiceAndNotification(
                                            context = context,
                                            voiceEnabled = profile.salawatVoiceEnabled,
                                            phraseIndex = activeReciterIdx
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("test_salawat_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (profile.salawatVoiceEnabled) {
                                        "جرّب التلاوة الحقيقية + الإشعار"
                                    } else {
                                        "جرّب إشعار التذكير الآن"
                                    }
                                )
                            }

                            if (soundState.playingSalawatIndex != null) {
                                OutlinedButton(
                                    onClick = { prayerAdhanViewModel.stopAdhan() },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("stop_salawat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "إيقاف الصوت",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("إيقاف")
                                }
                            }
                        }
                    }
                }
            }

            // 7. Smart Sunnah & Pre-Prayer Reminders + Auto-Restore After Reboot
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = "التنبيهات الذكية",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "التنبيهات الذكية وسنن اليوم والجمعة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تُعاد جدولتها تلقائياً حتى بعد إعادة تشغيل الهاتف",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider()

                        SmartReminderToggleRow(
                            title = "تذكير قبل الصلاة بـ 10 دقائق",
                            subtitle = "لتستعد بالوضوء والسكينة قبل الأذان",
                            checked = smartConfig.prePrayerEnabled,
                            tag = "smart_pre_prayer_switch",
                            onCheckedChange = { enabled ->
                                requestNotificationPermissionIfNeeded {
                                    SmartRemindersStore.updateConfig(context) { it.copy(prePrayerEnabled = enabled) }
                                }
                            }
                        )
                        SmartReminderToggleRow(
                            title = "تذكير أذكار الصباح (بعد الفجر بـ 20 د)",
                            subtitle = "يتكيّف تلقائياً مع وقت الفجر في مدينتك",
                            checked = smartConfig.morningAdhkarEnabled,
                            tag = "smart_morning_adhkar_switch",
                            onCheckedChange = { enabled ->
                                requestNotificationPermissionIfNeeded {
                                    SmartRemindersStore.updateConfig(context) { it.copy(morningAdhkarEnabled = enabled) }
                                }
                            }
                        )
                        SmartReminderToggleRow(
                            title = "تذكير أذكار المساء (بعد العصر بـ 30 د)",
                            subtitle = "يتكيّف تلقائياً مع وقت العصر قبل غروب الشمس",
                            checked = smartConfig.eveningAdhkarEnabled,
                            tag = "smart_evening_adhkar_switch",
                            onCheckedChange = { enabled ->
                                requestNotificationPermissionIfNeeded {
                                    SmartRemindersStore.updateConfig(context) { it.copy(eveningAdhkarEnabled = enabled) }
                                }
                            }
                        )
                        SmartReminderToggleRow(
                            title = "سنن يوم الجمعة (الكهف + ساعة الإجابة)",
                            subtitle = "تذكير بسورة الكهف صباحاً وآخر ساعة قبل المغرب",
                            checked = smartConfig.fridaySunnahEnabled,
                            tag = "smart_friday_sunnah_switch",
                            onCheckedChange = { enabled ->
                                requestNotificationPermissionIfNeeded {
                                    SmartRemindersStore.updateConfig(context) { it.copy(fridaySunnahEnabled = enabled) }
                                }
                            }
                        )

                        OutlinedButton(
                            onClick = {
                                requestNotificationPermissionIfNeeded {
                                    SakinaAlarmScheduler.triggerTestSunnahNow(context)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_smart_sunnah_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جرّب إشعار التنبيهات الذكية الآن")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun PrayerTimingsScheduleCard(
    data: AlAdhanData,
    nextPrayerNameAr: String
) {
    val t = data.timings
    val rows = remember(t) {
        listOf(
            "الفجر" to PrayerAdhanViewModel.formatTo12HourAr(t.fajr),
            "الشروق" to PrayerAdhanViewModel.formatTo12HourAr(t.sunrise),
            "الظهر" to PrayerAdhanViewModel.formatTo12HourAr(t.dhuhr),
            "العصر" to PrayerAdhanViewModel.formatTo12HourAr(t.asr),
            "المغرب" to PrayerAdhanViewModel.formatTo12HourAr(t.maghrib),
            "العشاء" to PrayerAdhanViewModel.formatTo12HourAr(t.isha)
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "مواقيت الصلاة اليوم",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            rows.forEach { (name, formattedTime) ->
                val isNext = name == nextPrayerNameAr
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isNext) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = if (isNext) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isNext) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            if (isNext) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "(القادمة)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun MuezzinChoiceRow(
    muezzin: MuezzinOption,
    isSelected: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    isDownloadingOffline: Boolean,
    isDownloadedOffline: Boolean,
    onSelect: () -> Unit,
    onPreviewToggle: () -> Unit,
    onDownloadOffline: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("muezzin_select_${muezzin.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.VolumeUp,
                    contentDescription = if (isSelected) "المؤذن المختار" else "صوت المؤذن",
                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = muezzin.nameAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isDownloadedOffline) "${muezzin.styleAr} • متاح بدون إنترنت" else muezzin.styleAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDownloadOffline,
                enabled = !isDownloadingOffline && !isDownloadedOffline,
                modifier = Modifier.testTag("muezzin_download_${muezzin.id}")
            ) {
                when {
                    isDownloadingOffline -> CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )

                    isDownloadedOffline -> Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "محمّل للاستماع دون إنترنت",
                        tint = MaterialTheme.colorScheme.primary
                    )

                    else -> Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "تحميل صوت ${muezzin.nameAr} بدون إنترنت",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onPreviewToggle,
                modifier = Modifier.testTag("muezzin_preview_${muezzin.id}")
            ) {
                when {
                    isLoading -> CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )

                    isPlaying -> Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "إيقاف المعاينة",
                        tint = MaterialTheme.colorScheme.error
                    )

                    else -> Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "استماع لصوت ${muezzin.nameAr}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ReliabilityCheckRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isReady: Boolean,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = if (isReady) "جاهز" else "يحتاج تفعيل",
            tint = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!isReady) {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

