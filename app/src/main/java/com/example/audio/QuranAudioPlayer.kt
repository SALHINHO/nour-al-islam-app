package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.util.Log
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ALAFASY_RECITER_ID
import com.example.data.model.AVAILABLE_RECITERS
import com.example.data.model.ReciterOption
import com.example.data.model.SurahContent
import com.example.data.model.SurahDownloadStatus
import com.example.data.remote.QuranRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class AudioPlayerState(
    val isVisible: Boolean = false,
    val surahNumber: Int = 0,
    val surahName: String = "",
    val ayahNumber: Int = 0,
    val totalAyahs: Int = 0,
    val reciterId: String = "",
    val reciterName: String = "",
    val isOfflinePlayback: Boolean = false,
    val isHighQuality: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 0,
    val remainingRepeats: Int = 0,
    val isContinuousSurahPlayback: Boolean = false,
    val errorMessage: String? = null
)

data class AlafasyOfflineLibraryState(
    val downloadedSurahs: Int = 0,
    val totalSurahs: Int = 114,
    val downloadedAyahs: Int = 0,
    val totalAyahs: Int = 6236,
    val isSyncing: Boolean = false,
    val isPaused: Boolean = false,
    val isComplete: Boolean = false,
    val waitingForNetwork: Boolean = false
)

