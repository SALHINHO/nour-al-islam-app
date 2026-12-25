package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.BundledHadithDto
import com.example.data.model.HadithBooks
import com.example.data.model.HadithCategory
import com.example.data.model.HadithCollection
import com.example.data.model.HadithItem
import com.example.data.model.toArabicDigits
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Hadith repository supporting:
 * - Bundled 40 Nawawi hadiths (available immediately on first launch)
 * - Complete Sahih al-Bukhari & Sahih Muslim collections downloaded from open CDN
 *   and cached locally in internal storage for fast offline reading and search.
 */
class HadithRepository(private val context: Context) {

    private val collectionCaches = ConcurrentHashMap<HadithCollection, List<HadithItem>>()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun collectionFile(collection: HadithCollection): File =
        File(context.filesDir, "hadith_${collection.id}.json")

    fun isCollectionDownloaded(collection: HadithCollection): Boolean {
        if (collection == HadithCollection.NAWAWI) return true
        val file = collectionFile(collection)
        return file.exists() && file.length() > 1024L
    }

    fun getDownloadedCollections(): Set<HadithCollection> =
        HadithCollection.entries.filter { isCollectionDownloaded(it) }.toSet()

    fun getCollectionFileSizeBytes(collection: HadithCollection): Long {
        if (collection == HadithCollection.NAWAWI) return 0L
        val file = collectionFile(collection)
        return if (file.exists()) file.length() else 0L
    }

    fun deleteCollection(collection: HadithCollection) {
        if (collection == HadithCollection.NAWAWI) return
        collectionCaches.remove(collection)
        runCatching { collectionFile(collection).delete() }
    }

    suspend fun getHadiths(): List<HadithItem> = loadCollection(HadithCollection.NAWAWI)

