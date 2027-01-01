package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.location.LocationQiblaHelper
import com.example.location.ResolvedUserLocation
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.StatusOnTimeGreen
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaCompassScreen(
    onApplyGpsToPrayerTimes: (ResolvedUserLocation) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(LocationQiblaHelper.hasLocationPermission(context))
    }
    var isResolvingLocation by remember { mutableStateOf(false) }
    var resolvedLocation by remember {
        mutableStateOf(LocationQiblaHelper.loadSavedLocation(context))
    }
    var locationNotice by remember { mutableStateOf<String?>(null) }

    // Use saved GPS location immediately if available; fall back to Cairo until GPS resolves
    val activeLat = resolvedLocation?.latitude ?: 30.0444
    val activeLng = resolvedLocation?.longitude ?: 31.2357
    val activeLabel = resolvedLocation?.labelAr ?: "القاهرة (الافتراضي — اضغط لتحديد موقعك بالـ GPS)"

    val qiblaBearing = remember(activeLat, activeLng) {
        LocationQiblaHelper.calculateQiblaBearing(activeLat, activeLng)
    }
    val distanceKm = remember(activeLat, activeLng) {
        LocationQiblaHelper.calculateDistanceToKaabaKm(activeLat, activeLng)
    }
    val magneticDeclination = remember(activeLat, activeLng) {
        LocationQiblaHelper.magneticDeclinationDegrees(activeLat, activeLng)
    }
    val directionText = remember(qiblaBearing) {
        LocationQiblaHelper.directionLabelAr(qiblaBearing)
    }

    var deviceAzimuth by remember { mutableFloatStateOf(0f) }
    var hasCompassSensor by remember { mutableStateOf(true) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var wasAligned by remember { mutableStateOf(false) }

    fun resolveGpsNow() {
        isResolvingLocation = true
        locationNotice = null
        scope.launch {
            val loc = LocationQiblaHelper.fetchCurrentLocation(context)
            isResolvingLocation = false
            if (loc != null) {
                resolvedLocation = loc
                onApplyGpsToPrayerTimes(loc)
                locationNotice = "تم تحديد موقعك بدقة وضبط القبلة ومواقيت الصلاة على: ${loc.labelAr}"
            } else {
                locationNotice = "تعذر قراءة إشارة الـ GPS حالياً. تأكد من تفعيل خدمة الموقع على الجهاز."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it } || LocationQiblaHelper.hasLocationPermission(context)
        hasLocationPermission = granted
        if (granted) {
            resolveGpsNow()
        } else {
            locationNotice = "لم يتم منح إذن الموقع؛ يمكنك الاستمرار بالبوصلة أو منح الإذن لاحقاً."
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission && resolvedLocation == null) {
            resolveGpsNow()
        }
    }

    // Real Android Hardware Compass Sensor Listener (corrected to True North via GeomagneticField)
    DisposableEffect(context, magneticDeclination) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
            hasCompassSensor = false
            onDispose {}
        } else {
            hasCompassSensor = true
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            val rotMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            var hasGravity = false
            var hasMagnet = false
            var smoothedAzimuth = 0f

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawMagneticAzimuth: Float = when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                            SensorManager.getOrientation(rotMatrix, orientation)
                            ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }

                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                            if (!hasMagnet) return
                            if (!SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) return
                            SensorManager.getOrientation(rotMatrix, orientation)
                            ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }

                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasMagnet = true
                            if (!hasGravity) return
                            if (!SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) return
                            SensorManager.getOrientation(rotMatrix, orientation)
                            ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }

                        else -> return
                    }

                    // Convert Magnetic North heading to True North using local Geomagnetic declination
                    val rawTrueAzimuth = (rawMagneticAzimuth + magneticDeclination + 360f) % 360f

                    // Shortest-angle low-pass smoothing
                    var delta = rawTrueAzimuth - smoothedAzimuth
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    smoothedAzimuth = (smoothedAzimuth + delta * 0.18f + 360f) % 360f
                    deviceAzimuth = smoothedAzimuth
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    val type = sensor?.type
                    if (type == Sensor.TYPE_MAGNETIC_FIELD || type == Sensor.TYPE_ROTATION_VECTOR) {
                        sensorAccuracy = accuracy
                    }
                }
            }

            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val relativeQiblaAngle = ((qiblaBearing - deviceAzimuth) + 360f) % 360f
    val angularError = minOf(relativeQiblaAngle, 360f - relativeQiblaAngle)
    val isAligned = hasCompassSensor && angularError <= 6f

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("بوصلة القبلة والـ GPS", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "تحديد اتجاه الكعبة المشرفة بحساسات الجهاز",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("qibla_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة"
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Location & GPS Sync Card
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
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "الموقع",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "زاوية القبلة: ${qiblaBearing.toInt()}° ($directionText) • المسافة للكعبة: $distanceKm كم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "التصحيح المغناطيسي للشمال الحقيقي: ${"%+.1f".format(magneticDeclination)}°",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (hasLocationPermission) {
                                    resolveGpsNow()
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            enabled = !isResolvingLocation,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("qibla_locate_gps_button")
                        ) {
                            if (isResolvingLocation) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("جاري تحديد موقعك عبر الـ GPS...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("تحديد موقعي بالـ GPS وضبط المواقيت")
                            }
                        }

                        locationNotice?.let { notice ->
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 2. Interactive Compass Dial
            item {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val outlineColor = MaterialTheme.colorScheme.outline
                val surfaceColor = MaterialTheme.colorScheme.surface
                val alignedGreen = StatusOnTimeGreen

                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (isAligned) 2.5.dp else 1.dp,
                        color = if (isAligned) alignedGreen else outlineColor.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_compass_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isAligned) {
                                alignedGreen.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Explore,
                                    contentDescription = null,
                                    tint = if (isAligned) alignedGreen else primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        !hasCompassSensor -> "زاوية القبلة الدقيقة من الشمال: ${qiblaBearing.toInt()}° ($directionText)"
                                        isAligned -> "أنت متجه الآن نحو القبلة تماماً — تقبّل الله صلاتك!"
                                        else -> "أدِر الهاتف برفق حتى يتطابق السهم الذهبي مع الأعلى"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isAligned) alignedGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)

                                // Outer halo when aligned
                                if (isAligned) {
                                    drawCircle(
                                        color = alignedGreen.copy(alpha = 0.14f),
                                        radius = radius,
                                        center = center
                                    )
                                }

                                // Outer compass ring
                                drawCircle(
                                    color = surfaceColor,
                                    radius = radius * 0.92f,
                                    center = center
                                )
                                drawCircle(
                                    color = if (isAligned) alignedGreen else primaryColor.copy(alpha = 0.45f),
                                    radius = radius * 0.92f,
                                    center = center,
                                    style = Stroke(width = 4.dp.toPx())
                                )

                                // Rotating degree ticks synced with device North
                                rotate(degrees = -deviceAzimuth, pivot = center) {
                                    for (deg in 0 until 360 step 10) {
                                        val isMajor = deg % 90 == 0
                                        val isMedium = deg % 30 == 0
                                        val rad = Math.toRadians(deg.toDouble() - 90.0)
                                        val outerR = radius * 0.87f
                                        val innerR = when {
                                            isMajor -> radius * 0.72f
                                            isMedium -> radius * 0.78f
                                            else -> radius * 0.82f
                                        }
                                        val start = Offset(
                                            x = center.x + (innerR * cos(rad)).toFloat(),
                                            y = center.y + (innerR * sin(rad)).toFloat()
                                        )
                                        val end = Offset(
                                            x = center.x + (outerR * cos(rad)).toFloat(),
                                            y = center.y + (outerR * sin(rad)).toFloat()
                                        )
                                        drawLine(
                                            color = if (deg == 0) Color(0xFFDC2626) else outlineColor.copy(
                                                alpha = if (isMajor) 0.9f else 0.45f
                                            ),
                                            start = start,
                                            end = end,
                                            strokeWidth = if (isMajor) 3.dp.toPx() else 1.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }

                                // Qibla golden pointer needle
                                val needleAngle = if (hasCompassSensor) relativeQiblaAngle else qiblaBearing
                                rotate(degrees = needleAngle, pivot = center) {
                                    val needleColor = if (isAligned) alignedGreen else secondaryColor
                                    val tipPath = Path().apply {
                                        moveTo(center.x, center.y - radius * 0.70f)
                                        lineTo(center.x - 14.dp.toPx(), center.y)
                                        lineTo(center.x + 14.dp.toPx(), center.y)
                                        close()
                                    }
                                    drawPath(path = tipPath, color = needleColor)

                                    val tailPath = Path().apply {
                                        moveTo(center.x, center.y + radius * 0.42f)
                                        lineTo(center.x - 10.dp.toPx(), center.y)
                                        lineTo(center.x + 10.dp.toPx(), center.y)
                                        close()
                                    }
                                    drawPath(path = tailPath, color = outlineColor.copy(alpha = 0.35f))

                                    // Kaaba square emblem near tip
                                    drawCircle(
                                        color = Color(0xFF111827),
                                        radius = 12.dp.toPx(),
                                        center = Offset(center.x, center.y - radius * 0.74f)
                                    )
                                    drawCircle(
                                        color = Color(0xFFD4AF37),
                                        radius = 12.dp.toPx(),
                                        center = Offset(center.x, center.y - radius * 0.74f),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }

                                // Center cap
                                drawCircle(
                                    color = primaryColor,
                                    radius = 9.dp.toPx(),
                                    center = center
                                )
                            }
                        }

                        if (!hasCompassSensor) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SensorsOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "هذا الجهاز لا يحتوي على حساس بوصلة مغناطيسية؛ السهم يعرض زاوية القبلة الفلكية الدقيقة (${qiblaBearing.toInt()}° من الشمال الحقيقي).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        } else {
                            if (sensorAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                                sensorAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qibla_calibration_warning")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = "تنبيه معايرة البوصلة",
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "دقة البوصلة منخفضة بسبب تشويش مغناطيسي! أبعد الهاتف عن المعادن والمغناطيس وحرّكه على شكل رقم 8 في الهواء لإعادة المعايرة.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "لأفضل دقة، ضع الهاتف مسطحاً بعيداً عن المعادن وحرّكه على شكل رقم 8 عند الحاجة للمعايرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "﴿فَوَلِّ وَجْهَكَ شَطْرَ الْمَسْجِدِ الْحَرَامِ﴾",
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "(سورة البقرة • الآية ١٤٤)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
