package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.content.AuthenticContent
import com.example.data.model.DailyPrayerLog
import com.example.data.model.HabitPlan
import com.example.data.model.MoodType
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.data.model.UserPersona
import com.example.data.model.UserProfile
import com.example.data.remote.PrayerTimesClient
import com.example.ui.components.RamadanAndEidCountdownRow
import com.example.ui.components.RamadanZinaGarlandBanner
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.EmergencyCrimsonDark
import com.example.ui.theme.StatusLateAmber
import com.example.ui.theme.StatusMakeupBlue
import com.example.ui.theme.StatusOnTimeGreen
import com.example.viewmodel.NextPrayerCountdown

@Composable
fun HomeScreen(
    profile: UserProfile,
    prayerLog: DailyPrayerLog,
    activeHabitPlan: HabitPlan?,
    nextPrayerCountdown: NextPrayerCountdown,
    gpsLocationLabel: String? = null,
    onSelectMood: (MoodType) -> Unit,
    onUpdatePrayer: (PrayerName, PrayerStatus) -> Unit,
    onOpenEmergencyRescue: () -> Unit,
    onOpenWhyWePray: () -> Unit,
    onOpenPrayerAdhan: () -> Unit,
    onOpenWidgetThemes: () -> Unit,
    onOpenQiblaCompass: () -> Unit,
    onOpenWeeklyInsights: () -> Unit,
    onOpenRamadanHub: () -> Unit = {},
    onAwardKidsDeed: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val persona = profile.personaEnum()
    val (greetingTitle, greetingSubtitle) = remember(persona) {
        AuthenticContent.greetingForPersona(persona)
    }
    val tips = remember(persona) { AuthenticContent.personaDailyTips(persona) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Festive Ramadan Zina Garland Decor (زينة رمضان)
        item {
            RamadanZinaGarlandBanner()
        }

        // 1. Greeting Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = greetingTitle,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = greetingSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // 1.2 Dual Joyful Live Countdowns: Ramadan & Eid
        item {
            RamadanAndEidCountdownRow(onOpenRamadanHub = onOpenRamadanHub)
        }

        // 1.5 Prominent Next Prayer, Adhan & Auto-Location Settings Card
        item {
            val city = remember(profile.prayerCityId) { PrayerTimesClient.cityById(profile.prayerCityId) }
            val muezzin = remember(profile.selectedMuezzinId) { PrayerTimesClient.muezzinById(profile.selectedMuezzinId) }
            NextPrayerAdhanBannerCard(
                countdown = nextPrayerCountdown,
                cityNameAr = gpsLocationLabel ?: city.nameAr,
                muezzinNameAr = muezzin.nameAr,
                adhanEnabled = profile.adhanNotificationsEnabled,
                salawatEnabled = profile.salawatEnabled,
                salawatIntervalMinutes = profile.salawatIntervalMinutes.toInt(),
                onClick = onOpenPrayerAdhan,
                onOpenWidgetThemes = onOpenWidgetThemes,
                onOpenQiblaCompass = onOpenQiblaCompass,
                onOpenWeeklyInsights = onOpenWeeklyInsights
            )
        }

        // 2. Kids Mode: Interactive Tree of Good Deeds ("شجرة الحسنات")
        if (persona == UserPersona.KIDS) {
            item {
                KidsGoodDeedsTreeCard(
                    points = profile.goodDeedsPoints.toInt(),
                    onQuickDeed = onAwardKidsDeed
                )
            }
        }

        // 3. Adult Mode: Prominent "لحظة ضعف / نجدة" SOS Rescue Button
        if (persona != UserPersona.KIDS) {
            item {
                EmergencyRescueBanner(
                    streakDays = activeHabitPlan?.streakDays?.toInt() ?: 0,
                    onClick = onOpenEmergencyRescue
                )
            }
        }

        // 4. Daily Mood Check-In
        item {
            DailyMoodCheckInCard(onSelectMood = onSelectMood)
        }

        // 5. Compassionate 5-Prayer Tracker + "لماذا نصلي؟"
        item {
            MercifulPrayerTrackerCard(
                prayerLog = prayerLog,
                persona = persona,
                onUpdatePrayer = onUpdatePrayer,
                onOpenWhyWePray = onOpenWhyWePray
            )
        }

        // 6. Persona-Tailored Daily Advice (Youth / Girl / Kids)
        item {
            Text(
                text = when (persona) {
                    UserPersona.YOUTH -> "رسائل للشباب • همة وثبات"
                    UserPersona.GIRL -> "همسات نبوية لطيفة لقلبكِ"
                    UserPersona.KIDS -> "أخلاق المسلم الصغير"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(tips, key = { it.title }) { tip ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tip.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = tip.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = tip.evidence,
                                fontFamily = AmiriFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 28.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tip.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun NextPrayerAdhanBannerCard(
    countdown: NextPrayerCountdown,
    cityNameAr: String,
    muezzinNameAr: String,
    adhanEnabled: Boolean,
    salawatEnabled: Boolean,
    salawatIntervalMinutes: Int,
    onClick: () -> Unit,
    onOpenWidgetThemes: () -> Unit,
    onOpenQiblaCompass: () -> Unit,
    onOpenWeeklyInsights: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_prayer_adhan_banner")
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = "مواقيت الصلاة والأذان",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "الصلاة القادمة: ${countdown.nextPrayerNameAr} (${countdown.nextPrayerTimeFormatted})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$cityNameAr • متبقي ${countdown.remainingText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "تنبيهات الأذان",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "الأذان",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append(if (adhanEnabled) "الأذان مفعّل ($muezzinNameAr)" else "الأذان غير مفعّل — اضغط لتشغيله")
                        if (salawatEnabled) {
                            append(" • صلِّ على محمد كل $salawatIntervalMinutes د")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_open_prayer_settings_primary_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "إعدادات الصلاة والأذان والموقع التلقائي",
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenQiblaCompass,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_open_qibla_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = "بوصلة القبلة",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("بوصلة القبلة", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onOpenWeeklyInsights,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_open_weekly_insights_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = "ملخصي الأسبوعي",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("ملخصي الأسبوعي", maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onOpenWidgetThemes,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_open_widget_themes_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = "ويدجت الشاشة الرئيسية",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("ويدجت الشاشة الرئيسية • ليكود جلاس وأويل جلاس")
            }
        }
    }
}

@Composable
private fun KidsGoodDeedsTreeCard(
    points: Int,
    onQuickDeed: (Long) -> Unit
) {
    val stage = remember(points) { AuthenticContent.treeStageForPoints(points) }
    val progress = ((points - stage.minPoints).toFloat() /
        (stage.nextStagePoints - stage.minPoints).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kids_good_deeds_tree_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Park,
                        contentDescription = "شجرة الحسنات",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "شجرة الحسنات",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "نقاط الحسنات",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$points حسنة",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_kids_tree_1797809005902),
                    contentDescription = "رسمة شجرة الحسنات المزهرة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "المرحلة ${stage.stageNumber}/5: ${stage.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = stage.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            LinearProgressIndicator(
                progress = { progress },
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onQuickDeed(10L) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("kids_water_tree_dhikr")
                ) {
                    Text("قرأت ذكراً (+10)", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { onQuickDeed(15L) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("kids_water_tree_kindness")
                ) {
                    Text("ساعدت والديّ (+15)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun EmergencyRescueBanner(
    streakDays: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = EmergencyCrimson,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("emergency_rescue_button")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(EmergencyCrimson, EmergencyCrimsonDark))
                )
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Emergency,
                        contentDescription = "لحظة ضعف - نجدة",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "لحظة ضعف / نجدة الآن",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = if (streakDays > 0) {
                            "اضغط لإنقاذ سريع (30 ثانية) • تذكّر صمودك $streakDays أيام"
                        } else {
                            "شاشة إنقاذ فورية 30 ثانية بآية ومهمة تشتيت وعدّاد استغفار"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyMoodCheckInCard(
    onSelectMood: (MoodType) -> Unit
) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "الحالة المزاجية",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "كيف حال قلبك اليوم؟",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "اختر شعورك لتصلك رسالة طمأنينة بآية وحديث صحيح",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MoodType.entries, key = { it.name }) { mood ->
                    Surface(
                        onClick = { onSelectMood(mood) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("mood_chip_${mood.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = mood.labelAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MercifulPrayerTrackerCard(
    prayerLog: DailyPrayerLog,
    persona: UserPersona,
    onUpdatePrayer: (PrayerName, PrayerStatus) -> Unit,
    onOpenWhyWePray: () -> Unit
) {
    val doneCount = prayerLog.completedCount()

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "صلواتي اليوم بأسلوب الرحمة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "أتممت $doneCount من 5 صلوات — لا تيأس وابدأ من الآن",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onOpenWhyWePray,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("why_we_pray_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = "لماذا نصلي؟",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("لماذا نصلي؟", style = MaterialTheme.typography.labelMedium)
                }
            }

            PrayerName.entries.forEach { prayer ->
                val currentStatus = prayerLog.statusFor(prayer)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "صلاة ${prayer.labelAr}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = currentStatus.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (currentStatus) {
                                    PrayerStatus.ON_TIME -> StatusOnTimeGreen
                                    PrayerStatus.LATE -> StatusLateAmber
                                    PrayerStatus.MISSED_MAKEUP -> StatusMakeupBlue
                                    PrayerStatus.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PrayerStatusChip(
                                label = "في وقتها",
                                icon = Icons.Rounded.CheckCircle,
                                selected = currentStatus == PrayerStatus.ON_TIME,
                                activeColor = StatusOnTimeGreen,
                                onClick = { onUpdatePrayer(prayer, PrayerStatus.ON_TIME) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prayer_${prayer.fieldKey}_ontime")
                            )
                            PrayerStatusChip(
                                label = "متأخر",
                                icon = Icons.Rounded.Schedule,
                                selected = currentStatus == PrayerStatus.LATE,
                                activeColor = StatusLateAmber,
                                onClick = { onUpdatePrayer(prayer, PrayerStatus.LATE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prayer_${prayer.fieldKey}_late")
                            )
                            PrayerStatusChip(
                                label = "سأقضيها",
                                icon = Icons.Rounded.Refresh,
                                selected = currentStatus == PrayerStatus.MISSED_MAKEUP,
                                activeColor = StatusMakeupBlue,
                                onClick = { onUpdatePrayer(prayer, PrayerStatus.MISSED_MAKEUP) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prayer_${prayer.fieldKey}_makeup")
                            )
                        }
                    }
                }
            }

            if (persona == UserPersona.YOUTH) {
                Text(
                    text = "تذكير شبابي: احرص على تكبيرة الإحرام في المسجد ولو في صلاة واحدة اليوم.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PrayerStatusChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(15.dp)
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor.copy(alpha = 0.18f),
            selectedLabelColor = activeColor,
            selectedLeadingIconColor = activeColor
        ),
        modifier = modifier.height(48.dp)
    )
}
