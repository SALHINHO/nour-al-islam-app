package com.example.widgets

import android.os.Build
import com.example.data.model.AdhkarCategory
import com.example.data.model.OfflineAdhkarLibrary
import com.example.data.model.toArabicDigits
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

data class WidgetAyah(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String
)

data class WidgetHadith(
    val number: Int,
    val text: String,
    val narrator: String,
    val grade: String
)

data class WidgetSunnah(
    val title: String,
    val body: String,
    val virtue: String
)

data class HijriParts(
    val day: Int,
    val monthNumber: Int,
    val monthName: String,
    val year: Int,
    val weekdayAr: String
)

data class FastingReminderInfo(
    val title: String,
    val subtitle: String,
    val virtue: String,
    val isActiveAlert: Boolean
)

enum class SmartAdhkarPeriod(val key: String, val label: String, val category: AdhkarCategory) {
    MORNING("morning", "أذكار الصباح", AdhkarCategory.MORNING),
    EVENING("evening", "أذكار المساء", AdhkarCategory.EVENING),
    SLEEP("sleep", "أذكار النوم", AdhkarCategory.SLEEP)
}

object WidgetContentProvider {

    val TASBIH_PHRASES = listOf(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        "سُبْحَانَ اللَّهِ الْعَظِيمِ",
        "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
        "اللَّهُ أَكْبَرُ",
        "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
        "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ",
        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"
    )

    val DAILY_AYAHS = listOf(
        WidgetAyah(13, "الرعد", 28, "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾"),
        WidgetAyah(94, "الشرح", 6, "﴿ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾"),
        WidgetAyah(2, "البقرة", 152, "﴿ فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ ﴾"),
        WidgetAyah(65, "الطلاق", 3, "﴿ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ﴾"),
        WidgetAyah(20, "طه", 114, "﴿ وَقُل رَّبِّ زِدْنِي عِلْمًا ﴾"),
        WidgetAyah(39, "الزمر", 53, "﴿ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا ﴾"),
        WidgetAyah(2, "البقرة", 286, "﴿ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ﴾"),
        WidgetAyah(16, "النحل", 97, "﴿ مَنْ عَمِلَ صَالِحًا مِّن ذَكَرٍ أَوْ أُنثَىٰ وَهُوَ مُؤْمِنٌ فَلَنُحْيِيَنَّهُ حَيَاةً طَيِّبَةً ﴾"),
        WidgetAyah(29, "العنكبوت", 69, "﴿ وَالَّذِينَ جَاهَدُوا فِينَا لَنَهْدِيَنَّهُمْ سُبُلَنَا ﴾"),
        WidgetAyah(14, "إبراهيم", 7, "﴿ لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ ﴾"),
        WidgetAyah(3, "آل عمران", 139, "﴿ وَلَا تَهِنُوا وَلَا تَحْزَنُوا وَأَنتُمُ الْأَعْلَوْنَ إِن كُنتُم مُّؤْمِنِينَ ﴾"),
        WidgetAyah(40, "غافر", 60, "﴿ وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ ﴾"),
        WidgetAyah(4, "النساء", 103, "﴿ إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا ﴾"),
        WidgetAyah(93, "الضحى", 5, "﴿ وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ ﴾")
    )

