package com.example.data.model

data class HadithChapterSummary(
    val bookNumber: Int,
    val title: String,
    val count: Int
)

val HADITH_QUICK_SEARCH_SUGGESTIONS: List<String> = listOf(
    "النية",
    "الصلاة",
    "بر الوالدين",
    "الصيام",
    "الزكاة",
    "الصدقة",
    "الدعاء",
    "الجنة",
    "العلم",
    "الأخلاق"
)

object HadithBooks {

    private val bukhariBooks: Map<Int, String> = mapOf(
        1 to "كتاب بدء الوحي",
        2 to "كتاب الإيمان",
        3 to "كتاب العلم",
        4 to "كتاب الوضوء",
        5 to "كتاب الغسل",
        6 to "كتاب الحيض",
        7 to "كتاب التيمم",
        8 to "كتاب الصلاة",
        9 to "كتاب مواقيت الصلاة",
        10 to "كتاب الأذان",
        11 to "كتاب الجمعة",
        12 to "كتاب صلاة الخوف",
        13 to "كتاب العيدين",
        14 to "كتاب الوتر",
        15 to "كتاب الاستسقاء",
        16 to "كتاب الكسوف",
        17 to "كتاب سجود القرآن",
        18 to "كتاب التقصير",
        19 to "كتاب التهجد",
        20 to "كتاب فضل الصلاة في مسجد مكة والمدينة",
        21 to "كتاب العمل في الصلاة",
        22 to "كتاب السهو",
        23 to "كتاب الجنائز",
        24 to "كتاب الزكاة",
        25 to "كتاب الحج",
        26 to "كتاب العمرة",
        27 to "كتاب المحصر",
        28 to "كتاب جزاء الصيد",
        29 to "كتاب فضائل المدينة",
        30 to "كتاب الصوم",
        31 to "كتاب صلاة التراويح",
        32 to "كتاب فضل ليلة القدر",
        33 to "كتاب الاعتكاف",
        34 to "كتاب البيوع",
        35 to "كتاب السلم",
        36 to "كتاب الشفعة",
        37 to "كتاب الإجارة",
        38 to "كتاب الحوالات",
        39 to "كتاب الكفالة",
        40 to "كتاب الوكالة",
        41 to "كتاب الحرث والمزارعة",
        42 to "كتاب المساقاة",
        43 to "كتاب الاستقراض وأداء الديون",
        44 to "كتاب الخصومات",
        45 to "كتاب اللقطة",
        46 to "كتاب المظالم والغصب",
        47 to "كتاب الشركة",
        48 to "كتاب الرهن",
        49 to "كتاب العتق",
        50 to "كتاب المكاتب",
        51 to "كتاب الهبة وفضلها",
        52 to "كتاب الشهادات",
        53 to "كتاب الصلح",
        54 to "كتاب الشروط",
        55 to "كتاب الوصايا",
        56 to "كتاب الجهاد والسير",
        57 to "كتاب فرض الخمس",
        58 to "كتاب الجزية والموادعة",
        59 to "كتاب بدء الخلق",
        60 to "كتاب أحاديث الأنبياء",
        61 to "كتاب المناقب",
        62 to "كتاب فضائل أصحاب النبي ﷺ",
        63 to "كتاب مناقب الأنصار",
        64 to "كتاب المغازي",
        65 to "كتاب التفسير",
        66 to "كتاب فضائل القرآن",
        67 to "كتاب النكاح",
        68 to "كتاب الطلاق",
        69 to "كتاب النفقات",
        70 to "كتاب الأطعمة",
        71 to "كتاب العقيقة",
        72 to "كتاب الذبائح والصيد",
        73 to "كتاب الأضاحي",
        74 to "كتاب الأشربة",
        75 to "كتاب المرضى",
        76 to "كتاب الطب",
        77 to "كتاب اللباس",
        78 to "كتاب الأدب",
        79 to "كتاب الاستئذان",
        80 to "كتاب الدعوات",
        81 to "كتاب الرقاق",
        82 to "كتاب القدر",
        83 to "كتاب الأيمان والنذور",
        84 to "كتاب كفارات الأيمان",
        85 to "كتاب الفرائض",
        86 to "كتاب الحدود",
        87 to "كتاب الديات",
        88 to "كتاب استتابة المرتدين",
        89 to "كتاب الإكراه",
        90 to "كتاب الحيل",
        91 to "كتاب التعبير والرؤيا",
        92 to "كتاب الفتن",
        93 to "كتاب الأحكام",
        94 to "كتاب التمني",
        95 to "كتاب أخبار الآحاد",
        96 to "كتاب الاعتصام بالكتاب والسنة",
        97 to "كتاب التوحيد"
    )

