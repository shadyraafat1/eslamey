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

    // Verified default reciters with MP3Quran CDN servers (dynamically refreshed from MP3Quran API v3)
    val defaultReciters: List<ReciterOption> = listOf(
        ReciterOption(
            id = "alafasy",
            nameAr = "مشاري راشد العفاسي",
            styleAr = "حفص عن عاصم — مرتل",
            searchKeyword = "العفاسي",
            serverBaseUrl = "https://server8.mp3quran.net/afs/"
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
                val matched = response.reciters.firstOrNull { dto ->
                    dto.name.contains(fallback.searchKeyword)
                }
                val bestMoshaf = matched?.moshaf
                    ?.filter { it.surah_total >= 114 && it.server.isNotBlank() }
                    ?.firstOrNull { it.name.contains("مرتل") || it.name.contains("حفص") }
                    ?: matched?.moshaf?.firstOrNull { it.surah_total >= 114 && it.server.isNotBlank() }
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
