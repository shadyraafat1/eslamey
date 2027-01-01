package com.example.data.remote

import androidx.annotation.RawRes
import com.example.R
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AlAdhanResponse(
    val code: Int = 200,
    val status: String = "",
    val data: AlAdhanData? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanData(
    val timings: AlAdhanTimings = AlAdhanTimings(),
    val date: AlAdhanDate = AlAdhanDate()
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimings(
    @Json(name = "Fajr") val fajr: String = "05:00",
    @Json(name = "Sunrise") val sunrise: String = "06:30",
    @Json(name = "Dhuhr") val dhuhr: String = "12:00",
    @Json(name = "Asr") val asr: String = "15:15",
    @Json(name = "Maghrib") val maghrib: String = "17:45",
    @Json(name = "Isha") val isha: String = "19:10"
)

@JsonClass(generateAdapter = true)
data class AlAdhanDate(
    val readable: String = "",
    val hijri: AlAdhanHijri = AlAdhanHijri()
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijri(
    val day: String = "",
    val year: String = "",
    val weekday: AlAdhanLocalizedText = AlAdhanLocalizedText(),
    val month: AlAdhanLocalizedText = AlAdhanLocalizedText()
)

@JsonClass(generateAdapter = true)
data class AlAdhanLocalizedText(
    val ar: String = "",
    val en: String = ""
)

data class PrayerCityOption(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val apiCity: String,
    val apiCountry: String,
    val method: Int,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

data class MuezzinOption(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val audioUrl: String
)

data class SalawatAudioOption(
    val id: String,
    val reciterNameAr: String,
    val subtitleAr: String,
    val audioUrl: String,
    @RawRes val bundledRawResId: Int? = null
)

interface AlAdhanApi {
    @GET("timingsByCity")
    suspend fun getTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int,
        @Query("school") school: Int = 0
    ): AlAdhanResponse

    @GET("timings")
    suspend fun getTimingsByCoordinates(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 5,
        @Query("school") school: Int = 0
    ): AlAdhanResponse
}

object PrayerTimesClient {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val api: AlAdhanApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/v1/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlAdhanApi::class.java)
    }

    val cities: List<PrayerCityOption> = listOf(
        PrayerCityOption("cairo", "القاهرة", "مصر", "Cairo", "Egypt", 5, 30.0444, 31.2357, "Africa/Cairo"),
        PrayerCityOption("alexandria", "الإسكندرية", "مصر", "Alexandria", "Egypt", 5, 31.2001, 29.9187, "Africa/Cairo"),
        PrayerCityOption("makkah", "مكة المكرمة", "السعودية", "Makkah", "Saudi Arabia", 4, 21.4225, 39.8262, "Asia/Riyadh"),
        PrayerCityOption("madinah", "المدينة المنورة", "السعودية", "Madinah", "Saudi Arabia", 4, 24.4672, 39.6111, "Asia/Riyadh"),
        PrayerCityOption("riyadh", "الرياض", "السعودية", "Riyadh", "Saudi Arabia", 4, 24.7136, 46.6753, "Asia/Riyadh"),
        PrayerCityOption("jeddah", "جدة", "السعودية", "Jeddah", "Saudi Arabia", 4, 21.4858, 39.1925, "Asia/Riyadh"),
        PrayerCityOption("dubai", "دبي", "الإمارات", "Dubai", "United Arab Emirates", 16, 25.2048, 55.2708, "Asia/Dubai"),
        PrayerCityOption("doha", "الدوحة", "قطر", "Doha", "Qatar", 10, 25.2854, 51.5310, "Asia/Qatar"),
        PrayerCityOption("kuwait", "الكويت", "الكويت", "Kuwait", "Kuwait", 9, 29.3759, 47.9774, "Asia/Kuwait"),
        PrayerCityOption("amman", "عمّان", "الأردن", "Amman", "Jordan", 23, 31.9454, 35.9284, "Asia/Amman"),
        PrayerCityOption("rabat", "الرباط", "المغرب", "Rabat", "Morocco", 21, 34.0209, -6.8416, "Africa/Casablanca"),
        PrayerCityOption("algiers", "الجزائر", "الجزائر", "Algiers", "Algeria", 19, 36.7538, 3.0588, "Africa/Algiers"),
        PrayerCityOption("tunis", "تونس", "تونس", "Tunis", "Tunisia", 18, 36.8065, 10.1815, "Africa/Tunis")
    )

    val muezzins: List<MuezzinOption> = listOf(
        MuezzinOption(
            id = "alafasy",
            nameAr = "الشيخ مشاري راشد العفاسي",
            styleAr = "صوت عذب وهادئ — مدمج أوفلاين افتراضياً",
            audioUrl = "https://cdn.aladhan.com/audio/adhans/a9.mp3"
        ),
        MuezzinOption(
            id = "makkah",
            nameAr = "أذان الحرم المكي",
            styleAr = "مقام حجازي روحاني — مكة المكرمة",
            audioUrl = "https://cdn.aladhan.com/audio/adhans/a1.mp3"
        ),
        MuezzinOption(
            id = "mustafa_ozcan",
            nameAr = "الحافظ مصطفى أوزجان",
            styleAr = "نبرة خاشعة بديعة",
            audioUrl = "https://cdn.aladhan.com/audio/adhans/a2.mp3"
        ),
        MuezzinOption(
            id = "madinah",
            nameAr = "أذان المسجد النبوي",
            styleAr = "أسلوب مدني مؤثر",
            audioUrl = "https://cdn.aladhan.com/audio/adhans/a4.mp3"
        ),
        MuezzinOption(
            id = "fajr_calm",
            nameAr = "أذان الفجر النديّ",
            styleAr = "صوت فجري هادئ ومطمئن",
            audioUrl = "https://cdn.aladhan.com/audio/adhans/a7.mp3"
        )
    )

    /**
     * Real human-recorded Salawat voices (both direct spoken Salawat from Hisn al-Muslim
     * and studio Quran recitations of Surah Al-Ahzab Ayah 56 from EveryAyah).
     * Top 3 options are bundled in res/raw so Salawat works 100% offline immediately.
     */
    val salawatReciters: List<SalawatAudioOption> = listOf(
        SalawatAudioOption(
            id = "salawat_short_hisn",
            reciterNameAr = "«اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ»",
            subtitleAr = "صوت حقيقي مباشر (الشيخ حمد الدريهم) • مدمج أوفلاين",
            audioUrl = "https://www.hisnmuslim.com/audio/ar/98.mp3",
            bundledRawResId = R.raw.salawat_short
        ),
        SalawatAudioOption(
            id = "salawat_ibrahimiyyah_hisn",
            reciterNameAr = "الصلاة الإبراهيمية كاملة بصوت حقيقي",
            subtitleAr = "الشيخ حمد الدريهم — حصن المسلم • مدمج أوفلاين",
            audioUrl = "https://www.hisnmuslim.com/audio/ar/53.mp3",
            bundledRawResId = R.raw.salawat_ibrahimiyyah
        ),
        SalawatAudioOption(
            id = "alafasy_salawat",
            reciterNameAr = "الشيخ مشاري راشد العفاسي",
            subtitleAr = "تلاوة آية الصلاة على النبي ﷺ (الأحزاب: 56) • مدمج أوفلاين",
            audioUrl = "https://everyayah.com/data/Alafasy_128kbps/033056.mp3",
            bundledRawResId = R.raw.salawat_ayah_alafasy
        ),
        SalawatAudioOption(
            id = "salawat_hadith_hisn",
            reciterNameAr = "حديث: «من صلى عليّ صلاة صلى الله عليه بها عشراً»",
            subtitleAr = "صوت حقيقي (الشيخ حمد الدريهم — حصن المسلم)",
            audioUrl = "https://www.hisnmuslim.com/audio/ar/219.mp3"
        ),
        SalawatAudioOption(
            id = "muaiqly_salawat",
            reciterNameAr = "الشيخ ماهر المعيقلي",
            subtitleAr = "تلاوة حقيقية خاشعة لآية الصلاة على النبي ﷺ (الأحزاب: 56)",
            audioUrl = "https://everyayah.com/data/MaherAlMuaiqly128kbps/033056.mp3"
        ),
        SalawatAudioOption(
            id = "husary_salawat",
            reciterNameAr = "الشيخ محمود خليل الحصري",
            subtitleAr = "تلاوة حقيقية متقنة بالتجويد الصحيح (الأحزاب: 56)",
            audioUrl = "https://everyayah.com/data/Husary_128kbps/033056.mp3"
        ),
        SalawatAudioOption(
            id = "minshawy_salawat",
            reciterNameAr = "الشيخ محمد صديق المنشاوي",
            subtitleAr = "تلاوة حقيقية مؤثرة ومطمئنة للقلب (الأحزاب: 56)",
            audioUrl = "https://everyayah.com/data/Minshawy_Murattal_128kbps/033056.mp3"
        )
    )

    fun cityById(id: String?): PrayerCityOption =
        cities.firstOrNull { it.id == id } ?: cities.first()

    fun muezzinById(id: String?): MuezzinOption =
        muezzins.firstOrNull { it.id == id } ?: muezzins.first()

    fun salawatByIndex(index: Int): SalawatAudioOption =
        salawatReciters[index.coerceIn(0, salawatReciters.lastIndex)]
}
