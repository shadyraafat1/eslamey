package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.content.RamadanHub
import com.example.data.content.RamadanPrefsStore
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Festive Ramadan Zina (garland bunting triangles, hanging glowing lanterns,
 * crescent moon, and twinkling stars) drawn purely on Canvas so it scales
 * crisply across all phones, foldables, and tablets with zero APK bloat.
 */
@Composable
fun RamadanZinaGarlandBanner(
    modifier: Modifier = Modifier,
    titleText: String = "أهلاً بنفحات الخير • رمضان والعيد"
) {
    val infinite = rememberInfiniteTransition(label = "ramadan_zina")
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lantern_glow"
    )
    val twinkle by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_twinkle"
    )

    val gold = Color(0xFFE6BE53)
    val goldDeep = Color(0xFFC4922A)
    val emerald = Color(0xFF0E5A46)
    val rubyAccent = Color(0xFFBA4A4A)
    val stringColor = Color(0xFFD8B25C).copy(alpha = 0.85f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF093126),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF06261E),
                            Color(0xFF0E4436),
                            Color(0xFF0A2E3B)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height

                        // Pre-build twinkling star Paths once per layout size (zero per-frame allocations)
                        val starCoords = listOf(
                            0.08f to 0.30f, 0.22f to 0.58f, 0.36f to 0.28f,
                            0.50f to 0.46f, 0.65f to 0.26f, 0.78f to 0.56f, 0.92f to 0.28f
                        )
                        val starPaths = starCoords.mapIndexed { idx, (fx, fy) ->
                            buildStarSparklePath(
                                center = Offset(w * fx, h * fy),
                                radius = if (idx % 3 == 0) 5.dp.toPx() else 3.2.dp.toPx()
                            )
                        }

                        // Pre-build draped garland string curve
                        val sagY = h * 0.34f
                        val stringPath = Path().apply {
                            moveTo(0f, h * 0.08f)
                            quadraticTo(w * 0.25f, sagY, w * 0.5f, h * 0.14f)
                            quadraticTo(w * 0.75f, sagY, w, h * 0.08f)
                        }
                        val stringStroke = Stroke(width = 1.6.dp.toPx())

                        // Pre-build festive triangular pennants
                        val flagCount = 14
                        val flagColors = listOf(gold, emerald, rubyAccent, goldDeep)
                        val flagPaths = (0 until flagCount).map { i ->
                            val t1 = i.toFloat() / flagCount
                            val t2 = (i + 1).toFloat() / flagCount
                            val x1 = w * t1
                            val x2 = w * t2
                            val y1 = garlandY(t1, h)
                            val y2 = garlandY(t2, h)
                            val midX = (x1 + x2) / 2f
                            val tipY = ((y1 + y2) / 2f) + 17.dp.toPx()
                            Path().apply {
                                moveTo(x1 + 2.dp.toPx(), y1)
                                lineTo(x2 - 2.dp.toPx(), y2)
                                lineTo(midX, tipY)
                                close()
                            } to flagColors[i % flagColors.size].copy(alpha = 0.88f)
                        }

                        val lanternSpecs = listOf(0.14f, 0.33f, 0.67f, 0.86f).mapIndexed { idx, fx ->
                            val anchorX = w * fx
                            val anchorY = garlandY(fx, h)
                            val cordLen = if (idx == 1 || idx == 2) 15.dp.toPx() else 24.dp.toPx()
                            Offset(anchorX, anchorY) to Offset(anchorX, anchorY + cordLen)
                        }
                        val moonCenter = Offset(w * 0.50f, h * 0.44f)
                        val moonRadius = 24.dp.toPx()

                        onDrawBehind {
                            starPaths.forEachIndexed { idx, path ->
                                val alpha = if (idx % 2 == 0) twinkle else (1.35f - twinkle).coerceIn(0.25f, 1f)
                                drawPath(path, color = Color(0xFFFFEBA8).copy(alpha = alpha))
                            }

                            drawPath(path = stringPath, color = stringColor, style = stringStroke)

                            flagPaths.forEach { (triPath, color) ->
                                drawPath(triPath, color = color)
                            }

                            lanternSpecs.forEach { (anchor, lanternTop) ->
                                drawLine(
                                    color = gold.copy(alpha = 0.8f),
                                    start = anchor,
                                    end = lanternTop,
                                    strokeWidth = 1.2.dp.toPx()
                                )
                                drawMiniLantern(
                                    topCenter = lanternTop,
                                    glowAlpha = glowAlpha,
                                    gold = gold
                                )
                            }

                            drawCircle(
                                color = gold.copy(alpha = 0.14f * glowAlpha),
                                radius = moonRadius,
                                center = moonCenter
                            )
                        }
                    }
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp, start = 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = "هلال رمضان",
                    tint = gold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = titleText,
                    fontFamily = AmiriFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF2C7)
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