    private val muslimBooks: Map<Int, String> = mapOf(
        0 to "مقدمة صحيح مسلم",
        1 to "كتاب الإيمان",
        2 to "كتاب الطهارة",
        3 to "كتاب الحيض",
        4 to "كتاب الصلاة",
        5 to "كتاب المساجد ومواضع الصلاة",
        6 to "كتاب صلاة المسافرين وقصرها",
        7 to "كتاب الجمعة",
        8 to "كتاب صلاة العيدين",
        9 to "كتاب صلاة الاستسقاء",
        10 to "كتاب الكسوف",
        11 to "كتاب الجنائز",
        12 to "كتاب الزكاة",
        13 to "كتاب الصيام",
        14 to "كتاب الاعتكاف",
        15 to "كتاب الحج",
        16 to "كتاب النكاح",
        17 to "كتاب الرضاع",
        18 to "كتاب الطلاق",
        19 to "كتاب اللعان",
        20 to "كتاب العتق",
        21 to "كتاب البيوع",
        22 to "كتاب المساقاة",
        23 to "كتاب الفرائض",
        24 to "كتاب الهبات",
        25 to "كتاب الوصية",
        26 to "كتاب النذر",
        27 to "كتاب الأيمان",
        28 to "كتاب القسامة والمحاربين والقصاص والديات",
        29 to "كتاب الحدود",
        30 to "كتاب الأقضية",
        31 to "كتاب اللقطة",
        32 to "كتاب الجهاد والسير",
        33 to "كتاب الإمارة",
        34 to "كتاب الصيد والذبائح",
        35 to "كتاب الأضاحي",
        36 to "كتاب الأشربة",
        37 to "كتاب اللباس والزينة",
        38 to "كتاب الآداب",
        39 to "كتاب السلام",
        40 to "كتاب الألفاظ من الأدب",
        41 to "كتاب الشعر",
        42 to "كتاب الرؤيا",
        43 to "كتاب الفضائل",
        44 to "كتاب فضائل الصحابة",
        45 to "كتاب البر والصلة والآداب",
        46 to "كتاب القدر",
        47 to "كتاب العلم",
        48 to "كتاب الذكر والدعاء والتوبة والاستغفار",
        49 to "كتاب الرقاق",
        50 to "كتاب التوبة",
        51 to "كتاب صفات المنافقين وأحكامهم",
        52 to "كتاب صفة القيامة والجنة والنار",
        53 to "كتاب الجنة وصفة نعيمها وأهلها",
        54 to "كتاب الفتن وأشراط الساعة",
        55 to "كتاب الزهد والرقائق",
        56 to "كتاب التفسير"
    )

    fun bookTitleArabic(collection: HadithCollection, bookNumber: Int?): String? {
        if (bookNumber == null) return null
        return when (collection) {
            HadithCollection.BUKHARI -> bukhariBooks[bookNumber]
            HadithCollection.MUSLIM -> muslimBooks[bookNumber]
            HadithCollection.NAWAWI -> null
        }
    }

    fun categoryForBook(collection: HadithCollection, bookNumber: Int?): HadithCategory? {
        if (bookNumber == null) return null
        return when (collection) {
            HadithCollection.BUKHARI -> when (bookNumber) {
                1, 2, 59, 82, 92, 96, 97 -> HadithCategory.FAITH
                3, 60, 61, 62, 63, 64, 65, 66, 95 -> HadithCategory.KNOWLEDGE
                in 4..33, 56, 57, 58, 71, 73 -> HadithCategory.WORSHIP
                in 34..55, in 67..70, 72, 74, in 83..90, 93 -> HadithCategory.TRANSACTIONS
                80 -> HadithCategory.ADHKAR
                in 75..79, 81, 91, 94 -> HadithCategory.ETHICS
                else -> null
            }
            HadithCollection.MUSLIM -> when (bookNumber) {
                1, 46, 51, 52, 53, 54 -> HadithCategory.FAITH
                0, 43, 44, 47, 56 -> HadithCategory.KNOWLEDGE
                in 2..15, 32, 35 -> HadithCategory.WORSHIP
                in 16..31, 33, 34, 36 -> HadithCategory.TRANSACTIONS
                48, 50 -> HadithCategory.ADHKAR
                in 37..42, 45, 49, 55 -> HadithCategory.ETHICS
                else -> null
            }
            HadithCollection.NAWAWI -> null
        }
    }

    fun buildChapterList(hadiths: List<HadithItem>): List<HadithChapterSummary> {
        val grouped = LinkedHashMap<Int, Pair<String, Int>>()
        for (h in hadiths) {
            val num = h.bookNumber ?: continue
            val title = h.bookTitle ?: bookTitleArabic(h.collection, num) ?: "كتاب رقم ${num.toArabicDigits()}"
            val prev = grouped[num]
            grouped[num] = if (prev == null) title to 1 else prev.first to (prev.second + 1)
        }
        return grouped.entries
            .sortedBy { it.key }
            .map { (num, pair) -> HadithChapterSummary(num, pair.first, pair.second) }
    }
}
