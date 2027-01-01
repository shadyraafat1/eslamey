package com.example.data.remote

import com.example.data.model.Mp3QuranRecitersResponse
import com.example.data.model.ReciterOption
import com.example.data.model.SurahDetailResponse
import com.example.data.model.SurahListResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface AlQuranCloudApi {
    @GET("surah")
    suspend fun getAllSurahs(): SurahListResponse

    @GET("surah/{number}/quran-uthmani")
    suspend fun getSurahUthmani(@Path("number") surahNumber: Int): SurahDetailResponse

    @GET("surah/{number}/ar.muyassar")
    suspend fun getSurahTafsirMuyassar(@Path("number") surahNumber: Int): SurahDetailResponse
}

interface Mp3QuranApi {
    @GET("reciters")
    suspend fun getReciters(@Query("language") language: String = "ar"): Mp3QuranRecitersResponse
}

object QuranNetworkClient {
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

    val alQuranApi: AlQuranCloudApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/v1/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlQuranCloudApi::class.java)
    }

    val mp3QuranApi: Mp3QuranApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.mp3quran.net/api/v3/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(Mp3QuranApi::class.java)
    }

    private val abdulrahmanMossadSurahUrls: Map<Int, String> = mapOf(
        2 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/002-003.mp3",
        3 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/003-003.mp3",
        5 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/005-001.mp3",
        7 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/007-001.mp3",
        10 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/010-001.mp3",
        11 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/011.mp3",
        13 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/013-003.mp3",
        14 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/014-001.mp3",
        15 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/015.mp3",
        16 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/016-002.mp3",
        17 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/017.mp3",
        19 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/019-003.mp3",
        21 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/021-001.mp3",
        23 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/023-001.mp3",
        24 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/024-001.mp3",
        25 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/025-002.mp3",
        27 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/027-001.mp3",
        29 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/029-002.mp3",
        30 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/030-001.mp3",
        32 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/032.mp3",
        39 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/039-001.mp3",
        49 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/049.mp3",
        67 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/067.mp3",
        73 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/073.mp3",
        78 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/078.mp3",
        87 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/087.mp3",
        88 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/088.mp3",
        93 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/093.mp3",
        94 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/094.mp3",
        95 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/095.mp3",
        100 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/100.mp3",
        101 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/101.mp3",
        107 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/107.mp3",
        112 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/112.mp3",
        113 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/113.mp3",
        114 to "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/114.mp3"
    )

    private val islamSobhiExtraSurahUrls: Map<Int, String> = mapOf(
        37 to "https://media.way2quran.com/islam-sobhi/hafs-an-asim/037.mp3",
        39 to "https://media.way2quran.com/islam-sobhi/hafs-an-asim/039.mp3",
        40 to "https://media.way2quran.com/islam-sobhi/hafs-an-asim/040.mp3",
        45 to "https://media.way2quran.com/islam-sobhi/hafs-an-asim/045.mp3",
        65 to "https://media.way2quran.com/islam-sobhi/hafs-an-asim/065.mp3"
    )

    // Verified default reciters with MP3Quran / Way2Quran CDN servers (dynamically refreshed from MP3Quran API v3)
    val defaultReciters: List<ReciterOption> = listOf(
        ReciterOption(
            id = "alafasy",
            nameAr = "مشاري راشد العفاسي",
            styleAr = "حفص عن عاصم — مرتل",
            searchKeyword = "العفاسي",
            serverBaseUrl = "https://server8.mp3quran.net/afs/"
        ),
        ReciterOption(
            id = "islam_sobhi",
            nameAr = "إسلام صبحي",
            styleAr = "حفص عن عاصم — مرتل (114 سورة)",
            searchKeyword = "إسلام صبحي",
            serverBaseUrl = "https://cdn.mp3quran.net/audio/islam-sobhi/r1/",
            availableSurahs = null,
            customSurahUrls = islamSobhiExtraSurahUrls
        ),
        ReciterOption(
            id = "abdulrahman_mossad",
            nameAr = "عبد الرحمن مسعد",
            styleAr = "حفص عن عاصم — 36 سورة مختارة",
            searchKeyword = "عبد الرحمن مسعد",
            serverBaseUrl = "https://media.way2quran.com/abdul-rahman-musaad/hafs-an-asim/",
            availableSurahs = abdulrahmanMossadSurahUrls.keys,
            customSurahUrls = abdulrahmanMossadSurahUrls
        ),
        ReciterOption(
            id = "minshawi",
            nameAr = "محمد صديق المنشاوي",
            styleAr = "حفص عن عاصم — مرتل",
            searchKeyword = "المنشاوي",
            serverBaseUrl = "https://server10.mp3quran.net/minsh/"
        ),
        ReciterOption(
            id = "abdulbasit",
            nameAr = "عبدالباسط عبدالصمد",
            styleAr = "حفص عن عاصم — مرتل",
            searchKeyword = "عبدالباسط",
            serverBaseUrl = "https://server7.mp3quran.net/basit/"
        ),
        ReciterOption(
            id = "muaiqly",
            nameAr = "ماهر المعيقلي",
            styleAr = "حفص عن عاصم — مرتل",
            searchKeyword = "المعيقلي",
            serverBaseUrl = "https://server12.mp3quran.net/maher/"
        ),
        ReciterOption(
            id = "dosari",
            nameAr = "ياسر الدوسري",
            styleAr = "حفص عن عاصم — مرتل",
            searchKeyword = "الدوسري",
            serverBaseUrl = "https://server11.mp3quran.net/yasser/"
        )
    )

    suspend fun fetchLiveReciters(): List<ReciterOption> {
        return try {
            val response = mp3QuranApi.getReciters("ar")
            defaultReciters.map { fallback ->
                if (fallback.availableSurahs != null && fallback.customSurahUrls.isNotEmpty()) {
                    return@map fallback
                }
                val minRequiredSurahs = if (fallback.customSurahUrls.isNotEmpty()) 100 else 114
                val matched = response.reciters.firstOrNull { dto ->
                    dto.name.contains(fallback.searchKeyword)
                }
                val bestMoshaf = matched?.moshaf
                    ?.filter { it.surah_total >= minRequiredSurahs && it.server.isNotBlank() }
                    ?.firstOrNull { it.name.contains("مرتل") || it.name.contains("حفص") }
                    ?: matched?.moshaf?.firstOrNull { it.surah_total >= minRequiredSurahs && it.server.isNotBlank() }
                if (bestMoshaf != null) {
                    fallback.copy(serverBaseUrl = bestMoshaf.server)
                } else {
                    fallback
                }
            }
        } catch (_: Exception) {
            defaultReciters
        }
    }
}
