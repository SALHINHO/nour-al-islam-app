package com.example

import com.example.data.local.QuranLineSpacing
import com.example.data.local.db.NoorLocalRepository
import com.example.data.local.db.SrsItemEntity
import com.example.data.model.AVAILABLE_RECITERS
import com.example.data.model.AdhkarCategory
import com.example.data.model.AsrMadhab
import com.example.data.model.AyahDisplayItem
import com.example.data.model.HighLatitudeRule
import com.example.data.model.OfflineAdhkarLibrary
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerAlertSettings
import com.example.data.model.PrayerCalculationConfig
import com.example.data.model.PrayerCalculationMethod
import com.example.data.model.SrsGrade
import com.example.data.model.SurahSummary
import com.example.data.model.formatAyahOrnament
import com.example.data.model.normalizeArabicForSearch
import com.example.data.model.toArabicDigits
import com.example.data.remote.FatwaAiRepository
import com.example.data.remote.OfflinePrayerCalculator
import com.example.data.remote.PrayerRepository
import com.example.notifications.PrayerNotificationScheduler
import com.example.ui.MainViewModel
import com.example.ui.screens.buildKidsFriendlyTafsir
import com.example.ui.screens.splitAyahIntoShortChunks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {

    @Test
    fun offlinePrayerCalculator_computesChronologicalPrayerTimesForMakkahAndCairo() {
        val makkahCal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.DECEMBER, 6, 12, 0, 0)
        }
        val makkahEntries = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = makkahCal,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneId = "Asia/Riyadh"
        )
        assertEquals(6, makkahEntries.size)
        val makkahMinutes = makkahEntries.map { it.hour * 60 + it.minute }
        for (i in 0 until makkahMinutes.lastIndex) {
            assertTrue("Makkah prayer $i should precede ${i + 1}", makkahMinutes[i] < makkahMinutes[i + 1])
        }

        val cairoCal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, Calendar.JUNE, 15, 12, 0, 0)
        }
        val cairoEntries = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = cairoCal,
            latitude = 30.0444,
            longitude = 31.2357,
            timeZoneId = "Africa/Cairo"
        )
        assertEquals(6, cairoEntries.size)
        val cairoMinutes = cairoEntries.map { it.hour * 60 + it.minute }
        for (i in 0 until cairoMinutes.lastIndex) {
            assertTrue("Cairo prayer $i should precede ${i + 1}", cairoMinutes[i] < cairoMinutes[i + 1])
        }
    }

    @Test
    fun prayerRepository_computesNextPrayerAndTomorrowFajrWrapAround() {
        val repo = PrayerRepository()
        val schedule = repo.getOfflinePrayerSchedule(21.4225, 39.8262, "مكة المكرمة", "Asia/Riyadh")
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val lateNightMillis = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 55)
            set(Calendar.SECOND, 0)
        }.timeInMillis

        val next = repo.computeNextPrayer(schedule, nowMillis = lateNightMillis)
        assertNotNull(next)
        assertEquals("Fajr", next!!.nextPrayer.key)
        assertTrue(next.remainingSeconds > 0L)
    }

    @Test
    fun prayerNotificationScheduler_schedulesAllFivePrayersInFuture() {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val middayMillis = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 7, 13, 30, 0)
        }.timeInMillis

        val alarms = PrayerNotificationScheduler.computeUpcomingPrayerAlarms(
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneId = "Asia/Riyadh",
            cityName = "مكة المكرمة",
            nowMillis = middayMillis
        )
        assertEquals(5, alarms.size)
        assertEquals(setOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"), alarms.map { it.prayerKey }.toSet())
        assertEquals(5, alarms.map { it.requestCode }.toSet().size)
        assertTrue(alarms.all { it.triggerAtMillis > middayMillis })
        for (i in 0 until alarms.lastIndex) {
            assertTrue(alarms[i].triggerAtMillis <= alarms[i + 1].triggerAtMillis)
        }

        // Verify Asr trigger matches exact calculated HH:mm:00
        val asrAlarm = alarms.first { it.prayerKey == "Asr" }
        val asrCal = Calendar.getInstance(tz).apply { timeInMillis = asrAlarm.triggerAtMillis }
        val expectedParts = asrAlarm.time24.split(":")
        assertEquals(expectedParts[0].toInt(), asrCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(expectedParts[1].toInt(), asrCal.get(Calendar.MINUTE))
        assertEquals(0, asrCal.get(Calendar.SECOND))
    }

    @Test
    fun prayerNotificationContent_isUniquePerPrayerWithHadithAndBlessing() {
        val prayers = listOf(
            "Fajr" to "الفجر",
            "Dhuhr" to "الظهر",
            "Asr" to "العصر",
            "Maghrib" to "المغرب",
            "Isha" to "العشاء"
        )
        val contents = prayers.map { (key, arName) ->
            PrayerNotificationScheduler.buildPrayerNotificationContent(
                prayerKey = key,
                arabicName = arName,
                time24 = if (key == "Asr") "15:17" else "12:00",
                cityName = "مكة المكرمة"
            )
        }
        assertEquals(5, contents.map { it.title }.toSet().size)
        assertEquals(5, contents.map { it.hadithText }.toSet().size)
        contents.forEachIndexed { idx, content ->
            val arName = prayers[idx].second
            assertEquals("حان الآن موعد صلاة $arName", content.title)
            assertTrue(content.expandedBody.contains("(صلى الله عليه وسلم)"))
        }
        val fajr = contents.first { it.prayerKey == "Fajr" }
        assertTrue(fajr.expandedBody.contains("ذِمَّةِ اللهِ"))
        val dhuhr = contents.first { it.prayerKey == "Dhuhr" }
        assertTrue(dhuhr.expandedBody.contains("أَبْوَابُ السَّمَاءِ"))
        val asr = contents.first { it.prayerKey == "Asr" }
        assertTrue(asr.expandedBody.contains("صَلَاةَ العَصْرِ"))
        assertTrue(asr.expandedBody.contains("حَبِطَ عَمَلُهُ"))
        assertTrue(asr.expandedBody.contains("15:17"))
    }

    @Test
    fun normalizeArabicForSearch_matchesUthmaniAlefWaslaAndDiacritics() {
        val uthmani = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val normalizedVerse = normalizeArabicForSearch(uthmani)
        val normalizedQuery = normalizeArabicForSearch("بسم الله الرحمن الرحيم")
        assertTrue(normalizedVerse.contains(normalizedQuery))
    }

    @Test
    fun displayUthmaniText_stripsDuplicatedBismillahExceptSurah1() {
        val fatihah1 = AyahDisplayItem(1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "", "", 1, 1)
        val baqarah1 = AyahDisplayItem(8, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ الٓمٓ", "", "", 1, 2)
        assertEquals("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", fatihah1.displayUthmaniText(1))
        assertEquals("الٓمٓ", baqarah1.displayUthmaniText(2))
    }

    @Test
    fun filterSurahs_supportsArabicNameNumberAndEnglishName() {
        val sample = listOf(
            SurahSummary(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Faatiha", "The Opening", 7, "Meccan"),
            SurahSummary(2, "سُورَةُ البَقَرَةِ", "Al-Baqara", "The Cow", 286, "Medinan"),
            SurahSummary(112, "سُورَةُ الإِخْلَاصِ", "Al-Ikhlaas", "The Sincerity", 4, "Meccan")
        )
        assertEquals(listOf(sample[1]), MainViewModel.filterSurahs(sample, "البقرة"))
        assertEquals(listOf(sample[2]), MainViewModel.filterSurahs(sample, "١١٢"))
        assertEquals(listOf(sample[0]), MainViewModel.filterSurahs(sample, "1"))
        assertEquals(listOf(sample[1]), MainViewModel.filterSurahs(sample, "Baqara"))
    }

    @Test
    fun recitersAndArabicDigits_areConfiguredCorrectly() {
        assertEquals(13, AVAILABLE_RECITERS.size)
        assertEquals(13, AVAILABLE_RECITERS.map { it.id }.toSet().size)
        assertEquals(13, AVAILABLE_RECITERS.map { it.arabicName }.toSet().size)
        val dosari = AVAILABLE_RECITERS.first { it.id == "ar.yasseraldossari" }
        assertEquals(
            "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/002255.mp3",
            dosari.buildHdAyahUrl(2, 255)
        )
        val idris = AVAILABLE_RECITERS.first { it.id == "ar.idrisabkar" }
        assertTrue(idris.isSurahOnly)
        assertEquals("https://cdn.mp3quran.net/audio/idrees-abkar/r1/002.mp3", idris.buildSurahUrl(2))
        assertTrue(AVAILABLE_RECITERS.first().buildAyahUrl(1).endsWith("/1.mp3"))
        assertEquals("١١٤", 114.toArabicDigits())
        assertEquals("﴿٢٥٥﴾", formatAyahOrnament(255))
    }

    @Test
    fun srsAndKidsHelpers_computeIntervalsBadgesChunksAndTafsir() {
        val now = 1_700_000_000_000L
        val base = SrsItemEntity(
            itemKey = "ayah:1:1",
            itemType = "AYAH",
            title = "الفاتحة • آية ١",
            content = "بسم الله الرحمن الرحيم",
            source = "الفاتحة",
            surahNumber = 1,
            ayahNumber = 1,
            hadithNumber = 0,
            repetitions = 0,
            intervalDays = 0,
            easeFactor = 2.5f,
            nextReviewAtMillis = now,
            lastReviewedAtMillis = 0L
        )
        val good1 = NoorLocalRepository.computeNextSrsState(base, SrsGrade.GOOD, now)
        assertEquals(1, good1.repetitions)
        assertEquals(1, good1.intervalDays)
        val good2 = NoorLocalRepository.computeNextSrsState(good1, SrsGrade.GOOD, now)
        assertEquals(2, good2.repetitions)
        assertEquals(3, good2.intervalDays)
        val easy = NoorLocalRepository.computeNextSrsState(base, SrsGrade.EASY, now)
        assertEquals(3, easy.intervalDays)
        val hard = NoorLocalRepository.computeNextSrsState(good2, SrsGrade.HARD, now)
        assertEquals(0, hard.repetitions)
        assertEquals(1, hard.intervalDays)

        val badges = NoorLocalRepository.computeBadges(streakDays = 3, totalStars = 15, totalReps = 5)
        assertTrue(badges.first { it.id == "first_star" }.unlocked)
        assertTrue(badges.first { it.id == "streak_3" }.unlocked)
        assertTrue(badges.first { it.id == "stars_15" }.unlocked)
        assertFalse(badges.first { it.id == "streak_7" }.unlocked)

        val chunks = splitAyahIntoShortChunks(listOf("قل", "هو", "الله", "أحد", "الله", "الصمد"), 3)
        assertEquals(2, chunks.size)
        assertEquals(listOf("قل", "هو", "الله"), chunks[0])

        val kidsTafsir = buildKidsFriendlyTafsir(112, 1, "Fallback")
        assertTrue(kidsTafsir.contains("واحد"))
    }

    @Test
    fun fatwaErrors_neverExposeRawEnglishFirebaseCodes() {
        val appCheckErr = FatwaAiRepository.toArabicUserMessage(
            IllegalStateException("403 App Check token rejected")
        )
        val quotaErr = FatwaAiRepository.toArabicUserMessage(
            IllegalStateException("429 RESOURCE_EXHAUSTED quota")
        )
        assertFalse(appCheckErr.contains("403"))
        assertFalse(appCheckErr.contains("App Check", ignoreCase = true))
        assertFalse(quotaErr.contains("RESOURCE_EXHAUSTED"))
        assertTrue(appCheckErr.isNotBlank() && quotaErr.isNotBlank())
    }

    @Test
    fun quranLineSpacing_cyclesCleanlyWithIncreasingLineHeights() {
        assertTrue(QuranLineSpacing.BALANCED.lineHeightSp < QuranLineSpacing.COMFORTABLE.lineHeightSp)
        assertTrue(QuranLineSpacing.COMFORTABLE.lineHeightSp < QuranLineSpacing.SPACIOUS.lineHeightSp)
        assertTrue(QuranLineSpacing.COMFORTABLE.lineHeightSp >= 56f)
        assertEquals(QuranLineSpacing.SPACIOUS, QuranLineSpacing.COMFORTABLE.next())
        assertEquals(QuranLineSpacing.BALANCED, QuranLineSpacing.SPACIOUS.next())
        assertEquals(QuranLineSpacing.COMFORTABLE, QuranLineSpacing.BALANCED.next())
        assertEquals(QuranLineSpacing.COMFORTABLE, QuranLineSpacing.fromLevel(99))
    }

    @Test
    fun prayerCalculationConfig_detectsBestMethodForMajorRegions() {
        assertEquals(
            PrayerCalculationMethod.UMM_AL_QURA,
            PrayerCalculationConfig.detectBestMethodForLocation(21.4225, 39.8262) // Makkah
        )
        assertEquals(
            PrayerCalculationMethod.DUBAI,
            PrayerCalculationConfig.detectBestMethodForLocation(25.2048, 55.2708) // Dubai
        )
        assertEquals(
            PrayerCalculationMethod.EGYPTIAN,
            PrayerCalculationConfig.detectBestMethodForLocation(30.0444, 31.2357) // Cairo
        )
        assertEquals(
            PrayerCalculationMethod.TURKEY_DIYANET,
            PrayerCalculationConfig.detectBestMethodForLocation(41.0082, 28.9784) // Istanbul
        )
        assertEquals(
            PrayerCalculationMethod.KARACHI,
            PrayerCalculationConfig.detectBestMethodForLocation(24.8607, 67.0011) // Karachi
        )
        assertEquals(
            PrayerCalculationMethod.ISNA,
            PrayerCalculationConfig.detectBestMethodForLocation(40.7128, -74.0060) // New York
        )
        assertEquals(
            PrayerCalculationMethod.MWL,
            PrayerCalculationConfig.detectBestMethodForLocation(51.5072, -0.1276) // London
        )
    }

    @Test
    fun offlinePrayerCalculator_appliesHanafiAsrManualOffsetsHighLatAndHijriOffset() {
        val makkahCal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.DECEMBER, 6, 12, 0, 0)
        }
        val shafii = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = makkahCal,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneId = "Asia/Riyadh",
            config = PrayerCalculationConfig(asrMadhabName = AsrMadhab.SHAFII.name)
        )
        val hanafi = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = makkahCal,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneId = "Asia/Riyadh",
            config = PrayerCalculationConfig(asrMadhabName = AsrMadhab.HANAFI.name)
        )
        val shafiiAsrMin = shafii.first { it.key == "Asr" }.let { it.hour * 60 + it.minute }
        val hanafiAsrMin = hanafi.first { it.key == "Asr" }.let { it.hour * 60 + it.minute }
        assertTrue("Hanafi Asr ($hanafiAsrMin) should be later than Shafi'i Asr ($shafiiAsrMin)", hanafiAsrMin > shafiiAsrMin)

        val shifted = OfflinePrayerCalculator.calculateDayPrayers(
            calendar = makkahCal,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneId = "Asia/Riyadh",
            config = PrayerCalculationConfig(offsets = mapOf("Fajr" to 5, "Maghrib" to -3))
        )
        val baseFajrMin = shafii.first { it.key == "Fajr" }.let { it.hour * 60 + it.minute }
        val shiftedFajrMin = shifted.first { it.key == "Fajr" }.let { it.hour * 60 + it.minute }
        val baseMaghribMin = shafii.first { it.key == "Maghrib" }.let { it.hour * 60 + it.minute }
        val shiftedMaghribMin = shifted.first { it.key == "Maghrib" }.let { it.hour * 60 + it.minute }
        assertEquals(baseFajrMin + 5, shiftedFajrMin)
        assertEquals(baseMaghribMin - 3, shiftedMaghribMin)

        // High-latitude test (Oslo in June) with all 3 high-latitude rules
        val osloSummer = Calendar.getInstance(TimeZone.getTimeZone("Europe/Oslo")).apply {
            set(2026, Calendar.JUNE, 21, 12, 0, 0)
        }
        HighLatitudeRule.entries.forEach { rule ->
            val osloPrayers = OfflinePrayerCalculator.calculateDayPrayers(
                calendar = osloSummer,
                latitude = 59.9139,
                longitude = 10.7522,
                timeZoneId = "Europe/Oslo",
                config = PrayerCalculationConfig(
                    methodName = PrayerCalculationMethod.MWL.name,
                    highLatitudeRuleName = rule.name
                )
            )
            assertEquals(6, osloPrayers.size)
            val mins = osloPrayers.map { it.hour * 60 + it.minute }
            assertTrue("Oslo times should remain within 0..1439 for $rule", mins.all { it in 0..1439 })
            for (i in 0 until 4) {
                assertTrue("Oslo prayer $i (${mins[i]}) should precede ${i + 1} (${mins[i + 1]}) for $rule", mins[i] < mins[i + 1])
            }
            val maghribMin = mins[4]
            val ishaMin = mins[5]
            val fajrMin = mins[0]
            assertTrue(
                "Oslo summer Isha ($ishaMin) should be after Maghrib ($maghribMin) or wrap after midnight up to Fajr ($fajrMin) for $rule",
                ishaMin > maghribMin || ishaMin <= fajrMin
            )
        }

        val osloWinter = Calendar.getInstance(TimeZone.getTimeZone("Europe/Oslo")).apply {
            set(2026, Calendar.DECEMBER, 21, 12, 0, 0)
        }
        HighLatitudeRule.entries.forEach { rule ->
            val winterPrayers = OfflinePrayerCalculator.calculateDayPrayers(
                calendar = osloWinter,
                latitude = 59.9139,
                longitude = 10.7522,
                timeZoneId = "Europe/Oslo",
                config = PrayerCalculationConfig(
                    methodName = PrayerCalculationMethod.MWL.name,
                    highLatitudeRuleName = rule.name
                )
            )
            val wMins = winterPrayers.map { it.hour * 60 + it.minute }
            for (i in 0 until wMins.lastIndex) {
                assertTrue("Oslo winter prayer $i should precede ${i + 1} for $rule", wMins[i] < wMins[i + 1])
            }
        }

        // Hijri date offset changes formatted date string
        val hijriBase = OfflinePrayerCalculator.formatOfflineHijriDate(makkahCal, dayOffset = 0)
        val hijriPlus1 = OfflinePrayerCalculator.formatOfflineHijriDate(makkahCal, dayOffset = 1)
        assertTrue(hijriBase != hijriPlus1)
    }

    @Test
    fun prayerAlertSettings_updatesPerPrayerModesAndPreReminders() {
        val initial = PrayerAlertSettings()
        assertEquals(PrayerAlertMode.FULL, initial.modeFor("Fajr"))
        assertTrue(initial.isPreReminderEnabledFor("Fajr"))

        val updated = initial
            .withPrayerMode("Fajr", PrayerAlertMode.SILENT)
            .withPrayerMode("Isha", PrayerAlertMode.OFF)
            .togglePreReminderFor("Asr")

        assertEquals(PrayerAlertMode.SILENT, updated.modeFor("Fajr"))
        assertEquals(PrayerAlertMode.OFF, updated.modeFor("Isha"))
        assertEquals(PrayerAlertMode.FULL, updated.modeFor("Dhuhr"))
        assertFalse(updated.isPreReminderEnabledFor("Asr"))
        assertTrue(updated.isPreReminderEnabledFor("Fajr"))

        val reEnabled = updated.togglePreReminderFor("Asr")
        assertTrue(reEnabled.isPreReminderEnabledFor("Asr"))
    }

    @Test
    fun offlineAdhkarLibrary_coversAllTwelveCategoriesWithGlobalSearchAndFavorites() {
        assertEquals(12, AdhkarCategory.entries.size)
        assertTrue("Expected comprehensive library >= 95 entries", OfflineAdhkarLibrary.allEntries.size >= 95)
        AdhkarCategory.entries.forEach { category ->
            val items = OfflineAdhkarLibrary.entriesFor(category)
            assertTrue("Category ${category.name} should have entries", items.isNotEmpty())
            assertTrue("All counts should be positive for ${category.name}", items.all { it.targetCount > 0 })
            assertTrue("All text should be non-blank for ${category.name}", items.all { it.text.isNotBlank() })
            assertTrue("All titles should be non-blank for ${category.name}", items.all { it.title.isNotBlank() })
        }
        com.example.data.model.AdhkarGroup.entries.forEach { group ->
            assertTrue(
                "Group ${group.name} should contain categories",
                OfflineAdhkarLibrary.categoriesInGroup(group).isNotEmpty()
            )
        }
        val allIds = OfflineAdhkarLibrary.allEntries.map { it.id }
        assertEquals("Dhikr IDs must be unique", allIds.size, allIds.toSet().size)

        // Global Arabic-normalized search across categories
        val kursiResults = OfflineAdhkarLibrary.search("الكرسي")
        assertTrue("Should find Ayat al-Kursi across Morning/Evening/Sleep/After Prayer", kursiResults.size >= 3)
        assertTrue(kursiResults.map { it.category }.toSet().size >= 3)

        val travelResults = OfflineAdhkarLibrary.search("سفر")
        assertTrue(travelResults.any { it.category == AdhkarCategory.TRAVEL })

        val parentsResults = OfflineAdhkarLibrary.search("الوالدين")
        assertTrue(parentsResults.any { it.category == AdhkarCategory.QURANIC_DUAS })

        assertTrue(OfflineAdhkarLibrary.search("كلمةغيرموجودةإطلاقا").isEmpty())

        // Favorites helper
        val favs = OfflineAdhkarLibrary.favorites(setOf("m_1", "q_3"))
        assertEquals(2, favs.size)
        assertEquals(listOf("m_1", "q_3"), favs.map { it.id })
    }

    @Test
    fun khatmaPlan_computesAccurateDailyTargetsAndClampsBounds() {
        val plan30Start = NoorLocalRepository.computeKhatmaPlan(targetDays = 30, currentPage = 0)
        assertEquals(604, plan30Start.remainingPages)
        assertEquals(21, plan30Start.pagesPerDay)
        assertEquals(208, plan30Start.ayahsPerDay)
        assertEquals("1.0", plan30Start.juzPerDayFormatted)
        assertEquals(0f, plan30Start.progressFraction, 0.001f)

        val planMid = NoorLocalRepository.computeKhatmaPlan(targetDays = 15, currentPage = 302)
        assertEquals(302, planMid.remainingPages)
        assertEquals(41, planMid.pagesPerDay)
        assertEquals(0.5f, planMid.progressFraction, 0.001f)
        assertEquals(8, planMid.estimatedDaysRemaining)

        val planDone = NoorLocalRepository.computeKhatmaPlan(targetDays = 7, currentPage = 700)
        assertEquals(604, planDone.currentPage)
        assertEquals(0, planDone.remainingPages)
        assertEquals(0, planDone.estimatedDaysRemaining)
        assertEquals(1f, planDone.progressFraction, 0.001f)
    }

    @Test
    fun fridayKahfReminder_alwaysSchedulesFutureFridayAt9Am() {
        val tzId = "Asia/Riyadh"
        val tz = TimeZone.getTimeZone(tzId)

        // Check across all 7 days of week, including Friday after 09:00
        val testMoments = listOf(
            Calendar.getInstance(tz).apply { set(2026, Calendar.DECEMBER, 7, 10, 0, 0) },  // Monday
            Calendar.getInstance(tz).apply { set(2026, Calendar.DECEMBER, 11, 8, 30, 0) }, // Friday before 9
            Calendar.getInstance(tz).apply { set(2026, Calendar.DECEMBER, 11, 9, 1, 0) },  // Friday after 9
            Calendar.getInstance(tz).apply { set(2026, Calendar.DECEMBER, 12, 20, 0, 0) }  // Saturday
        )
        testMoments.forEach { cal ->
            val now = cal.timeInMillis
            val trigger = PrayerNotificationScheduler.computeNextFridayKahfTriggerMillis(now, tzId)
            assertTrue("Trigger must be strictly in the future", trigger > now)
            val resultCal = Calendar.getInstance(tz).apply { timeInMillis = trigger }
            assertEquals(Calendar.FRIDAY, resultCal.get(Calendar.DAY_OF_WEEK))
            assertEquals(9, resultCal.get(Calendar.HOUR_OF_DAY))
            assertEquals(0, resultCal.get(Calendar.MINUTE))
            assertEquals(0, resultCal.get(Calendar.SECOND))
        }
    }

    @Test
    fun presetCities_hasExpandedGlobalCoverageWithValidCoordinates() {
        val repo = PrayerRepository()
        val cities = repo.presetCities
        assertTrue("Expected at least 40 preset cities, got ${cities.size}", cities.size >= 40)
        assertEquals("City names must be unique", cities.size, cities.map { it.arabicName }.toSet().size)
        cities.forEach { city ->
            assertTrue("Valid latitude for ${city.arabicName}", city.latitude in -90.0..90.0)
            assertTrue("Valid longitude for ${city.arabicName}", city.longitude in -180.0..180.0)
            assertTrue("Non-blank timezone for ${city.arabicName}", city.timeZoneId.isNotBlank())
        }
    }

    @Test
    fun widgetContentProvider_coversJuzSmartAdhkarFastingAndMidnightDelay() {
        assertTrue(com.example.widgets.WidgetContentProvider.DAILY_AYAHS.size >= 10)
        assertTrue(com.example.widgets.WidgetContentProvider.DAILY_HADITHS.size >= 10)
        assertTrue(com.example.widgets.WidgetContentProvider.SUNNAH_CARDS.size >= 8)

        assertEquals("الجزء الأول", com.example.widgets.WidgetContentProvider.juzLabelForPage(1))
        assertEquals("الجزء الثلاثون", com.example.widgets.WidgetContentProvider.juzLabelForPage(604))

        assertEquals(
            com.example.widgets.SmartAdhkarPeriod.MORNING,
            com.example.widgets.WidgetContentProvider.smartAdhkarPeriod(7)
        )
        assertEquals(
            com.example.widgets.SmartAdhkarPeriod.EVENING,
            com.example.widgets.WidgetContentProvider.smartAdhkarPeriod(16)
        )
        assertEquals(
            com.example.widgets.SmartAdhkarPeriod.SLEEP,
            com.example.widgets.WidgetContentProvider.smartAdhkarPeriod(23)
        )

        val monday = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 7, 10, 0, 0) }
        val reminder = com.example.widgets.WidgetContentProvider.computeFastingReminder(monday)
        assertTrue(reminder.title.isNotBlank())
        assertTrue(reminder.virtue.isNotBlank())

        val delay = com.example.widgets.WidgetMidnightScheduler.millisUntilNextMidnight()
        assertTrue("Delay must be positive", delay in 60_000L..(25L * 3600L * 1000L))
    }

    @Test
    fun widgetContentProvider_ornateWeekdayCoversAllSevenDaysWithDiacritics() {
        val plainDays = listOf("السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")
        plainDays.forEach { day ->
            val ornate = com.example.widgets.WidgetContentProvider.ornateWeekday(day)
            assertTrue("Ornate weekday for $day should differ from plain", ornate != day)
            assertTrue("Ornate weekday for $day should include kashida elongation", ornate.contains('ـ'))
        }
        assertEquals("الْـجُـمُـعَـةُ", com.example.widgets.WidgetContentProvider.ornateWeekday("الجمعة"))
        assertEquals("السَّـبْـتُ", com.example.widgets.WidgetContentProvider.ornateWeekday("السبت"))
        assertEquals("الإِثْـنَـيْـنُ", com.example.widgets.WidgetContentProvider.ornateWeekday("الاثنين"))
    }

    @Test
    fun khatmaPlannerCalculator_computesModesPrayerSplitStreakAndDates() {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val nowMillis = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 25, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Juz mapping boundaries
        assertEquals(1, com.example.data.model.KhatmaPlannerCalculator.juzForPage(1))
        assertEquals(2, com.example.data.model.KhatmaPlannerCalculator.juzForPage(22))
        assertEquals(30, com.example.data.model.KhatmaPlannerCalculator.juzForPage(604))
        assertEquals(582, com.example.data.model.KhatmaPlannerCalculator.startPageForJuz(30))

        // Prayer split sums exactly to dailyPages
        val split20 = com.example.data.model.KhatmaPlannerCalculator.computePrayerSplit(20)
        assertEquals(5, split20.size)
        assertEquals(20, split20.sumOf { it.second })
        assertTrue(split20.all { it.second == 4 })
        val split22 = com.example.data.model.KhatmaPlannerCalculator.computePrayerSplit(22)
        assertEquals(22, split22.sumOf { it.second })

        // BY_DURATION: fresh plan at page 1, 30 days -> 21 pages/day, starts at page 1..21
        val durationPlan = com.example.data.model.KhatmaPlan(
            targetDays = 30,
            currentPage = 1,
            startDateMillis = nowMillis,
            dailyMode = com.example.data.model.KhatmaDailyMode.BY_DURATION.name
        )
        val durationSummary = com.example.data.model.KhatmaPlannerCalculator.computeSummary(durationPlan, nowMillis, tz)
        assertEquals(21, durationSummary.dailyPages)
        assertEquals(604, durationSummary.remainingPages)
        assertEquals(1, durationSummary.todayTargetFromPage)
        assertEquals(21, durationSummary.todayTargetToPage)
        assertEquals(29, durationSummary.daysRemaining)
        assertTrue(durationSummary.expectedCompletionMillis > nowMillis)
        assertTrue(durationSummary.expectedCompletionDateLabel.isNotBlank())
        assertFalse(durationSummary.isCompletedToday)
        assertFalse(durationSummary.isKhatmaComplete)

        // BY_DAILY_PAGES: 10 pages/day from page 1 -> 61 days remaining
        val dailyPlan = durationPlan.copy(
            dailyMode = com.example.data.model.KhatmaDailyMode.BY_DAILY_PAGES.name,
            customDailyPages = 10
        )
        val dailySummary = com.example.data.model.KhatmaPlannerCalculator.computeSummary(dailyPlan, nowMillis, tz)
        assertEquals(10, dailySummary.dailyPages)
        assertEquals(61, dailySummary.daysRemaining)
        assertEquals(10, dailySummary.todayTargetToPage)

        // Completing today's wird advances page, counts day, starts streak, and avoids double counting
        val afterDay1 = com.example.data.model.KhatmaPlannerCalculator.markTodayWirdCompleted(durationPlan, nowMillis, tz)
        assertEquals(21, afterDay1.currentPage)
        assertEquals(1, afterDay1.completedDaysCount)
        assertEquals(1, afterDay1.streakDays)
        val afterDuplicateTap = com.example.data.model.KhatmaPlannerCalculator.markTodayWirdCompleted(afterDay1, nowMillis, tz)
        assertEquals(afterDay1, afterDuplicateTap)

        // Consecutive day increments streak
        val tomorrowMillis = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val afterDay2 = com.example.data.model.KhatmaPlannerCalculator.markTodayWirdCompleted(afterDay1, tomorrowMillis, tz)
        assertEquals(2, afterDay2.completedDaysCount)
        assertEquals(2, afterDay2.streakDays)
        assertEquals(42, afterDay2.currentPage)

        // Finishing last pages increments completedKhatmasCount
        val nearEndPlan = durationPlan.copy(currentPage = 600, completedDaysCount = 28)
        val completed = com.example.data.model.KhatmaPlannerCalculator.markTodayWirdCompleted(nearEndPlan, nowMillis, tz)
        assertEquals(604, completed.currentPage)
        assertEquals(1, completed.completedKhatmasCount)
        val completedSummary = com.example.data.model.KhatmaPlannerCalculator.computeSummary(completed, nowMillis, tz)
        assertTrue(completedSummary.isKhatmaComplete)
        assertEquals(0, completedSummary.daysRemaining)

        // Starting a new khatma resets to page 1 while preserving completed count
        val restarted = com.example.data.model.KhatmaPlannerCalculator.startNewKhatma(
            plan = completed,
            countCurrentAsCompleted = false,
            nowMillis = tomorrowMillis
        )
        assertEquals(1, restarted.currentPage)
        assertEquals(0, restarted.completedDaysCount)
        assertEquals("", restarted.completedTodayDateKey)
        assertEquals(1, restarted.completedKhatmasCount)
    }
}
