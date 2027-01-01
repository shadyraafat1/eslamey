package com.example.location

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.ULocale
import com.example.data.remote.AlAdhanData
import com.example.data.remote.AlAdhanDate
import com.example.data.remote.AlAdhanHijri
import com.example.data.remote.AlAdhanLocalizedText
import com.example.data.remote.AlAdhanTimings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

enum class AsrMadhab(val schoolId: Int, val labelAr: String, val descAr: String) {
    SHAFI(0, "الجمهور (شافعي/مالكي/حنبلي)", "ظل الشيء مثله"),
    HANAFI(1, "المذهب الحنفي", "ظل الشيء مثليه");

    companion object {
        fun fromSchoolId(id: Int): AsrMadhab = if (id == 1) HANAFI else SHAFI
    }
}

data class CalculationMethodOption(
    val id: Int,
    val nameAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaMinutesAfterMaghrib: Int? = null,
    val maghribMinutesAfterSunset: Int = 0
)

/**
 * Pure-Kotlin offline astronomical prayer-time calculator based on standard NOAA / PrayTimes
 * solar position equations. Enables 100% offline prayer display AND daily background alarm
 * recalculation without ever drifting when the user does not open the app or has no internet.
 */
object OfflinePrayerCalculator {

    val methods: List<CalculationMethodOption> = listOf(
        CalculationMethodOption(5, "الهيئة المصرية العامة للمساحة", fajrAngle = 19.5, ishaAngle = 17.5),
        CalculationMethodOption(4, "أم القرى — مكة المكرمة", fajrAngle = 18.5, ishaMinutesAfterMaghrib = 90),
        CalculationMethodOption(3, "رابطة العالم الإسلامي", fajrAngle = 18.0, ishaAngle = 17.0),
        CalculationMethodOption(2, "الجمعية الإسلامية لأمريكا الشمالية (ISNA)", fajrAngle = 15.0, ishaAngle = 15.0),
        CalculationMethodOption(1, "جامعة العلوم الإسلامية — كراتشي", fajrAngle = 18.0, ishaAngle = 18.0),
        CalculationMethodOption(9, "الكويت", fajrAngle = 18.0, ishaAngle = 17.5),
        CalculationMethodOption(10, "قطر", fajrAngle = 18.0, ishaMinutesAfterMaghrib = 90),
        CalculationMethodOption(16, "دبي / الإمارات", fajrAngle = 18.2, ishaAngle = 18.2),
        CalculationMethodOption(8, "منطقة الخليج", fajrAngle = 19.5, ishaMinutesAfterMaghrib = 90),
        CalculationMethodOption(13, "رئاسة الشؤون الدينية — تركيا", fajrAngle = 18.0, ishaAngle = 17.0),
        CalculationMethodOption(18, "تونس", fajrAngle = 18.0, ishaAngle = 18.0),
        CalculationMethodOption(19, "الجزائر", fajrAngle = 18.0, ishaAngle = 17.0),
        CalculationMethodOption(21, "المغرب", fajrAngle = 19.0, ishaAngle = 17.0),
        CalculationMethodOption(23, "وزارة الأوقاف — الأردن", fajrAngle = 18.0, ishaAngle = 18.0)
    )

    fun methodById(id: Int): CalculationMethodOption =
        methods.firstOrNull { it.id == id } ?: methods.first()

