package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.squareup.moshi.JsonClass

enum class UserPersona(val labelAr: String, val subtitleAr: String) {
    YOUTH("شاب", "ثيم زمردي ذهبي • خطاب عملي محفز"),
    GIRL("بنت", "ثيم باستيل هادئ • أسلوب نبوي لطيف"),
    KIDS("طفل", "وضع الأطفال • شجرة الحسنات وقصص الأنبياء");

    companion object {
        fun fromRaw(raw: String?): UserPersona =
            entries.firstOrNull { it.name == raw } ?: YOUTH
    }
}

enum class PrayerName(val labelAr: String, val fieldKey: String) {
    FAJR("الفجر", "fajr"),
    DHUHR("الظهر", "dhuhr"),
    ASR("العصر", "asr"),
    MAGHRIB("المغرب", "maghrib"),
    ISHA("العشاء", "isha")
}

enum class PrayerStatus(val labelAr: String) {
    NONE("لم تُسجل بعد"),
    ON_TIME("صليت في وقتها"),
    LATE("صليتها متأخر"),
    MISSED_MAKEUP("فاتتني وسأقضيها الآن");

    companion object {
        fun fromRaw(raw: String?): PrayerStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MoodType(val labelAr: String) {
    HAPPY("سعيد وممتن"),
    SAD("حزين"),
    ANXIOUS("قلقان"),
    UPSET("متضايق"),
    APATHY("أشعر بالفتور"),
    REPENTANCE("أذنبت وأريد التوبة");

    companion object {
        fun fromRaw(raw: String?): MoodType =
            entries.firstOrNull { it.name == raw } ?: HAPPY
    }
}

enum class SupportRoom(val labelAr: String, val anonymousAlias: String) {
    UNIFIED("غرفة الفضفضة الموحدة", "مجهول"),
    YOUTH("غرفة الفضفضة الموحدة", "مجهول"),
    GIRL("غرفة الفضفضة الموحدة", "مجهول");

    companion object {
        fun fromPersona(@Suppress("UNUSED_PARAMETER") persona: UserPersona): SupportRoom = UNIFIED
    }
}

// --- FIRESTORE DATA MODELS (1:1 PARITY WITH firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val persona: String = UserPersona.YOUTH.name,
    val darkMode: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val quranMinutesPerDay: Long = 15L,
    val quranPagesCompleted: Long = 0L,
    val lastReadSurah: Long = 1L,
    val goodDeedsPoints: Long = 0L,
    val tasbihTotalCount: Long = 0L,
    val remindersEnabled: Boolean = true,
    val prayerCityId: String = "cairo",
    val adhanNotificationsEnabled: Boolean = false,
    val selectedMuezzinId: String = "alafasy",
    val salawatEnabled: Boolean = true,
    val salawatIntervalMinutes: Long = 30L,
    val salawatVoiceEnabled: Boolean = true,
    val salawatPhraseIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun personaEnum(): UserPersona = UserPersona.fromRaw(persona)
}

@Keep
@IgnoreExtraProperties
data class DailyPrayerLog(
    @DocumentId val id: String = "",
    val fajr: String = PrayerStatus.NONE.name,
    val dhuhr: String = PrayerStatus.NONE.name,
    val asr: String = PrayerStatus.NONE.name,
    val maghrib: String = PrayerStatus.NONE.name,
    val isha: String = PrayerStatus.NONE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusFor(prayer: PrayerName): PrayerStatus = when (prayer) {
        PrayerName.FAJR -> PrayerStatus.fromRaw(fajr)
        PrayerName.DHUHR -> PrayerStatus.fromRaw(dhuhr)
        PrayerName.ASR -> PrayerStatus.fromRaw(asr)
        PrayerName.MAGHRIB -> PrayerStatus.fromRaw(maghrib)
        PrayerName.ISHA -> PrayerStatus.fromRaw(isha)
    }

    fun completedCount(): Int = PrayerName.entries.count {
        val st = statusFor(it)
        st == PrayerStatus.ON_TIME || st == PrayerStatus.LATE
    }
}

@Keep
@IgnoreExtraProperties
data class MoodCheckIn(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val moodType: String = MoodType.HAPPY.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitPlan(
    @DocumentId val id: String = "",
    val habitName: String = "",
    val completedDays: List<Long> = emptyList(),
    val streakDays: Long = 0L,
    val rescueCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val room: String = SupportRoom.YOUTH.name,
    val content: String = "",
    val reportCount: Long = 0L,
    val reportedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DuaRequest(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val visibility: String = "COMMUNITY",
    val content: String = "",
    val ameenCount: Long = 0L,
    val ameenByUids: List<String> = emptyList(),
    val reportCount: Long = 0L,
    val reportedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- ALQURAN CLOUD & MP3QURAN API MODELS ---

@JsonClass(generateAdapter = true)
data class SurahListResponse(
    val code: Int = 200,
    val status: String = "",
    val data: List<SurahSummary> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SurahSummary(
    val number: Int = 1,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val numberOfAyahs: Int = 0,
    val revelationType: String = ""
)

@JsonClass(generateAdapter = true)
data class SurahDetailResponse(
    val code: Int = 200,
    val status: String = "",
    val data: SurahDetail? = null
)

@JsonClass(generateAdapter = true)
data class SurahDetail(
    val number: Int = 1,
    val name: String = "",
    val englishName: String = "",
    val revelationType: String = "",
    val numberOfAyahs: Int = 0,
    val ayahs: List<AyahItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AyahItem(
    val number: Int = 1,
    val text: String = "",
    val numberInSurah: Int = 1,
    val juz: Int = 1,
    val page: Int = 1
)

@JsonClass(generateAdapter = true)
data class QuranSearchResponse(
    val code: Int = 200,
    val status: String = "",
    val data: QuranSearchData? = null
)

@JsonClass(generateAdapter = true)
data class QuranSearchData(
    val count: Int = 0,
    val matches: List<QuranSearchMatch> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranSearchMatch(
    val number: Int = 1,
    val text: String = "",
    val numberInSurah: Int = 1,
    val surah: QuranSearchSurah = QuranSearchSurah()
)

@JsonClass(generateAdapter = true)
data class QuranSearchSurah(
    val number: Int = 1,
    val name: String = "",
    val englishName: String = ""
)

@JsonClass(generateAdapter = true)
data class Mp3QuranRecitersResponse(
    val reciters: List<Mp3QuranReciterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Mp3QuranReciterDto(
    val id: Int = 0,
    val name: String = "",
    val moshaf: List<Mp3QuranMoshafDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Mp3QuranMoshafDto(
    val id: Int = 0,
    val name: String = "",
    val server: String = "",
    val surah_total: Int = 0,
    val surah_list: String = ""
)

data class ReciterOption(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val searchKeyword: String,
    val serverBaseUrl: String,
    val availableSurahs: Set<Int>? = null,
    val customSurahUrls: Map<Int, String> = emptyMap()
) {
    fun hasSurah(surahNumber: Int): Boolean =
        availableSurahs == null || surahNumber in availableSurahs

    fun nextAvailableSurah(from: Int): Int {
        if (availableSurahs.isNullOrEmpty()) return if (from >= 114) 1 else from + 1
        val sorted = availableSurahs.sorted()
        return sorted.firstOrNull { it > from } ?: sorted.first()
    }

    fun previousAvailableSurah(from: Int): Int {
        if (availableSurahs.isNullOrEmpty()) return if (from <= 1) 114 else from - 1
        val sorted = availableSurahs.sorted()
        return sorted.lastOrNull { it < from } ?: sorted.last()
    }

    fun buildSurahUrl(surahNumber: Int): String {
        customSurahUrls[surahNumber]?.let { return it }
        val cleanBase = if (serverBaseUrl.endsWith("/")) serverBaseUrl else "$serverBaseUrl/"
        val padded = surahNumber.toString().padStart(3, '0')
        return "$cleanBase$padded.mp3"
    }
}
