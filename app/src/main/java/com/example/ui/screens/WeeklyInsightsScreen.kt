package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyPrayerLog
import com.example.data.model.HabitPlan
import com.example.data.model.MoodCheckIn
import com.example.data.model.MoodType
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.data.model.UserPersona
import com.example.data.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class DayPrayerSummary(
    val dateKey: String,
    val dayShortAr: String,
    val onTimeCount: Int,
    val lateCount: Int,
    val isToday: Boolean
) {
    val totalPrayed: Int get() = onTimeCount + lateCount
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WeeklyInsightsScreen(
    profile: UserProfile,
    recentPrayerLogs: List<DailyPrayerLog>,
    moods: List<MoodCheckIn>,
    habitPlans: List<HabitPlan>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val persona = profile.personaEnum()
    val last7Days = remember(recentPrayerLogs) {
        buildLast7DaySummaries(recentPrayerLogs)
    }

    val totalPrayedWeek = remember(last7Days) { last7Days.sumOf { it.totalPrayed } }
    val totalOnTimeWeek = remember(last7Days) { last7Days.sumOf { it.onTimeCount } }
    val activeDaysCount = remember(last7Days) { last7Days.count { it.totalPrayed > 0 } }

    val recent7Keys = remember(last7Days) { last7Days.map { it.dateKey }.toSet() }
    val weeklyMoodCounts = remember(moods, recent7Keys) {
        moods
            .filter { it.dateKey in recent7Keys }
            .groupBy { MoodType.fromRaw(it.moodType) }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
    }

    val activePlan = remember(habitPlans) {
        habitPlans.firstOrNull { it.active } ?: habitPlans.firstOrNull()
    }
    val khatmFraction = (profile.quranPagesCompleted.toFloat() / 604f).coerceIn(0f, 1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ملخص رحلتك الأسبوعية",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("insights_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("weekly_insights_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Compassionate Welcome Banner
            item {
                CompassionateHeroBanner(
                    persona = persona,
                    totalPrayedWeek = totalPrayedWeek,
                    activeDaysCount = activeDaysCount
                )
            }

            // 2. 7-Day Prayer Rhythm Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "إيقاع صلاتك آخر 7 أيام",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "كل ركعة تُسجلها هي خطوة صادقة نحو الله",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "$totalPrayedWeek / 35",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        WeeklyPrayerBarChart(
                            days = last7Days,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                        )

                        // Legend + Stats Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LegendPill(
                                color = MaterialTheme.colorScheme.primary,
                                label = "في وقتها ($totalOnTimeWeek)",
                                modifier = Modifier.weight(1f)
                            )
                            LegendPill(
                                color = MaterialTheme.colorScheme.tertiary,
                                label = "قضاء / متأخر (${(totalPrayedWeek - totalOnTimeWeek).coerceAtLeast(0)})",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = compassionatePrayerMessage(totalPrayedWeek, persona),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 3. Quran Khatm Progress Ring + Spiritual Milestones
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "محطاتك الروحانية وإنجازاتك",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Quran Khatm Progress Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            KhatmRingIndicator(
                                fraction = khatmFraction,
                                percentText = "${(khatmFraction * 100).toInt()}%"
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "تقدّم الختمة القرآنية",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "أتممت ${profile.quranPagesCompleted} من 604 صفحة • وردك اليومي ${profile.quranMinutesPerDay} دقيقة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 2-Column Milestone Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MilestoneStatCard(
                                icon = Icons.Filled.AutoAwesome,
                                title = "إجمالي التسبيح",
                                value = "${profile.tasbihTotalCount}",
                                subtitle = "ذكر مسجّل في ميزانك",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            MilestoneStatCard(
                                icon = Icons.Filled.LocalFireDepartment,
                                title = "ثبات العادة",
                                value = "${activePlan?.streakDays ?: 0} أيام",
                                subtitle = if (activePlan != null) {
                                    "تجاوزت ${activePlan.rescueCount} لحظة ضعف"
                                } else {
                                    "ابدأ خطة 7 أيام جديدة"
                                },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (persona == UserPersona.KIDS || profile.goodDeedsPoints > 0L) {
                            MilestoneStatCard(
                                icon = Icons.Filled.Park,
                                title = "نقاط شجرة الحسنات",
                                value = "${profile.goodDeedsPoints} حسنة",
                                subtitle = "تزداد أزهاراً وثماراً مع كل صلاة وذكر",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 4. Weekly Mood Reflection Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "نبض قلبك ومشاعرك هذا الأسبوع",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (weeklyMoodCounts.isEmpty()) {
                            Text(
                                text = "لم تسجل حالتك المزاجية هذا الأسبوع بعد. شاركنا شعورك يومياً من الشاشة الرئيسية لنرافقك بالآية والحديث المناسب لقلبك.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                weeklyMoodCounts.forEach { (mood, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "${mood.labelAr} • $count",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "﴿ الَّذِينَ آمَنُوا وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ اللَّهِ ۗ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "سورة الرعد • آية 28",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // 5. Sahih Hadith Encouragement Footer
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SelfImprovement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "قال رسول الله ﷺ: «أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "متفق عليه (البخاري ومسلم) — الاستمرارية الهادئة أحب إلى الله من الكمال المؤقت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun CompassionateHeroBanner(
    persona: UserPersona,
    totalPrayedWeek: Int,
    activeDaysCount: Int
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val headline = when {
        totalPrayedWeek >= 28 -> when (persona) {
            UserPersona.GIRL -> "ما شاء الله، أسبوع مليء بالنور والسكينة!"
            UserPersona.KIDS -> "بطل الأسبوع! شجرة حسناتك تبتسم لك!"
            UserPersona.YOUTH -> "أداء استثنائي وثبات يرفع الرأس!"
        }
        totalPrayedWeek >= 12 -> when (persona) {
            UserPersona.GIRL -> "خطواتك الطيبة هذا الأسبوع تستحق الفخر"
            UserPersona.KIDS -> "أحسنت يا بطل! استمر في صلاتك الجميلة"
            UserPersona.YOUTH -> "في تقدم مستمر، حافظ على هذا الزخم!"
        }
        else -> when (persona) {
            UserPersona.GIRL -> "كل يوم جديد هو باب رحمة وبداية لطيفة"
            UserPersona.KIDS -> "هيا نبدأ مغامرة جديدة مع الصلاة والأذكار!"
            UserPersona.YOUTH -> "العبرة بالعودة الصادقة، ابدأ من الصلاة القادمة"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(primary, secondary)
                )
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "بصمة أسبوعك الروحاني",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            Text(
                text = headline,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "حضورك هذا الأسبوع: $activeDaysCount أيام نشطة • $totalPrayedWeek صلاة مسجلة. نتابع رحلتك بالرحمة والتشجيع دون لوم.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun WeeklyPrayerBarChart(
    days: List<DayPrayerSummary>,
    modifier: Modifier = Modifier
) {
    val onTimeColor = MaterialTheme.colorScheme.primary
    val lateColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    val todayHighlight = MaterialTheme.colorScheme.primary

    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (days.isEmpty()) return@Canvas
            val count = days.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.44f).coerceAtMost(32.dp.toPx())
            val maxBarHeight = size.height - 16.dp.toPx()
            val topOffset = 10.dp.toPx()
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

            days.forEachIndexed { index, day ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f

                // Track background (5 prayers max)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, topOffset),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = radius
                )

                val totalFraction = (day.totalPrayed.toFloat() / 5f).coerceIn(0f, 1f)
                val onTimeFraction = (day.onTimeCount.toFloat() / 5f).coerceIn(0f, 1f)

                if (totalFraction > 0f) {
                    val totalHeight = maxBarHeight * totalFraction
                    // Draw full prayed height in lateColor first
                    drawRoundRect(
                        color = lateColor,
                        topLeft = Offset(left, topOffset + (maxBarHeight - totalHeight)),
                        size = Size(barWidth, totalHeight),
                        cornerRadius = radius
                    )
                }

                if (onTimeFraction > 0f) {
                    val onTimeHeight = maxBarHeight * onTimeFraction
                    // Overlay on-time portion anchored at bottom in primary emerald
                    drawRoundRect(
                        color = onTimeColor,
                        topLeft = Offset(left, topOffset + (maxBarHeight - onTimeHeight)),
                        size = Size(barWidth, onTimeHeight),
                        cornerRadius = radius
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${day.totalPrayed}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (day.isToday) todayHighlight else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = day.dayShortAr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (day.isToday) todayHighlight else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendPill(
    color: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun KhatmRingIndicator(
    fraction: Float,
    percentText: String
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    Box(
        modifier = Modifier.size(66.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = percentText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun MilestoneStatCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.8f)
            )
        }
    }
}

private fun buildLast7DaySummaries(logs: List<DailyPrayerLog>): List<DayPrayerSummary> {
    val logMap = logs.associateBy { it.id }
    val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val result = mutableListOf<DayPrayerSummary>()

    for (daysAgo in 6 downTo 0) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        val key = keyFormatter.format(cal.time)
        val log = logMap[key]
        val onTime = if (log != null) {
            PrayerName.entries.count { log.statusFor(it) == PrayerStatus.ON_TIME }
        } else 0
        val late = if (log != null) {
            PrayerName.entries.count { log.statusFor(it) == PrayerStatus.LATE }
        } else 0

        val dayLabel = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الاثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            Calendar.FRIDAY -> "الجمعة"
            else -> ""
        }
        result.add(
            DayPrayerSummary(
                dateKey = key,
                dayShortAr = if (daysAgo == 0) "اليوم" else dayLabel,
                onTimeCount = onTime,
                lateCount = late,
                isToday = daysAgo == 0
            )
        )
    }
    return result
}

private fun compassionatePrayerMessage(totalPrayed: Int, persona: UserPersona): String {
    return when {
        totalPrayed >= 30 -> "تبارك الله! التزامك بالصلوات هذا الأسبوع يملأ يومك بركة وطمأنينة، اسأل الله الثبات دائماً."
        totalPrayed >= 18 -> "رحلة جميلة ومبشرة! حافظ على الصلوات التي تنجح فيها، وقرّب لنفسك الصلاة التي تتأخر عنها بخطوة صغيرة."
        totalPrayed >= 5 -> "بداية مباركة! تذكّر أن الله يفرح بعودتك إليه في كل صلاة. جرب تفعيل تنبيه قبل الصلاة بـ 10 دقائق ليعينك على الاستعداد."
        else -> when (persona) {
            UserPersona.KIDS -> "كل صلاة تسجلها تزرع زهرة جديدة في شجرة حسناتك! ابدأ بصلاة واحدة اليوم يا بطل."
            else -> "لا تحزن على ما فات؛ باب الرحمة مفتوح الآن. سجّل صلاتك القادمة وستبدأ رحلتك بالنمو يوماً بعد يوم بإذن الله."
        }
    }
}