    /**
     * Computes prayer times for a specific calendar date, coordinates, timezone, method, and Asr madhab.
     */
    fun computeTimings(
        latitude: Double,
        longitude: Double,
        date: Calendar = Calendar.getInstance(),
        timeZone: TimeZone = date.timeZone,
        methodId: Int = 5,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        isRamadan: Boolean = false
    ): AlAdhanTimings {
        val localCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = date.timeInMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val year = localCal.get(Calendar.YEAR)
        val month = localCal.get(Calendar.MONTH) + 1
        val day = localCal.get(Calendar.DAY_OF_MONTH)
        val tzHours = timeZone.getOffset(localCal.timeInMillis) / 3_600_000.0

        val method = methodById(methodId)
        val jDate = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        // Initial seed day fractions
        var tFajr = 5.0 / 24.0
        var tSunrise = 6.0 / 24.0
        var tDhuhr = 12.0 / 24.0
        var tAsr = 13.0 / 24.0
        var tSunset = 18.0 / 24.0
        var tIsha = 18.0 / 24.0

        val asrFactor = if (madhab == AsrMadhab.HANAFI) 2.0 else 1.0

        // 2 iterations give sub-second convergence
        repeat(2) {
            val fajrH = sunAngleTime(jDate, latitude, method.fajrAngle, tFajr, ccw = true)
            val sunriseH = sunAngleTime(jDate, latitude, 0.833, tSunrise, ccw = true)
            val dhuhrH = midDay(jDate, tDhuhr)
            val asrH = asrTime(jDate, latitude, asrFactor, tAsr)
            val sunsetH = sunAngleTime(jDate, latitude, 0.833, tSunset, ccw = false)
            val ishaH = if (method.ishaAngle != null) {
                sunAngleTime(jDate, latitude, method.ishaAngle, tIsha, ccw = false)
            } else {
                sunsetH + ((if (method.id == 4 && isRamadan) 120 else (method.ishaMinutesAfterMaghrib ?: 90)) / 60.0)
            }

            if (!fajrH.isNaN()) tFajr = fajrH / 24.0
            if (!sunriseH.isNaN()) tSunrise = sunriseH / 24.0
            if (!dhuhrH.isNaN()) tDhuhr = dhuhrH / 24.0
            if (!asrH.isNaN()) tAsr = asrH / 24.0
            if (!sunsetH.isNaN()) tSunset = sunsetH / 24.0
            if (!ishaH.isNaN()) tIsha = ishaH / 24.0
        }

        val tzShift = tzHours - longitude / 15.0
        var fajr = tFajr * 24.0 + tzShift
        val sunrise = tSunrise * 24.0 + tzShift
        val dhuhr = tDhuhr * 24.0 + tzShift + (1.0 / 60.0) // +1 min safety margin past solar zenith
        val asr = tAsr * 24.0 + tzShift
        val sunset = tSunset * 24.0 + tzShift
        val maghrib = sunset + (method.maghribMinutesAfterSunset / 60.0)
        var isha = if (method.ishaAngle != null) {
            tIsha * 24.0 + tzShift
        } else {
            val mins = if (method.id == 4 && isRamadan) 120 else (method.ishaMinutesAfterMaghrib ?: 90)
            maghrib + mins / 60.0
        }

        // High-latitude angle-based adjustment (prevents NaN or abnormal Fajr/Isha above 48°N)
        val nightDuration = fixHour(sunrise - sunset)
        val fajrPortion = (method.fajrAngle / 60.0) * nightDuration
        if (fajr.isNaN() || timeDiff(fajr, sunrise) > fajrPortion) {
            fajr = sunrise - fajrPortion
        }
        if (method.ishaAngle != null) {
            val ishaPortion = (method.ishaAngle / 60.0) * nightDuration
            if (isha.isNaN() || timeDiff(sunset, isha) > ishaPortion) {
                isha = sunset + ishaPortion
            }
        }

        return AlAdhanTimings(
            fajr = formatHours24(fajr),
            sunrise = formatHours24(sunrise),
            dhuhr = formatHours24(dhuhr),
            asr = formatHours24(asr),
            maghrib = formatHours24(maghrib),
            isha = formatHours24(isha)
        )
    }

