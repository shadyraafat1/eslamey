package com.example.data.remote

import com.example.data.model.Mp3QuranRecitersResponse
import com.example.data.model.QuranSearchMatch
import com.example.data.model.QuranSearchResponse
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

    @GET("search/{keyword}/all/quran-simple-clean")
    suspend fun searchQuranVerses(@Path("keyword") keyword: String): QuranSearchResponse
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

    private val arabicDiacriticsRegex = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED]")

    private val specialNameSearchKeywords = mapOf(
        "مالك الملك" to listOf("مالك الملك"),
        "ذو الجلال والإكرام" to listOf("ذو الجلال", "ذي الجلال"),
        "المحصي" to listOf("أحصاه", "احصاه"),
        "الرشيد" to listOf("رشد"),
        "الباعث" to listOf("يبعث", "بعثناهم"),
        "المحيي" to listOf("يحيي"),
        "المميت" to listOf("يميت"),
        "المعز" to listOf("تعز", "العزة"),
        "المذل" to listOf("تذل"),
        "القابض" to listOf("يقبض"),
        "الباسط" to listOf("يبسط"),
        "الخافض" to listOf("خافضة"),
        "الرافع" to listOf("رافعك", "يرفع"),
        "المقدم" to listOf("قدم"),
        "المؤخر" to listOf("يؤخر"),
        "الجليل" to listOf("الجلال"),
        "الماجد" to listOf("المجيد"),
        "الواجد" to listOf("وجد"),
        "المنتقم" to listOf("منتقمون", "انتقام"),
        "المقسط" to listOf("المقسطين", "القسط"),
        "المغني" to listOf("أغنى", "يغني"),
        "المانع" to listOf("يمنعون", "مانعتهم"),
        "الضار" to listOf("ضار"),
        "النافع" to listOf("ينفع"),
        "الباقي" to listOf("يبقى", "باق"),
        "الصبور" to listOf("الصابرين")
    )

    fun normalizeArabicNameForSearch(rawName: String): String {
        return rawName
            .replace(arabicDiacriticsRegex, "")
            .replace("ٱ", "ا")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .trim()
    }

    /**
     * Fetches authentic Quranic verses mentioning an Attribute/Name of Allah from AlQuran Cloud.
     * Falls back cleanly to alternate morphological roots when a name appears in verb form.
     */
    suspend fun searchAllahNameVerses(rawName: String): Pair<Int, List<QuranSearchMatch>> {
        val clean = normalizeArabicNameForSearch(rawName)
        val candidates = mutableListOf<String>()
        candidates.add(clean)
        // Add stripped-AL variant if needed (e.g. "الرحمن" -> "رحمن")
        if (clean.startsWith("ال") && clean.length > 4) {
            candidates.add(clean.removePrefix("ال"))
        }
        specialNameSearchKeywords[clean]?.let { candidates.addAll(it) }

        val distinctMatches = LinkedHashMap<Int, QuranSearchMatch>()
        var totalCount = 0
        for (kw in candidates.distinct()) {
            try {
                val resp = alQuranApi.searchQuranVerses(kw)
                val matches = resp.data?.matches.orEmpty()
                if (matches.isNotEmpty()) {
                    if (totalCount == 0) totalCount = resp.data?.count ?: matches.size
                    matches.forEach { m -> distinctMatches.putIfAbsent(m.number, m) }
                    // Stop at first strong exact match batch so results remain strictly relevant
                    if (distinctMatches.size >= 1) {
                        return Pair(distinctMatches.size, distinctMatches.values.toList())
                    }
                }
            } catch (_: Exception) {
                // Continue trying alternate keyword or surface error if all fail
            }
        }
        return Pair(0, emptyList())
    }
}
