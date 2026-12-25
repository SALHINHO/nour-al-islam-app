package com.example.data.model

import com.squareup.moshi.JsonClass

fun Int.toArabicDigits(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return this.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

fun formatAyahOrnament(ayahNumber: Int): String = "﴿${ayahNumber.toArabicDigits()}﴾"

fun normalizeArabicForSearch(input: String): String {
    val diacriticsRegex = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
    return input
        .replace(diacriticsRegex, "")
        .replace('\u0671', 'ا') // Alef Wasla (ٱ) used heavily in Uthmani script
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace('ؤ', 'و')
        .replace('ئ', 'ي')
        .trim()
}

data class AyahSearchResult(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val globalNumber: Int,
    val uthmaniText: String,
    val tafsirText: String
)

// --- Bundled Offline JSON Models ---

@JsonClass(generateAdapter = true)
data class BundledSurahDto(
    val num: Int,
    val name: String,
    val en: String,
    val rev: String,
    val ayahs: List<BundledAyahDto>
)

@JsonClass(generateAdapter = true)
data class BundledAyahDto(
    val g: Int,
    val n: Int,
    val j: Int,
    val p: Int,
    val t: String,
    val f: String
)

@JsonClass(generateAdapter = true)
data class BundledHadithDto(
    val n: Int,
    val t: String
)

// --- Domain Models ---

data class SurahSummary(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String
) {
    val revelationTypeArabic: String
        get() = if (revelationType.equals("Meccan", ignoreCase = true)) "مكية" else "مدنية"
}

private const val UTHMANI_BISMILLAH_PREFIX = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

data class AyahDisplayItem(
    val globalNumber: Int,
    val numberInSurah: Int,
    val uthmaniText: String,
    val tafsirText: String,
    val audioUrl: String,
    val juz: Int,
    val page: Int
) {
    fun displayUthmaniText(surahNumber: Int): String {
        if (surahNumber != 1 && surahNumber != 9 && numberInSurah == 1) {
            val trimmed = uthmaniText.trimStart()
            if (trimmed.startsWith(UTHMANI_BISMILLAH_PREFIX)) {
                val remainder = trimmed.removePrefix(UTHMANI_BISMILLAH_PREFIX).trimStart()
                if (remainder.isNotEmpty()) return remainder
            }
        }
        return uthmaniText
    }
}

data class SurahContent(
    val summary: SurahSummary,
    val ayahs: List<AyahDisplayItem>
)

const val ALAFASY_RECITER_ID = "ar.alafasy"
const val TOTAL_QURAN_AYAHS = 6236
const val HAFS_RIWAYAH_LABEL = "رواية حفص عن عاصم"

data class ReciterOption(
    val id: String,
    val arabicName: String,
    val offlineBitrate: Int = 64,
    val hdBitrate: Int = 128,
    val everyAyahFolder: String,
    val hasIslamicNetworkCdn: Boolean = true,
    val isCalmForKids: Boolean = false,
    val surahFallbackBaseUrl: String? = null,
    val riwayah: String = HAFS_RIWAYAH_LABEL
) {
    val isSurahOnly: Boolean
        get() = everyAyahFolder.isBlank() && !surahFallbackBaseUrl.isNullOrBlank()

    fun buildHdAyahUrl(surahNumber: Int, ayahNumber: Int): String {
        val surahPadded = surahNumber.toString().padStart(3, '0')
        val ayahPadded = ayahNumber.toString().padStart(3, '0')
        return "https://everyayah.com/data/$everyAyahFolder/$surahPadded$ayahPadded.mp3"
    }

    fun buildSurahUrl(surahNumber: Int): String? {
        val base = surahFallbackBaseUrl ?: return null
        val surahPadded = surahNumber.toString().padStart(3, '0')
        return "${base.trimEnd('/')}/$surahPadded.mp3"
    }

    fun buildAyahUrl(globalNumber: Int): String =
        "https://cdn.islamic.network/quran/audio/$offlineBitrate/$id/$globalNumber.mp3"
}

val AVAILABLE_RECITERS = listOf(
    // --- Existing 6 reciters (preserved without duplicates) ---
    ReciterOption(
        id = "ar.alafasy",
        arabicName = "مشاري راشد العفاسي",
        offlineBitrate = 64,
        hdBitrate = 128,
        everyAyahFolder = "Alafasy_128kbps",
        isCalmForKids = true,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/mishary-alafasy/r1/"
    ),
    ReciterOption(
        id = "ar.yasseraldossari",
        arabicName = "ياسر بن راشد الدوسري",
        offlineBitrate = 128,
        hdBitrate = 128,
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
        hasIslamicNetworkCdn = false,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/yasser-dosari/r1/"
    ),
    ReciterOption(
        id = "ar.husary",
        arabicName = "محمود خليل الحصري",
        offlineBitrate = 64,
        hdBitrate = 128,
        everyAyahFolder = "Husary_128kbps",
        isCalmForKids = true,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/mahmoud-husary/r1/"
    ),
    ReciterOption(
        id = "ar.abdulbasitmurattal",
        arabicName = "عبد الباسط عبد الصمد",
        offlineBitrate = 64,
        hdBitrate = 192,
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/abdulbasit-abdulsamad/r3/"
    ),
    ReciterOption(
        id = "ar.mahermuaiqly",
        arabicName = "ماهر المعيقلي",
        offlineBitrate = 128,
        hdBitrate = 128,
        everyAyahFolder = "MaherAlMuaiqly128kbps",
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/maher-muaiqly/r1/"
    ),
    ReciterOption(
        id = "ar.minshawi",
        arabicName = "محمد صديق المنشاوي",
        offlineBitrate = 128,
        hdBitrate = 128,
        everyAyahFolder = "Minshawy_Murattal_128kbps",
        isCalmForKids = true,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/muhammad-minshawi/r1/"
    ),
    // --- 7 newly added reciters ---
    ReciterOption(
        id = "ar.ahmedajamy",
        arabicName = "أحمد العجمي",
        offlineBitrate = 128,
        hdBitrate = 128,
        everyAyahFolder = "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net",
        hasIslamicNetworkCdn = true,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/ahmad-ajmi/r1/"
    ),
    ReciterOption(
        id = "ar.hanirifai",
        arabicName = "هاني الرفاعي",
        offlineBitrate = 64,
        hdBitrate = 192,
        everyAyahFolder = "Hani_Rifai_192kbps",
        hasIslamicNetworkCdn = false,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/hani-rifai/r1/"
    ),
    ReciterOption(
        id = "ar.nasserqatami",
        arabicName = "ناصر القطامي",
        offlineBitrate = 128,
        hdBitrate = 128,
        everyAyahFolder = "Nasser_Alqatami_128kbps",
        hasIslamicNetworkCdn = false,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/nasser-qatami/r1/"
    ),
    ReciterOption(
        id = "ar.faresabbad",
        arabicName = "فارس عباد",
        offlineBitrate = 64,
        hdBitrate = 64,
        everyAyahFolder = "Fares_Abbad_64kbps",
        hasIslamicNetworkCdn = false,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/fares-abbad/r1/"
    ),
    ReciterOption(
        id = "ar.idrisabkar",
        arabicName = "إدريس أبكر",
        offlineBitrate = 128,
        hdBitrate = 128,
        everyAyahFolder = "",
        hasIslamicNetworkCdn = false,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/idrees-abkar/r1/"
    ),
    ReciterOption(
        id = "ar.saadghamdi",
        arabicName = "سعد الغامدي",
        offlineBitrate = 40,
        hdBitrate = 40,
        everyAyahFolder = "Ghamadi_40kbps",
        hasIslamicNetworkCdn = false,
        isCalmForKids = true,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/saad-ghamdi/r1/"
    ),
    ReciterOption(
        id = "ar.salahbukhatir",
        arabicName = "صلاح بو خاطر",
        offlineBitrate = 128,
        hdBitrate = 128,
        everyAyahFolder = "Salaah_AbdulRahman_Bukhatir_128kbps",
        hasIslamicNetworkCdn = false,
        isCalmForKids = true,
        surahFallbackBaseUrl = "https://cdn.mp3quran.net/audio/salah-bukhatir/r1/"
    )
)

data class ReciterStorageStats(
    val reciterId: String,
    val downloadedAyahs: Int = 0,
    val totalAyahs: Int = TOTAL_QURAN_AYAHS,
    val downloadedSurahs: Int = 0,
    val totalSurahs: Int = 114,
    val sizeBytes: Long = 0L,
    val isDownloading: Boolean = false,
    val isPaused: Boolean = false,
    val waitingForWifi: Boolean = false,
    val isComplete: Boolean = false
) {
    val sizeMbFormatted: String
        get() = String.format(java.util.Locale.US, "%.1f", sizeBytes / (1024.0 * 1024.0))
}

sealed interface SurahDownloadStatus {
    data object NotDownloaded : SurahDownloadStatus
    data class Downloading(val completed: Int, val total: Int) : SurahDownloadStatus
    data class Paused(val completed: Int, val total: Int) : SurahDownloadStatus
    data object Downloaded : SurahDownloadStatus
}

// --- Prayer Times Models ---

data class PrayerTimeEntry(
    val key: String,
    val arabicName: String,
    val time24: String,
    val hour: Int,
    val minute: Int,
    val isSunrise: Boolean = false
)

data class PrayerSchedule(
    val cityName: String,
    val hijriDateFormatted: String,
    val gregorianReadable: String,
    val entries: List<PrayerTimeEntry>,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val resolvedMethodLabel: String = "",
    val isGpsLocation: Boolean = false
)

data class PresetCity(
    val arabicName: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

enum class PrayerCalculationMethod(
    val arabicName: String,
    val shortDescription: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaFixedMinutes: Int? = null,
    val ramadanIshaFixedMinutes: Int? = null
) {
    AUTO(
        arabicName = "تلقائي حسب الموقع",
        shortDescription = "يختار الهيئة المعتمدة جغرافياً لموقعك تلقائياً",
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaFixedMinutes = 90
    ),
    UMM_AL_QURA(
        arabicName = "أم القرى (مكة المكرمة)",
        shortDescription = "الفجر ١٨.٥° • العشاء +٩٠ دقيقة (١٢٠ في رمضان)",
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaFixedMinutes = 90,
        ramadanIshaFixedMinutes = 120
    ),
    MWL(
        arabicName = "رابطة العالم الإسلامي",
        shortDescription = "الفجر ١٨° • العشاء ١٧°",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    EGYPTIAN(
        arabicName = "الهيئة المصرية العامة للمساحة",
        shortDescription = "الفجر ١٩.٥° • العشاء ١٧.٥°",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    KARACHI(
        arabicName = "جامعة العلوم الإسلامية - كراتشي",
        shortDescription = "الفجر ١٨° • العشاء ١٨°",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    ISNA(
        arabicName = "أمريكا الشمالية (ISNA)",
        shortDescription = "الفجر ١٥° • العشاء ١٥°",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    TURKEY_DIYANET(
        arabicName = "رئاسة الشؤون الدينية التركية",
        shortDescription = "الفجر ١٨° • العشاء ١٧°",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    DUBAI(
        arabicName = "دبي / الإمارات",
        shortDescription = "الفجر ١٨.٢° • العشاء ١٨.٢°",
        fajrAngle = 18.2,
        ishaAngle = 18.2
    )
}

enum class AsrMadhab(val arabicName: String, val shadowFactor: Double) {
    SHAFII("الجمهور (الشافعي، المالكي، الحنبلي)", 1.0),
    HANAFI("الحنفي", 2.0)
}

enum class HighLatitudeRule(val arabicName: String, val shortDescription: String) {
    ANGLE_BASED("قاعدة الزاوية", "موصى به لأغلب المناطق الشمالية والجنوبية"),
    MIDDLE_OF_NIGHT("منتصف الليل", "لا يتجاوز الفجر والعشاء نصف الليل"),
    ONE_SEVENTH("سُبع الليل", "تقدير الفجر والعشاء بسُبع مدة الليل")
}

@JsonClass(generateAdapter = true)
data class PrayerCalculationConfig(
    val methodName: String = PrayerCalculationMethod.AUTO.name,
    val asrMadhabName: String = AsrMadhab.SHAFII.name,
    val highLatitudeRuleName: String = HighLatitudeRule.ANGLE_BASED.name,
    val offsets: Map<String, Int> = emptyMap(),
    val hijriDayOffset: Int = 0
) {
    val method: PrayerCalculationMethod
        get() = PrayerCalculationMethod.entries.find { it.name == methodName }
            ?: PrayerCalculationMethod.AUTO

    val asrMadhab: AsrMadhab
        get() = AsrMadhab.entries.find { it.name == asrMadhabName }
            ?: AsrMadhab.SHAFII

    val highLatitudeRule: HighLatitudeRule
        get() = HighLatitudeRule.entries.find { it.name == highLatitudeRuleName }
            ?: HighLatitudeRule.ANGLE_BASED

    fun offsetFor(prayerKey: String): Int = (offsets[prayerKey] ?: 0).coerceIn(-30, 30)

    fun resolvedMethod(latitude: Double, longitude: Double): PrayerCalculationMethod {
        if (method != PrayerCalculationMethod.AUTO) return method
        return detectBestMethodForLocation(latitude, longitude)
    }

    fun resolvedMethodDisplayLabel(latitude: Double, longitude: Double): String {
        val active = resolvedMethod(latitude, longitude)
        return if (method == PrayerCalculationMethod.AUTO) {
            "${active.arabicName} • تلقائي"
        } else {
            active.arabicName
        }
    }

    companion object {
        fun detectBestMethodForLocation(latitude: Double, longitude: Double): PrayerCalculationMethod = when {
            // Saudi Arabia & Arabian Peninsula
            latitude in 12.0..32.5 && longitude in 34.5..60.0 -> {
                if (latitude in 22.5..26.5 && longitude in 51.5..56.5) PrayerCalculationMethod.DUBAI
                else PrayerCalculationMethod.UMM_AL_QURA
            }
            // Egypt & Sudan
            latitude in 10.0..32.0 && longitude in 24.5..35.0 -> PrayerCalculationMethod.EGYPTIAN
            // Turkey
            latitude in 35.8..42.2 && longitude in 25.5..44.9 -> PrayerCalculationMethod.TURKEY_DIYANET
            // South Asia (Pakistan, India, Bangladesh, Afghanistan)
            latitude in 6.0..37.5 && longitude in 60.5..92.5 -> PrayerCalculationMethod.KARACHI
            // North America
            latitude in 15.0..72.0 && longitude in -170.0..-50.0 -> PrayerCalculationMethod.ISNA
            // Rest of the world (Levant, North Africa, Europe, SE Asia, etc.)
            else -> PrayerCalculationMethod.MWL
        }
    }
}

enum class PrayerAlertMode(val arabicLabel: String) {
    FULL("كامل"),
    SILENT("صامت"),
    OFF("إيقاف")
}

@JsonClass(generateAdapter = true)
data class PrayerAlertSettings(
    val perPrayerModes: Map<String, String> = mapOf(
        "Fajr" to PrayerAlertMode.FULL.name,
        "Dhuhr" to PrayerAlertMode.FULL.name,
        "Asr" to PrayerAlertMode.FULL.name,
        "Maghrib" to PrayerAlertMode.FULL.name,
        "Isha" to PrayerAlertMode.FULL.name
    ),
    val preReminderEnabledKeys: List<String> = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"),
    val vibrateOnAdhan: Boolean = true
) {
    fun modeFor(prayerKey: String): PrayerAlertMode {
        val raw = perPrayerModes[prayerKey] ?: return PrayerAlertMode.FULL
        return PrayerAlertMode.entries.find { it.name == raw } ?: PrayerAlertMode.FULL
    }

    fun isPreReminderEnabledFor(prayerKey: String): Boolean =
        preReminderEnabledKeys.contains(prayerKey)

    fun withPrayerMode(prayerKey: String, mode: PrayerAlertMode): PrayerAlertSettings =
        copy(perPrayerModes = perPrayerModes + (prayerKey to mode.name))

    fun togglePreReminderFor(prayerKey: String): PrayerAlertSettings {
        val next = if (preReminderEnabledKeys.contains(prayerKey)) {
            preReminderEnabledKeys - prayerKey
        } else {
            preReminderEnabledKeys + prayerKey
        }
        return copy(preReminderEnabledKeys = next)
    }
}

// --- Hadith Models ---

enum class HadithCollection(
    val id: String,
    val arabicLabel: String,
    val shortLabel: String,
    val downloadUrl: String?,
    val fallbackUrl: String?,
    val approxCountLabel: String
) {
    NAWAWI(
        id = "nawawi",
        arabicLabel = "الأربعون النووية",
        shortLabel = "النووية",
        downloadUrl = null,
        fallbackUrl = null,
        approxCountLabel = "٤٢ حديثاً"
    ),
    BUKHARI(
        id = "bukhari",
        arabicLabel = "صحيح البخاري",
        shortLabel = "البخاري",
        downloadUrl = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.min.json",
        fallbackUrl = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.json",
        approxCountLabel = "٧٬٥٦٣+ حديث"
    ),
    MUSLIM(
        id = "muslim",
        arabicLabel = "صحيح مسلم",
        shortLabel = "مسلم",
        downloadUrl = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-muslim.min.json",
        fallbackUrl = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-muslim.json",
        approxCountLabel = "٧٬٥٦٣+ حديث"
    )
}

enum class HadithCategory(val arabicLabel: String) {
    ALL("الكل"),
    FAITH("العقيدة والإيمان"),
    WORSHIP("العبادات"),
    TRANSACTIONS("المعاملات"),
    ETHICS("الأخلاق والآداب"),
    ADHKAR("الأذكار والدعاء"),
    KNOWLEDGE("العلم والفضائل")
}

data class HadithItem(
    val id: Int,
    val number: Int,
    val text: String,
    val category: HadithCategory,
    val source: String,
    val collection: HadithCollection = HadithCollection.NAWAWI,
    val bookNumber: Int? = null,
    val bookTitle: String? = null
) {
    fun favoriteKey(): String =
        if (collection == HadithCollection.NAWAWI) "hadith:$number"
        else "hadith:${collection.id}:$number"
}

// --- Local Persistence Models ---

@JsonClass(generateAdapter = true)
data class LastReadProgress(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val ayahSnippet: String,
    val updatedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class BookmarkedAyah(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val ayahSnippet: String,
    val savedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class LastHadithProgress(
    val hadithNumber: Int,
    val hadithSnippet: String,
    val updatedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class LastKidsProgress(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val chunkIndex: Int = 0,
    val updatedAtMillis: Long
)

// --- Kids Memorization Models ---

enum class KidsRepeatOption(val count: Int, val arabicLabel: String) {
    THREE(3, "٣ مرات"),
    FIVE(5, "٥ مرات"),
    TEN(10, "١٠ مرات"),
    FULL_RANGE(0, "مقطع كامل")
}

enum class KidsSegmentMode(val arabicLabel: String) {
    FULL_AYAH("آية كاملة"),
    SHORT_CHUNK("مقاطع قصيرة")
}

enum class KidsHideLevel(val level: Int, val arabicLabel: String, val hiddenFraction: Float) {
    NONE(0, "ظاهرة", 0f),
    LIGHT(1, "٣٠٪", 0.30f),
    MEDIUM(2, "٦٠٪", 0.60f),
    FULL(3, "إخفاء كامل", 1.0f)
}

// --- Post-Prayer Adhkar & Tasbih Models ---

data class DhikrPreset(
    val id: String,
    val phrase: String,
    val targetCount: Int,
    val rewardNote: String
)

val POST_PRAYER_ADHKAR_PRESETS = listOf(
    DhikrPreset("istighfar", "أستغفر الله", 3, "ثلاث مرات بعد السلام"),
    DhikrPreset("subhanallah", "سبحان الله", 33, "تُكتب بها حسنات وتُحط بها خطايا"),
    DhikrPreset("alhamdulillah", "الحمد لله", 33, "تملأ الميزان حمداً وشكرًا"),
    DhikrPreset("allahuakbar", "الله أكبر", 33, "تمام التسبيح والتحميد والتكبير"),
    DhikrPreset("tahlil", "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير", 1, "تمام المائة وتُغفر به الخطايا")
)

// --- SRS Review Models ---

enum class SrsItemType { AYAH, HADITH }

enum class SrsGrade(val arabicLabel: String, val quality: Int) {
    HARD("صعب", 2),
    GOOD("جيد", 4),
    EASY("سهل", 5)
}

// --- AI Fatwa Models ---

data class GroundingSource(
    val title: String,
    val uri: String
)

data class FatwaMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val searchSuggestionHtml: String? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)