    /**
     * Builds a complete offline AlAdhanData snapshot (timings + Umm al-Qura Hijri date)
     * so the Prayer Screen displays accurate data immediately without internet.
     */
    fun computeOfflineData(
        latitude: Double,
        longitude: Double,
        timeZone: TimeZone = TimeZone.getDefault(),
        methodId: Int = 5,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        date: Calendar = Calendar.getInstance(timeZone),
        hijriOffsetDays: Int = 0
    ): AlAdhanData {
        val hijri = computeHijriDateAr(date.timeInMillis, hijriOffsetDays)
        val isRamadan = hijri.month.en.equals("Ramadan", ignoreCase = true) ||
            hijri.month.ar.contains("رمضان")
        val timings = computeTimings(
            latitude = latitude,
            longitude = longitude,
            date = date,
            timeZone = timeZone,
            methodId = methodId,
            madhab = madhab,
            isRamadan = isRamadan
        )
        val readable = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            this.timeZone = timeZone
        }.format(date.time)
        return AlAdhanData(
            timings = timings,
            date = AlAdhanDate(readable = readable, hijri = hijri)
        )
    }

    fun computeHijriDateAr(nowMillis: Long = System.currentTimeMillis(), offsetDays: Int = 0): AlAdhanHijri {
        return try {
            val adjusted = nowMillis + offsetDays.coerceIn(-2, 2) * 86_400_000L
            val uLocale = ULocale("ar@calendar=islamic-umalqura")
            val cal = IcuCalendar.getInstance(uLocale).apply { timeInMillis = adjusted }
            val day = cal.get(IcuCalendar.DAY_OF_MONTH)
            val monthIdx = cal.get(IcuCalendar.MONTH) // 0..11
            val year = cal.get(IcuCalendar.YEAR)
            val weekdayIdx = cal.get(IcuCalendar.DAY_OF_WEEK) // 1=Sun..7=Sat

            val monthsAr = listOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            )
            val monthsEn = listOf(
                "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
                "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
                "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
            )
            val weekdaysAr = mapOf(
                IcuCalendar.SUNDAY to "الأحد",
                IcuCalendar.MONDAY to "الاثنين",
                IcuCalendar.TUESDAY to "الثلاثاء",
                IcuCalendar.WEDNESDAY to "الأربعاء",
                IcuCalendar.THURSDAY to "الخميس",
                IcuCalendar.FRIDAY to "الجمعة",
                IcuCalendar.SATURDAY to "السبت"
            )
            AlAdhanHijri(
                day = day.toString(),
                year = year.toString(),
                weekday = AlAdhanLocalizedText(ar = weekdaysAr[weekdayIdx].orEmpty()),
                month = AlAdhanLocalizedText(
                    ar = monthsAr.getOrElse(monthIdx) { "" },
                    en = monthsEn.getOrElse(monthIdx) { "" }
                )
            )
        } catch (_: Exception) {
            AlAdhanHijri()
        }
    }

    private data class SunPosition(val declDeg: Double, val eqTHours: Double)

    private fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqT = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        return SunPosition(decl, eqT)
    }

    private fun midDay(jDate: Double, t: Double): Double {
        val eqT = sunPosition(jDate + t).eqTHours
        return fixHour(12.0 - eqT)
    }

    private fun sunAngleTime(jDate: Double, lat: Double, angleDeg: Double, t: Double, ccw: Boolean): Double {
        val decl = sunPosition(jDate + t).declDeg
        val noon = midDay(jDate, t)
        val numerator = -sinDeg(angleDeg) - sinDeg(decl) * sinDeg(lat)
        val denominator = cosDeg(decl) * cosDeg(lat)
        if (abs(denominator) < 1e-10) return Double.NaN
        val cosH = numerator / denominator
        if (cosH < -1.0 || cosH > 1.0) return Double.NaN
        val h = acosDeg(cosH) / 15.0
        return noon + if (ccw) -h else h
    }

    private fun asrTime(jDate: Double, lat: Double, factor: Double, t: Double): Double {
        val decl = sunPosition(jDate + t).declDeg
        val angleDeg = -acotDeg(factor + tanDeg(abs(lat - decl)))
        return sunAngleTime(jDate, lat, angleDeg, t, ccw = false)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun timeDiff(t1: Double, t2: Double): Double = fixHour(t2 - t1)

    private fun formatHours24(hours: Double): String {
        if (hours.isNaN()) return "00:00"
        val totalMinutes = (fixHour(hours + 0.5 / 60.0) * 60.0).roundToInt() % 1440
        val hh = (totalMinutes / 60) % 24
        val mm = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", hh, mm)
    }

    private fun sinDeg(d: Double): Double = sin(Math.toRadians(d))
    private fun cosDeg(d: Double): Double = cos(Math.toRadians(d))
    private fun tanDeg(d: Double): Double = tan(Math.toRadians(d))
    private fun asinDeg(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosDeg(x: Double): Double = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun atan2Deg(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))
    private fun acotDeg(x: Double): Double = Math.toDegrees(atan(1.0 / x))

    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(h: Double): Double = h - 24.0 * floor(h / 24.0)
}
