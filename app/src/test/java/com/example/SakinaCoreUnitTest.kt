package com.example

import com.example.data.content.AdhkarLibrary
import com.example.data.content.AuthenticContent
import com.example.data.content.ContentModerationFilter
import com.example.data.content.OfflineQuranCatalog
import com.example.data.model.MoodType
import com.example.data.model.UserPersona
import com.example.data.remote.PrayerTimesClient
import com.example.location.AsrMadhab
import com.example.location.LocationQiblaHelper
import com.example.location.OfflinePrayerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SakinaCoreUnitTest {

    private fun parseMinutes(hhmm: String): Int {
        val parts = hhmm.substringBefore(" ").split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    @Test
    fun offlineQuranCatalog_has114SurahsAnd6236Ayahs() {
        val surahs = OfflineQuranCatalog.allSurahs
        assertEquals(114, surahs.size)
        assertEquals(1, surahs.first().number)
        assertEquals(114, surahs.last().number)
        assertEquals(6236, surahs.sumOf { it.numberOfAyahs })
    }

    @Test
    fun basmalahStripping_preservesFatihaAndTawbah_stripsOthers() {
        val uthmaniBasmalah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        assertEquals(
            uthmaniBasmalah,
            OfflineQuranCatalog.stripLeadingBasmalahIfPresent(1, 1, uthmaniBasmalah)
        )
        assertEquals(
            "بَرَآءَةٌ مِّنَ ٱللَّهِ",
            OfflineQuranCatalog.stripLeadingBasmalahIfPresent(9, 1, "بَرَآءَةٌ مِّنَ ٱللَّهِ")
        )
        assertEquals(
            "الٓمٓ",
            OfflineQuranCatalog.stripLeadingBasmalahIfPresent(2, 1, "$uthmaniBasmalah الٓمٓ")
        )
        assertEquals(
            "قُلْ هُوَ ٱللَّهُ أَحَدٌ",
            OfflineQuranCatalog.stripLeadingBasmalahIfPresent(112, 1, "$uthmaniBasmalah قُلْ هُوَ ٱللَّهُ أَحَدٌ")
        )
        assertEquals(
            "$uthmaniBasmalah test",
            OfflineQuranCatalog.stripLeadingBasmalahIfPresent(2, 2, "$uthmaniBasmalah test")
        )
    }

    @Test
    fun offlinePrayerCalculator_cairoJan1_isAccurateAndOrdered() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JANUARY, 1, 12, 0, 0)
        }
        val shafi = OfflinePrayerCalculator.computeTimings(
            latitude = 30.0444,
            longitude = 31.2357,
            date = cal,
            timeZone = tz,
            methodId = 5,
            madhab = AsrMadhab.SHAFI
        )
        val hanafi = OfflinePrayerCalculator.computeTimings(
            latitude = 30.0444,
            longitude = 31.2357,
            date = cal,
            timeZone = tz,
            methodId = 5,
            madhab = AsrMadhab.HANAFI
        )

        val fajr = parseMinutes(shafi.fajr)
        val sunrise = parseMinutes(shafi.sunrise)
        val dhuhr = parseMinutes(shafi.dhuhr)
        val asrShafi = parseMinutes(shafi.asr)
        val asrHanafi = parseMinutes(hanafi.asr)
        val maghrib = parseMinutes(shafi.maghrib)
        val isha = parseMinutes(shafi.isha)

        assertTrue("Chronological order failed: $shafi", fajr < sunrise && sunrise < dhuhr && dhuhr < asrShafi && asrShafi < maghrib && maghrib < isha)
        assertTrue("Cairo Jan 1 Fajr expected ~05:15-05:28, got ${shafi.fajr}", fajr in (5 * 60 + 10)..(5 * 60 + 30))
        assertTrue("Cairo Jan 1 Maghrib expected ~17:00-17:15, got ${shafi.maghrib}", maghrib in (16 * 60 + 58)..(17 * 60 + 20))
        val asrDiff = asrHanafi - asrShafi
        assertTrue("Hanafi Asr should be 30-65m after Shafi Asr, got $asrDiff min", asrDiff in 30..65)
    }

    @Test
    fun offlinePrayerCalculator_makkahUmmAlQura_respects90And120MinIsha() {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MARCH, 15, 12, 0, 0)
        }
        val regular = OfflinePrayerCalculator.computeTimings(
            latitude = 21.4225,
            longitude = 39.8262,
            date = cal,
            timeZone = tz,
            methodId = 4,
            isRamadan = false
        )
        val ramadan = OfflinePrayerCalculator.computeTimings(
            latitude = 21.4225,
            longitude = 39.8262,
            date = cal,
            timeZone = tz,
            methodId = 4,
            isRamadan = true
        )
        assertEquals(90, parseMinutes(regular.isha) - parseMinutes(regular.maghrib))
        assertEquals(120, parseMinutes(ramadan.isha) - parseMinutes(ramadan.maghrib))
    }

    @Test
    fun offlinePrayerCalculator_londonSummerSolstice_handlesHighLatitudeSafely() {
        val tz = TimeZone.getTimeZone("Europe/London")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JUNE, 21, 12, 0, 0)
        }
        val london = OfflinePrayerCalculator.computeTimings(
            latitude = 51.5074,
            longitude = -0.1278,
            date = cal,
            timeZone = tz,
            methodId = 3
        )
        val fajr = parseMinutes(london.fajr)
        val sunrise = parseMinutes(london.sunrise)
        val dhuhr = parseMinutes(london.dhuhr)
        val asr = parseMinutes(london.asr)
        val maghrib = parseMinutes(london.maghrib)
        val isha = parseMinutes(london.isha)
        assertTrue("High-lat London summer order failed: $london", fajr < sunrise && sunrise < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha)
    }

    @Test
    fun qiblaBearingAndDistance_forCairoAndRiyadh_areAccurate() {
        val cairoBearing = LocationQiblaHelper.calculateQiblaBearing(30.0444, 31.2357)
        val cairoDistKm = LocationQiblaHelper.calculateDistanceToKaabaKm(30.0444, 31.2357)
        assertTrue("Cairo Qibla should be ~136°, got $cairoBearing", cairoBearing in 134f..138f)
        assertTrue("Cairo distance should be ~1285km, got $cairoDistKm", cairoDistKm in 1250..1320)

        val riyadhBearing = LocationQiblaHelper.calculateQiblaBearing(24.7136, 46.6753)
        assertTrue("Riyadh Qibla should be ~244°, got $riyadhBearing", riyadhBearing in 241f..248f)
    }

    @Test
    fun contentModerationFilter_blocksObfuscatedProfanityLinksAndPhones() {
        assertNotNull(ContentModerationFilter.validateMessage("راسلني على 01012345678", 480))
        assertNotNull(ContentModerationFilter.validateMessage("ادخل https://example.com الآن", 480))
        assertNotNull(ContentModerationFilter.validateMessage("انت حـمَار وغـبي", 480))
        assertNotNull(ContentModerationFilter.validateMessage("تواصل على t.me/testuser", 480))

        assertNull(ContentModerationFilter.validateMessage("اللهم اشرح صدري ويسر أمري يا رب", 480))
        assertNull(ContentModerationFilter.validateMessage("أشعر ببعض الضيق اليوم وأحتاج دعوة بظهر الغيب بالثبات", 480))
    }

    @Test
    fun adhkarLibrary_hasVerifiedSourcesGradesAndRealHumanAudio() {
        val all = AdhkarLibrary.allAdhkar
        assertTrue("Expected comprehensive adhkar library", all.size >= 70)
        all.forEach { item ->
            assertTrue("Missing source on ${item.id}", item.source.isNotBlank())
            assertTrue("Missing grade on ${item.id}", item.grade.isNotBlank())
            assertTrue("Missing text on ${item.id}", item.text.isNotBlank())
            item.audioUrl?.let { url ->
                assertTrue("Audio URL must be HTTPS on ${item.id}: $url", url.startsWith("https://"))
                assertTrue("Reciter name missing on ${item.id}", item.audioReciterAr.isNotBlank())
            }
        }
        val withAudio = all.count { it.audioUrl != null }
        assertTrue("At least 90% of adhkar should have real human audio ($withAudio/${all.size})", withAudio * 10 >= all.size * 9)
    }

    @Test
    fun ninetyNineNames_safetyAndCompletenessChecks() {
        val stripDiacritics = Regex("[\u064B-\u065F\u0670]")
        val names = AdhkarLibrary.ninetyNineNames
        assertEquals(99, names.size)
        val forbiddenStandaloneVocatives = setOf("الضار", "المذل", "المنتقم", "الخافض", "المميت", "القابض")
        names.filter { stripDiacritics.replace(it.nameAr, "") in forbiddenStandaloneVocatives }.forEach { item ->
            assertNull("Name ${item.nameAr} must NOT have standalone vocative!", item.vocativeFormAr)
        }
        val rahman = names.firstOrNull { stripDiacritics.replace(it.nameAr, "") == "الرحمن" }
        assertNotNull(rahman)
        assertTrue(rahman!!.isEstablishedInQuranOrSahih)
        assertTrue(rahman.verifiedVerses.isNotEmpty())
    }

    @Test
    fun prayerCitiesAndSalawatAudio_integrityChecks() {
        val dubai = PrayerTimesClient.cityById("dubai")
        assertEquals(16, dubai.method)
        PrayerTimesClient.cities.forEach { city ->
            assertTrue(city.latitude in -90.0..90.0)
            assertTrue(city.longitude in -180.0..180.0)
            assertTrue(city.timeZoneId.isNotBlank())
        }
        val bundledSalawat = PrayerTimesClient.salawatReciters.count { it.bundledRawResId != null }
        assertTrue("Expected at least 3 bundled offline human Salawat voices, got $bundledSalawat", bundledSalawat >= 3)

        val day4Verse = AuthenticContent.sevenDayPlanForHabit("التسويف").first { it.day == 4 }.verse
        assertTrue("Expected sukun on فَارْغَبْ in Day 4 verse: $day4Verse", day4Verse.contains("فَارْغَبْ"))
    }

    @Test
    fun quranReciters_includeIslamSobhiAndAbdulrahmanMossadWithValidUrls() {
        val reciters = com.example.data.remote.QuranNetworkClient.defaultReciters
        val islam = reciters.firstOrNull { it.id == "islam_sobhi" }
        val mossad = reciters.firstOrNull { it.id == "abdulrahman_mossad" }
        assertNotNull("Islam Sobhi must be present", islam)
        assertNotNull("Abdulrahman Mossad must be present", mossad)

        assertNull("Islam Sobhi should have all 114 surahs", islam!!.availableSurahs)
        assertTrue(islam.hasSurah(1))
        assertTrue(islam.hasSurah(37))
        assertTrue(islam.hasSurah(65))
        assertTrue(islam.buildSurahUrl(1).startsWith("https://"))
        assertTrue(islam.buildSurahUrl(37).endsWith("/037.mp3"))

        assertTrue(mossad!!.hasSurah(2))
        assertTrue(mossad.hasSurah(67))
        assertFalse(mossad.hasSurah(1))
        assertEquals(3, mossad.nextAvailableSurah(2))
        assertEquals(114, mossad.previousAvailableSurah(2))
        assertTrue(mossad.buildSurahUrl(67).endsWith("/067.mp3"))
    }
}
