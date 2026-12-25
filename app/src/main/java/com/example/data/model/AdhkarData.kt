package com.example.data.model

enum class AdhkarGroup(val arabicLabel: String) {
    DAILY("اليومية"),
    WORSHIP("العبادة والطهارة"),
    LIFE("الحياة والسفر"),
    DUAS("الأدعية والرقية")
}

enum class AdhkarCategory(
    val arabicLabel: String,
    val subtitle: String,
    val group: AdhkarGroup
) {
    MORNING(
        "الصباح",
        "تُقرأ ما بين الفجر والشروق أو الضحى",
        AdhkarGroup.DAILY
    ),
    EVENING(
        "المساء",
        "تُقرأ ما بين العصر والمغرب أو بعده",
        AdhkarGroup.DAILY
    ),
    SLEEP(
        "النوم",
        "تُقرأ قبل النوم للسكينة والحفظ",
        AdhkarGroup.DAILY
    ),
    WAKING_UP(
        "الاستيقاظ",
        "أذكار تُقال عند الاستيقاظ من النوم",
        AdhkarGroup.DAILY
    ),
    AFTER_PRAYER(
        "بعد الصلاة",
        "أذكار مأثورة دبر كل صلاة مكتوبة",
        AdhkarGroup.WORSHIP
    ),
    MOSQUE_WUDU(
        "الوضوء والمسجد",
        "أذكار الطهارة والأذان ودخول المسجد والخروج منه",
        AdhkarGroup.WORSHIP
    ),
    HOME_FOOD_CLOTHES(
        "المنزل والطعام",
        "أدعية البيت والطعام واللباس والخلاء",
        AdhkarGroup.LIFE
    ),
    TRAVEL(
        "السفر والركوب",
        "أدعية الركوب وحفظ المسافر والمقيم",
        AdhkarGroup.LIFE
    ),
    DISTRESS_HEALING(
        "الكرب والشفاء",
        "أدعية تفريج الهمّ وقضاء الدَّين والرقية",
        AdhkarGroup.DUAS
    ),
    QURANIC_DUAS(
        "أدعية قرآنية",
        "أدعية الأنبياء والمؤمنين من كتاب الله",
        AdhkarGroup.DUAS
    ),
    PROPHETIC_DUAS(
        "أدعية نبوية",
        "جوامع الدعاء الثابتة عن النبي ﷺ",
        AdhkarGroup.DUAS
    ),
    HISN_AL_MUSLIM(
        "حصن المسلم",
        "أذكار وأدعية متنوعة للأحوال والمناسبات",
        AdhkarGroup.LIFE
    )
}

data class DhikrEntry(
    val id: String,
    val category: AdhkarCategory,
    val title: String = "",
    val text: String,
    val reference: String,
    val virtue: String = "",
    val targetCount: Int = 1
)

object OfflineAdhkarLibrary {

    val quickSearchSuggestions = listOf(
        "الكرسي",
        "الاستغفار",
        "الهم",
        "الشفاء",
        "السفر",
        "الرزق",
        "المسجد",
        "الوالدين"
    )

