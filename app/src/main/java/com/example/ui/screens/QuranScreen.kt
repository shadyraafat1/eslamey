package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val downloadedKeys by quranViewModel.downloadedKeys.collectAsStateWithLifecycle()
    val bookmark by quranViewModel.bookmark.collectAsStateWithLifecycle()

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

    Column(modifier = modifier.fillMaxSize()) {
        // Real Sticky Audio Player Bar (MP3Quran API / Offline Cache)
        QuranAudioPlayerCard(
            audioState = audioState,
            reciters = reciters,
            onSelectReciter = { quranViewModel.selectReciter(it) },
            onTogglePlayPause = { quranViewModel.togglePlayPause() },
            onSeekTo = { quranViewModel.seekTo(it) },
            onNextSurah = { quranViewModel.playNextSurah(context) },
            onPrevSurah = { quranViewModel.playPreviousSurah(context) }
        )

        if (selectedSurahState != null) {
            SurahReaderView(
                state = selectedSurahState!!,
                tafsirByAyah = tafsirByAyah,
                isLoadingTafsir = isLoadingTafsir,
                tafsirError = tafsirError,
                bookmark = bookmark,
                reciterId = audioState.selectedReciter.id,
                downloadingKeys = downloadingKeys,
                downloadedKeys = downloadedKeys,
                onBack = { quranViewModel.closeSurahReader() },
                onPlayAudio = { surah -> quranViewModel.playSurah(context, surah.number, surah.name) },
                onRequestTafsir = { surahNum -> quranViewModel.ensureTafsirLoaded(surahNum) },
                onBookmarkAyah = { surah, ayahNum, page ->
                    quranViewModel.saveBookmark(context, surah.number, surah.name, ayahNum, page)
                },
                onDownloadSurah = { surahNum -> quranViewModel.downloadSurahOffline(context, surahNum) },
                onRetry = { quranViewModel.openSurah(profile.lastReadSurah.toInt()) },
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
                                quranViewModel.openSurah(bm.surahNumber)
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

                // Search 114 Surahs
                item {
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
                        val filtered = state.data.filter {
                            searchQuery.isBlank() ||
                                it.name.contains(searchQuery, ignoreCase = true) ||
                                it.englishName.contains(searchQuery, ignoreCase = true) ||
                                it.number.toString() == searchQuery.trim()
                        }

                        items(filtered, key = { it.number }) { surah ->
                            val key = OfflineAudioCache.surahKey(audioState.selectedReciter.id, surah.number)
                            SurahListRow(
                                surah = surah,
                                isPlayingThis = audioState.currentSurahNumber == surah.number && audioState.isPlaying,
                                isDownloaded = downloadedKeys.contains(key),
                                isDownloading = downloadingKeys.contains(key),
                                onOpenText = {
                                    onSurahOpened(surah.number)
                                    quranViewModel.openSurah(surah.number)
                                },
                                onPlayAudio = {
                                    onSurahOpened(surah.number)
                                    quranViewModel.playSurah(context, surah.number, surah.name)
                                },
                                onDownloadOffline = {
                                    quranViewModel.downloadSurahOffline(context, surah.number)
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
                items(dailyMinutePresets) { mins ->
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
    onSelectReciter: (ReciterOption) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNextSurah: () -> Unit,
    onPrevSurah: () -> Unit
) {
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
                    Text(
                        text = audioState.selectedReciter.nameAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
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
    onOpenText: () -> Unit,
    onPlayAudio: () -> Unit,
    onDownloadOffline: () -> Unit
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
                    text = if (isDownloaded) "$revelationAr • ${surah.numberOfAyahs} آية • محفوظة أوفلاين"
                    else "$revelationAr • ${surah.numberOfAyahs} آية",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDownloaded) StatusOnTimeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDownloadOffline,
                enabled = !isDownloading && !isDownloaded,
                modifier = Modifier.testTag("download_surah_${surah.number}")
            ) {
                when {
                    isDownloading -> CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )

                    isDownloaded -> Icon(
                        imageVector = Icons.Rounded.OfflinePin,
                        contentDescription = "محفوظة للاستماع بدون إنترنت",
                        tint = StatusOnTimeGreen
                    )

                    else -> Icon(
                        imageVector = Icons.Rounded.DownloadForOffline,
                        contentDescription = "تحميل ${surah.name} للاستماع بدون إنترنت",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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
    onBack: () -> Unit,
    onPlayAudio: (SurahDetail) -> Unit,
    onRequestTafsir: (Int) -> Unit,
    onBookmarkAyah: (SurahDetail, Int, Int) -> Unit,
    onDownloadSurah: (Int) -> Unit,
    onRetry: () -> Unit,
    onMarkPagesRead: () -> Unit
) {
    var expandedTafsirAyah by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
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
                    contentDescription = "العودة لقائمة السور"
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
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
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
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = if (isBookmarked) 1.5.dp else 1.dp,
                                color = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "${ayah.text} ﴿${ayah.numberInSurah}﴾",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 24.sp,
                                    lineHeight = 44.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الجزء ${ayah.juz} • الصفحة ${ayah.page}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                            label = { Text("التفسير الميسّر", style = MaterialTheme.typography.labelSmall) },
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
                                            onClick = { onBookmarkAyah(surah, ayah.numberInSurah, ayah.page) },
                                            modifier = Modifier.testTag("ayah_bookmark_${ayah.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = if (isBookmarked) "آية محفوظة بالعلامة" else "حفظ علامة القراءة هنا",
                                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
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
