package com.example.data.content

import com.example.data.model.SurahDetail
import com.example.data.model.SurahSummary

/**
 * Embedded static catalog of all 114 Surahs of the Noble Quran (6,236 total Ayahs)
 * so the Quran Surah list is always available 100% offline with zero network dependency.
 * Also provides accurate Basmalah prefix stripping for AlQuran Cloud `quran-uthmani`
 * responses, which prepend Basmalah onto Ayah 1 of Surahs 2..114 (except Surah 9).
 */
object OfflineQuranCatalog {

    val allSurahs: List<SurahSummary> = listOf(
        SurahSummary(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Faatiha", "The Opening", 7, "Meccan"),
        SurahSummary(2, "سُورَةُ البَقَرَةِ", "Al-Baqara", "The Cow", 286, "Medinan"),
        SurahSummary(3, "سُورَةُ آلِ عِمۡرَانَ", "Aal-i-Imraan", "The Family of Imraan", 200, "Medinan"),
        SurahSummary(4, "سُورَةُ النِّسَاءِ", "An-Nisaa", "The Women", 176, "Medinan"),
        SurahSummary(5, "سُورَةُ المَائـِدَةِ", "Al-Maaida", "The Table", 120, "Medinan"),
        SurahSummary(6, "سُورَةُ الأَنۡعَامِ", "Al-An'aam", "The Cattle", 165, "Meccan"),
        SurahSummary(7, "سُورَةُ الأَعۡرَافِ", "Al-A'raaf", "The Heights", 206, "Meccan"),
        SurahSummary(8, "سُورَةُ الأَنفَالِ", "Al-Anfaal", "The Spoils of War", 75, "Medinan"),
        SurahSummary(9, "سُورَةُ التَّوۡبَةِ", "At-Tawba", "The Repentance", 129, "Medinan"),
        SurahSummary(10, "سُورَةُ يُونُسَ", "Yunus", "Jonas", 109, "Meccan"),
        SurahSummary(11, "سُورَةُ هُودٍ", "Hud", "Hud", 123, "Meccan"),
        SurahSummary(12, "سُورَةُ يُوسُفَ", "Yusuf", "Joseph", 111, "Meccan"),
        SurahSummary(13, "سُورَةُ الرَّعۡدِ", "Ar-Ra'd", "The Thunder", 43, "Medinan"),
        SurahSummary(14, "سُورَةُ إِبۡرَاهِيمَ", "Ibrahim", "Abraham", 52, "Meccan"),
        SurahSummary(15, "سُورَةُ الحِجۡرِ", "Al-Hijr", "The Rock", 99, "Meccan"),
        SurahSummary(16, "سُورَةُ النَّحۡلِ", "An-Nahl", "The Bee", 128, "Meccan"),
        SurahSummary(17, "سُورَةُ الإِسۡرَاءِ", "Al-Israa", "The Night Journey", 111, "Meccan"),
        SurahSummary(18, "سُورَةُ الكَهۡفِ", "Al-Kahf", "The Cave", 110, "Meccan"),
        SurahSummary(19, "سُورَةُ مَرۡيَمَ", "Maryam", "Mary", 98, "Meccan"),
        SurahSummary(20, "سُورَةُ طه", "Taa-Haa", "Taa-Haa", 135, "Meccan"),
        SurahSummary(21, "سُورَةُ الأَنبِيَاءِ", "Al-Anbiyaa", "The Prophets", 112, "Meccan"),
        SurahSummary(22, "سُورَةُ الحَجِّ", "Al-Hajj", "The Pilgrimage", 78, "Medinan"),
        SurahSummary(23, "سُورَةُ المُؤۡمِنُونَ", "Al-Muminoon", "The Believers", 118, "Meccan"),
        SurahSummary(24, "سُورَةُ النُّورِ", "An-Noor", "The Light", 64, "Medinan"),
        SurahSummary(25, "سُورَةُ الفُرۡقَانِ", "Al-Furqaan", "The Criterion", 77, "Meccan"),
        SurahSummary(26, "سُورَةُ الشُّعَرَاءِ", "Ash-Shu'araa", "The Poets", 227, "Meccan"),
        SurahSummary(27, "سُورَةُ النَّمۡلِ", "An-Naml", "The Ant", 93, "Meccan"),
        SurahSummary(28, "سُورَةُ القَصَصِ", "Al-Qasas", "The Stories", 88, "Meccan"),
        SurahSummary(29, "سُورَةُ العَنكَبُوتِ", "Al-Ankaboot", "The Spider", 69, "Meccan"),
        SurahSummary(30, "سُورَةُ الرُّومِ", "Ar-Room", "The Romans", 60, "Meccan"),
        SurahSummary(31, "سُورَةُ لُقۡمَانَ", "Luqman", "Luqman", 34, "Meccan"),
        SurahSummary(32, "سُورَةُ السَّجۡدَةِ", "As-Sajda", "The Prostration", 30, "Meccan"),
        SurahSummary(33, "سُورَةُ الأَحۡزَابِ", "Al-Ahzaab", "The Clans", 73, "Medinan"),
        SurahSummary(34, "سُورَةُ سَبَإٍ", "Saba", "Sheba", 54, "Meccan"),
        SurahSummary(35, "سُورَةُ فَاطِرٍ", "Faatir", "The Originator", 45, "Meccan"),
        SurahSummary(36, "سُورَةُ يسٓ", "Yaseen", "Yaseen", 83, "Meccan"),
        SurahSummary(37, "سُورَةُ الصَّافَّاتِ", "As-Saaffaat", "Those drawn up in Ranks", 182, "Meccan"),
        SurahSummary(38, "سُورَةُ صٓ", "Saad", "The letter Saad", 88, "Meccan"),
        SurahSummary(39, "سُورَةُ الزُّمَرِ", "Az-Zumar", "The Groups", 75, "Meccan"),
        SurahSummary(40, "سُورَةُ غَافِرٍ", "Ghafir", "The Forgiver", 85, "Meccan"),
        SurahSummary(41, "سُورَةُ فُصِّلَتۡ", "Fussilat", "Explained in detail", 54, "Meccan"),
        SurahSummary(42, "سُورَةُ الشُّورَىٰ", "Ash-Shura", "Consultation", 53, "Meccan"),
        SurahSummary(43, "سُورَةُ الزُّخۡرُفِ", "Az-Zukhruf", "Ornaments of gold", 89, "Meccan"),
        SurahSummary(44, "سُورَةُ الدُّخَانِ", "Ad-Dukhaan", "The Smoke", 59, "Meccan"),
        SurahSummary(45, "سُورَةُ الجَاثِيَةِ", "Al-Jaathiya", "Crouching", 37, "Meccan"),
        SurahSummary(46, "سُورَةُ الأَحۡقَافِ", "Al-Ahqaf", "The Dunes", 35, "Meccan"),
        SurahSummary(47, "سُورَةُ مُحَمَّدٍ", "Muhammad", "Muhammad", 38, "Medinan"),
        SurahSummary(48, "سُورَةُ الفَتۡحِ", "Al-Fath", "The Victory", 29, "Medinan"),
        SurahSummary(49, "سُورَةُ الحُجُرَاتِ", "Al-Hujuraat", "The Inner Apartments", 18, "Medinan"),
        SurahSummary(50, "سُورَةُ قٓ", "Qaaf", "The letter Qaaf", 45, "Meccan"),
        SurahSummary(51, "سُورَةُ الذَّارِيَاتِ", "Adh-Dhaariyat", "The Winnowing Winds", 60, "Meccan"),
        SurahSummary(52, "سُورَةُ الطُّورِ", "At-Tur", "The Mount", 49, "Meccan"),
        SurahSummary(53, "سُورَةُ النَّجۡمِ", "An-Najm", "The Star", 62, "Meccan"),
        SurahSummary(54, "سُورَةُ القَمَرِ", "Al-Qamar", "The Moon", 55, "Meccan"),
        SurahSummary(55, "سُورَةُ الرَّحۡمَٰن", "Ar-Rahmaan", "The Beneficent", 78, "Medinan"),
        SurahSummary(56, "سُورَةُ الوَاقِعَةِ", "Al-Waaqia", "The Inevitable", 96, "Meccan"),
        SurahSummary(57, "سُورَةُ الحَدِيدِ", "Al-Hadid", "The Iron", 29, "Medinan"),
        SurahSummary(58, "سُورَةُ المُجَادلَةِ", "Al-Mujaadila", "The Pleading Woman", 22, "Medinan"),
        SurahSummary(59, "سُورَةُ الحَشۡرِ", "Al-Hashr", "The Exile", 24, "Medinan"),
        SurahSummary(60, "سُورَةُ المُمۡتَحنَةِ", "Al-Mumtahana", "She that is to be examined", 13, "Medinan"),
        SurahSummary(61, "سُورَةُ الصَّفِّ", "As-Saff", "The Ranks", 14, "Medinan"),
        SurahSummary(62, "سُورَةُ الجُمُعَةِ", "Al-Jumu'a", "Friday", 11, "Medinan"),
        SurahSummary(63, "سُورَةُ المُنَافِقُونَ", "Al-Munaafiqoon", "The Hypocrites", 11, "Medinan"),
        SurahSummary(64, "سُورَةُ التَّغَابُنِ", "At-Taghaabun", "Mutual Disillusion", 18, "Medinan"),
        SurahSummary(65, "سُورَةُ الطَّلَاقِ", "At-Talaaq", "Divorce", 12, "Medinan"),
        SurahSummary(66, "سُورَةُ التَّحۡرِيمِ", "At-Tahrim", "The Prohibition", 12, "Medinan"),
        SurahSummary(67, "سُورَةُ المُلۡكِ", "Al-Mulk", "The Sovereignty", 30, "Meccan"),
        SurahSummary(68, "سُورَةُ القَلَمِ", "Al-Qalam", "The Pen", 52, "Meccan"),
        SurahSummary(69, "سُورَةُ الحَاقَّةِ", "Al-Haaqqa", "The Reality", 52, "Meccan"),
        SurahSummary(70, "سُورَةُ المَعَارِجِ", "Al-Ma'aarij", "The Ascending Stairways", 44, "Meccan"),
        SurahSummary(71, "سُورَةُ نُوحٍ", "Nooh", "Noah", 28, "Meccan"),
        SurahSummary(72, "سُورَةُ الجِنِّ", "Al-Jinn", "The Jinn", 28, "Meccan"),
        SurahSummary(73, "سُورَةُ المُزَّمِّلِ", "Al-Muzzammil", "The Enshrouded One", 20, "Meccan"),
        SurahSummary(74, "سُورَةُ المُدَّثِّرِ", "Al-Muddaththir", "The Cloaked One", 56, "Meccan"),
        SurahSummary(75, "سُورَةُ القِيَامَةِ", "Al-Qiyaama", "The Resurrection", 40, "Meccan"),
        SurahSummary(76, "سُورَةُ الإِنسَانِ", "Al-Insaan", "Man", 31, "Medinan"),
        SurahSummary(77, "سُورَةُ المُرۡسَلَاتِ", "Al-Mursalaat", "The Emissaries", 50, "Meccan"),
        SurahSummary(78, "سُورَةُ النَّبَإِ", "An-Naba", "The Announcement", 40, "Meccan"),
        SurahSummary(79, "سُورَةُ النَّازِعَاتِ", "An-Naazi'aat", "Those who drag forth", 46, "Meccan"),
        SurahSummary(80, "سُورَةُ عَبَسَ", "Abasa", "He frowned", 42, "Meccan"),
        SurahSummary(81, "سُورَةُ التَّكۡوِيرِ", "At-Takwir", "The Overthrowing", 29, "Meccan"),
        SurahSummary(82, "سُورَةُ الانفِطَارِ", "Al-Infitaar", "The Cleaving", 19, "Meccan"),
        SurahSummary(83, "سُورَةُ المُطَفِّفِينَ", "Al-Mutaffifin", "Defrauding", 36, "Meccan"),
        SurahSummary(84, "سُورَةُ الانشِقَاقِ", "Al-Inshiqaaq", "The Splitting Open", 25, "Meccan"),
        SurahSummary(85, "سُورَةُ البُرُوجِ", "Al-Burooj", "The Constellations", 22, "Meccan"),
        SurahSummary(86, "سُورَةُ الطَّارِقِ", "At-Taariq", "The Morning Star", 17, "Meccan"),
        SurahSummary(87, "سُورَةُ الأَعۡلَىٰ", "Al-A'laa", "The Most High", 19, "Meccan"),
        SurahSummary(88, "سُورَةُ الغَاشِيَةِ", "Al-Ghaashiya", "The Overwhelming", 26, "Meccan"),
        SurahSummary(89, "سُورَةُ الفَجۡرِ", "Al-Fajr", "The Dawn", 30, "Meccan"),
        SurahSummary(90, "سُورَةُ البَلَدِ", "Al-Balad", "The City", 20, "Meccan"),
        SurahSummary(91, "سُورَةُ الشَّمۡسِ", "Ash-Shams", "The Sun", 15, "Meccan"),
        SurahSummary(92, "سُورَةُ اللَّيۡلِ", "Al-Lail", "The Night", 21, "Meccan"),
        SurahSummary(93, "سُورَةُ الضُّحَىٰ", "Ad-Dhuhaa", "The Morning Hours", 11, "Meccan"),
        SurahSummary(94, "سُورَةُ الشَّرۡحِ", "Ash-Sharh", "The Consolation", 8, "Meccan"),
        SurahSummary(95, "سُورَةُ التِّينِ", "At-Tin", "The Fig", 8, "Meccan"),
        SurahSummary(96, "سُورَةُ العَلَقِ", "Al-Alaq", "The Clot", 19, "Meccan"),
        SurahSummary(97, "سُورَةُ القَدۡرِ", "Al-Qadr", "The Power, Fate", 5, "Meccan"),
        SurahSummary(98, "سُورَةُ البَيِّنَةِ", "Al-Bayyina", "The Evidence", 8, "Medinan"),
        SurahSummary(99, "سُورَةُ الزَّلۡزَلَةِ", "Az-Zalzala", "The Earthquake", 8, "Medinan"),
        SurahSummary(100, "سُورَةُ العَادِيَاتِ", "Al-Aadiyaat", "The Chargers", 11, "Meccan"),
        SurahSummary(101, "سُورَةُ القَارِعَةِ", "Al-Qaari'a", "The Calamity", 11, "Meccan"),
        SurahSummary(102, "سُورَةُ التَّكَاثُرِ", "At-Takaathur", "Competition", 8, "Meccan"),
        SurahSummary(103, "سُورَةُ العَصۡرِ", "Al-Asr", "The Declining Day", 3, "Meccan"),
        SurahSummary(104, "سُورَةُ الهُمَزَةِ", "Al-Humaza", "The Traducer", 9, "Meccan"),
        SurahSummary(105, "سُورَةُ الفِيلِ", "Al-Fil", "The Elephant", 5, "Meccan"),
        SurahSummary(106, "سُورَةُ قُرَيۡشٍ", "Quraish", "Quraish", 4, "Meccan"),
        SurahSummary(107, "سُورَةُ المَاعُونِ", "Al-Maa'un", "Almsgiving", 7, "Meccan"),
        SurahSummary(108, "سُورَةُ الكَوۡثَرِ", "Al-Kawthar", "Abundance", 3, "Meccan"),
        SurahSummary(109, "سُورَةُ الكَافِرُونَ", "Al-Kaafiroon", "The Disbelievers", 6, "Meccan"),
        SurahSummary(110, "سُورَةُ النَّصۡرِ", "An-Nasr", "Divine Support", 3, "Medinan"),
        SurahSummary(111, "سُورَةُ المَسَدِ", "Al-Masad", "The Palm Fibre", 5, "Meccan"),
        SurahSummary(112, "سُورَةُ الإِخۡلَاصِ", "Al-Ikhlaas", "Sincerity", 4, "Meccan"),
        SurahSummary(113, "سُورَةُ الفَلَقِ", "Al-Falaq", "The Dawn", 5, "Meccan"),
        SurahSummary(114, "سُورَةُ النَّاسِ", "An-Naas", "Mankind", 6, "Meccan")
    )

    val surahNamesMap: Map<Int, String> = allSurahs.associate { it.number to it.name }

    private val basmalahPrefixRegex = Regex(
        pattern = "^\\s*بِسْمِ\\s+[اٱ]للَّهِ\\s+[اٱ]لرَّحْمَ[ـٰ]*نِ\\s+[اٱ]لرَّحِيمِ\\s*",
        option = RegexOption.IGNORE_CASE
    )

    private val simpleBasmalahPrefix = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    private val uthmaniBasmalahPrefix = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
    private val uthmaniBasmalahPrefixWithTatweel = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"

    /**
     * Strips the prepended Basmalah that AlQuran Cloud attaches to Ayah 1 of Surahs 2..114 (except 9),
     * while strictly preserving Ayah 1 of Surah Al-Fatiha (1) and leaving Surah At-Tawbah (9) intact.
     */
    fun stripLeadingBasmalahIfPresent(
        surahNumber: Int,
        ayahNumberInSurah: Int,
        rawText: String
    ): String {
        if (surahNumber == 1 || surahNumber == 9 || ayahNumberInSurah != 1) return rawText
        val trimmed = rawText.trimStart('\uFEFF', ' ')
        val stripped = when {
            trimmed.startsWith(uthmaniBasmalahPrefixWithTatweel) ->
                trimmed.removePrefix(uthmaniBasmalahPrefixWithTatweel).trimStart()
            trimmed.startsWith(uthmaniBasmalahPrefix) ->
                trimmed.removePrefix(uthmaniBasmalahPrefix).trimStart()
            trimmed.startsWith(simpleBasmalahPrefix) ->
                trimmed.removePrefix(simpleBasmalahPrefix).trimStart()
            else -> basmalahPrefixRegex.replaceFirst(trimmed, "").trimStart()
        }
        return stripped.ifBlank { rawText }
    }

    fun normalizeSurahDetail(detail: SurahDetail): SurahDetail {
        if (detail.number == 1 || detail.number == 9 || detail.ayahs.isEmpty()) return detail
        val fixedAyahs = detail.ayahs.map { ayah ->
            if (ayah.numberInSurah == 1) {
                ayah.copy(text = stripLeadingBasmalahIfPresent(detail.number, 1, ayah.text))
            } else {
                ayah
            }
        }
        return detail.copy(ayahs = fixedAyahs)
    }
}
