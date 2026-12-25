package com.example.data.remote

import android.content.Context
import com.example.data.model.AVAILABLE_RECITERS
import com.example.data.model.AyahDisplayItem
import com.example.data.model.AyahSearchResult
import com.example.data.model.BundledSurahDto
import com.example.data.model.SurahContent
import com.example.data.model.SurahSummary
import com.example.data.model.normalizeArabicForSearch
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 100% Offline Quran & Tafsir repository backed by bundled assets/quran_full.json
 * (114 Surahs, 6,236 Ayahs in Uthmani script + Al-Muyassar Tafsir).
 */
class QuranRepository(private val context: Context) {

    private var cachedAllSurahs: List<BundledSurahDto>? = null

    private suspend fun ensureLoaded(): List<BundledSurahDto> {
        cachedAllSurahs?.let { return it }
        return withContext(Dispatchers.IO) {
            val adapter = NetworkModule.moshi.adapter<List<BundledSurahDto>>(
                Types.newParameterizedType(List::class.java, BundledSurahDto::class.java)
            )
            val json = context.assets.open("quran_full.json").bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            val parsed = adapter.fromJson(json).orEmpty()
            cachedAllSurahs = parsed
            parsed
        }
    }

    suspend fun getSurahs(): List<SurahSummary> {
        return ensureLoaded().map { dto ->
            SurahSummary(
                number = dto.num,
                name = dto.name,
                englishName = dto.en,
                englishNameTranslation = "",
                numberOfAyahs = dto.ayahs.size,
                revelationType = dto.rev
            )
        }
    }

    suspend fun getSurahContent(
        surahNumber: Int,
        reciterId: String = AVAILABLE_RECITERS.first().id
    ): SurahContent {
        val all = ensureLoaded()
        val dto = all.firstOrNull { it.num == surahNumber } ?: all.first()
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId } ?: AVAILABLE_RECITERS.first()

        val summary = SurahSummary(
            number = dto.num,
            name = dto.name,
            englishName = dto.en,
            englishNameTranslation = "",
            numberOfAyahs = dto.ayahs.size,
            revelationType = dto.rev
        )

        val items = dto.ayahs.map { a ->
            AyahDisplayItem(
                globalNumber = a.g,
                numberInSurah = a.n,
                uthmaniText = a.t,
                tafsirText = a.f,
                audioUrl = reciter.buildAyahUrl(a.g),
                juz = a.j,
                page = a.p
            )
        }
        return SurahContent(summary = summary, ayahs = items)
    }

    suspend fun searchAyahsByWords(
        query: String,
        includeTafsir: Boolean = false,
        limit: Int = 60
    ): List<AyahSearchResult> = withContext(Dispatchers.Default) {
        val normalizedQuery = normalizeArabicForSearch(query)
        if (normalizedQuery.length < 2) return@withContext emptyList()
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return@withContext emptyList()

        val all = ensureLoaded()
        val results = ArrayList<AyahSearchResult>(limit)

        for (surah in all) {
            for (ayah in surah.ayahs) {
                val normalizedVerse = normalizeArabicForSearch(ayah.t)
                val matchesVerse = tokens.all { token -> normalizedVerse.contains(token) }
                val matchesTafsir = if (includeTafsir && !matchesVerse) {
                    val normalizedTafsir = normalizeArabicForSearch(ayah.f)
                    tokens.all { token -> normalizedTafsir.contains(token) }
                } else {
                    false
                }

                if (matchesVerse || matchesTafsir) {
                    results.add(
                        AyahSearchResult(
                            surahNumber = surah.num,
                            surahName = surah.name,
                            ayahNumber = ayah.n,
                            globalNumber = ayah.g,
                            uthmaniText = ayah.t,
                            tafsirText = ayah.f
                        )
                    )
                    if (results.size >= limit) return@withContext results
                }
            }
        }
        results
    }
}