    val DAILY_HADITHS = listOf(
        WidgetHadith(1, "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى.", "عمر بن الخطاب", "متفق عليه"),
        WidgetHadith(12, "مِنْ حُسْنِ إِسْلَامِ الْمَرْءِ تَرْكُهُ مَا لَا يَعْنِيهِ.", "أبو هريرة", "حديث حسن"),
        WidgetHadith(13, "لَا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لِأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ.", "أنس بن مالك", "متفق عليه"),
        WidgetHadith(16, "قَالَ لِرَجُلٍ أَوْصِنِي: لَا تَغْضَبْ، فَرَدَّدَ مِرَارًا قَالَ: لَا تَغْضَبْ.", "أبو هريرة", "رواه البخاري"),
        WidgetHadith(18, "اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا.", "أبو ذر الغفاري", "حديث حسن"),
        WidgetHadith(23, "الطُّهُورُ شَطْرُ الْإِيمَانِ، وَالْحَمْدُ لِلَّهِ تَمْلَأُ الْمِيزَانَ.", "أبو مالك الأشعري", "رواه مسلم"),
        WidgetHadith(21, "قُلْ: آمَنْتُ بِاللَّهِ، ثُمَّ اسْتَقِمْ.", "سفيان بن عبد الله", "رواه مسلم"),
        WidgetHadith(25, "كُلُّ تَسْبِيحَةٍ صَدَقَةٌ، وَكُلُّ تَحْمِيدَةٍ صَدَقَةٌ.", "أبو ذر الغفاري", "رواه مسلم"),
        WidgetHadith(35, "لَا تَحَاسَدُوا، وَلَا تَبَاغَضُوا، وَكُونُوا عِبَادَ اللَّهِ إِخْوَانًا.", "أبو هريرة", "رواه مسلم"),
        WidgetHadith(40, "كُنْ فِي الدُّنْيَا كَأَنَّكَ غَرِيبٌ أَوْ عَابِرُ سَبِيلٍ.", "ابن عمر", "رواه البخاري")
    )

    val SUNNAH_CARDS = listOf(
        WidgetSunnah("التسمية والسواك", "استعمل السواك عند كل وضوء وصلاة.", "مَطْهَرَةٌ لِلْفَمِ مَرْضَاةٌ لِلرَّبِّ"),
        WidgetSunnah("الوضوء قبل النوم", "توضأ وضوءك للصلاة واضطجع على شقك الأيمن.", "يبيت الملك يدعو لك بالمغفرة"),
        WidgetSunnah("صلاة الضحى", "ركعتان بعد الشروق بربع ساعة حتى قبيل الظهر.", "تجزئ عن ٣٦٠ صدقة"),
        WidgetSunnah("إفشاء السلام", "سلّم على من عرفت ومن لم تعرف بابتسامة.", "سبب للمحبة ودخول الجنة"),
        WidgetSunnah("آية الكرسي بعد الصلاة", "اقرأها دبر كل صلاة مكتوبة.", "لم يمنعه من الجنة إلا الموت"),
        WidgetSunnah("نفض الفراش", "انفض فراشك قبل النوم مع ذكر الله.", "من هدي النبي ﷺ عند المنام"),
        WidgetSunnah("الشرب جالساً", "اشرب على ثلاث دفعات مع التسمية والحمد.", "سنة مباركة وهدي صحي"),
        WidgetSunnah("ركعتا سنة الفجر", "لا تتركهما فهما خفيفان عظيما الأجر.", "خيرٌ من الدنيا وما فيها"),
        WidgetSunnah("الذكر عند الخروج", "بسم الله، توكلت على الله، ولا حول ولا قوة إلا بالله.", "يُقال لك: هُدِيتَ وكُفِيتَ ووُقِيتَ"),
        WidgetSunnah("سورة الإخلاص والمعوذتين", "اقرأها ثلاثاً صباحاً ومساءً وفي الكفين عند النوم.", "تكفيك من كل شيء")
    )

    private val HIJRI_MONTHS_AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val GREGORIAN_MONTHS_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val ARABIC_WEEKDAYS = mapOf(
        Calendar.SATURDAY to "السبت",
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة"
    )

    private val ORNATE_WEEKDAYS = mapOf(
        "السبت" to "السَّـبْـتُ",
        "الأحد" to "الأَحَـــدُ",
        "الإثنين" to "الإِثْـنَـيْـنُ",
        "الاثنين" to "الإِثْـنَـيْـنُ",
        "الثلاثاء" to "الثُّـلَاثَــاءُ",
        "الأربعاء" to "الأَرْبِـعَـاءُ",
        "الخميس" to "الْـخَـمِـيـسُ",
        "الجمعة" to "الْـجُـمُـعَـةُ"
    )

    fun ornateWeekday(arabicDayName: String): String =
        ORNATE_WEEKDAYS[arabicDayName.trim()] ?: arabicDayName

