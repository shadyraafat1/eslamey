package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.audio.AudioPlayerState
import com.example.data.audio.OfflineAudioCache
import com.example.data.audio.QuranBookmark
import com.example.data.model.ReciterOption
import com.example.data.model.SurahDetail
import com.example.data.model.SurahSummary
import com.example.data.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.StatusOnTimeGreen
import com.example.viewmodel.KhatmProjection
import com.example.viewmodel.QuranViewModel
import com.example.viewmodel.UiState

private val dailyMinutePresets = listOf(5, 10, 15, 30, 60)

@Composable
fun QuranScreen(
    profile: UserProfile,
    quranViewModel: QuranViewModel,
    onUpdateDailyMinutes: (Int) -> Unit,
    onLogDailyWird: (Int) -> Unit,
    onSurahOpened: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val surahsState by quranViewModel.surahsState.collectAsStateWithLifecycle()
    val selectedSurahState by quranViewModel.selectedSurahState.collectAsStateWithLifecycle()
    val audioState by quranViewModel.audioState.collectAsStateWithLifecycle()
    val reciters by quranViewModel.reciters.collectAsStateWithLifecycle()
    val searchQuery by quranViewModel.searchQuery.collectAsStateWithLifecycle()
    val tafsirByAyah by quranViewModel.tafsirByAyah.collectAsStateWithLifecycle()
    val isLoadingTafsir by quranViewModel.isLoadingTafsir.collectAsStateWithLifecycle()
    val tafsirError by quranViewModel.tafsirError.collectAsStateWithLifecycle()
    val downloadingKeys by quranViewModel.downloadingKeys.collectAsStateWithLifecycle()
    val downloadProgress by quranViewModel.downloadProgress.collectAsStateWithLifecycle()
    val downloadedKeys by quranViewModel.downloadedKeys.collectAsStateWithLifecycle()
    val offlineBytesTotal by quranViewModel.offlineBytesTotal.collectAsStateWithLifecycle()
    val cachedTextSurahs by quranViewModel.cachedTextSurahs.collectAsStateWithLifecycle()
    val bookmark by quranViewModel.bookmark.collectAsStateWithLifecycle()
    var showOfflineOnly by remember { mutableStateOf(false) }
    var showReciterAvailableOnly by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        quranViewModel.syncOfflineIndex(context)
    }

    val projection = remember(profile.quranMinutesPerDay, profile.quranPagesCompleted) {
        quranViewModel.calculateKhatmProjection(
            minutesPerDay = profile.quranMinutesPerDay.toInt(),
            pagesCompleted = profile.quranPagesCompleted.toInt()
        )
    }

    if (selectedSurahState != null) {
        BackHandler { quranViewModel.closeSurahReader() }
    }

    val currentAudioKey = OfflineAudioCache.surahKey(
        audioState.selectedReciter.id,
        audioState.currentSurahNumber
    )

    Column(modifier = modifier.fillMaxSize()) {
        // Real Sticky Background Audio Player Bar (Screen-off MediaPlayback Service + Offline Download)
        QuranAudioPlayerCard(
            audioState = audioState,
            reciters = reciters,
            isCurrentDownloaded = currentAudioKey in downloadedKeys,
            isCurrentDownloading = currentAudioKey in downloadingKeys,
            currentDownloadPct = downloadProgress[currentAudioKey] ?: 0,
            onSelectReciter = { quranViewModel.selectReciter(context, it) },
            onTogglePlayPause = { quranViewModel.togglePlayPause(context) },
            onSeekTo = { quranViewModel.seekTo(context, it) },
            onNextSurah = { quranViewModel.playNextSurah(context) },
            onPrevSurah = { quranViewModel.playPreviousSurah(context) },
            onStopService = { quranViewModel.stopBackgroundPlayback(context) },
            onSetSleepTimer = { mins -> quranViewModel.setSleepTimer(context, mins) },
            onDownloadCurrent = {
                quranViewModel.downloadSurahOffline(context, audioState.currentSurahNumber) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "تم تحميل ${audioState.currentSurahName} للاستماع بدون إنترنت"
                        else "تعذر التحميل، تحقق من اتصال الإنترنت",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onExportCurrentToDownloads = {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    Toast.makeText(
                        context,
                        "الحفظ في مجلد ملفات الهاتف يتطلب أندرويد 10 أو أحدث؛ تم حفظ التلاوة داخل التطبيق أوفلاين.",
                        Toast.LENGTH_LONG
                    ).show()
                    quranViewModel.downloadSurahOffline(context, audioState.currentSurahNumber)
                } else {
                    quranViewModel.exportSurahToDeviceDownloads(
                        context = context,
                        surahNumber = audioState.currentSurahNumber,
                        surahName = audioState.currentSurahName
                    ) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "تم حفظ التلاوة في مجلد Downloads/Sakina على هاتفك"
                            else "تعذر حفظ الملف على الجهاز",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )

        val openSurahState = selectedSurahState
        if (openSurahState != null) {
            SurahReaderView(
                state = openSurahState,
                tafsirByAyah = tafsirByAyah,
                isLoadingTafsir = isLoadingTafsir,
                tafsirError = tafsirError,
                bookmark = bookmark,
                reciterId = audioState.selectedReciter.id,
                downloadingKeys = downloadingKeys,
                downloadedKeys = downloadedKeys,
                cachedTextSurahs = cachedTextSurahs,
                onBack = { quranViewModel.closeSurahReader() },
                onPlayAudio = { surah -> quranViewModel.playSurah(context, surah.number, surah.name) },
                onRequestTafsir = { surahNum -> quranViewModel.ensureTafsirLoaded(surahNum, context) },
                onBookmarkAyah = { surah, ayahNum, page ->
                    quranViewModel.saveBookmark(context, surah.number, surah.name, ayahNum, page)
                },
                onDownloadSurah = { surahNum -> quranViewModel.downloadSurahOffline(context, surahNum) },
                onRetry = { quranViewModel.openSurah(quranViewModel.lastOpenedSurahNumber.value, context) },
                onMarkPagesRead = { onLogDailyWird(projection.pagesPerDay) }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Saved Reading Bookmark Resume Card
                bookmark?.let { bm ->
                    item {
                        Card(
                            onClick = {
                                onSurahOpened(bm.surahNumber)
                                quranViewModel.openSurah(bm.surahNumber, context)
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_resume_bookmark_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = "العلامة المرجعية",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "متابعة القراءة من علامتك المحفوظة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = "${bm.surahName} • الآية ${bm.ayahNumberInSurah} (ص ${bm.page})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = "افتح",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Time-Based Quran Khatm Planner
                item {
                    KhatmPlannerCard(
                        profile = profile,
                        projection = projection,
                        onUpdateMinutes = onUpdateDailyMinutes,
                        onLogWird = { onLogDailyWird(projection.pagesPerDay) }
                    )
                }

                // Search 114 Surahs + Offline Downloads Filter
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { quranViewModel.updateSearchQuery(it) },
                            label = { Text("ابحث في السور الـ 114...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = "بحث")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_search_input")
                        )

                        val downloadedForReciterCount = downloadedKeys.count {
                            it.startsWith("quran_${audioState.selectedReciter.id}_")
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                FilterChip(
                                    selected = !showOfflineOnly && !showReciterAvailableOnly,
                                    onClick = {
                                        showOfflineOnly = false
                                        showReciterAvailableOnly = false
                                    },
                                    label = { Text("كل السور (114)") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                            audioState.selectedReciter.availableSurahs?.let { availSet ->
                                item {
                                    FilterChip(
                                        selected = showReciterAvailableOnly,
                                        onClick = {
                                            showReciterAvailableOnly = !showReciterAvailableOnly
                                            if (showReciterAvailableOnly) showOfflineOnly = false
                                        },
                                        label = { Text("المتاحة بصوت القارئ (${availSet.size})") },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("quran_reciter_available_chip")
                                    )
                                }
                            }
                            item {
                                FilterChip(
                                    selected = showOfflineOnly,
                                    onClick = {
                                        showOfflineOnly = !showOfflineOnly
                                        if (showOfflineOnly) showReciterAvailableOnly = false
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.OfflinePin,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("المحفوظة أوفلاين ($downloadedForReciterCount)") },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("quran_offline_filter_chip")
                                )
                            }
                            if (offlineBytesTotal > 0L) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = "المحفوظ: ${OfflineAudioCache.formatBytesLabelAr(offlineBytesTotal)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (val state = surahsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(Modifier.height(10.dp))
                                    Text("جاري جلب قائمة السور من AlQuran Cloud...")
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            OfflineFriendlyCard(
                                message = state.message,
                                onRetry = { quranViewModel.loadSurahs() }
                            )
                        }
                    }

                    is UiState.Success -> {
                        val filtered = state.data.filter { surah ->
                            val matchesSearch = searchQuery.isBlank() ||
                                surah.name.contains(searchQuery, ignoreCase = true) ||
                                surah.englishName.contains(searchQuery, ignoreCase = true) ||
                                surah.number.toString() == searchQuery.trim()
                            val key = OfflineAudioCache.surahKey(audioState.selectedReciter.id, surah.number)
                            val matchesOffline = !showOfflineOnly || downloadedKeys.contains(key)
                            val matchesReciter = !showReciterAvailableOnly || audioState.selectedReciter.hasSurah(surah.number)
                            matchesSearch && matchesOffline && matchesReciter
                        }

                        if (filtered.isEmpty() && showOfflineOnly) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "لم تحمّل سوراً بصوت ${audioState.selectedReciter.nameAr} بعد. اضغط على أيقونة التحميل بجانب أي سورة لحفظها على جهازك.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        }

                        items(filtered, key = { it.number }) { surah ->
                            val key = OfflineAudioCache.surahKey(audioState.selectedReciter.id, surah.number)
                            val isAudioAvailable = audioState.selectedReciter.hasSurah(surah.number)
                            SurahListRow(
                                surah = surah,
                                isPlayingThis = audioState.currentSurahNumber == surah.number && audioState.isPlaying,
                                isDownloaded = downloadedKeys.contains(key),
                                isDownloading = downloadingKeys.contains(key),
                                downloadPct = downloadProgress[key] ?: 0,
                                isAudioAvailable = isAudioAvailable,
                                onOpenText = {
                                    onSurahOpened(surah.number)
                                    quranViewModel.openSurah(surah.number, context)
                                },
                                onPlayAudio = {
                                    if (isAudioAvailable) {
                                        onSurahOpened(surah.number)
                                        quranViewModel.playSurah(context, surah.number, surah.name)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "هذه السورة غير مسجلة بصوت ${audioState.selectedReciter.nameAr}؛ اضغط «المتاحة بصوت القارئ» لعرض سوره.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onDownloadOffline = {
                                    if (isAudioAvailable) {
                                        quranViewModel.downloadSurahOffline(context, surah.number) { ok ->
                                            Toast.makeText(
                                                context,
                                                if (ok) "تم حفظ ${surah.name} أوفلاين بنجاح"
                                                else "تعذر تحميل ${surah.name} حالياً",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onDeleteOffline = {
                                    quranViewModel.deleteDownloadedSurah(context, surah.number)
                                    Toast.makeText(context, "تم حذف ملف ${surah.name}", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun KhatmPlannerCard(
    profile: UserProfile,
    projection: KhatmProjection,
    onUpdateMinutes: (Int) -> Unit,
    onLogWird: () -> Unit
) {
    val completionFraction = (profile.quranPagesCompleted.toFloat() / 604f).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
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
                    text = "ختمتك حسب وقتك اليومي",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "${profile.quranPagesCompleted} / 604 صفحة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { completionFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dailyMinutePresets, key = { it }) { mins ->
                    val pages = (mins / 5).coerceAtLeast(1)
                    FilterChip(
                        selected = profile.quranMinutesPerDay.toInt() == mins,
                        onClick = { onUpdateMinutes(mins) },
                        label = { Text("$mins د ($pages ص)", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quran_minutes_$mins")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "التاريخ المتوقع لختم القرآن:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = projection.expectedCompletionDateAr,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "وردك اليومي: ${projection.pagesPerDay} صفحة • متبقي ${projection.estimatedDays} يوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onLogWird,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quran_log_wird_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("أتممت وردي", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranAudioPlayerCard(
    audioState: AudioPlayerState,
    reciters: List<ReciterOption>,
    isCurrentDownloaded: Boolean,
    isCurrentDownloading: Boolean,
    currentDownloadPct: Int,
    onSelectReciter: (ReciterOption) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNextSurah: () -> Unit,
    onPrevSurah: () -> Unit,
    onStopService: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onDownloadCurrent: () -> Unit,
    onExportCurrentToDownloads: () -> Unit
) {
    var showSleepTimerRow by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Reciter Selector Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = "اختيار القارئ",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                items(reciters, key = { it.id }) { reciter ->
                    FilterChip(
                        selected = audioState.selectedReciter.id == reciter.id,
                        onClick = { onSelectReciter(reciter) },
                        label = { Text(reciter.nameAr, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reciter_chip_${reciter.id}")
                    )
                }
            }

            // Now Playing & Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = audioState.currentSurahName,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = if (audioState.isPlaying) StatusOnTimeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = buildString {
                                append(audioState.selectedReciter.nameAr)
                                if (audioState.isPlayingOffline) append(" • أوفلاين")
                                else if (audioState.isPlaying) append(" • يعمل بالخلفية وشاشة القفل")
                                else if (audioState.selectedReciter.availableSurahs != null) {
                                    append(" • ${audioState.selectedReciter.availableSurahs.size} سورة متاحة")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (audioState.isPlaying) StatusOnTimeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPrevSurah,
                        modifier = Modifier.testTag("audio_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "السورة السابقة"
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (audioState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل التلاوة",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onNextSurah,
                        modifier = Modifier.testTag("audio_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "السورة التالية"
                        )
                    }

                    if (audioState.isPlaying || audioState.isLoading) {
                        IconButton(
                            onClick = onStopService,
                            modifier = Modifier.testTag("audio_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إيقاف التشغيل في الخلفية",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Quick Offline Download & Save to Phone Downloads Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDownloadCurrent,
                    enabled = !isCurrentDownloading && !isCurrentDownloaded,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("player_download_current_button")
                ) {
                    Icon(
                        imageVector = if (isCurrentDownloaded) Icons.Rounded.OfflinePin else Icons.Rounded.DownloadForOffline,
                        contentDescription = null,
                        tint = if (isCurrentDownloaded) StatusOnTimeGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCurrentDownloaded -> "محفوظة أوفلاين ✓"
                            isCurrentDownloading -> if (currentDownloadPct > 0) "تحميل $currentDownloadPct%" else "جاري التحميل..."
                            else -> "تحميل أوفلاين"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onExportCurrentToDownloads,
                    enabled = !isCurrentDownloading,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("player_export_downloads_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "حفظ في ملفات الهاتف",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }

            // Sleep Timer Toggle + Presets (Off / 15m / 30m / 60m / End of Surah)
            val sleepActive = audioState.stopAfterCurrentSurah || audioState.sleepTimerRemainingSec > 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = sleepActive || showSleepTimerRow,
                    onClick = { showSleepTimerRow = !showSleepTimerRow },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "مؤقت النوم",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = when {
                                audioState.stopAfterCurrentSurah -> "مؤقت النوم: نهاية السورة"
                                audioState.sleepTimerRemainingSec > 0 -> {
                                    val mins = audioState.sleepTimerRemainingSec / 60
                                    val secs = audioState.sleepTimerRemainingSec % 60
                                    "مؤقت النوم: %02d:%02d".format(mins, secs)
                                }
                                else -> "مؤقت النوم"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("player_sleep_timer_toggle")
                )
                if (sleepActive) {
                    FilterChip(
                        selected = false,
                        onClick = { onSetSleepTimer(0) },
                        label = { Text("إلغاء المؤقت", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            if (showSleepTimerRow) {
                val presets = listOf(
                    0 to "إيقاف",
                    15 to "15 د",
                    30 to "30 د",
                    60 to "60 د",
                    -1 to "نهاية السورة"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets, key = { it.first }) { (mins, label) ->
                        val isSelected = when {
                            mins == 0 -> !sleepActive
                            mins < 0 -> audioState.stopAfterCurrentSurah
                            else -> !audioState.stopAfterCurrentSurah && audioState.sleepTimerRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60)
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSetSleepTimer(mins)
                                showSleepTimerRow = false
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sleep_timer_preset_$mins")
                        )
                    }
                }
            }

            // Seek Bar + Time
            if (audioState.durationMs > 0L) {
                Column {
                    Slider(
                        value = audioState.positionMs.toFloat().coerceIn(0f, audioState.durationMs.toFloat()),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..audioState.durationMs.toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_seek_bar")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(audioState.positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDurationMs(audioState.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (audioState.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = audioState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahListRow(
    surah: SurahSummary,
    isPlayingThis: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    downloadPct: Int,
    isAudioAvailable: Boolean = true,
    onOpenText: () -> Unit,
    onPlayAudio: () -> Unit,
    onDownloadOffline: () -> Unit,
    onDeleteOffline: () -> Unit
) {
    val revelationAr = if (surah.revelationType.equals("Meccan", ignoreCase = true)) "مكية" else "مدنية"

    Card(
        onClick = onOpenText,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isPlayingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_item_${surah.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${surah.number}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = surah.name,
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        isDownloading -> if (downloadPct > 0) "جاري التحميل... $downloadPct%" else "جاري التحميل..."
                        isDownloaded -> "$revelationAr • ${surah.numberOfAyahs} آية • محفوظة أوفلاين"
                        !isAudioAvailable -> "$revelationAr • ${surah.numberOfAyahs} آية • قراءة فقط لهذا القارئ"
                        else -> "$revelationAr • ${surah.numberOfAyahs} آية"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isDownloading -> MaterialTheme.colorScheme.primary
                        isDownloaded -> StatusOnTimeGreen
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            if (isDownloaded) {
                IconButton(
                    onClick = onDeleteOffline,
                    modifier = Modifier.testTag("delete_surah_${surah.number}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف ${surah.name} من الجهاز",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (isAudioAvailable) {
                IconButton(
                    onClick = onDownloadOffline,
                    enabled = !isDownloading,
                    modifier = Modifier.testTag("download_surah_${surah.number}")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = "تحميل ${surah.name} للاستماع بدون إنترنت",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (isAudioAvailable) {
                IconButton(
                    onClick = onPlayAudio,
                    modifier = Modifier.testTag("play_surah_${surah.number}")
                ) {
                    Icon(
                        imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "استماع لـ ${surah.name}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onOpenText) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = "قراءة ${surah.name}",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun SurahReaderView(
    state: UiState<SurahDetail>,
    tafsirByAyah: Map<Int, String>,
    isLoadingTafsir: Boolean,
    tafsirError: String?,
    bookmark: QuranBookmark?,
    reciterId: String,
    downloadingKeys: Set<String>,
    downloadedKeys: Set<String>,
    cachedTextSurahs: Set<Int>,
    onBack: () -> Unit,
    onPlayAudio: (SurahDetail) -> Unit,
    onRequestTafsir: (Int) -> Unit,
    onBookmarkAyah: (SurahDetail, Int, Int) -> Unit,
    onDownloadSurah: (Int) -> Unit,
    onRetry: () -> Unit,
    onMarkPagesRead: () -> Unit
) {
    val context = LocalContext.current
    val readerPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("sakina_quran_reader_prefs", Context.MODE_PRIVATE)
    }
    var expandedTafsirAyah by remember { mutableStateOf<Int?>(null) }
    var ayahFontSizeSp by remember {
        mutableFloatStateOf(readerPrefs.getFloat("ayah_font_size", 24f).coerceIn(18f, 34f))
    }
    var calmNightMode by remember {
        mutableStateOf(readerPrefs.getBoolean("calm_night_mode", false))
    }

    val readerBgColor = if (calmNightMode) Color(0xFF151B18) else Color.Transparent
    val cardBgColor = if (calmNightMode) Color(0xFF1E2723) else MaterialTheme.colorScheme.surface
    val ayahTextColor = if (calmNightMode) Color(0xFFEFE8D5) else MaterialTheme.colorScheme.onSurface
    val metaTextColor = if (calmNightMode) Color(0xFFB6C2B9) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(readerBgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("surah_reader_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "العودة لقائمة السور",
                    tint = ayahTextColor
                )
            }
            Text(
                text = (state as? UiState.Success)?.data?.name ?: "قارئ القرآن العثماني",
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (state is UiState.Success) {
                val sKey = OfflineAudioCache.surahKey(reciterId, state.data.number)
                val isDownloaded = downloadedKeys.contains(sKey)
                val isDownloading = downloadingKeys.contains(sKey)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onDownloadSurah(state.data.number) },
                        enabled = !isDownloading && !isDownloaded,
                        modifier = Modifier.testTag("reader_download_surah")
                    ) {
                        when {
                            isDownloading -> CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )

                            isDownloaded -> Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = "محفوظة أوفلاين",
                                tint = StatusOnTimeGreen
                            )

                            else -> Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = "تحميل التلاوة أوفلاين",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onPlayAudio(state.data) }) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "تشغيل التلاوة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        // Reader Toolbar: Font Size (A- / A+), Calm Night Mode, Offline Text Badge
        if (state is UiState.Success) {
            val isTextCached = state.data.number in cachedTextSurahs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            ayahFontSizeSp = (ayahFontSizeSp - 2f).coerceAtLeast(18f)
                            readerPrefs.edit().putFloat("ayah_font_size", ayahFontSizeSp).apply()
                        },
                        modifier = Modifier.testTag("reader_font_decrease")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextDecrease,
                            contentDescription = "تصغير خط المصحف",
                            tint = ayahTextColor
                        )
                    }
                    Text(
                        text = "${ayahFontSizeSp.toInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ayahTextColor
                    )
                    IconButton(
                        onClick = {
                            ayahFontSizeSp = (ayahFontSizeSp + 2f).coerceAtMost(34f)
                            readerPrefs.edit().putFloat("ayah_font_size", ayahFontSizeSp).apply()
                        },
                        modifier = Modifier.testTag("reader_font_increase")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextIncrease,
                            contentDescription = "تكبير خط المصحف",
                            tint = ayahTextColor
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isTextCached) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusOnTimeGreen.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "متاح أوفلاين",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusOnTimeGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    FilterChip(
                        selected = calmNightMode,
                        onClick = {
                            calmNightMode = !calmNightMode
                            readerPrefs.edit().putBoolean("calm_night_mode", calmNightMode).apply()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (calmNightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "وضع القراءة الليلي",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (calmNightMode) "نهاري" else "ليلي هادئ",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reader_night_mode_toggle")
                    )
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(10.dp))
                        Text("جاري تحميل الآيات بالرسم العثماني...")
                    }
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    OfflineFriendlyCard(message = state.message, onRetry = onRetry)
                }
            }

            is UiState.Success -> {
                val surah = state.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (surah.number != 1 && surah.number != 9) {
                        item {
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                fontFamily = AmiriFontFamily,
                                fontSize = (ayahFontSizeSp + 2f).sp,
                                fontWeight = FontWeight.Bold,
                                color = if (calmNightMode) Color(0xFFD5E3C8) else MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }

                    items(surah.ayahs, key = { it.number }) { ayah ->
                        val isBookmarked = bookmark?.surahNumber == surah.number &&
                            bookmark.ayahNumberInSurah == ayah.numberInSurah
                        val isTafsirOpen = expandedTafsirAyah == ayah.numberInSurah

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBgColor),
                            border = BorderStroke(
                                width = if (isBookmarked) 1.5.dp else 1.dp,
                                color = if (isBookmarked) {
                                    MaterialTheme.colorScheme.secondary
                                } else if (calmNightMode) {
                                    Color(0xFF314039)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "${ayah.text} ﴿${ayah.numberInSurah}﴾",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = ayahFontSizeSp.sp,
                                    lineHeight = (ayahFontSizeSp * 1.85f).sp,
                                    color = ayahTextColor,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الجزء ${ayah.juz} • ص ${ayah.page}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = metaTextColor
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FilterChip(
                                            selected = isTafsirOpen,
                                            onClick = {
                                                if (isTafsirOpen) {
                                                    expandedTafsirAyah = null
                                                } else {
                                                    expandedTafsirAyah = ayah.numberInSurah
                                                    onRequestTafsir(surah.number)
                                                }
                                            },
                                            label = { Text("التفسير", style = MaterialTheme.typography.labelSmall) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.MenuBook,
                                                    contentDescription = "التفسير الميسّر",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("ayah_tafsir_${ayah.numberInSurah}")
                                        )
                                        IconButton(
                                            onClick = {
                                                val formatted = "﴿ ${ayah.text} ﴾\n\n— ${surah.name} • آية ${ayah.numberInSurah} (ص ${ayah.page})\nتطبيق سكينة"
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, formatted)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "مشاركة الآية الكريمة"))
                                            },
                                            modifier = Modifier.testTag("ayah_share_${ayah.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = "مشاركة الآية الكريمة",
                                                tint = metaTextColor
                                            )
                                        }
                                        IconButton(
                                            onClick = { onBookmarkAyah(surah, ayah.numberInSurah, ayah.page) },
                                            modifier = Modifier.testTag("ayah_bookmark_${ayah.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = if (isBookmarked) "آية محفوظة بالعلامة" else "حفظ علامة القراءة هنا",
                                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else metaTextColor
                                            )
                                        }
                                    }
                                }

                                if (isTafsirOpen) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "التفسير الميسّر:",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            val tafsirText = tafsirByAyah[ayah.numberInSurah]
                                            when {
                                                tafsirText != null -> Text(
                                                    text = tafsirText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )

                                                isLoadingTafsir -> Row(verticalAlignment = Alignment.CenterVertically) {
                                                    CircularProgressIndicator(
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = "جاري تحميل التفسير الميسّر...",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }

                                                else -> Text(
                                                    text = tafsirError ?: "تعذر تحميل التفسير حالياً.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = onMarkPagesRead,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .padding(top = 6.dp)
                        ) {
                            Text("تسجيل إنجاز وردي اليومي")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineFriendlyCard(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = "لا يوجد اتصال",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("إعادة المحاولة")
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