    val allEntries: List<DhikrEntry> = listOf(
        // --- أذكار الصباح ---
        DhikrEntry(
            id = "m_1",
            category = AdhkarCategory.MORNING,
            title = "آية الكرسي",
            text = "﴿اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ﴾",
            reference = "آية الكرسي • البقرة ٢٥٥",
            virtue = "من قالها حين يصبح أُجير من الجن حتى يمسي.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_2",
            category = AdhkarCategory.MORNING,
            title = "المعوذات الثلاث",
            text = "قراءة المعوذات: ﴿قُلْ هُوَ اللَّهُ أَحَدٌ﴾، ﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ﴾، ﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ﴾.",
            reference = "رواه أبو داود والترمذي",
            virtue = "من قالها ثلاث مرات حين يصبح وحين يمسي كفته من كل شيء.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "m_3",
            category = AdhkarCategory.MORNING,
            title = "أصبحنا وأصبح الملك لله",
            text = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ.",
            reference = "رواه مسلم",
            virtue = "افتتاح اليوم بالتوحيد والاستعاذة من الكسل وسوء العاقبة.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_4",
            category = AdhkarCategory.MORNING,
            title = "سيد الاستغفار",
            text = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
            reference = "سيد الاستغفار • رواه البخاري",
            virtue = "من قالها موقناً بها فمات من يومه دخل الجنة.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_5",
            category = AdhkarCategory.MORNING,
            title = "بسم الله الذي لا يضر مع اسمه شيء",
            text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            reference = "رواه أبو داود والترمذي",
            virtue = "لم يضره شيء بإذن الله.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "m_6",
            category = AdhkarCategory.MORNING,
            title = "رضيت بالله رباً",
            text = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.",
            reference = "رواه أحمد وأبو داود",
            virtue = "كان حقاً على الله أن يرضيه يوم القيامة.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "m_7",
            category = AdhkarCategory.MORNING,
            title = "حسبي الله لا إله إلا هو",
            text = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
            reference = "رواه أبو داود",
            virtue = "كفاه الله ما أهمه من أمر الدنيا والآخرة.",
            targetCount = 7
        ),
        DhikrEntry(
            id = "m_8",
            category = AdhkarCategory.MORNING,
            title = "يا حي يا قيوم برحمتك أستغيث",
            text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
            reference = "رواه الحاكم وصححه الألباني",
            virtue = "تفويض الأمر كله لله وطلب التوفيق.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_9",
            category = AdhkarCategory.MORNING,
            title = "سبحان الله وبحمده",
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
            reference = "رواه مسلم",
            virtue = "من قالها مائة مرة حطت خطاياه وإن كانت مثل زبد البحر.",
            targetCount = 100
        ),
        DhikrEntry(
            id = "m_10",
            category = AdhkarCategory.MORNING,
            title = "الصلاة على النبي ﷺ",
            text = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ.",
            reference = "رواه الطبراني",
            virtue = "من صلى علي حين يصبح عشراً أدركته شفاعتي يوم القيامة.",
            targetCount = 10
        ),
        DhikrEntry(
            id = "m_11",
            category = AdhkarCategory.MORNING,
            title = "اللهم بك أصبحنا",
            text = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
            reference = "رواه الترمذي",
            virtue = "تجديد الإيمان بالله والتوكل عليه مع مطلع كل صباح.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_12",
            category = AdhkarCategory.MORNING,
            title = "سؤال العفو والعافية",
            text = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ وَمِنْ خَلْفِي وَعَنْ يَمِينِي وَعَنْ شِمَالِي وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي.",
            reference = "رواه أبو داود وابن ماجه",
            virtue = "لم يكن النبي ﷺ يدع هذه الدعوات حين يصبح وحين يمسي.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_13",
            category = AdhkarCategory.MORNING,
            title = "اللهم عافني في بدني",
            text = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ، اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْكُفْرِ وَالْفَقْرِ، وَأَعُوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ، لَا إِلَهَ إِلَّا أَنْتَ.",
            reference = "رواه أبو داود",
            virtue = "سؤال العافية في الجسد والسمع والبصر والدين.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "m_14",
            category = AdhkarCategory.MORNING,
            title = "أصبحنا على فطرة الإسلام",
            text = "أَصْبَحْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ.",
            reference = "رواه أحمد والنسائي",
            virtue = "تثبيت الفطرة والتوحيد الخالص كل صباح.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_15",
            category = AdhkarCategory.MORNING,
            title = "اللهم عالم الغيب والشهادة",
            text = "اللَّهُمَّ عَالِمَ الْغَيْبِ وَالشَّهَادَةِ فَاطِرَ السَّمَاوَاتِ وَالْأَرْضِ، رَبَّ كُلِّ شَيْءٍ وَمَلِيكَهُ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَعُوذُ بِكَ مِنْ شَرِّ نَفْسِي وَمِنْ شَرِّ الشَّيْطَانِ وَشِرْكِهِ.",
            reference = "رواه أبو داود والترمذي",
            virtue = "تحصين عظيم من وساوس النفس والشيطان.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "m_16",
            category = AdhkarCategory.MORNING,
            title = "تهليل الصباح",
            text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            reference = "متفق عليه",
            virtue = "من قالها عشراً كانت له عدل أربع أنفس من ولد إسماعيل، ومئة مرة كانت حرزاً من الشيطان يومه.",
            targetCount = 10
        ),

        // --- أذكار المساء ---
        DhikrEntry(
            id = "e_1",
            category = AdhkarCategory.EVENING,
            title = "آية الكرسي",
            text = "﴿اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ﴾",
            reference = "آية الكرسي • البقرة ٢٥٥",
            virtue = "من قالها حين يمسي أُجير من الجن حتى يصبح.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "e_2",
            category = AdhkarCategory.EVENING,
            title = "المعوذات الثلاث",
            text = "قراءة المعوذات: ﴿قُلْ هُوَ اللَّهُ أَحَدٌ﴾، ﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ﴾، ﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ﴾.",
            reference = "رواه أبو داود والترمذي",
            virtue = "تكفي قارئها من كل شيء بإذن الله.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "e_3",
            category = AdhkarCategory.EVENING,
            title = "أمسينا وأمسى الملك لله",
            text = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا.",
            reference = "رواه مسلم",
            virtue = "حفظ وتوفيق في الليل وما بعده.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "e_4",
            category = AdhkarCategory.EVENING,
            title = "اللهم بك أمسينا",
            text = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            reference = "رواه الترمذي",
            virtue = "تجديد الإيمان بالله وحسن التوكل عليه.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "e_5",
            category = AdhkarCategory.EVENING,
            title = "أعوذ بكلمات الله التامات",
            text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            reference = "رواه مسلم",
            virtue = "لم يضره شيء بإذن الله في تلك الليلة.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "e_6",
            category = AdhkarCategory.EVENING,
            title = "اللهم عافني في بدني",
            text = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ، اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْكُفْرِ وَالْفَقْرِ، وَأَعُوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ، لَا إِلَهَ إِلَّا أَنْتَ.",
            reference = "رواه أبو داود",
            virtue = "سؤال العافية في الدين والدنيا والبدن.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "e_7",
            category = AdhkarCategory.EVENING,
            title = "الاستغفار والتوبة",
            text = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ.",
            reference = "رواه البخاري ومسلم",
            virtue = "طمأنينة للقلب ومحو للذنوب.",
            targetCount = 33
        ),
        DhikrEntry(
            id = "e_8",
            category = AdhkarCategory.EVENING,
            title = "سيد الاستغفار",
            text = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
            reference = "سيد الاستغفار • رواه البخاري",
            virtue = "من قالها من المساء موقناً فمات من ليلته دخل الجنة.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "e_9",
            category = AdhkarCategory.EVENING,
            title = "بسم الله الذي لا يضر مع اسمه شيء",
            text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            reference = "رواه أبو داود والترمذي",
            virtue = "لم تصبه فجأة بلاء حتى يصبح بإذن الله.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "e_10",
            category = AdhkarCategory.EVENING,
            title = "رضيت بالله رباً",
            text = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.",
            reference = "رواه أحمد وأبو داود",
            virtue = "كان حقاً على الله أن يرضيه يوم القيامة.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "e_11",
            category = AdhkarCategory.EVENING,
            title = "حسبي الله لا إله إلا هو",
            text = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
            reference = "رواه أبو داود",
            virtue = "كفاه الله ما أهمه من أمر الدنيا والآخرة.",
            targetCount = 7
        ),
        DhikrEntry(
            id = "e_12",
            category = AdhkarCategory.EVENING,
            title = "سؤال العفو والعافية في المساء",
            text = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي.",
            reference = "رواه أبو داود وابن ماجه",
            virtue = "دعاء الحفظ والأمان الشامل في المساء.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "e_13",
            category = AdhkarCategory.EVENING,
            title = "يا حي يا قيوم برحمتك أستغيث",
            text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
            reference = "رواه الحاكم وصححه الألباني",
            virtue = "تفويض الأمر لله وطلب العون والسداد.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "e_14",
            category = AdhkarCategory.EVENING,
            title = "سبحان الله وبحمده",
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
            reference = "رواه مسلم",
            virtue = "حطّت خطاياه وإن كانت مثل زبد البحر.",
            targetCount = 100
        ),

        // --- أذكار النوم ---
        DhikrEntry(
            id = "s_1",
            category = AdhkarCategory.SLEEP,
            title = "باسمك ربي وضعت جنبي",
            text = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ.",
            reference = "متفق عليه",
            virtue = "دعاء النوم وطلب حفظ الله ورعايته.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "s_2",
            category = AdhkarCategory.SLEEP,
            title = "باسمك اللهم أموت وأحيا",
            text = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
            reference = "رواه البخاري",
            virtue = "ذكر يسير يجمع بين النوم واليقظة.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "s_3",
            category = AdhkarCategory.SLEEP,
            title = "اللهم قني عذابك يوم تبعث عبادك",
            text = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
            reference = "رواه أبو داود والترمذي",
            virtue = "يُقال مع وضع اليد اليمنى تحت الخد الأيمن.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "s_4",
            category = AdhkarCategory.SLEEP,
            title = "تسبيحة فاطمة رضي الله عنها",
            text = "سُبْحَانَ اللَّهِ (٣٣) • الْحَمْدُ لِلَّهِ (٣٣) • اللَّهُ أَكْبَرُ (٣٤).",
            reference = "متفق عليه",
            virtue = "تسبيحة فاطمة رضي الله عنها، خير من خادم.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "s_5",
            category = AdhkarCategory.SLEEP,
            title = "الحمد لله الذي أطعمنا وسقانا",
            text = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا، وَكَفَانَا وَآوَانَا، فَكَمْ مِمَّنْ لَا كَافِيَ لَهُ وَلَا مُؤْوِيَ.",
            reference = "رواه مسلم",
            virtue = "استشعار نعم الله والشكر قبل النوم.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "s_6",
            category = AdhkarCategory.SLEEP,
            title = "آخر آيتين من سورة البقرة",
            text = "آخر آيتين من سورة البقرة: ﴿آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ...﴾ إلى نهاية السورة.",
            reference = "متفق عليه",
            virtue = "من قرأهما في ليلة كفتاه.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "s_7",
            category = AdhkarCategory.SLEEP,
            title = "آية الكرسي قبل النوم",
            text = "﴿اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ...﴾ إلى آخر الآية.",
            reference = "رواه البخاري",
            virtue = "لا يزال عليك من الله حافظ ولا يقربك شيطان حتى تصبح.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "s_8",
            category = AdhkarCategory.SLEEP,
            title = "النفث بالمعوذات في الكفين",
            text = "يجمع كفيه ثم ينفث فيهما فيقرأ: ﴿قُلْ هُوَ اللَّهُ أَحَدٌ﴾، ﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ﴾، ﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ﴾، ويمسح ما استطاع من جسده.",
            reference = "رواه البخاري",
            virtue = "يفعل ذلك ثلاث مرات قبل المنام.",
            targetCount = 3
        ),
        DhikrEntry(
            id = "s_9",
            category = AdhkarCategory.SLEEP,
            title = "اللهم أسلمت نفسي إليك",
            text = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ.",
            reference = "متفق عليه",
            virtue = "إن متّ من ليلتك متّ على الفطرة.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "s_10",
            category = AdhkarCategory.SLEEP,
            title = "قراءة سورة الكافرون",
            text = "قراءة سورة الكافرون: ﴿قُلْ يَا أَيُّهَا الْكَافِرُونَ﴾ حتى آخرها ثم النوم على خاتمتها.",
            reference = "رواه أبو داود والترمذي",
            virtue = "براءة من الشرك قبل النوم.",
            targetCount = 1
        ),

        // --- أذكار بعد الصلاة ---
        DhikrEntry(
            id = "p_1",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "الاستغفار والسلام بعد الصلاة",
            text = "أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
            reference = "رواه مسلم",
            virtue = "أول ما يُقال بعد السلام من الصلاة المكتوبة.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "p_2",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "التهليل والثناء عقب الصلاة",
            text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",
            reference = "متفق عليه",
            virtue = "توحيد وثناء عقب كل صلاة.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "p_3",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "التسبيح",
            text = "سُبْحَانَ اللَّهِ",
            reference = "رواه مسلم",
            virtue = "ثلاثاً وثلاثين مرة دبر كل صلاة.",
            targetCount = 33
        ),
        DhikrEntry(
            id = "p_4",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "التحميد",
            text = "الْحَمْدُ لِلَّهِ",
            reference = "رواه مسلم",
            virtue = "ثلاثاً وثلاثين مرة دبر كل صلاة.",
            targetCount = 33
        ),
        DhikrEntry(
            id = "p_5",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "التكبير",
            text = "اللَّهُ أَكْبَرُ",
            reference = "رواه مسلم",
            virtue = "ثلاثاً وثلاثين مرة، وتُختم بلا إله إلا الله وحده لا شريك له.",
            targetCount = 33
        ),
        DhikrEntry(
            id = "p_6",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "اللهم أعني على ذكرك",
            text = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.",
            reference = "رواه أبو داود",
            virtue = "وصية النبي صلى الله عليه وسلم لمعاذ بن جبل.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "p_7",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "تمام المئة بعد الصلاة",
            text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            reference = "رواه مسلم",
            virtue = "غُفرت خطاياه وإن كانت مثل زبد البحر.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "p_8",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "آية الكرسي دبر كل صلاة",
            text = "قراءة آية الكرسي: ﴿اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ...﴾ بعد كل صلاة مكتوبة.",
            reference = "رواه النسائي وصححه الألباني",
            virtue = "لم يمنعه من دخول الجنة إلا أن يموت.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "p_9",
            category = AdhkarCategory.AFTER_PRAYER,
            title = "المعوذات بعد الصلاة",
            text = "قراءة سورة الإخلاص والفلق والناس مرة بعد كل صلاة، وثلاث مرات بعد الفجر والمغرب.",
            reference = "رواه أبو داود والترمذي",
            virtue = "أمر النبي ﷺ عقبة بن عامر بقراءتهن دبر كل صلاة.",
            targetCount = 1
        ),

        // --- حصن المسلم (مناسبات متنوعة) ---
        DhikrEntry(
            id = "h_1",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء الاستيقاظ",
            text = "دعاء الاستيقاظ: الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
            reference = "رواه البخاري",
            virtue = "أول شكر لله مع بداية يوم جديد.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_2",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء الخروج من المنزل",
            text = "دعاء الخروج من المنزل: بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.",
            reference = "رواه أبو داود والترمذي",
            virtue = "يُقال له: هُديتَ وكُفيتَ ووُقيتَ.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_3",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء دخول المنزل",
            text = "دعاء دخول المنزل: بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى رَبِّنَا تَوَكَّلْنَا، ثم ليسلم على أهله.",
            reference = "رواه أبو داود",
            virtue = "بركة وحفظ للبيت وأهله.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_4",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء نزول المطر",
            text = "اللَّهُمَّ صَيِّبًا نَافِعًا.",
            reference = "رواه البخاري",
            virtue = "وقت نزول المطر من مواطن إجابة الدعاء.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_5",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء سماع الرعد",
            text = "سُبْحَانَ الَّذِي يُسَبِّحُ الرَّعْدُ بِحَمْدِهِ وَالْمَلَائِكَةُ مِنْ خِيفَتِهِ.",
            reference = "موطأ مالك",
            virtue = "من أذكار الظواهر الكونية الثابتة عن السلف.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_6",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء عند الغضب",
            text = "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ.",
            reference = "متفق عليه",
            virtue = "قال النبي ﷺ: لو قالها لذهب عنه ما يجد.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_7",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء رؤية ما يعجبك",
            text = "الْحَمْدُ لِلَّهِ الَّذِي بِنِعْمَتِهِ تَتِمُّ الصَّالِحَاتُ. (وعند ما يكره: الْحَمْدُ لِلَّهِ عَلَى كُلِّ حَالٍ).",
            reference = "رواه ابن ماجه",
            virtue = "أدب المؤمن في السراء والضراء.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_8",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "دعاء العطاس",
            text = "إذا عطس أحدكم فليقل: الْحَمْدُ لِلَّهِ. وليقل له أخوه: يَرْحَمُكَ اللَّهُ. فيردّ: يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ.",
            reference = "رواه البخاري",
            virtue = "يزيد المحبة والأخوة بين المسلمين.",
            targetCount = 1
        ),
        DhikrEntry(
            id = "h_9",
            category = AdhkarCategory.HISN_AL_MUSLIM,
            title = "كفارة المجلس",
            text = "كفارة المجلس: سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ.",
            reference = "رواه الترمذي",
            virtue = "غُفر له ما كان في مجلسه ذلك.",
            targetCount = 1
        )
    ) + additionalAzkarAndDuasEntries

    fun entriesFor(category: AdhkarCategory): List<DhikrEntry> =
        allEntries.filter { it.category == category }

    fun categoriesInGroup(group: AdhkarGroup): List<AdhkarCategory> =
        AdhkarCategory.entries.filter { it.group == group }

    fun search(query: String, category: AdhkarCategory? = null): List<DhikrEntry> {
        val source = if (category != null) entriesFor(category) else allEntries
        if (query.isBlank()) return source
        val normQ = normalizeArabicForSearch(query)
        return source.filter { entry ->
            normalizeArabicForSearch(entry.title).contains(normQ) ||
                normalizeArabicForSearch(entry.text).contains(normQ) ||
                normalizeArabicForSearch(entry.virtue).contains(normQ) ||
                normalizeArabicForSearch(entry.reference).contains(normQ) ||
                normalizeArabicForSearch(entry.category.arabicLabel).contains(normQ) ||
                normalizeArabicForSearch(entry.category.subtitle).contains(normQ)
        }
    }

    fun favorites(ids: Set<String>): List<DhikrEntry> =
        if (ids.isEmpty()) emptyList() else allEntries.filter { it.id in ids }
}