    private val JUZ_NAMES_AR = listOf(
        "الأول", "الثاني", "الثالث", "الرابع", "الخامس",
        "السادس", "السابع", "الثامن", "التاسع", "العاشر",
        "الحادي عشر", "الثاني عشر", "الثالث عشر", "الرابع عشر", "الخامس عشر",
        "السادس عشر", "السابع عشر", "الثامن عشر", "التاسع عشر", "العشرون",
        "الحادي والعشرون", "الثاني والعشرون", "الثالث والعشرون", "الرابع والعشرون", "الخامس والعشرون",
        "السادس والعشرون", "السابع والعشرون", "الثامن والعشرون", "التاسع والعشرون", "الثلاثون"
    )

    fun ayahOfDay(calendar: Calendar = Calendar.getInstance()): WidgetAyah {
        val idx = calendar.get(Calendar.DAY_OF_YEAR).coerceAtLeast(0) % DAILY_AYAHS.size
        return DAILY_AYAHS[idx]
    }

    fun hadithOfDay(calendar: Calendar = Calendar.getInstance()): WidgetHadith {
        val idx = calendar.get(Calendar.DAY_OF_YEAR).coerceAtLeast(0) % DAILY_HADITHS.size
        return DAILY_HADITHS[idx]
    }

    fun sunnahOfDay(calendar: Calendar = Calendar.getInstance()): WidgetSunnah {
        val idx = calendar.get(Calendar.DAY_OF_YEAR).coerceAtLeast(0) % SUNNAH_CARDS.size
        return SUNNAH_CARDS[idx]
    }

    fun juzLabelForPage(page: Int): String {
        val clamped = page.coerceIn(1, 604)
        val juzIndex = (((clamped - 1) * 30) / 604).coerceIn(0, 29)
        return "الجزء ${JUZ_NAMES_AR[juzIndex]}"
    }

    fun smartAdhkarPeriod(hourOfDay: Int, fajrHour: Int = 5, asrHour: Int = 15, maghribHour: Int = 18): SmartAdhkarPeriod {
        return when {
            hourOfDay in fajrHour until asrHour -> SmartAdhkarPeriod.MORNING
            hourOfDay in asrHour until (maghribHour + 2).coerceAtMost(21) -> SmartAdhkarPeriod.EVENING
            else -> SmartAdhkarPeriod.SLEEP
        }
    }

    fun adhkarItemsForPeriod(period: SmartAdhkarPeriod): List<String> {
        val items = OfflineAdhkarLibrary.entriesFor(period.category).map { it.text }
        return if (items.isNotEmpty()) items else listOf("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ")
    }

    fun formatOrnateDay(day: Int): String = "﴿ ${day.toArabicDigits()} ﴾"

    fun formatOrnateHijriDate(parts: HijriParts): String =
        "${ornateWeekday(parts.weekdayAr)}  ✦  ${formatOrnateDay(parts.day)} ${parts.monthName} ${parts.year.toArabicDigits()} هـ".trim()

    fun getGregorianShort(calendar: Calendar = Calendar.getInstance()): String {
        val day = calendar.get(Calendar.DAY_OF_MONTH).toArabicDigits()
        val month = GREGORIAN_MONTHS_AR.getOrElse(calendar.get(Calendar.MONTH)) { "" }
        val year = calendar.get(Calendar.YEAR).toArabicDigits()
        return "$day $month $year"
    }

