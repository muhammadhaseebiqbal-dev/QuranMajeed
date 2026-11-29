package com.haseeb.quranapp.data.download

import android.content.Context
import android.util.Log
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.data.remote.api.QuranApiService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow

data class DownloadState(
    val progress: Float = 0f,
    val status: DownloadStatus = DownloadStatus.NOT_STARTED,
    val error: String? = null
)

enum class DownloadStatus {
    NOT_STARTED, DOWNLOADING, COMPLETED, FAILED
}

@Singleton
class SurahDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: QuranApiService,
    private val userPrefs: UserPreferences
) {
    companion object {
        private const val TAG = "SurahDownloadManager"
    }

    private val surahAyahCounts = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
        112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53,
        89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12,
        12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26,
        30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6
    )

    private val _downloadStates = MutableStateFlow<Map<Int, DownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<Int, DownloadState>> = _downloadStates.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeJobs = mutableMapOf<Int, Job>()

    init {
        refreshDownloadStates()
    }

    fun refreshDownloadStates() {
        scope.launch {
            val states = mutableMapOf<Int, DownloadState>()
            for (surahId in 1..114) {
                if (isSurahDownloaded(surahId)) {
                    states[surahId] = DownloadState(progress = 1f, status = DownloadStatus.COMPLETED)
                }
            }
            _downloadStates.value = states
        }
    }

    fun isSurahDownloaded(surahId: Int): Boolean {
        val ayahCount = surahAyahCounts.getOrElse(surahId - 1) { 0 }
        if (ayahCount == 0) return false

        val reciterId = userPrefs.reciterId
        val reciterDir = File(context.filesDir, "audio/arabic/$reciterId")
        val legacyDir = File(context.filesDir, "audio/arabic")

        for (i in 0 until ayahCount) {
            val globalId = getGlobalAyahId(surahId, i)
            val reciterFile = File(reciterDir, "$globalId.mp3")
            val legacyFile = File(legacyDir, "$globalId.mp3")
            if (!reciterFile.exists() && !legacyFile.exists()) return false
        }
        return true
    }

    fun downloadSurah(surahId: Int) {
        val currentState = _downloadStates.value[surahId]
        if (currentState?.status == DownloadStatus.DOWNLOADING || currentState?.status == DownloadStatus.COMPLETED) return

        val job = scope.launch {
            try {
                updateState(surahId, DownloadState(progress = 0f, status = DownloadStatus.DOWNLOADING))

                val ayahCount = surahAyahCounts.getOrElse(surahId - 1) { 0 }
                if (ayahCount == 0) {
                    updateState(surahId, DownloadState(status = DownloadStatus.FAILED, error = "Invalid surah"))
                    return@launch
                }

                val reciterId = userPrefs.reciterId
                val arabicAudioUrls = try {
                    val response = api.getRecitationByChapter(reciterId, surahId)
                    response.audio_files.map { file ->
                        when {
                            file.url.startsWith("http") -> file.url
                            file.url.startsWith("//") -> "https:" + file.url
                            else -> "https://audio.qurancdn.com/" + file.url
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to get audio URLs for Surah $surahId", e)
                    updateState(surahId, DownloadState(status = DownloadStatus.FAILED, error = "Failed to get audio list"))
                    return@launch
                }

                val includeTranslationAudio = userPrefs.playWithTranslation
                val edition = com.haseeb.quranapp.util.TranslationAudioHelper.resolve(userPrefs)
                val transEdition = edition.identifier
                val transBitrate = edition.bitrate
                val totalItems = if (includeTranslationAudio) ayahCount * 2 else ayahCount
                var completed = 0

                val arabicDir = File(context.filesDir, "audio/arabic/$reciterId")
                arabicDir.mkdirs()

                for (i in 0 until ayahCount) {
                    if (!isActive) return@launch
                    val globalId = getGlobalAyahId(surahId, i)
                    val targetFile = File(arabicDir, "$globalId.mp3")
                    if (!targetFile.exists() && i < arabicAudioUrls.size) {
                        downloadFileWithRetry(arabicAudioUrls[i], targetFile)
                    }
                    completed++
                    updateState(surahId, DownloadState(progress = completed.toFloat() / totalItems, status = DownloadStatus.DOWNLOADING))
                }

                if (includeTranslationAudio) {
                    val transDir = File(context.filesDir, "audio/$transEdition")
                    transDir.mkdirs()
                    for (i in 0 until ayahCount) {
                        if (!isActive) return@launch
                        val globalId = getGlobalAyahId(surahId, i)
                        val targetFile = File(transDir, "$globalId.mp3")
                        if (!targetFile.exists()) {
                            val url = "https://cdn.islamic.network/quran/audio/$transBitrate/$transEdition/$globalId.mp3"
                            try { downloadFileWithRetry(url, targetFile) } catch (e: Exception) {
                                Log.w(TAG, "$transEdition audio $globalId failed: ${e.message}")
                            }
                        }
                        completed++
                        updateState(surahId, DownloadState(progress = completed.toFloat() / totalItems, status = DownloadStatus.DOWNLOADING))
                    }
                }

                updateState(surahId, DownloadState(progress = 1f, status = DownloadStatus.COMPLETED))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Download failed for Surah $surahId", e)
                updateState(surahId, DownloadState(status = DownloadStatus.FAILED, error = e.message))
            }
        }

        activeJobs[surahId] = job
    }

    fun cancelDownload(surahId: Int) {
        activeJobs[surahId]?.cancel()
        activeJobs.remove(surahId)
        updateState(surahId, DownloadState(status = DownloadStatus.NOT_STARTED))
    }

    fun getCachedArabicAudio(globalAyahId: Int): File? {
        val reciterId = userPrefs.reciterId
        val reciterFile = File(context.filesDir, "audio/arabic/$reciterId/$globalAyahId.mp3")
        if (reciterFile.exists()) return reciterFile
        val legacyFile = File(context.filesDir, "audio/arabic/$globalAyahId.mp3")
        return if (legacyFile.exists()) legacyFile else null
    }

    fun getCachedTranslationAudio(langCode: String, globalAyahId: Int): File? {
        val file = File(context.filesDir, "audio/$langCode/$globalAyahId.mp3")
        return if (file.exists()) file else null
    }

    private suspend fun downloadFileWithRetry(urlStr: String, targetFile: File, maxRetries: Int = 3) {
        var lastException: Exception? = null
        for (attempt in 1..maxRetries) {
            try {
                downloadFile(urlStr, targetFile)
                return
            } catch (e: Exception) {
                lastException = e
                if (targetFile.exists()) targetFile.delete()
                if (attempt < maxRetries) {
                    val delayMs = (1000L * 2.0.pow(attempt - 1)).toLong()
                    delay(delayMs)
                }
            }
        }
        throw lastException ?: Exception("Download failed after $maxRetries attempts")
    }

    private fun downloadFile(urlStr: String, targetFile: File) {
        val url = URL(urlStr)
        val connection = url.openConnection()
        connection.connectTimeout = 30000
        connection.readTimeout = 30000
        connection.connect()

        connection.getInputStream().use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output, bufferSize = 8192)
            }
        }
    }

    private fun getGlobalAyahId(surahId: Int, ayahIndex: Int): Int {
        var globalId = 0
        for (i in 0 until (surahId - 1)) {
            globalId += surahAyahCounts[i]
        }
        return globalId + ayahIndex + 1
    }

    private fun updateState(surahId: Int, state: DownloadState) {
        _downloadStates.value = _downloadStates.value.toMutableMap().apply {
            put(surahId, state)
        }
    }
}
