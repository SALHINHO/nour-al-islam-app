package com.example.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.db.NoorLocalRepository
import com.example.data.local.db.ReciterDownloadStateEntity
import com.example.data.model.AVAILABLE_RECITERS
import com.example.data.model.TOTAL_QURAN_AYAHS
import com.example.data.remote.QuranRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * WorkManager background worker that downloads any reciter's complete Quran recitation
 * (6,236 ayahs or 114 surah MP3s for surah-only reciters), skips already-cached valid files
 * for seamless resume, and persists live progress into Room.
 */
class ReciterDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val reciterId = inputData.getString(KEY_RECITER_ID) ?: return@withContext Result.failure()
        val allowCellular = inputData.getBoolean(KEY_ALLOW_CELLULAR, false)
        val reciter = AVAILABLE_RECITERS.firstOrNull { it.id == reciterId }
            ?: return@withContext Result.failure()

        val dbRepo = NoorLocalRepository.getInstance(applicationContext)
        val audioPlayer = QuranAudioPlayer.getInstance(applicationContext)
        val quranRepo = QuranRepository(applicationContext)
        val summaries = runCatching { quranRepo.getSurahs() }.getOrElse {
            return@withContext Result.retry()
        }
        if (summaries.isEmpty()) return@withContext Result.retry()

        var stats = audioPlayer.computeReciterStorageStats(reciterId, summaries)
        dbRepo.upsertReciterDownloadState(
            ReciterDownloadStateEntity(
                reciterId = reciterId,
                downloadedAyahs = stats.downloadedAyahs,
                downloadedSurahs = stats.downloadedSurahs,
                sizeBytes = stats.sizeBytes,
                isDownloading = true,
                isPaused = false,
                waitingForWifi = false,
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        var totalAyahsDone = stats.downloadedAyahs
        var totalSurahsDone = stats.downloadedSurahs
        var totalSizeBytes = stats.sizeBytes
        var hadNetworkFailure = false

        try {
            if (reciter.isSurahOnly) {
                for (summary in summaries) {
                    if (isStopped) throw CancellationException("Worker stopped")
                    if (!hasAllowedNetwork(applicationContext, allowCellular)) {
                        persistWaitingState(dbRepo, reciterId, totalAyahsDone, totalSurahsDone, totalSizeBytes, allowCellular)
                        return@withContext Result.retry()
                    }
                    val outFile = audioPlayer.localSurahFile(reciterId, summary.number)
                    if (outFile.exists() && outFile.length() > MIN_VALID_BYTES) {
                        continue
                    }
                    val url = reciter.buildSurahUrl(summary.number) ?: continue
                    val ok = runCatching { downloadToFile(url, outFile) }.isSuccess
                    if (ok) {
                        totalSizeBytes += outFile.length()
                        totalSurahsDone = (totalSurahsDone + 1).coerceAtMost(summaries.size)
                        totalAyahsDone = (totalAyahsDone + summary.numberOfAyahs).coerceAtMost(TOTAL_QURAN_AYAHS)
                        dbRepo.upsertReciterDownloadState(
                            ReciterDownloadStateEntity(
                                reciterId = reciterId,
                                downloadedAyahs = totalAyahsDone,
                                downloadedSurahs = totalSurahsDone,
                                sizeBytes = totalSizeBytes,
                                isDownloading = true,
                                isPaused = false,
                                waitingForWifi = false,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                        setProgress(workDataOf(KEY_DONE to totalAyahsDone, KEY_TOTAL to TOTAL_QURAN_AYAHS))
                    } else {
                        hadNetworkFailure = true
                    }
                }
            } else {
                for (summary in summaries) {
                    if (isStopped) throw CancellationException("Worker stopped")
                    val surah = runCatching { quranRepo.getSurahContent(summary.number, reciterId) }.getOrNull()
                        ?: continue

                    var surahAllReady = true
                    var newlyDownloadedInSurah = 0
                    for (ayah in surah.ayahs) {
                        if (isStopped) throw CancellationException("Worker stopped")
                        if (audioPlayer.isAyahAvailableOffline(reciterId, summary.number, ayah.numberInSurah)) {
                            continue
                        }
                        if (!hasAllowedNetwork(applicationContext, allowCellular)) {
                            persistWaitingState(dbRepo, reciterId, totalAyahsDone, totalSurahsDone, totalSizeBytes, allowCellular)
                            return@withContext Result.retry()
                        }
                        val outFile = audioPlayer.localHdAyahFilePublic(reciterId, summary.number, ayah.numberInSurah)
                        val downloaded = runCatching {
                            downloadToFile(reciter.buildHdAyahUrl(summary.number, ayah.numberInSurah), outFile)
                            true
                        }.getOrElse {
                            if (reciter.hasIslamicNetworkCdn) {
                                runCatching {
                                    downloadToFile(reciter.buildAyahUrl(ayah.globalNumber), outFile)
                                    true
                                }.getOrDefault(false)
                            } else {
                                false
                            }
                        }

                        if (downloaded) {
                            totalAyahsDone = (totalAyahsDone + 1).coerceAtMost(TOTAL_QURAN_AYAHS)
                            totalSizeBytes += outFile.length()
                            newlyDownloadedInSurah++
                            if (newlyDownloadedInSurah % 5 == 0 || totalAyahsDone == TOTAL_QURAN_AYAHS) {
                                dbRepo.upsertReciterDownloadState(
                                    ReciterDownloadStateEntity(
                                        reciterId = reciterId,
                                        downloadedAyahs = totalAyahsDone,
                                        downloadedSurahs = totalSurahsDone,
                                        sizeBytes = totalSizeBytes,
                                        isDownloading = true,
                                        isPaused = false,
                                        waitingForWifi = false,
                                        updatedAtMillis = System.currentTimeMillis()
                                    )
                                )
                                setProgress(workDataOf(KEY_DONE to totalAyahsDone, KEY_TOTAL to TOTAL_QURAN_AYAHS))
                            }
                        } else {
                            surahAllReady = false
                            hadNetworkFailure = true
                        }
                    }

                    if (surahAllReady && newlyDownloadedInSurah > 0) {
                        totalSurahsDone = (totalSurahsDone + 1).coerceAtMost(summaries.size)
                    }
                }
            }

            stats = audioPlayer.computeReciterStorageStats(reciterId, summaries)
            dbRepo.upsertReciterDownloadState(
                ReciterDownloadStateEntity(
                    reciterId = reciterId,
                    downloadedAyahs = stats.downloadedAyahs,
                    downloadedSurahs = stats.downloadedSurahs,
                    sizeBytes = stats.sizeBytes,
                    isDownloading = false,
                    isPaused = false,
                    waitingForWifi = false,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            if (stats.isComplete || !hadNetworkFailure) Result.success() else Result.retry()
        } catch (e: CancellationException) {
            stats = audioPlayer.computeReciterStorageStats(reciterId, summaries)
            dbRepo.upsertReciterDownloadState(
                ReciterDownloadStateEntity(
                    reciterId = reciterId,
                    downloadedAyahs = stats.downloadedAyahs,
                    downloadedSurahs = stats.downloadedSurahs,
                    sizeBytes = stats.sizeBytes,
                    isDownloading = false,
                    isPaused = true,
                    waitingForWifi = false,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            throw e
        }
    }

    private suspend fun persistWaitingState(
        dbRepo: NoorLocalRepository,
        reciterId: String,
        ayahs: Int,
        surahs: Int,
        bytes: Long,
        allowCellular: Boolean
    ) {
        dbRepo.upsertReciterDownloadState(
            ReciterDownloadStateEntity(
                reciterId = reciterId,
                downloadedAyahs = ayahs,
                downloadedSurahs = surahs,
                sizeBytes = bytes,
                isDownloading = false,
                isPaused = false,
                waitingForWifi = !allowCellular,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun downloadToFile(url: String, outFile: File) {
        outFile.parentFile?.mkdirs()
        val tempFile = File(outFile.parentFile, "${outFile.name}.tmp")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NoorAlIslamAndroid/1.0")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("Empty body")
            body.byteStream().use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
        if (tempFile.exists() && tempFile.length() > MIN_VALID_BYTES) {
            if (outFile.exists()) outFile.delete()
            tempFile.renameTo(outFile)
        } else {
            tempFile.delete()
            throw IllegalStateException("Invalid audio file")
        }
    }

    companion object {
        const val KEY_RECITER_ID = "reciter_id"
        const val KEY_ALLOW_CELLULAR = "allow_cellular"
        const val KEY_DONE = "done"
        const val KEY_TOTAL = "total"
        private const val MIN_VALID_BYTES = 128L

        fun workName(reciterId: String): String = "reciter_offline_download_$reciterId"

        fun isOnCellularOnly(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            val hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            val hasCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            return hasCellular && !hasWifi
        }

        private fun hasAllowedNetwork(context: Context, allowCellular: Boolean): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
            if (allowCellular) return true
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }

        fun enqueueDownload(context: Context, reciterId: String, allowCellular: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (allowCellular) NetworkType.CONNECTED else NetworkType.UNMETERED
                )
                .build()

            val request = OneTimeWorkRequestBuilder<ReciterDownloadWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setInputData(
                    workDataOf(
                        KEY_RECITER_ID to reciterId,
                        KEY_ALLOW_CELLULAR to allowCellular
                    )
                )
                .addTag(workName(reciterId))
                .build()

            runCatching {
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    workName(reciterId),
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        fun pauseDownload(context: Context, reciterId: String) {
            runCatching {
                WorkManager.getInstance(context.applicationContext).cancelUniqueWork(workName(reciterId))
            }
        }
    }
}
