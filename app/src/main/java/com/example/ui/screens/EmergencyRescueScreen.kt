package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.content.AuthenticContent
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldMidnight
import com.example.ui.theme.GoldChampagne
import kotlinx.coroutines.delay

@Composable
fun EmergencyRescueScreen(
    streakDays: Int,
    onRescueCompleted: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val haptics = LocalHapticFeedback.current
    val prompt = remember { AuthenticContent.rescuePrompts.random() }
    var secondsLeft by remember { mutableIntStateOf(30) }
    var istighfarCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val progress by animateFloatAsState(
        targetValue = secondsLeft / 30f,
        animationSpec = tween(durationMillis = 500),
        label = "rescue_timer_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A241E), EmeraldMidnight, Color(0xFF05130F))
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إنقاذ لحظة الضعف",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldChampagne
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("rescue_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق شاشة الإنقاذ",
                        tint = Color.White
                    )
                }
            }

            // Streak reminder pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GoldChampagne.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = GoldChampagne,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (streakDays > 0) {
                            "لا تُضيّع تعبك! لقد صمدت $streakDays أيام حتى الآن"
                        } else {
                            "هذه اللحظة هي بداية انتصارك الأول — اصمد 30 ثانية فقط"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF7E7B4)
                    )
                }
            }

            // 30-Second Calming Countdown Ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(136.dp)
            ) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    color = GoldChampagne,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    strokeWidth = 8.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (secondsLeft > 0) "$secondsLeft" else "تم!",
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (secondsLeft > 0) "ثانية للتنفس" else "هدأت الموجة",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB5D2C8)
                    )
                }
            }

            // Moving Quranic Verse Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10342A)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = prompt.verse,
                        fontFamily = AmiriFontFamily,
                        fontSize = 24.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldChampagne,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = prompt.verseRef,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFB5D2C8)
                    )
                }
            }

            // Immediate Action Task
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF143C31)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SelfImprovement,
                        contentDescription = null,
                        tint = Color(0xFF6EE7B7),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "مهمة فورية الآن: ${prompt.immediateActionTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = prompt.immediateActionDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0E5DD)
                        )
                    }
                }
            }

            // Interactive 10x Istighfar Counter
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E2C24)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "عدّاد الاستغفار السريع (10 مرات)",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Surface(
                        onClick = {
                            if (istighfarCount < 10) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                istighfarCount++
                            }
                        },
                        shape = CircleShape,
                        color = if (istighfarCount >= 10) Color(0xFF1B8A5A) else GoldChampagne,
                        modifier = Modifier
                            .size(92.dp)
                            .testTag("rescue_istighfar_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$istighfarCount / 10",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (istighfarCount >= 10) Color.White else Color(0xFF1C1500)
                                )
                                Text(
                                    text = if (istighfarCount >= 10) "أحسنت" else "استغفر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (istighfarCount >= 10) Color.White else Color(0xFF1C1500)
                                )
                            }
                        }
                    }
                    Text(
                        text = "أستغفر الله العظيم الذي لا إله إلا هو الحي القيوم وأتوب إليه",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC3DDD4),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Button(
                onClick = onRescueCompleted,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1B8A5A),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("rescue_complete_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "الحمد لله، تجاوزت لحظة الضعف بسلام",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Text(
                text = "تنبيه لطيف: هذا الدعم الإيماني عونٌ لك في لحظة الضعف، ولا يغني عن استشارة مختص نفسي أو طبيب عند استمرار الضيق أو الأزمات.",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9AC2B5),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}