    suspend fun loadCollection(collection: HadithCollection): List<HadithItem> {
        collectionCaches[collection]?.let { return it }
        return withContext(Dispatchers.IO) {
            val items = when (collection) {
                HadithCollection.NAWAWI -> loadBundledNawawi()
                HadithCollection.BUKHARI, HadithCollection.MUSLIM -> {
                    val file = collectionFile(collection)
                    if (!file.exists() || file.length() <= 1024L) {
                        emptyList()
                    } else {
                        parseExternalHadithFile(collection, file)
                    }
                }
            }
            if (items.isNotEmpty()) {
                collectionCaches[collection] = items
            }
            items
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun downloadCollection(
        collection: HadithCollection,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Result<List<HadithItem>> = withContext(Dispatchers.IO) {
        if (collection == HadithCollection.NAWAWI) {
            return@withContext Result.success(loadCollection(collection))
        }
        val primaryUrl = collection.downloadUrl
            ?: return@withContext Result.failure(IllegalArgumentException("لا يوجد رابط تحميل لهذه المجموعة"))

        if (!isNetworkAvailable()) {
            return@withContext Result.failure(IllegalStateException("لا يوجد اتصال بالإنترنت"))
        }

        val urls = listOfNotNull(primaryUrl, collection.fallbackUrl)
        val targetFile = collectionFile(collection)
        val tempFile = File(context.filesDir, "hadith_${collection.id}.json.tmp")
        var lastError: Throwable? = null

        for (url in urls) {
            try {
                val request = Request.Builder().url(url).get().build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("استجابة فارغة من الخادم")
                    val totalBytes = body.contentLength()
                    var downloaded = 0L
                    var lastReported = 0L

                    body.byteStream().use { input ->
                        tempFile.outputStream().buffered().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (downloaded - lastReported >= 64 * 1024L || (totalBytes > 0 && downloaded == totalBytes)) {
                                    lastReported = downloaded
                                    onProgress(downloaded, totalBytes)
                                }
                            }
                            output.flush()
                        }
                    }
                }

                val parsed = parseExternalHadithFile(collection, tempFile)
                if (parsed.isEmpty()) {
                    throw IllegalStateException("تعذر قراءة الأحاديث من الملف المحمّل")
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                collectionCaches[collection] = parsed
                return@withContext Result.success(parsed)
            } catch (e: Throwable) {
                runCatching { tempFile.delete() }
                lastError = e
            }
        }

        Result.failure(
            lastError ?: IllegalStateException("تعذر تحميل ${collection.arabicLabel}. يرجى إعادة المحاولة.")
        )
    }

    private fun loadBundledNawawi(): List<HadithItem> {
        val adapter = NetworkModule.moshi.adapter<List<BundledHadithDto>>(
            Types.newParameterizedType(List::class.java, BundledHadithDto::class.java)
        )
        val json = context.assets.open("hadith_nawawi.json").bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val parsed = adapter.fromJson(json).orEmpty()
        return parsed.map { dto ->
            HadithItem(
                id = dto.n,
                number = dto.n,
                text = dto.t.trim(),
                category = categorizeNawawiHadith(dto.n, dto.t),
                source = "الأربعون النووية • حديث رقم ${dto.n.toArabicDigits()}",
                collection = HadithCollection.NAWAWI
            )
        }
    }

    fun parseExternalHadithJson(collection: HadithCollection, jsonText: String): List<HadithItem> {
        val root = JSONObject(jsonText)
        val hadithsArray = root.optJSONArray("hadiths") ?: return emptyList()
        val idOffset = if (collection == HadithCollection.BUKHARI) 100_000 else 200_000
        val result = ArrayList<HadithItem>(hadithsArray.length())

        for (i in 0 until hadithsArray.length()) {
            val obj = hadithsArray.optJSONObject(i) ?: continue
            val text = obj.optString("text", "").trim()
            if (text.isEmpty()) continue

            val numberDouble = obj.optDouble("arabicnumber", obj.optDouble("hadithnumber", (i + 1).toDouble()))
            val number = if (numberDouble.isNaN() || numberDouble <= 0.0) i + 1 else numberDouble.toInt()
            val refObj = obj.optJSONObject("reference")
            val bookNum = refObj?.optInt("book", -1)?.takeIf { it >= 0 }
            val resolvedBookTitle = HadithBooks.bookTitleArabic(collection, bookNum)
            val sourceLabel = when {
                resolvedBookTitle != null -> "${collection.arabicLabel} • $resolvedBookTitle • حديث ${number.toArabicDigits()}"
                bookNum != null && bookNum > 0 -> "${collection.arabicLabel} • كتاب ${bookNum.toArabicDigits()} • حديث ${number.toArabicDigits()}"
                else -> "${collection.arabicLabel} • حديث رقم ${number.toArabicDigits()}"
            }
            val category = HadithBooks.categoryForBook(collection, bookNum)
                ?: categorizeGeneralHadith(text)

            result.add(
                HadithItem(
                    id = idOffset + i,
                    number = number,
                    text = text,
                    category = category,
                    source = sourceLabel,
                    collection = collection,
                    bookNumber = bookNum,
                    bookTitle = resolvedBookTitle
                )
            )
        }
        return result
    }

    private fun parseExternalHadithFile(collection: HadithCollection, file: File): List<HadithItem> {
        val jsonText = file.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseExternalHadithJson(collection, jsonText)
    }

    fun pickHadithOfTheDay(hadiths: List<HadithItem>): HadithItem? {
        if (hadiths.isEmpty()) return null
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return hadiths[dayOfYear % hadiths.size]
    }

    private fun categorizeGeneralHadith(text: String): HadithCategory {
        return when {
            "إيمان" in text || "آمن" in text || "التوحيد" in text || "الجنة" in text ||
                "النار" in text || "القيامة" in text || "القدر" in text -> HadithCategory.FAITH
            "صلاة" in text || "صوم" in text || "صيام" in text || "زكاة" in text ||
                "حج" in text || "وضوء" in text || "غسل" in text || "مسجد" in text ||
                "ركوع" in text || "سجود" in text -> HadithCategory.WORSHIP
            "بيع" in text || "شراء" in text || "ربا" in text || "دين" in text ||
                "قرض" in text || "ميراث" in text || "نكاح" in text || "طلاق" in text ||
                "حلال" in text || "حرام" in text || "قضاء" in text -> HadithCategory.TRANSACTIONS
            "ذكر" in text || "سبح" in text || "دعاء" in text || "استغفر" in text ||
                "اللهم" in text || "تكبير" in text || "تهليل" in text -> HadithCategory.ADHKAR
            "العلم" in text || "العلماء" in text || "قرآن" in text || "تفسير" in text ||
                "فضل" in text -> HadithCategory.KNOWLEDGE
            else -> HadithCategory.ETHICS
        }
    }

    private fun categorizeNawawiHadith(number: Int, text: String): HadithCategory {
        return when (number) {
            2, 3, 4, 21, 31, 40, 41 -> HadithCategory.FAITH
            1, 8, 22, 23, 28, 38 -> HadithCategory.WORSHIP
            6, 9, 10, 12, 29, 30, 32, 36 -> HadithCategory.TRANSACTIONS
            24, 25, 26, 33, 42 -> HadithCategory.ADHKAR
            5, 7, 19, 37, 39 -> HadithCategory.KNOWLEDGE
            11, 13, 14, 15, 16, 17, 18, 20, 27, 34, 35 -> HadithCategory.ETHICS
            else -> categorizeGeneralHadith(text)
        }
    }
}
