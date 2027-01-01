package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.AdhkarAudioPlayer
import com.example.data.audio.OfflineAudioCache
import com.example.data.content.RamadanHub
import com.example.data.content.RamadanPrefsStore
import com.example.data.remote.AlAdhanTimings
import com.example.notifications.SmartRemindersStore
import com.example.ui.components.RamadanAndEidCountdownRow
import com.example.ui.components.RamadanZinaGarlandBanner
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.StatusOnTimeGreen
import com.example.viewmodel.PrayerAdhanViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanScreen(
    timings: AlAdhanTimings?,
    cityNameAr: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var completedChecklist by remember { mutableStateOf(RamadanPrefsStore.loadCompletedChecklist(context)) }
    var completedJuz by remember { mutableStateOf(RamadanPrefsStore.loadCompletedJuz(context)) }
    var hijriOffsetDays by remember { mutableIntStateOf(RamadanPrefsStore.loadHijriOffset(context)) }
    val smartConfig by SmartRemindersStore.config.collectAsStateWithLifecycle()
    val audioState by AdhkarAudioPlayer.state.collectAsStateWithLifecycle()
    val downloadedKeys by OfflineAudioCache.downloadedKeys.collectAsStateWithLifecycle()
    val downloadingKeys by OfflineAudioCache.downloadingKeys.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        SmartRemindersStore.loadConfig(context)
        OfflineAudioCache.refreshIndex(context)
    }

    DisposableEffect(Unit) {
        onDispose { AdhkarAudioPlayer.stop() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("رمضانيات والعيد", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "استعداد روحي • ختمة 30 جزءاً • أدعية مأثورة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ramadan_screen_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "العودة")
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
            item {
                RamadanZinaGarlandBanner(titleText = "اللهم بلّغنا رمضان وأعنّا على الصيام والقيام")
            }

            item {
                RamadanAndEidCountdownRow(
                    onOpenRamadanHub = {},
                    hijriOffsetOverride = hijriOffsetDays
                )
            }

            // Hijri Date Offset Selector (-2 / -1 / 0 / +1 / +2 days) for moon sighting accuracy
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "تعديل التاريخ الهجري",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "تعديل التاريخ الهجري حسب رؤية الهلال ببلدك",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(-2, -1, 0, 1, 2).forEach { offset ->
                                val label = if (offset > 0) "+$offset" else "$offset"
                                FilterChip(
                                    selected = hijriOffsetDays == offset,
                                    onClick = {
                                        hijriOffsetDays = offset
                                        RamadanPrefsStore.saveHijriOffset(context, offset)
                                    },
                                    label = {
                                        Text(
                                            text = if (offset == 0) "0 (تلقائي)" else "$label يوم",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("hijri_offset_$offset")
                                )
                            }
                        }
                        Text(
                            text = "يعتمد التطبيق تقويم أم القرى؛ وتثبت بداية الشهر الشرعية برؤية الهلال في بلدك.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Ramadan Automatic Reminders (Suhoor & Pre-Iftar Dua)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "تنبيهات رمضان",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "تنبيهات رمضان التلقائية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تنبيه السحور", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "إشعار يومي قبل أذان الفجر بـ 30 دقيقة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = smartConfig.ramadanSuhoorEnabled,
                                onCheckedChange = { enabled ->
                                    SmartRemindersStore.updateConfig(context) {
                                        it.copy(ramadanSuhoorEnabled = enabled)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (enabled) "تم تفعيل تنبيه السحور (قبل الفجر بـ 30 د)" else "تم إيقاف تنبيه السحور",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.testTag("ramadan_suhoor_alarm_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تنبيه دعاء قبل الإفطار", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "إشعار يومي قبل أذان المغرب بـ 10 دقائق",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = smartConfig.ramadanIftarEnabled,
                                onCheckedChange = { enabled ->
                                    SmartRemindersStore.updateConfig(context) {
                                        it.copy(ramadanIftarEnabled = enabled)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (enabled) "تم تفعيل تنبيه دعاء قبل الإفطار (قبل المغرب بـ 10 د)" else "تم إيقاف تنبيه الإفطار",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.testTag("ramadan_iftar_alarm_switch")
                            )
                        }
                    }
                }
            }

            // Imsak & Iftar Card (synced with real AlAdhan timings)
            item {
                val imsakText = timings?.let { RamadanHub.formatImsakTime(it.fajr) } ?: "--:--"
                val fajrText = timings?.let { PrayerAdhanViewModel.formatTo12HourAr(it.fajr) } ?: "--:--"
                val iftarText = timings?.let { PrayerAdhanViewModel.formatTo12HourAr(it.maghrib) } ?: "--:--"

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DinnerDining,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "مواقيت الإمساك والإفطار ($cityNameAr)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("الإمساك (احتياط)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(imsakText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("الإمساك الشرعي بأذان الفجر $fajrText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("الإفطار (المغرب)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(iftarText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    Text("تقبّل الله صيامك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Daily Ramadan Checklist
            item {
                val doneCount = completedChecklist.size
                val totalCount = RamadanHub.dailyChecklistItems.size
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مهامي اليومية في رمضان",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$doneCount / $totalCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (totalCount == 0) 0f else doneCount.toFloat() / totalCount },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        RamadanHub.dailyChecklistItems.forEach { task ->
                            val isDone = task.id in completedChecklist
                            Surface(
                                onClick = {
                                    completedChecklist = RamadanPrefsStore.toggleChecklistItem(context, task.id)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDone) StatusOnTimeGreen.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ramadan_task_${task.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (isDone) "مكتمل" else "غير مكتمل",
                                        tint = if (isDone) StatusOnTimeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isDone) StatusOnTimeGreen else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = task.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 30-Juz Ramadan Khatm Tracker
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "ختمة الـ 30 جزءاً",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${completedJuz.size} / 30 جزء",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completedJuz.size / 30f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        // 6 rows x 5 buttons
                        for (row in 0 until 6) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (col in 1..5) {
                                    val juz = row * 5 + col
                                    val done = juz in completedJuz
                                    Surface(
                                        onClick = { completedJuz = RamadanPrefsStore.toggleJuz(context, juz) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (done) StatusOnTimeGreen else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("ramadan_juz_$juz")
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$juz",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (done) "✓" else "جزء",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Authentic Ramadan Duas
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "أدعية رمضان المأثورة",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(RamadanHub.authenticRamadanDuas, key = { it.id }) { dua ->
                val audioId = "ramadan_${dua.id}"
                val audioKey = OfflineAudioCache.adhkarKey(audioId)
                val isPlayingThis = audioState.playingId == audioId && !audioState.isLoading
                val isLoadingThis = audioState.playingId == audioId && audioState.isLoading
                val isCached = audioKey in downloadedKeys
                val isDownloading = audioKey in downloadingKeys

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isPlayingThis) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dua.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                if (dua.audioUrl != null) {
                                    IconButton(
                                        onClick = {
                                            AdhkarAudioPlayer.togglePlay(
                                                context = context,
                                                id = audioId,
                                                title = dua.title,
                                                audioUrl = dua.audioUrl,
                                                reciterAr = "الشيخ حمد الدريهم — حصن المسلم"
                                            )
                                        },
                                        modifier = Modifier.testTag("ramadan_dua_play_${dua.id}")
                                    ) {
                                        when {
                                            isLoadingThis -> CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            isPlayingThis -> Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = "إيقاف الدعاء",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            else -> Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "استماع بصوت حقيقي",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (!isDownloading && !isCached) {
                                                scope.launch {
                                                    val ok = OfflineAudioCache.downloadAdhkarAudio(context, audioId, dua.audioUrl)
                                                    Toast.makeText(
                                                        context,
                                                        if (ok) "تم حفظ صوت الدعاء أوفلاين" else "تعذر التحميل حالياً",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("ramadan_dua_download_${dua.id}")
                                    ) {
                                        when {
                                            isDownloading -> CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            isCached -> Icon(
                                                imageVector = Icons.Rounded.DownloadDone,
                                                contentDescription = "محفوظ أوفلاين",
                                                tint = StatusOnTimeGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            else -> Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = "حفظ أوفلاين",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString("${dua.title}\n${dua.text} (${dua.source})"))
                                        Toast.makeText(context, "تم نسخ الدعاء", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الدعاء", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${dua.title}\n${dua.text}\n(${dua.source})\n— تطبيق سكينة")
                                        }
                                        context.startActivity(Intent.createChooser(intent, "مشاركة الدعاء"))
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة الدعاء", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Text(
                            text = dua.text,
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            textAlign = TextAlign.Start
                        )
                        Text(
                            text = dua.source,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
