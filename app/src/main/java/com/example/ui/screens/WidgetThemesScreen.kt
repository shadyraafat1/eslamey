package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AmiriFontFamily
import com.example.widget.SakinaAyahWidgetProvider
import com.example.widget.SakinaCompactWidgetProvider
import com.example.widget.SakinaHomeWidgetProvider
import com.example.widget.SakinaWidgetSnapshot
import com.example.widget.SakinaWidgetStore
import com.example.widget.SakinaWidgetTheme
import kotlinx.coroutines.launch

private enum class WidgetPreviewType(val id: String, val labelAr: String, val pinButtonAr: String) {
    FULL("full", "الويدجت الشامل", "إضافة الويدجت الشامل للشاشة الرئيسية"),
    COMPACT("compact", "الويدجت المضغوط", "إضافة الويدجت المضغوط للشاشة الرئيسية"),
    AYAH("ayah", "ويدجت آية اليوم", "إضافة ويدجت آية اليوم للشاشة الرئيسية")
}

private data class PreviewWallpaper(
    val id: String,
    val labelAr: String,
    val gradient: List<Color>,
    val orbA: Color,
    val orbB: Color
)

private val PreviewWallpapers = listOf(
    PreviewWallpaper(
        id = "twilight",
        labelAr = "غروب بنفسجي",
        gradient = listOf(Color(0xFF0F172A), Color(0xFF311B5C), Color(0xFF0D4F6C)),
        orbA = Color(0x88EC4899),
        orbB = Color(0x8806B6D4)
    ),
    PreviewWallpaper(
        id = "emerald",
        labelAr = "زمردي هادئ",
        gradient = listOf(Color(0xFF062C23), Color(0xFF0E5A45), Color(0xFF1F4E5F)),
        orbA = Color(0x77F59E0B),
        orbB = Color(0x7710B981)
    ),
    PreviewWallpaper(
        id = "daylight",
        labelAr = "نهار مشرق",
        gradient = listOf(Color(0xFF38BDF8), Color(0xFF6366F1), Color(0xFFEC4899)),
        orbA = Color(0x88FDE047),
        orbB = Color(0x88FFFFFF)
    ),
    PreviewWallpaper(
        id = "obsidian",
        labelAr = "ليل داكن",
        gradient = listOf(Color(0xFF090B10), Color(0xFF161D2F), Color(0xFF1E1B2E)),
        orbA = Color(0x5560A5FA),
        orbB = Color(0x55A855F7)
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetThemesScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val widgetSnapshot by SakinaWidgetStore.snapshot.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        SakinaWidgetStore.load(context)
    }

    var selectedWallpaper by remember { mutableStateOf(PreviewWallpapers.first()) }
    var selectedWidgetType by remember { mutableStateOf(WidgetPreviewType.FULL) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ويدجت الشاشة الرئيسية",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "ثيمات ليكود جلاس، أويل جلاس، والمزيد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("widget_themes_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Live Interactive Wallpaper Preview Stage
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "معاينة حية للويدجت على الخلفية",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = widgetSnapshot.theme.badgeAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Widget Style Selector (Full / Compact / Daily Ayah)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WidgetPreviewType.entries, key = { it.id }) { type ->
                            FilterChip(
                                selected = type == selectedWidgetType,
                                onClick = { selectedWidgetType = type },
                                label = { Text(type.labelAr) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("widget_type_chip_${type.id}")
                            )
                        }
                    }

                    LiveWidgetPreviewStage(
                        snapshot = widgetSnapshot,
                        wallpaper = selectedWallpaper,
                        widgetType = selectedWidgetType,
                        onCycleDhikr = {
                            SakinaWidgetStore.cycleDhikr(context)
                            SakinaHomeWidgetProvider.updateAllWidgets(context)
                        },
                        onCycleAyah = {
                            SakinaWidgetStore.cycleAyah(context)
                            SakinaHomeWidgetProvider.updateAllWidgets(context)
                        }
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PreviewWallpapers, key = { it.id }) { wp ->
                            FilterChip(
                                selected = wp.id == selectedWallpaper.id,
                                onClick = { selectedWallpaper = wp },
                                label = { Text("خلفية: ${wp.labelAr}") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("widget_preview_bg_${wp.id}")
                            )
                        }
                    }
                }
            }

            // 2. Pin Widget to Android Home Screen CTA
            item {
                Button(
                    onClick = {
                        SakinaHomeWidgetProvider.updateAllWidgets(context)
                        val requested = when (selectedWidgetType) {
                            WidgetPreviewType.FULL -> SakinaHomeWidgetProvider.requestPinWidget(context)
                            WidgetPreviewType.COMPACT -> SakinaCompactWidgetProvider.requestPinWidget(context)
                            WidgetPreviewType.AYAH -> SakinaAyahWidgetProvider.requestPinWidget(context)
                        }
                        scope.launch {
                            if (requested) {
                                snackbarHostState.showSnackbar("اختر «إضافة» من نافذة الجهاز لتثبيت ${selectedWidgetType.labelAr} على الشاشة الرئيسية.")
                            } else {
                                snackbarHostState.showSnackbar("اضغط مطوّلاً على الشاشة الرئيسية > الأدوات (Widgets) > اختر «سكينة».")
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("pin_widget_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddToHomeScreen,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = selectedWidgetType.pinButtonAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // 3. Glass Theme Picker (Liquid Glass, Oil Glass, Emerald Gold, Rose Pearl, Obsidian, Crystal Sky)
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "اختر ثيم الويدجت (يتحدث فوراً على الشاشة الرئيسية):",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            items(SakinaWidgetTheme.entries, key = { it.id }) { theme ->
                val isSelected = widgetSnapshot.theme == theme
                WidgetThemeOptionCard(
                    theme = theme,
                    isSelected = isSelected,
                    onClick = {
                        SakinaWidgetStore.setTheme(context, theme)
                        scope.launch {
                            snackbarHostState.showSnackbar("تم تطبيق ثيم «${theme.titleAr}» على الويدجت.")
                        }
                    }
                )
            }

            // 4. Widget Customization Options (Glass Opacity + Dhikr Toggle)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "تخصيص تفاصيل الويدجت",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "معاينة كثافة الزجاج",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${widgetSnapshot.glassOpacityPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = widgetSnapshot.glassOpacityPercent.toFloat(),
                                onValueChange = {
                                    SakinaWidgetStore.setGlassOpacityPercent(context, it.toInt())
                                },
                                valueRange = 45f..100f,
                                modifier = Modifier.testTag("widget_opacity_slider")
                            )
                            Text(
                                text = "تؤثر هذه الدرجة على المعاينة أعلاه؛ بينما تحدد الشفافية الفعلية لويدجت الشاشة الرئيسية درجة الثيم المختار.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "إظهار سطر «صلِّ على محمد ﷺ» والأذكار",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = widgetSnapshot.showDhikrLine,
                                onCheckedChange = { SakinaWidgetStore.setShowDhikrLine(context, it) },
                                modifier = Modifier.testTag("widget_show_dhikr_switch")
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun LiveWidgetPreviewStage(
    snapshot: SakinaWidgetSnapshot,
    wallpaper: PreviewWallpaper,
    widgetType: WidgetPreviewType,
    onCycleDhikr: () -> Unit,
    onCycleAyah: () -> Unit
) {
    val theme = snapshot.theme
    val alphaFactor = (snapshot.glassOpacityPercent / 100f).coerceIn(0.45f, 1f)
    val dhikrText = SakinaWidgetStore.widgetDhikrLines[
        snapshot.dhikrIndex.coerceIn(0, SakinaWidgetStore.widgetDhikrLines.lastIndex)
    ]
    val (ayahText, ayahRef) = SakinaWidgetStore.dailyAyahItems[
        snapshot.ayahIndex.coerceIn(0, SakinaWidgetStore.dailyAyahItems.lastIndex)
    ]

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(wallpaper.gradient))
            .padding(18.dp)
    ) {
        // Luminous atmospheric orbs behind the glass widget so Liquid Glass & Oil Glass shine!
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(wallpaper.orbA, Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.22f),
                    radius = size.minDimension * 0.65f
                ),
                center = Offset(size.width * 0.18f, size.height * 0.22f),
                radius = size.minDimension * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(wallpaper.orbB, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.80f),
                    radius = size.minDimension * 0.7f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.80f),
                radius = size.minDimension * 0.7f
            )
        }

        // The Glassmorphic Widget Mockup Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        theme.previewBaseColors.map { it.copy(alpha = it.alpha * alphaFactor) }
                    )
                )
                .background(
                    Brush.linearGradient(
                        colors = theme.previewIridescentOverlay,
                        start = Offset(0f, 0f),
                        end = Offset(900f, 500f)
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            theme.previewBorderColor,
                            theme.previewBorderColor.copy(alpha = 0.35f),
                            theme.previewBorderColor
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(14.dp)
                .testTag("widget_live_preview_card")
        ) {
            when (widgetType) {
                WidgetPreviewType.COMPACT -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سكينة • ${snapshot.cityNameAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.previewSecondaryText
                            )
                            Text(
                                text = "الصلاة القادمة: ${snapshot.nextPrayerNameAr}",
                                fontFamily = AmiriFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.previewPrimaryText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.previewPillColor)
                                .border(1.dp, theme.previewBorderColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = snapshot.nextPrayerTimeAr,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = theme.previewAccentText
                            )
                        }
                    }
                }

                WidgetPreviewType.AYAH -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سكينة • آية تطمئن قلبك",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = theme.previewSecondaryText
                            )
                            Surface(
                                onClick = onCycleAyah,
                                shape = RoundedCornerShape(14.dp),
                                color = theme.previewPillColor,
                                border = BorderStroke(1.dp, theme.previewBorderColor.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("widget_preview_cycle_ayah")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "تبديل الآية",
                                        tint = theme.previewPrimaryText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "آية أخرى",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.previewPrimaryText
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(theme.previewPillColor)
                                .border(1.dp, theme.previewBorderColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = ayahText,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.previewPrimaryText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = ayahRef,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = theme.previewAccentText
                                )
                            }
                        }
                    }
                }

                WidgetPreviewType.FULL -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Top Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سكينة • ${snapshot.cityNameAr}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = theme.previewPrimaryText
                        )
                        Text(
                            text = snapshot.hijriDateAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.previewSecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = onCycleDhikr,
                        shape = RoundedCornerShape(14.dp),
                        color = theme.previewPillColor,
                        border = BorderStroke(1.dp, theme.previewBorderColor.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("widget_preview_cycle_dhikr")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "تبديل الذكر",
                                tint = theme.previewPrimaryText,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "تحديث",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.previewPrimaryText
                            )
                        }
                    }
                }

                // Next Prayer Glass Pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.previewPillColor)
                        .border(1.dp, theme.previewBorderColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "الصلاة القادمة",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.previewSecondaryText
                            )
                            Text(
                                text = snapshot.nextPrayerNameAr,
                                fontFamily = AmiriFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.previewPrimaryText
                            )
                        }
                        Text(
                            text = snapshot.nextPrayerTimeAr,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = theme.previewAccentText
                        )
                    }
                }

                // Optional Dhikr Line
                if (snapshot.showDhikrLine) {
                    Text(
                        text = dhikrText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.previewPrimaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 5 Prayers Bottom Strip
                val stripItems = listOf(
                    "الفجر" to snapshot.fajr.substringBefore(" "),
                    "الظهر" to snapshot.dhuhr.substringBefore(" "),
                    "العصر" to snapshot.asr.substringBefore(" "),
                    "المغرب" to snapshot.maghrib.substringBefore(" "),
                    "العشاء" to snapshot.isha.substringBefore(" ")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    stripItems.forEach { (name, time) ->
                        val isNext = name == snapshot.nextPrayerNameAr
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isNext) theme.previewAccentText.copy(alpha = 0.22f) else theme.previewPillColor
                                )
                                .border(
                                    width = if (isNext) 1.2.dp else 0.8.dp,
                                    color = if (isNext) theme.previewAccentText else theme.previewBorderColor.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isNext) theme.previewAccentText else theme.previewSecondaryText,
                                maxLines = 1
                            )
                            Text(
                                text = time,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isNext) theme.previewAccentText else theme.previewPrimaryText,
                                maxLines = 1
                            )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetThemeOptionCard(
    theme: SakinaWidgetTheme,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_theme_option_${theme.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mini Glass Swatch Preview
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(theme.previewBaseColors))
                    .background(Brush.linearGradient(theme.previewIridescentOverlay))
                    .border(1.5.dp, theme.previewBorderColor, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(theme.previewPillColor)
                        .border(1.dp, theme.previewBorderColor, CircleShape)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = theme.titleAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = theme.badgeAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = theme.subtitleAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isSelected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "الثيم المختار",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