class QuranAudioPlayer private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val quranRepo by lazy { QuranRepository(appContext) }
    private val prefsRepo by lazy { UserPreferencesRepository(appContext) }

    private val audioManager by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private var audioFocusRequest: AudioFocusRequest? = null
    private var pausedByAudioFocus = false
    private val playbackGeneration = AtomicInteger(0)

    private var mediaPlayer: MediaPlayer? = null
    private var nextMediaPlayer: MediaPlayer? = null
    private var nextPreparedAyahNumber: Int = 0
    private var nextPreparedReady: Boolean = false
    private var playbackJob: Job? = null
    private var prefetchJob: Job? = null
    private var positionTickerJob: Job? = null
    private var prepareTimeoutJob: Job? = null
    private var alafasySyncJob: Job? = null
    @Volatile
    private var alafasyUserPaused = false
    private var networkCallbackRegistered = false

    private var activeSurah: SurahContent? = null
    private var activeReciterId: String = AVAILABLE_RECITERS.first().id
    private var autoNextSurahEnabled: Boolean = true
    private var continuousMushafMode: Boolean = true
    private var isContinuousSurahStream: Boolean = false
    private var remainingRepeatCount: Int = 0
    private var onRepeatCycleCompleted: (() -> Unit)? = null
    private var onSurahChangedListener: ((SurahContent) -> Unit)? = null
    private var onSurahOfflineUpdatedListener: ((reciterId: String, surahNumber: Int, status: SurahDownloadStatus) -> Unit)? = null

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    runCatching { mp.pause() }
                    pausedByAudioFocus = true
                    _state.update { it.copy(isPlaying = false) }
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    runCatching { mp.pause() }
                    pausedByAudioFocus = false
                    _state.update { it.copy(isPlaying = false) }
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (pausedByAudioFocus) {
                    pausedByAudioFocus = false
                    val mp = mediaPlayer
                    if (mp != null) {
                        runCatching {
                            mp.start()
                            _state.update { it.copy(isPlaying = true) }
                            startPositionTicker()
                        }
                    }
                }
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return true
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()
                    .also { audioFocusRequest = it }
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(true)
    }

    private fun abandonAudioFocus() {
        pausedByAudioFocus = false
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusChangeListener)
            }
        }
    }

    private val downloadClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private val _alafasyLibraryState = MutableStateFlow(AlafasyOfflineLibraryState())
    val alafasyLibraryState: StateFlow<AlafasyOfflineLibraryState> = _alafasyLibraryState.asStateFlow()

    fun setAutoNextSurahEnabled(enabled: Boolean) {
        autoNextSurahEnabled = enabled
    }

    fun setContinuousMushafMode(enabled: Boolean) {
        continuousMushafMode = enabled
    }

    fun setOnSurahChangedListener(listener: ((SurahContent) -> Unit)?) {
        onSurahChangedListener = listener
    }

    fun setOnSurahOfflineUpdatedListener(
        listener: ((reciterId: String, surahNumber: Int, status: SurahDownloadStatus) -> Unit)?
    ) {
        onSurahOfflineUpdatedListener = listener
    }

    fun localHdAyahFilePublic(reciterId: String, surahNumber: Int, ayahNumber: Int): File {
        return localHdAyahFile(reciterId, surahNumber, ayahNumber)
    }

    fun localSurahFile(reciterId: String, surahNumber: Int): File {
        val dir = File(appContext.filesDir, "quran_audio_surah/$reciterId")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$surahNumber.mp3")
    }

    private fun localHdAyahFile(reciterId: String, surahNumber: Int, ayahNumber: Int): File {
        val dir = File(appContext.filesDir, "quran_audio_hd/$reciterId/$surahNumber")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$ayahNumber.mp3")
    }

    private fun localStandardAyahFile(reciterId: String, surahNumber: Int, ayahNumber: Int): File {
        val dir = File(appContext.filesDir, "quran_audio/$reciterId/$surahNumber")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$ayahNumber.mp3")
    }

    private fun bundledAssetPath(reciterId: String, surahNumber: Int, ayahNumber: Int): String {
        return "audio/$reciterId/$surahNumber/$ayahNumber.mp3"
    }

    private fun hasBundledAsset(reciterId: String, surahNumber: Int, ayahNumber: Int): Boolean {
        return try {
            appContext.assets.openFd(bundledAssetPath(reciterId, surahNumber, ayahNumber)).use {
                it.length > MIN_VALID_AUDIO_BYTES
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidLocalFile(file: File): Boolean {
        if (!file.exists()) return false
        if (file.length() <= MIN_VALID_AUDIO_BYTES) {
            // Clean up any zero-byte or corrupt leftover file
            runCatching { file.delete() }
            return false
        }
        return true
    }

    fun isAyahAvailableOffline(reciterId: String, surahNumber: Int, ayahNumber: Int): Boolean {
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId }
        if (reciter?.isSurahOnly == true) {
            return isValidLocalFile(localSurahFile(reciterId, surahNumber))
        }
        val hdFile = localHdAyahFile(reciterId, surahNumber, ayahNumber)
        if (isValidLocalFile(hdFile)) return true
        val stdFile = localStandardAyahFile(reciterId, surahNumber, ayahNumber)
        if (isValidLocalFile(stdFile)) return true
        return hasBundledAsset(reciterId, surahNumber, ayahNumber)
    }

    fun countDownloadedAyahs(surahNumber: Int, totalAyahs: Int, reciterId: String): Int {
        if (totalAyahs <= 0) return 0
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId }
        if (reciter?.isSurahOnly == true) {
            return if (isValidLocalFile(localSurahFile(reciterId, surahNumber))) totalAyahs else 0
        }
        var count = 0
        for (n in 1..totalAyahs) {
            if (isAyahAvailableOffline(reciterId, surahNumber, n)) {
                count++
            }
        }
        return count
    }

    fun getSurahDownloadStatus(surahNumber: Int, totalAyahs: Int, reciterId: String): SurahDownloadStatus {
        if (totalAyahs <= 0) return SurahDownloadStatus.NotDownloaded
        val downloaded = countDownloadedAyahs(surahNumber, totalAyahs, reciterId)
        return when {
            downloaded >= totalAyahs -> SurahDownloadStatus.Downloaded
            downloaded > 0 -> SurahDownloadStatus.Paused(downloaded, totalAyahs)
            else -> SurahDownloadStatus.NotDownloaded
        }
    }

    fun computeReciterStorageStats(
        reciterId: String,
        summaries: List<com.example.data.model.SurahSummary>
    ): com.example.data.model.ReciterStorageStats {
        val totalAyahsCount = summaries.sumOf { it.numberOfAyahs }.coerceAtLeast(com.example.data.model.TOTAL_QURAN_AYAHS)
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId }
        var downloadedAyahs = 0
        var downloadedSurahs = 0
        var sizeBytes = 0L

        if (reciter?.isSurahOnly == true) {
            for (s in summaries) {
                val f = File(appContext.filesDir, "quran_audio_surah/$reciterId/${s.number}.mp3")
                if (f.exists() && f.length() > MIN_VALID_AUDIO_BYTES) {
                    downloadedSurahs++
                    downloadedAyahs += s.numberOfAyahs
                    sizeBytes += f.length()
                }
            }
        } else {
            for (s in summaries) {
                val countInSurah = countDownloadedAyahs(s.number, s.numberOfAyahs, reciterId)
                downloadedAyahs += countInSurah
                if (countInSurah >= s.numberOfAyahs) downloadedSurahs++
            }
            sizeBytes += directorySizeBytes(File(appContext.filesDir, "quran_audio_hd/$reciterId"))
            sizeBytes += directorySizeBytes(File(appContext.filesDir, "quran_audio/$reciterId"))
        }

        return com.example.data.model.ReciterStorageStats(
            reciterId = reciterId,
            downloadedAyahs = downloadedAyahs.coerceAtMost(totalAyahsCount),
            totalAyahs = totalAyahsCount,
            downloadedSurahs = downloadedSurahs.coerceAtMost(summaries.size),
            totalSurahs = summaries.size.coerceAtLeast(114),
            sizeBytes = sizeBytes,
            isComplete = downloadedAyahs >= totalAyahsCount && summaries.isNotEmpty()
        )
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun deleteReciterAudio(reciterId: String): Long {
        ReciterDownloadWorker.pauseDownload(appContext, reciterId)
        if (reciterId == ALAFASY_RECITER_ID) {
            pauseAlafasyOfflineSync()
        }
        val hdDir = File(appContext.filesDir, "quran_audio_hd/$reciterId")
        val stdDir = File(appContext.filesDir, "quran_audio/$reciterId")
        val surahDir = File(appContext.filesDir, "quran_audio_surah/$reciterId")
        val freed = directorySizeBytes(hdDir) + directorySizeBytes(stdDir) + directorySizeBytes(surahDir)
        runCatching { hdDir.deleteRecursively() }
        runCatching { stdDir.deleteRecursively() }
        runCatching { surahDir.deleteRecursively() }
        return freed
    }

    fun pauseAlafasyOfflineSync() {
        alafasyUserPaused = true
        alafasySyncJob?.cancel()
        alafasySyncJob = null
        _alafasyLibraryState.update {
            if (it.isComplete) it
            else it.copy(isSyncing = false, isPaused = true, waitingForNetwork = false)
        }
    }

    fun resumeAlafasyOfflineSync() {
        alafasyUserPaused = false
        ensureAlafasyFullOfflineSync(forceResume = true)
    }

    /**
     * Automatically prepares Sheikh Mishary Al-Afasy's complete 114-surah offline recitation library
     * whenever internet connectivity is available, resuming seamlessly across launches.
     */
    fun ensureAlafasyFullOfflineSync(forceResume: Boolean = false) {
        registerConnectivityWatcher()
        if (alafasyUserPaused && !forceResume) return
        if (forceResume) alafasyUserPaused = false
        if (alafasySyncJob?.isActive == true) return
        val alafasy = AVAILABLE_RECITERS.firstOrNull { it.id == ALAFASY_RECITER_ID } ?: return

        alafasySyncJob = scope.launch(Dispatchers.IO) {
            val summaries = runCatching { quranRepo.getSurahs() }.getOrElse { return@launch }
            if (summaries.isEmpty()) return@launch

            val totalAyahsCount = summaries.sumOf { it.numberOfAyahs }.coerceAtLeast(1)
            var cachedAyahs = 0
            var cachedSurahs = 0
            val pendingSurahNums = mutableListOf<Int>()

            for (s in summaries) {
                var surahReady = true
                for (n in 1..s.numberOfAyahs) {
                    if (isAyahAvailableOffline(ALAFASY_RECITER_ID, s.number, n)) {
                        cachedAyahs++
                    } else {
                        surahReady = false
                    }
                }
                if (surahReady) {
                    cachedSurahs++
                } else {
                    pendingSurahNums.add(s.number)
                }
            }

            if (pendingSurahNums.isEmpty()) {
                _alafasyLibraryState.value = AlafasyOfflineLibraryState(
                    downloadedSurahs = summaries.size,
                    totalSurahs = summaries.size,
                    downloadedAyahs = totalAyahsCount,
                    totalAyahs = totalAyahsCount,
                    isSyncing = false,
                    isPaused = false,
                    isComplete = true,
                    waitingForNetwork = false
                )
                return@launch
            }

            if (!isNetworkAvailable()) {
                _alafasyLibraryState.value = AlafasyOfflineLibraryState(
                    downloadedSurahs = cachedSurahs,
                    totalSurahs = summaries.size,
                    downloadedAyahs = cachedAyahs,
                    totalAyahs = totalAyahsCount,
                    isSyncing = false,
                    isPaused = alafasyUserPaused,
                    isComplete = false,
                    waitingForNetwork = true
                )
                return@launch
            }

            _alafasyLibraryState.value = AlafasyOfflineLibraryState(
                downloadedSurahs = cachedSurahs,
                totalSurahs = summaries.size,
                downloadedAyahs = cachedAyahs,
                totalAyahs = totalAyahsCount,
                isSyncing = true,
                isPaused = false,
                isComplete = false,
                waitingForNetwork = false
            )

            val downloadedAyahsCounter = AtomicInteger(cachedAyahs)
            val downloadedSurahsCounter = AtomicInteger(cachedSurahs)
            val semaphore = Semaphore(permits = 3)

            for (surahNum in pendingSurahNums) {
                if (!isNetworkAvailable()) {
                    _alafasyLibraryState.update {
                        it.copy(isSyncing = false, waitingForNetwork = true)
                    }
                    return@launch
                }

                val surahContent = runCatching {
                    quranRepo.getSurahContent(surahNum, ALAFASY_RECITER_ID)
                }.getOrNull() ?: continue

                var surahSucceeded = true
                coroutineScope {
                    val jobs = surahContent.ayahs.map { ayah ->
                        async(Dispatchers.IO) {
                            if (isAyahAvailableOffline(ALAFASY_RECITER_ID, surahNum, ayah.numberInSurah)) {
                                return@async true
                            }
                            semaphore.withPermit {
                                val hdFile = localHdAyahFile(ALAFASY_RECITER_ID, surahNum, ayah.numberInSurah)
                                val ok = runCatching {
                                    downloadToFile(alafasy.buildHdAyahUrl(surahNum, ayah.numberInSurah), hdFile)
                                    true
                                }.getOrElse {
                                    if (alafasy.hasIslamicNetworkCdn) {
                                        runCatching {
                                            downloadToFile(alafasy.buildAyahUrl(ayah.globalNumber), hdFile)
                                            true
                                        }.getOrDefault(false)
                                    } else {
                                        false
                                    }
                                }
                                if (ok) {
                                    val countNow = downloadedAyahsCounter.incrementAndGet()
                                    _alafasyLibraryState.update { st ->
                                        st.copy(
                                            downloadedAyahs = countNow.coerceAtMost(totalAyahsCount),
                                            isSyncing = true,
                                            waitingForNetwork = false
                                        )
                                    }
                                }
                                ok
                            }
                        }
                    }
                    val results = jobs.awaitAll()
                    surahSucceeded = results.all { it }
                }

                if (surahSucceeded) {
                    val completedSurahs = downloadedSurahsCounter.incrementAndGet()
                    _alafasyLibraryState.update { st ->
                        st.copy(
                            downloadedSurahs = completedSurahs.coerceAtMost(summaries.size),
                            isComplete = completedSurahs >= summaries.size,
                            isSyncing = completedSurahs < summaries.size
                        )
                    }
                    withContext(Dispatchers.Main.immediate) {
                        onSurahOfflineUpdatedListener?.invoke(
                            ALAFASY_RECITER_ID,
                            surahNum,
                            SurahDownloadStatus.Downloaded
                        )
                    }
                }
            }

            // Final verification pass
            val finalReady = summaries.all { s ->
                (1..s.numberOfAyahs).all { n -> isAyahAvailableOffline(ALAFASY_RECITER_ID, s.number, n) }
            }
            _alafasyLibraryState.update { st ->
                st.copy(
                    isSyncing = false,
                    isPaused = alafasyUserPaused,
                    isComplete = finalReady,
                    waitingForNetwork = !finalReady && !alafasyUserPaused && !isNetworkAvailable()
                )
            }
        }
    }

    private fun registerConnectivityWatcher() {
        if (networkCallbackRegistered) return
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        networkCallbackRegistered = true
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (!_alafasyLibraryState.value.isComplete && !alafasyUserPaused) {
                        ensureAlafasyFullOfflineSync()
                    }
                }
            })
        }
    }

    suspend fun downloadSurahOffline(
        surah: SurahContent,
        reciter: ReciterOption,
        onProgress: (completed: Int, total: Int) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            val alreadyReady = getSurahDownloadStatus(
                surah.summary.number,
                surah.ayahs.size,
                reciter.id
            ) is SurahDownloadStatus.Downloaded
            if (alreadyReady) return@withContext Result.success(Unit)
            delay(1_200L)
            return@withContext Result.failure(
                IllegalStateException("لا يوجد اتصال بالإنترنت")
            )
        }
        try {
            val total = surah.ayahs.size
            surah.ayahs.forEachIndexed { index, ayah ->
                coroutineContext.ensureActive()
                val hdFile = localHdAyahFile(reciter.id, surah.summary.number, ayah.numberInSurah)
                if (!isValidLocalFile(hdFile)) {
                    val hdUrl = reciter.buildHdAyahUrl(surah.summary.number, ayah.numberInSurah)
                    try {
                        downloadToFile(hdUrl, hdFile)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (reciter.hasIslamicNetworkCdn) {
                            downloadToFile(reciter.buildAyahUrl(ayah.globalNumber), hdFile)
                        } else {
                            throw e
                        }
                    }
                }
                onProgress(index + 1, total)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun downloadToFile(url: String, outFile: File) {
        outFile.parentFile?.mkdirs()
        val tempFile = File(outFile.parentFile, "${outFile.name}.tmp")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NoorAlIslamAndroid/1.0")
            .build()
        downloadClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("Empty body")
            body.byteStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        if (tempFile.exists() && tempFile.length() > MIN_VALID_AUDIO_BYTES) {
            if (outFile.exists()) outFile.delete()
            tempFile.renameTo(outFile)
        } else {
            tempFile.delete()
            throw IllegalStateException("Downloaded empty audio file")
        }
    }

    fun playSurahAyah(
        surah: SurahContent,
        ayahNumber: Int,
        reciterId: String,
        autoNextSurah: Boolean,
        continuousMushaf: Boolean = continuousMushafMode
    ) {
        remainingRepeatCount = 0
        onRepeatCycleCompleted = null
        activeSurah = surah
        activeReciterId = reciterId
        autoNextSurahEnabled = autoNextSurah
        continuousMushafMode = continuousMushaf
        playInternal(
            surah = surah,
            ayahNumber = ayahNumber,
            reciterId = reciterId,
            preferContinuousSurah = continuousMushaf && ayahNumber == 1
        )
    }

    fun playAyahWithRepeat(
        surah: SurahContent,
        ayahNumber: Int,
        reciterId: String,
        repeatTotal: Int,
        onAllRepeatsDone: (() -> Unit)? = null
    ) {
        remainingRepeatCount = (repeatTotal - 1).coerceAtLeast(0)
        onRepeatCycleCompleted = onAllRepeatsDone
        activeSurah = surah
        activeReciterId = reciterId
        autoNextSurahEnabled = repeatTotal <= 0
        playInternal(surah, ayahNumber, reciterId, preferContinuousSurah = false)
    }

    private fun playInternal(
        surah: SurahContent,
        ayahNumber: Int,
        reciterId: String,
        preferContinuousSurah: Boolean = false
    ) {
        val ayah = surah.ayahs.find { it.numberInSurah == ayahNumber } ?: return
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId } ?: AVAILABLE_RECITERS.first()

        val myGen = playbackGeneration.incrementAndGet()
        playbackJob?.cancel()
        prefetchJob?.cancel()
        prepareTimeoutJob?.cancel()
        releasePlayer()

        _state.value = AudioPlayerState(
            isVisible = true,
            surahNumber = surah.summary.number,
            surahName = surah.summary.name,
            ayahNumber = ayah.numberInSurah,
            totalAyahs = surah.summary.numberOfAyahs,
            reciterId = reciter.id,
            reciterName = reciter.arabicName,
            isOfflinePlayback = false,
            isHighQuality = false,
            isPlaying = false,
            isBuffering = true,
            isContinuousSurahPlayback = false,
            errorMessage = null
        )

        QuranPlaybackService.startOrUpdate(appContext)

        playbackJob = scope.launch {
            runCatching {
                prefsRepo.saveLastRead(
                    surahNumber = surah.summary.number,
                    surahName = surah.summary.name,
                    ayahNumber = ayah.numberInSurah,
                    ayahSnippet = ayah.uthmaniText
                )
            }
            if (myGen != playbackGeneration.get()) return@launch

            val hdFile = localHdAyahFile(reciter.id, surah.summary.number, ayah.numberInSurah)
            val stdFile = localStandardAyahFile(reciter.id, surah.summary.number, ayah.numberInSurah)
            val assetPath = bundledAssetPath(reciter.id, surah.summary.number, ayah.numberInSurah)
            val online = isNetworkAvailable()

            try {
                isContinuousSurahStream = false
                // In continuous Mushaf mode (starting at ayah 1), play the full connected Surah MP3
                // directly from CDN so the reciter flows smoothly across ayahs without pauses.
                val shouldTryContinuousSurah = reciter.isSurahOnly ||
                    (preferContinuousSurah && !reciter.surahFallbackBaseUrl.isNullOrBlank())

                if (shouldTryContinuousSurah) {
                    val surahFile = localSurahFile(reciter.id, surah.summary.number)
                    if (isValidLocalFile(surahFile)) {
                        isContinuousSurahStream = true
                        startMediaPlayerFromFile(
                            file = surahFile,
                            isOffline = !online,
                            isHighQuality = true,
                            isFullSurah = true,
                            generation = myGen
                        )
                        return@launch
                    } else if (online) {
                        val rawSurahUrl = reciter.buildSurahUrl(surah.summary.number)
                        if (!rawSurahUrl.isNullOrBlank()) {
                            val resolvedUrl = withContext(Dispatchers.IO) {
                                resolveFinalAudioUrl(rawSurahUrl)
                            }
                            if (myGen != playbackGeneration.get()) return@launch
                            if (!resolvedUrl.isNullOrBlank()) {
                                val startedStream = runCatching {
                                    isContinuousSurahStream = true
                                    startMediaPlayerFromUrl(
                                        url = resolvedUrl,
                                        isFullSurah = true,
                                        generation = myGen,
                                        fallbackToAyahByAyah = !reciter.isSurahOnly
                                    )
                                    true
                                }.getOrElse { e ->
                                    Log.w(TAG, "Synchronous stream start failed for $resolvedUrl", e)
                                    isContinuousSurahStream = false
                                    releasePlayer()
                                    if (reciter.isSurahOnly) throw e
                                    false
                                }
                                if (startedStream) return@launch
                            }
                        }
                    } else if (reciter.isSurahOnly) {
                        delay(600L)
                        if (myGen != playbackGeneration.get()) return@launch
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = false,
                                isContinuousSurahPlayback = false,
                                errorMessage = "لا يوجد اتصال بالإنترنت"
                            )
                        }
                        return@launch
                    }
                    // If offline (or stream URL couldn't resolve), fall through cleanly to ayah files
                    // with async pre-prepared next-ayah transitions below.
                }

                if (myGen != playbackGeneration.get()) return@launch
                when {
                    // 1. Always use already-cached HD local file instantaneously (works both online & offline)
                    isValidLocalFile(hdFile) -> {
                        startMediaPlayerFromFile(hdFile, isOffline = !online, isHighQuality = true, generation = myGen)
                        if (online) {
                            prefetchNextAyahHd(surah, ayah.numberInSurah, reciter)
                        }
                    }
                    // 2. Online: download & cache HD MP3 for offline reuse on future plays
                    online -> {
                        val hdDownloaded = withContext(Dispatchers.IO) {
                            runCatching {
                                downloadToFile(
                                    reciter.buildHdAyahUrl(surah.summary.number, ayah.numberInSurah),
                                    hdFile
                                )
                                true
                            }.getOrElse { false }
                        }
                        if (myGen != playbackGeneration.get()) return@launch
                        if (hdDownloaded && isValidLocalFile(hdFile)) {
                            startMediaPlayerFromFile(hdFile, isOffline = false, isHighQuality = true, generation = myGen)
                            prefetchNextAyahHd(surah, ayah.numberInSurah, reciter)
                        } else if (reciter.hasIslamicNetworkCdn) {
                            withContext(Dispatchers.IO) {
                                downloadToFile(reciter.buildAyahUrl(ayah.globalNumber), stdFile)
                            }
                            if (myGen != playbackGeneration.get()) return@launch
                            startMediaPlayerFromFile(stdFile, isOffline = false, isHighQuality = false, generation = myGen)
                        } else if (hasBundledAsset(reciter.id, surah.summary.number, ayah.numberInSurah)) {
                            startMediaPlayerFromAsset(assetPath, generation = myGen)
                        } else {
                            throw IllegalStateException("Audio download failed")
                        }
                    }
                    // 3. Offline fallback: cached standard file -> bundled asset
                    isValidLocalFile(stdFile) -> {
                        startMediaPlayerFromFile(stdFile, isOffline = true, isHighQuality = false, generation = myGen)
                    }
                    hasBundledAsset(reciter.id, surah.summary.number, ayah.numberInSurah) -> {
                        startMediaPlayerFromAsset(assetPath, generation = myGen)
                    }
                    else -> {
                        delay(500L)
                        if (myGen != playbackGeneration.get()) return@launch
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = false,
                                errorMessage = "لا يوجد اتصال بالإنترنت"
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Playback error for surah ${surah.summary.number}:${ayah.numberInSurah}", e)
                if (myGen != playbackGeneration.get()) return@launch
                when {
                    isValidLocalFile(hdFile) -> {
                        startMediaPlayerFromFile(hdFile, isOffline = true, isHighQuality = true, generation = myGen)
                    }
                    isValidLocalFile(stdFile) -> {
                        startMediaPlayerFromFile(stdFile, isOffline = true, isHighQuality = false, generation = myGen)
                    }
                    hasBundledAsset(reciter.id, surah.summary.number, ayah.numberInSurah) -> {
                        startMediaPlayerFromAsset(assetPath, generation = myGen)
                    }
                    else -> {
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = false,
                                isContinuousSurahPlayback = false,
                                errorMessage = "تعذر تشغيل التلاوة حالياً. يرجى التحقق من الاتصال أو حفظ السورة."
                            )
                        }
                    }
                }
            }
        }
    }

    private fun resolveFinalAudioUrl(rawUrl: String): String? {
        return try {
            val req = Request.Builder()
                .url(rawUrl)
                .head()
                .header("User-Agent", USER_AGENT)
                .build()
            downloadClient.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> resp.request.url.toString()
                    resp.code == 405 -> rawUrl
                    else -> {
                        Log.w(TAG, "HEAD $rawUrl returned HTTP ${resp.code}")
                        null
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "HEAD resolve failed for $rawUrl, falling back to raw URL", e)
            rawUrl
        }
    }

    private fun prefetchNextAyahHd(
        surah: SurahContent,
        currentAyahNumber: Int,
        reciter: ReciterOption
    ) {
        val nextAyah = surah.ayahs.find { it.numberInSurah == currentAyahNumber + 1 } ?: return
        val nextHdFile = localHdAyahFile(reciter.id, surah.summary.number, nextAyah.numberInSurah)
        if (isValidLocalFile(nextHdFile)) return

        prefetchJob = scope.launch(Dispatchers.IO) {
            runCatching {
                downloadToFile(
                    reciter.buildHdAyahUrl(surah.summary.number, nextAyah.numberInSurah),
                    nextHdFile
                )
            }
        }
    }

    private fun handleAyahCompleted() {
        val surah = activeSurah ?: return
        val currentAyahNum = _state.value.ayahNumber

        if (isContinuousSurahStream) {
            isContinuousSurahStream = false
            if (autoNextSurahEnabled && surah.summary.number < 114) {
                scope.launch {
                    val nextSurah = runCatching {
                        quranRepo.getSurahContent(surah.summary.number + 1, activeReciterId)
                    }.getOrNull()
                    if (nextSurah != null && nextSurah.ayahs.isNotEmpty()) {
                        activeSurah = nextSurah
                        onSurahChangedListener?.invoke(nextSurah)
                        playInternal(nextSurah, nextSurah.ayahs.first().numberInSurah, activeReciterId, preferContinuousSurah = true)
                    } else {
                        _state.update { it.copy(isPlaying = false, isContinuousSurahPlayback = false) }
                    }
                }
            } else {
                _state.update { it.copy(isPlaying = false, isContinuousSurahPlayback = false) }
            }
            return
        }

        if (remainingRepeatCount > 0) {
            remainingRepeatCount--
            _state.update { it.copy(remainingRepeats = remainingRepeatCount) }
            playInternal(surah, currentAyahNum, activeReciterId)
            return
        }

        val callback = onRepeatCycleCompleted
        if (callback != null) {
            onRepeatCycleCompleted = null
            _state.update { it.copy(isPlaying = false, remainingRepeats = 0, currentPositionMs = 0) }
            callback.invoke()
            return
        }

        val nextIndex = surah.ayahs.indexOfFirst { it.numberInSurah == currentAyahNum } + 1

        if (nextIndex in surah.ayahs.indices) {
            val nextAyahNum = surah.ayahs[nextIndex].numberInSurah
            val chained = nextMediaPlayer
            if (continuousMushafMode && chained != null && nextPreparedReady && nextPreparedAyahNumber == nextAyahNum) {
                val myGen = playbackGeneration.incrementAndGet()
                val previous = mediaPlayer
                nextMediaPlayer = null
                nextPreparedAyahNumber = 0
                nextPreparedReady = false
                mediaPlayer = chained
                runCatching { previous?.release() }
                chained.setOnCompletionListener {
                    if (myGen != playbackGeneration.get()) return@setOnCompletionListener
                    _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                    scope.launch { handleAyahCompleted() }
                }
                chained.setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Chained MediaPlayer error what=$what extra=$extra")
                    if (myGen != playbackGeneration.get()) return@setOnErrorListener true
                    scope.launch { playInternal(surah, nextAyahNum, activeReciterId, preferContinuousSurah = false) }
                    true
                }
                requestAudioFocus()
                val started = runCatching {
                    chained.start()
                    true
                }.getOrDefault(false)
                if (!started) {
                    playInternal(surah, nextAyahNum, activeReciterId, preferContinuousSurah = false)
                    return
                }
                _state.update {
                    it.copy(
                        ayahNumber = nextAyahNum,
                        isPlaying = true,
                        isBuffering = false,
                        currentPositionMs = 0,
                        durationMs = runCatching { chained.duration }.getOrDefault(0).coerceAtLeast(0),
                        errorMessage = null
                    )
                }
                startPositionTicker()
                val reciter = AVAILABLE_RECITERS.find { it.id == activeReciterId } ?: AVAILABLE_RECITERS.first()
                prefetchNextAyahHd(surah, nextAyahNum, reciter)
                prepareGaplessNextIfReady(surah, nextAyahNum, reciter, myGen)
                return
            }
            playInternal(surah, nextAyahNum, activeReciterId, preferContinuousSurah = false)
        } else if (autoNextSurahEnabled && surah.summary.number < 114) {
            scope.launch {
                val nextSurah = runCatching {
                    quranRepo.getSurahContent(surah.summary.number + 1, activeReciterId)
                }.getOrNull()
                if (nextSurah != null && nextSurah.ayahs.isNotEmpty()) {
                    activeSurah = nextSurah
                    onSurahChangedListener?.invoke(nextSurah)
                    playInternal(
                        nextSurah,
                        nextSurah.ayahs.first().numberInSurah,
                        activeReciterId,
                        preferContinuousSurah = continuousMushafMode
                    )
                } else {
                    _state.update { it.copy(isPlaying = false) }
                }
            }
        } else {
            _state.update { it.copy(isPlaying = false) }
        }
    }

    private fun prepareGaplessNextIfReady(
        surah: SurahContent,
        currentAyahNumber: Int,
        reciter: ReciterOption,
        generation: Int
    ) {
        if (!continuousMushafMode || isContinuousSurahStream || remainingRepeatCount > 0 || onRepeatCycleCompleted != null) return
        val nextAyah = surah.ayahs.find { it.numberInSurah == currentAyahNumber + 1 } ?: return
        val hdFile = localHdAyahFile(reciter.id, surah.summary.number, nextAyah.numberInSurah)
        val stdFile = localStandardAyahFile(reciter.id, surah.summary.number, nextAyah.numberInSurah)
        val assetPath = bundledAssetPath(reciter.id, surah.summary.number, nextAyah.numberInSurah)

        runCatching { nextMediaPlayer?.release() }
        nextMediaPlayer = null
        nextPreparedAyahNumber = 0
        nextPreparedReady = false

        // Pre-prepare asynchronously WITHOUT calling setNextMediaPlayer (which can mute/stall on Samsung One UI).
        runCatching {
            val candidate = MediaPlayer()
            candidate.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            candidate.setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
            when {
                isValidLocalFile(hdFile) -> candidate.setDataSource(hdFile.absolutePath)
                isValidLocalFile(stdFile) -> candidate.setDataSource(stdFile.absolutePath)
                hasBundledAsset(reciter.id, surah.summary.number, nextAyah.numberInSurah) -> {
                    appContext.assets.openFd(assetPath).use { afd ->
                        candidate.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                }
                else -> {
                    candidate.release()
                    return
                }
            }
            nextMediaPlayer = candidate
            nextPreparedAyahNumber = nextAyah.numberInSurah
            candidate.setOnPreparedListener {
                if (generation != playbackGeneration.get() || nextMediaPlayer !== candidate) {
                    runCatching { candidate.release() }
                    return@setOnPreparedListener
                }
                nextPreparedReady = true
            }
            candidate.setOnErrorListener { _, _, _ ->
                if (nextMediaPlayer === candidate) {
                    nextMediaPlayer = null
                    nextPreparedAyahNumber = 0
                    nextPreparedReady = false
                }
                runCatching { candidate.release() }
                true
            }
            candidate.prepareAsync()
        }.onFailure {
            runCatching { nextMediaPlayer?.release() }
            nextMediaPlayer = null
            nextPreparedAyahNumber = 0
            nextPreparedReady = false
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val dur = runCatching { mp.duration }.getOrDefault(0)
                    _state.update {
                        it.copy(
                            currentPositionMs = pos,
                            durationMs = dur.coerceAtLeast(0),
                            remainingRepeats = remainingRepeatCount
                        )
                    }
                }
                kotlinx.coroutines.delay(120L)
            }
        }
    }

    private fun startMediaPlayerFromFile(
        file: File,
        isOffline: Boolean,
        isHighQuality: Boolean,
        isFullSurah: Boolean = false,
        generation: Int
    ) {
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
            setDataSource(file.absolutePath)
            setOnPreparedListener { mp ->
                prepareTimeoutJob?.cancel()
                if (generation != playbackGeneration.get()) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                requestAudioFocus()
                mp.start()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        isOfflinePlayback = isOffline,
                        isHighQuality = isHighQuality,
                        isContinuousSurahPlayback = isFullSurah,
                        durationMs = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(0),
                        currentPositionMs = 0,
                        remainingRepeats = remainingRepeatCount,
                        errorMessage = null
                    )
                }
                startPositionTicker()
                if (!isFullSurah) {
                    val s = activeSurah
                    val reciter = AVAILABLE_RECITERS.find { it.id == activeReciterId }
                    if (s != null && reciter != null) {
                        prepareGaplessNextIfReady(s, _state.value.ayahNumber, reciter, generation)
                    }
                }
            }
            setOnCompletionListener {
                if (generation != playbackGeneration.get()) return@setOnCompletionListener
                _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                scope.launch { handleAyahCompleted() }
            }
            setOnErrorListener { _, what, extra ->
                prepareTimeoutJob?.cancel()
                Log.w(TAG, "File MediaPlayer error what=$what extra=$extra file=${file.name}")
                if (generation != playbackGeneration.get()) return@setOnErrorListener true
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        isContinuousSurahPlayback = false,
                        errorMessage = "تعذر تشغيل ملف التلاوة."
                    )
                }
                true
            }
            prepareAsync()
        }
        mediaPlayer = player
    }

    private fun startMediaPlayerFromUrl(
        url: String,
        isFullSurah: Boolean = true,
        generation: Int,
        fallbackToAyahByAyah: Boolean = true
    ) {
        val headers = mapOf(
            "User-Agent" to USER_AGENT,
            "Accept" to "*/*"
        )
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
            setDataSource(appContext, Uri.parse(url), headers)
            setOnInfoListener { _, what, _ ->
                if (generation != playbackGeneration.get()) return@setOnInfoListener false
                when (what) {
                    MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                        _state.update { it.copy(isBuffering = true) }
                    }
                    MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                        _state.update { it.copy(isBuffering = false) }
                    }
                }
                false
            }
            setOnPreparedListener { mp ->
                prepareTimeoutJob?.cancel()
                if (generation != playbackGeneration.get()) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                requestAudioFocus()
                mp.start()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        isOfflinePlayback = false,
                        isHighQuality = true,
                        isContinuousSurahPlayback = isFullSurah,
                        durationMs = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(0),
                        currentPositionMs = 0,
                        remainingRepeats = remainingRepeatCount,
                        errorMessage = null
                    )
                }
                startPositionTicker()
            }
            setOnCompletionListener {
                if (generation != playbackGeneration.get()) return@setOnCompletionListener
                _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                scope.launch { handleAyahCompleted() }
            }
            setOnErrorListener { _, what, extra ->
                prepareTimeoutJob?.cancel()
                Log.w(TAG, "Stream MediaPlayer error what=$what extra=$extra url=$url")
                if (generation != playbackGeneration.get()) return@setOnErrorListener true
                // Post fallback outside native OnErrorListener to avoid MediaPlayer deadlock
                scope.launch {
                    if (generation != playbackGeneration.get()) return@launch
                    val s = activeSurah
                    if (isFullSurah && fallbackToAyahByAyah && s != null) {
                        isContinuousSurahStream = false
                        playInternal(
                            surah = s,
                            ayahNumber = _state.value.ayahNumber.coerceAtLeast(1),
                            reciterId = activeReciterId,
                            preferContinuousSurah = false
                        )
                    } else {
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = false,
                                isContinuousSurahPlayback = false,
                                errorMessage = "تعذر تشغيل التلاوة المتصلة حالياً. اضغط تشغيل لإعادة المحاولة."
                            )
                        }
                    }
                }
                true
            }
            prepareAsync()
        }
        mediaPlayer = player

        // Watchdog: if stream stalls preparing > 10s, gracefully fall back to ayah-by-ayah playback
        prepareTimeoutJob?.cancel()
        prepareTimeoutJob = scope.launch {
            delay(STREAM_PREPARE_TIMEOUT_MS)
            if (generation != playbackGeneration.get()) return@launch
            if (!_state.value.isPlaying && _state.value.isBuffering) {
                Log.w(TAG, "Stream prepare timeout for $url — falling back")
                val s = activeSurah
                if (isFullSurah && fallbackToAyahByAyah && s != null) {
                    isContinuousSurahStream = false
                    playInternal(
                        surah = s,
                        ayahNumber = _state.value.ayahNumber.coerceAtLeast(1),
                        reciterId = activeReciterId,
                        preferContinuousSurah = false
                    )
                } else {
                    releasePlayer()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            isContinuousSurahPlayback = false,
                            errorMessage = "استغرق تحميل التلاوة وقتاً طويلاً. تحقق من الإنترنت وحاول مجدداً."
                        )
                    }
                }
            }
        }
    }

    private fun startMediaPlayerFromAsset(assetPath: String, generation: Int) {
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
            appContext.assets.openFd(assetPath).use { afd ->
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            setOnPreparedListener { mp ->
                prepareTimeoutJob?.cancel()
                if (generation != playbackGeneration.get()) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                requestAudioFocus()
                mp.start()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        isOfflinePlayback = true,
                        isHighQuality = false,
                        isContinuousSurahPlayback = false,
                        durationMs = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(0),
                        currentPositionMs = 0,
                        remainingRepeats = remainingRepeatCount,
                        errorMessage = null
                    )
                }
                startPositionTicker()
                val s = activeSurah
                val reciter = AVAILABLE_RECITERS.find { it.id == activeReciterId }
                if (s != null && reciter != null) {
                    prepareGaplessNextIfReady(s, _state.value.ayahNumber, reciter, generation)
                }
            }
            setOnCompletionListener {
                if (generation != playbackGeneration.get()) return@setOnCompletionListener
                _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                scope.launch { handleAyahCompleted() }
            }
            setOnErrorListener { _, what, extra ->
                prepareTimeoutJob?.cancel()
                Log.w(TAG, "Asset MediaPlayer error what=$what extra=$extra asset=$assetPath")
                if (generation != playbackGeneration.get()) return@setOnErrorListener true
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "تعذر تشغيل التلاوة المدمجة."
                    )
                }
                true
            }
            prepareAsync()
        }
        mediaPlayer = player
    }

    fun skipAyah(delta: Int) {
        val surah = activeSurah ?: return
        if (isContinuousSurahStream) {
            val mp = mediaPlayer ?: return
            val cur = runCatching { mp.currentPosition }.getOrDefault(0)
            val dur = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(0)
            if (dur > 0) {
                val targetMs = (cur + delta * 10_000).coerceIn(0, dur)
                runCatching { mp.seekTo(targetMs) }
                _state.update { it.copy(currentPositionMs = targetMs) }
            }
            return
        }
        val currentAyahNum = _state.value.ayahNumber
        val idx = surah.ayahs.indexOfFirst { it.numberInSurah == currentAyahNum }
        val targetIdx = idx + delta
        if (targetIdx in surah.ayahs.indices) {
            playInternal(surah, surah.ayahs[targetIdx].numberInSurah, activeReciterId, preferContinuousSurah = false)
        }
    }

    fun isNetworkAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun togglePlayPause() {
        val st = _state.value
        val player = mediaPlayer
        if (st.errorMessage != null || player == null) {
            val s = activeSurah ?: return
            val targetAyah = st.ayahNumber.coerceAtLeast(1)
            playInternal(
                surah = s,
                ayahNumber = targetAyah,
                reciterId = activeReciterId,
                preferContinuousSurah = continuousMushafMode && targetAyah == 1
            )
            return
        }
        if (st.isBuffering) return
        val isPlayingNow = runCatching { player.isPlaying }.getOrDefault(false)
        if (isPlayingNow) {
            runCatching { player.pause() }
            pausedByAudioFocus = false
            _state.update { it.copy(isPlaying = false) }
        } else {
            requestAudioFocus()
            val started = runCatching {
                player.start()
                true
            }.getOrDefault(false)
            if (started) {
                _state.update { it.copy(isPlaying = true, errorMessage = null) }
                startPositionTicker()
            } else {
                val s = activeSurah ?: return
                val targetAyah = st.ayahNumber.coerceAtLeast(1)
                playInternal(s, targetAyah, activeReciterId, preferContinuousSurah = continuousMushafMode && targetAyah == 1)
            }
        }
    }

    fun stopAndHide() {
        playbackGeneration.incrementAndGet()
        playbackJob?.cancel()
        prefetchJob?.cancel()
        prepareTimeoutJob?.cancel()
        isContinuousSurahStream = false
        releasePlayer()
        abandonAudioFocus()
        _state.value = AudioPlayerState(isVisible = false)
        QuranPlaybackService.stop(appContext)
    }

    private fun releasePlayer() {
        positionTickerJob?.cancel()
        positionTickerJob = null
        prepareTimeoutJob?.cancel()
        prepareTimeoutJob = null
        nextPreparedAyahNumber = 0
        nextPreparedReady = false
        try {
            nextMediaPlayer?.release()
        } catch (_: Exception) {
        }
        nextMediaPlayer = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    companion object {
        private const val TAG = "QuranAudioPlayer"
        private const val USER_AGENT = "NoorAlIslamAndroid/1.0"
        private const val MIN_VALID_AUDIO_BYTES = 128L
        private const val STREAM_PREPARE_TIMEOUT_MS = 10_000L

        @Volatile
        private var INSTANCE: QuranAudioPlayer? = null

        fun getInstance(context: Context): QuranAudioPlayer {
            val appCtx = context.applicationContext
            val existing = INSTANCE
            if (existing != null && existing.appContext === appCtx) {
                return existing
            }
            return synchronized(this) {
                val locked = INSTANCE
                if (locked != null && locked.appContext === appCtx) {
                    locked
                } else {
                    locked?.alafasySyncJob?.cancel()
                    locked?.playbackJob?.cancel()
                    locked?.prefetchJob?.cancel()
                    locked?.prepareTimeoutJob?.cancel()
                    QuranAudioPlayer(appCtx).also { INSTANCE = it }
                }
            }
        }
    }
}