private fun garlandY(t: Float, height: Float): Float {
    val startY = height * 0.08f
    val midY = height * 0.14f
    val sagY = height * 0.34f
    return if (t <= 0.5f) {
        val u = t * 2f
        (1 - u) * (1 - u) * startY + 2 * (1 - u) * u * sagY + u * u * midY
    } else {
        val u = (t - 0.5f) * 2f
        (1 - u) * (1 - u) * midY + 2 * (1 - u) * u * sagY + u * u * startY
    }
}

private fun DrawScope.drawMiniLantern(topCenter: Offset, glowAlpha: Float, gold: Color) {
    val bodyW = 12.dp.toPx()
    val bodyH = 16.dp.toPx()
    // Warm glow halo
    drawCircle(
        color = Color(0xFFFFD86B).copy(alpha = 0.28f * glowAlpha),
        radius = 15.dp.toPx(),
        center = Offset(topCenter.x, topCenter.y + bodyH * 0.55f)
    )
    // Cap
    drawRoundRect(
        color = gold,
        topLeft = Offset(topCenter.x - bodyW * 0.42f, topCenter.y),
        size = Size(bodyW * 0.84f, 3.5.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx())
    )
    // Glowing glass body
    drawRoundRect(
        color = Color(0xFFFFE58F).copy(alpha = 0.72f + 0.25f * glowAlpha),
        topLeft = Offset(topCenter.x - bodyW / 2f, topCenter.y + 3.dp.toPx()),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    // Frame outline
    drawRoundRect(
        color = gold,
        topLeft = Offset(topCenter.x - bodyW / 2f, topCenter.y + 3.dp.toPx()),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
    )
    // Base tip
    drawCircle(
        color = gold,
        radius = 2.dp.toPx(),
        center = Offset(topCenter.x, topCenter.y + bodyH + 4.dp.toPx())
    )
}

private fun buildStarSparklePath(center: Offset, radius: Float): Path {
    val path = Path()
    val points = 4
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) radius else radius * 0.35f
        val angle = Math.toRadians((i * 45.0) - 90.0)
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Dual side-by-side live ticking joyful countdown cards for Ramadan and the nearest Eid
 * (Eid al-Fitr or Eid al-Adha). Tapping either card opens the full Ramadan Hub screen.
 */
@Composable
fun RamadanAndEidCountdownRow(
    onOpenRamadanHub: () -> Unit,
    modifier: Modifier = Modifier,
    hijriOffsetOverride: Int? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val effectiveOffset = hijriOffsetOverride ?: remember { RamadanPrefsStore.loadHijriOffset(context) }
    var snapshot by remember(effectiveOffset) {
        mutableStateOf(RamadanHub.computeSnapshot(offsetDays = effectiveOffset))
    }

    LaunchedEffect(lifecycleOwner, effectiveOffset) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            snapshot = RamadanHub.computeSnapshot(offsetDays = effectiveOffset)
            while (true) {
                delay(1000L)
                snapshot = RamadanHub.computeSnapshot(offsetDays = effectiveOffset)
            }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Card 1: Ramadan Countdown
        Card(
            onClick = onOpenRamadanHub,
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.55f)),
            modifier = Modifier
                .weight(1f)
                .testTag("ramadan_countdown_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0C3D30).copy(alpha = 0.94f),
                                Color(0xFF07261E).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = "عدّاد رمضان",
                        tint = Color(0xFFF2D06B),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (snapshot.isCurrentlyRamadan) "رمضان كريم" else "باقي على رمضان",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF2D06B)
                    )
                }

                Text(
                    text = if (snapshot.isCurrentlyRamadan) {
                        "اليوم ${snapshot.ramadanDayNumber}"
                    } else {
                        "${snapshot.ramadanCountdown.days} يوم"
                    },
                    fontFamily = AmiriFontFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (snapshot.isCurrentlyRamadan) {
                        "اضغط لقسم رمضانيات"
                    } else {
                        snapshot.ramadanCountdown.clockText()
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFEBA8)
                )
            }
        }

        // Card 2: Eid Countdown
        Card(
            onClick = onOpenRamadanHub,
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, Color(0xFFE09A52).copy(alpha = 0.55f)),
            modifier = Modifier
                .weight(1f)
                .testTag("eid_countdown_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF4A2C12).copy(alpha = 0.94f),
                                Color(0xFF2B190A).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Celebration,
                        contentDescription = "عدّاد العيد",
                        tint = Color(0xFFFFCF7C),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (snapshot.upcomingEidNameAr.contains("الفطر")) "عيد الفطر" else "عيد الأضحى",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFCF7C)
                    )
                }

                Text(
                    text = "${snapshot.eidCountdown.days} يوم",
                    fontFamily = AmiriFontFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = snapshot.eidCountdown.clockText(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFE5B4)
                )
            }
        }
    }
}
