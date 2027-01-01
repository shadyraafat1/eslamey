package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class ResolvedUserLocation(
    val latitude: Double,
    val longitude: Double,
    val labelAr: String,
    val countryCode: String? = null,
    val calculationMethod: Int = 5
)

object LocationQiblaHelper {
    // Exact coordinates of the Holy Kaaba, Makkah Al-Mukarramah
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206

    private const val PREFS_LOC = "sakina_saved_location"
    private const val KEY_LAT = "lat"
    private const val KEY_LNG = "lng"
    private const val KEY_LABEL = "label_ar"
    private const val KEY_COUNTRY = "country_code"
    private const val KEY_METHOD = "calc_method"
    private const val KEY_MANUAL_MODE = "prefer_manual_city"
    private const val KEY_CUSTOM_METHOD = "user_custom_calc_method"
    private const val KEY_ASR_SCHOOL = "user_asr_school"

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Unified country-to-method mapping aligned with PrayerTimesClient.cities.
     */
    fun calculationMethodForCountry(countryCode: String?): Int {
        return when (countryCode?.uppercase(Locale.US)) {
            "EG", "SD", "LY", "SY", "LB", "PS" -> 5 // Egyptian General Authority of Survey
            "SA", "YE", "BH", "OM" -> 4 // Umm Al-Qura University, Makkah
            "KW" -> 9 // Kuwait
            "QA" -> 10 // Qatar
            "AE" -> 16 // Dubai / UAE
            "JO" -> 23 // Ministry of Awqaf, Jordan
            "MA" -> 21 // Morocco
            "DZ" -> 19 // Algeria
            "TN" -> 18 // Tunisia
            "TR" -> 13 // Diyanet, Turkey
            "PK", "IN", "BD", "AF" -> 1 // Karachi
            "US", "CA" -> 2 // ISNA
            else -> 3 // Muslim World League
        }
    }

    fun isManualCityPreferred(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_MANUAL_MODE, false)
    }

    fun setManualCityPreferred(context: Context, manual: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_MANUAL_MODE, manual).apply()
    }

    fun loadAsrMadhab(context: Context): AsrMadhab {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        return AsrMadhab.fromSchoolId(prefs.getInt(KEY_ASR_SCHOOL, 0))
    }

    fun saveAsrMadhab(context: Context, madhab: AsrMadhab) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_ASR_SCHOOL, madhab.schoolId).apply()
    }

    /**
     * Returns user's custom calculation method override, or null when using automatic per-city/country method.
     */
    fun loadCustomCalculationMethod(context: Context): Int? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        val raw = prefs.getInt(KEY_CUSTOM_METHOD, -1)
        return if (raw > 0) raw else null
    }

    fun saveCustomCalculationMethod(context: Context, methodId: Int?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_CUSTOM_METHOD, methodId ?: -1).apply()
    }

    fun saveResolvedLocation(context: Context, loc: ResolvedUserLocation) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LAT, loc.latitude.toString())
            .putString(KEY_LNG, loc.longitude.toString())
            .putString(KEY_LABEL, loc.labelAr)
            .putString(KEY_COUNTRY, loc.countryCode.orEmpty())
            .putInt(KEY_METHOD, loc.calculationMethod)
            .putBoolean(KEY_MANUAL_MODE, false)
            .apply()
    }

    fun loadSavedLocation(context: Context): ResolvedUserLocation? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        val lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull() ?: return null
        val lng = prefs.getString(KEY_LNG, null)?.toDoubleOrNull() ?: return null
        val label = prefs.getString(KEY_LABEL, null) ?: return null
        val country = prefs.getString(KEY_COUNTRY, null)?.takeIf { it.isNotBlank() }
        val method = prefs.getInt(KEY_METHOD, calculationMethodForCountry(country))
        return ResolvedUserLocation(
            latitude = lat,
            longitude = lng,
            labelAr = label,
            countryCode = country,
            calculationMethod = method
        )
    }

    fun clearSavedLocation(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_LAT)
            .remove(KEY_LNG)
            .remove(KEY_LABEL)
            .remove(KEY_COUNTRY)
            .remove(KEY_METHOD)
            .putBoolean(KEY_MANUAL_MODE, true)
            .apply()
    }

    fun clearAllPreferences(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_LOC, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    /**
     * Exact Great-Circle initial bearing (0..360° clockwise from True North) toward the Kaaba.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val deltaLon = Math.toRadians(KAABA_LNG - longitude)

        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
        val bearingDeg = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return bearingDeg.toFloat()
    }

    /**
     * Returns local magnetic declination in degrees (East positive, West negative) so
     * Magnetic North compass readings are converted accurately to True North.
     */
    fun magneticDeclinationDegrees(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Float = 0f,
        timeMillis: Long = System.currentTimeMillis()
    ): Float {
        return try {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                altitudeMeters,
                timeMillis
            ).declination
        } catch (_: Exception) {
            0f
        }
    }

    /**
     * Haversine great-circle distance to the Kaaba in kilometers.
     */
    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LNG - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusKm * c).toInt()
    }

    fun directionLabelAr(degrees: Float): String {
        val d = ((degrees % 360f) + 360f) % 360f
        return when {
            d < 22.5f || d >= 337.5f -> "الشمال"
            d < 67.5f -> "الشمال الشرقي"
            d < 112.5f -> "الشرق"
            d < 157.5f -> "الجنوب الشرقي"
            d < 202.5f -> "الجنوب"
            d < 247.5f -> "الجنوب الغربي"
            d < 292.5f -> "الغرب"
            else -> "الشمال الغربي"
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): ResolvedUserLocation? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val bestLastKnown: Location? = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            try {
                if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
            } catch (_: Exception) {
                null
            }
        }.maxByOrNull { it.time }

        val freshLocation: Location? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = when {
                manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> null
            }
            if (provider != null) {
                withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine { cont ->
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        try {
                            manager.getCurrentLocation(
                                provider,
                                signal,
                                context.mainExecutor
                            ) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            } else {
                null
            }
        } else {
            null
        }

        val finalLoc = freshLocation ?: bestLastKnown ?: return null
        val (label, countryCode) = reverseGeocodeCityAndCountryAr(context, finalLoc.latitude, finalLoc.longitude)
        val method = calculationMethodForCountry(countryCode)
        val resolved = ResolvedUserLocation(
            latitude = finalLoc.latitude,
            longitude = finalLoc.longitude,
            labelAr = label,
            countryCode = countryCode,
            calculationMethod = method
        )
        saveResolvedLocation(context, resolved)
        return resolved
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeCityAndCountryAr(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Pair<String, String?> = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext Pair("موقعك الحالي (GPS)", null)
            val geocoder = Geocoder(context, Locale("ar"))
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            val addr = addresses?.firstOrNull()
            val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
            val country = addr?.countryName
            val code = addr?.countryCode
            val label = when {
                !city.isNullOrBlank() && !country.isNullOrBlank() -> "$city، $country"
                !city.isNullOrBlank() -> city
                !country.isNullOrBlank() -> country
                else -> "موقعك الحالي (GPS)"
            }
            Pair(label, code)
        } catch (_: Exception) {
            Pair("موقعك الحالي (GPS)", null)
        }
    }
}
