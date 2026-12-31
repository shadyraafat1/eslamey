package com.example.data.remote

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
    val method: Int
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
    val audioUrl: String
)

interface AlAdhanApi {
    @GET("timingsByCity")
    suspend fun getTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int
    ): AlAdhanResponse

    @GET("timings")
    suspend fun getTimingsByCoordinates(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 5
    ): AlAdhanResponse
}

object PrayerTimesClient {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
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
        PrayerCityOption("cairo", "القاهرة", "مصر", "Cairo", "Egypt", 5),
        PrayerCityOption("alexandria", "الإسكندرية", "مصر", "Alexandria", "Egypt", 5),
        PrayerCityOption("makkah", "مكة المكرمة", "السعودية", "Makkah", "Saudi Arabia", 4),
        PrayerCityOption("madinah", "المدينة المنورة", "السعودية", "Madinah", "Saudi Arabia", 4),
        PrayerCityOption("riyadh", "الرياض", "السعودية", "Riyadh", "Saudi Arabia", 4),
        PrayerCityOption("jeddah", "جدة", "السعودية", "Jeddah", "Saudi Arabia", 4),
        PrayerCityOption("dubai", "دبي", "الإمارات", "Dubai", "United Arab Emirates", 8),
        PrayerCityOption("doha", "الدوحة", "قطر", "Doha", "Qatar", 10),
        PrayerCityOption("kuwait", "الكويت", "الكويت", "Kuwait", "Kuwait", 9),
        PrayerCityOption("amman", "عمّان", "الأردن", "Amman", "Jordan", 23),
        PrayerCityOption("rabat", "الرباط", "المغرب", "Rabat", "Morocco", 21),
        PrayerCityOption("algiers", "الجزائر", "الجزائر", "Algiers", "Algeria", 19),
        PrayerCityOption("tunis", "تونس", "تونس", "Tunis", "Tunisia", 18)
    )

    val muezzins: List<MuezzinOption> = listOf(
        MuezzinOption(
            id = "alafasy",
            nameAr = "الشيخ مشاري راشد العفاسي",
            styleAr = "صوت عذب وهادئ — الكويت",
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
     * Real human studio recordings of Surah Al-Ahzab Ayah 56 (آية الصلاة على النبي ﷺ):
     * ﴿إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا﴾
     * Hosted by EveryAyah — zero synthetic TTS.
     */
    val salawatReciters: List<SalawatAudioOption> = listOf(
        SalawatAudioOption(
            id = "alafasy_salawat",
            reciterNameAr = "الشيخ مشاري راشد العفاسي",
            subtitleAr = "تلاوة حقيقية لآية الصلاة على النبي ﷺ (الأحزاب: 56)",
            audioUrl = "https://everyayah.com/data/Alafasy_128kbps/033056.mp3"
        ),
        SalawatAudioOption(
            id = "muaiqly_salawat",
            reciterNameAr = "الشيخ ماهر المعيقلي",
            subtitleAr = "تلاوة حقيقية خاشعة لآية الصلاة على النبي ﷺ",
            audioUrl = "https://everyayah.com/data/MaherAlMuaiqly128kbps/033056.mp3"
        ),
        SalawatAudioOption(
            id = "husary_salawat",
            reciterNameAr = "الشيخ محمود خليل الحصري",
            subtitleAr = "تلاوة حقيقية متقنة بالتجويد الصحيح",
            audioUrl = "https://everyayah.com/data/Husary_128kbps/033056.mp3"
        ),
        SalawatAudioOption(
            id = "minshawy_salawat",
            reciterNameAr = "الشيخ محمد صديق المنشاوي",
            subtitleAr = "تلاوة حقيقية مؤثرة ومطمئنة للقلب",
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