    fun getHijriParts(calendar: Calendar, dayOffset: Int = 0): HijriParts {
        val shifted = (calendar.clone() as Calendar).apply {
            if (dayOffset != 0) add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        val weekday = ARABIC_WEEKDAYS[shifted.get(Calendar.DAY_OF_WEEK)] ?: ""
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val instant = shifted.toInstant()
                val zoneId = shifted.timeZone.toZoneId()
                val hijri = HijrahChronology.INSTANCE.date(instant.atZone(zoneId).toLocalDate())
                val hDay = hijri.get(ChronoField.DAY_OF_MONTH)
                val hMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
                val hYear = hijri.get(ChronoField.YEAR)
                val mName = HIJRI_MONTHS_AR.getOrElse(hMonth - 1) { "" }
                return HijriParts(hDay, hMonth, mName, hYear, weekday)
            }
        }
        val y = shifted.get(Calendar.YEAR)
        val m = shifted.get(Calendar.MONTH) + 1
        val d = shifted.get(Calendar.DAY_OF_MONTH)
        val jd = floor(julianDay(y, m, d)).toLong()
        val l = jd - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l2 = l - 10631L * n + 354L
        val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) + (l2 / 5670L) * ((43L * l2) / 15238L)
        val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l3) / 709L).toInt().coerceIn(1, 12)
        val hDay = (l3 - (709L * hMonth) / 24L).toInt().coerceIn(1, 30)
        val hYear = (30L * n + j - 30L).toInt()
        return HijriParts(hDay, hMonth, HIJRI_MONTHS_AR.getOrElse(hMonth - 1) { "" }, hYear, weekday)
    }

    fun computeFastingReminder(
        calendar: Calendar = Calendar.getInstance(TimeZone.getDefault()),
        hijriDayOffset: Int = 0
    ): FastingReminderInfo {
        val todayHijri = getHijriParts(calendar, hijriDayOffset)
        val tomorrowCal = (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowHijri = getHijriParts(tomorrowCal, hijriDayOffset)
        val todayDow = calendar.get(Calendar.DAY_OF_WEEK)
        val tomorrowDow = tomorrowCal.get(Calendar.DAY_OF_WEEK)

        return when {
            todayHijri.day in 13..15 -> FastingReminderInfo(
                title = "اليوم من الأيام البيض",
                subtitle = "${todayHijri.day.toArabicDigits()} ${todayHijri.monthName}",
                virtue = "صيام ثلاثة أيام من كل شهر كصيام الدهر.",
                isActiveAlert = true
            )
            tomorrowHijri.day in 13..15 -> FastingReminderInfo(
                title = "غداً من الأيام البيض",
                subtitle = "${tomorrowHijri.day.toArabicDigits()} ${tomorrowHijri.monthName}",
                virtue = "اغتنم نية الصيام الليلة • كصيام الدهر.",
                isActiveAlert = true
            )
            todayDow == Calendar.MONDAY || todayDow == Calendar.THURSDAY -> {
                val dayLabel = if (todayDow == Calendar.MONDAY) "الإثنين" else "الخميس"
                FastingReminderInfo(
                    title = "صيام يوم $dayLabel اليوم",
                    subtitle = "سُنة نبوية مباركة",
                    virtue = "تُعرض الأعمال يومي الإثنين والخميس.",
                    isActiveAlert = true
                )
            }
            tomorrowDow == Calendar.MONDAY || tomorrowDow == Calendar.THURSDAY -> {
                val dayLabel = if (tomorrowDow == Calendar.MONDAY) "الإثنين" else "الخميس"
                FastingReminderInfo(
                    title = "تذكير: غداً $dayLabel",
                    subtitle = "يُسن صيامه",
                    virtue = "فأحب أن يُعرض عملي وأنا صائم.",
                    isActiveAlert = true
                )
            }
            else -> {
                val nextDaysToWhite = if (todayHijri.day < 13) 13 - todayHijri.day else (30 - todayHijri.day) + 13
                FastingReminderInfo(
                    title = "تذكير الصيام القادم",
                    subtitle = "الأيام البيض بعد ${nextDaysToWhite.toArabicDigits()} أيام",
                    virtue = "صيام الإثنين والخميس والأيام البيض.",
                    isActiveAlert = false
                )
            }
        }
    }

    fun formatRemainingArabic(remainingSeconds: Long): String {
        val safe = remainingSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        return if (hours > 0) {
            String.format(Locale.ENGLISH, "%02d:%02d", hours, minutes)
        } else {
            String.format(Locale.ENGLISH, "00:%02d", minutes.coerceAtLeast(1L))
        }
    }

    fun formatRemainingCompactArabic(remainingSeconds: Long): String {
        val safe = remainingSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        return when {
            hours > 0 && minutes > 0 -> "${hours.toInt().toArabicDigits()}س ${minutes.toInt().toArabicDigits()}د"
            hours > 0 -> "${hours.toInt().toArabicDigits()}س"
            else -> "${minutes.coerceAtLeast(1L).toInt().toArabicDigits()}د"
        }
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }
}
