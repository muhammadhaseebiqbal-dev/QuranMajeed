package com.haseeb.quranapp.data.repository

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.stream.JsonReader
import com.haseeb.quranapp.data.local.dao.QuranDao
import com.haseeb.quranapp.data.local.dao.QuranEncDownloadCount
import com.haseeb.quranapp.data.local.entity.AyahEntity
import com.haseeb.quranapp.data.local.entity.BookmarkEntity
import com.haseeb.quranapp.data.local.entity.QuranEncTranslationEntity
import com.haseeb.quranapp.data.local.entity.SurahEntity
import com.haseeb.quranapp.data.local.entity.TafsirEntity
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.data.remote.api.QuranApiService
import com.haseeb.quranapp.data.remote.api.QuranEncApiService
import com.haseeb.quranapp.data.remote.dto.QuranEncTafsirMeta
import com.haseeb.quranapp.data.remote.dto.QuranEncTranslationMeta
import com.haseeb.quranapp.data.remote.dto.QuranResponse
import com.haseeb.quranapp.data.remote.dto.TafsirResourceMetaDto
import com.haseeb.quranapp.data.remote.dto.TranslationResponse
import com.haseeb.quranapp.domain.repository.QuranRepository
import com.haseeb.quranapp.util.JuzHelper
import com.haseeb.quranapp.util.SurahCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import javax.inject.Inject

class QuranRepositoryImpl @Inject constructor(
    private val api: QuranApiService,
    private val quranEncApi: QuranEncApiService,
    private val dao: QuranDao,
    private val userPrefs: UserPreferences,
    @ApplicationContext private val context: Context
) : QuranRepository {

    private suspend fun getTafsirFromAssetSafely(tafsirId: Int, verseKey: String): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "tafsir_$tafsirId.json"
            var resultText: String? = null

            context.assets.open(fileName).use { inputStream ->
                JsonReader(inputStream.reader()).use { reader ->
                    reader.isLenient = true
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val name = reader.nextName()
                        if (name == "tafsirs") {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                val key = reader.nextName()
                                if (key == verseKey) {
                                    if (reader.peek() == com.google.gson.stream.JsonToken.STRING) {
                                        resultText = reader.nextString()
                                    } else {
                                        reader.skipValue()
                                    }
                                    break
                                } else {
                                    reader.skipValue()
                                }
                            }
                            break
                        } else {
                            reader.skipValue()
                        }
                    }
                }
            }
            return@withContext resultText
        } catch (e: Exception) {
            Log.e("QuranRepo", "Failed to load tafsir $tafsirId from assets", e)
            return@withContext null
        }
    }

    override fun getAllSurahs(): Flow<List<SurahEntity>> = dao.getAllSurahs()

    override fun getAyahsBySurah(surahId: Int): Flow<List<AyahEntity>> = dao.getAyahsBySurah(surahId)

    override fun getAyahsByJuz(juzId: Int): Flow<List<AyahEntity>> = dao.getAyahsByJuz(juzId)

    override suspend fun searchAyahs(query: String): List<AyahEntity> = dao.searchAyahs(query)

    override suspend fun getTafsir(verseKey: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val qEncTafsirKey = userPrefs.quranEncTafsirKey
            if (!qEncTafsirKey.isNullOrBlank()) {
                val cacheId = -((qEncTafsirKey.hashCode() and 0x7FFFFFFF).coerceAtLeast(1))
                dao.getCachedTafsir(cacheId, verseKey)?.let { cached ->
                    if (cached.text.isNotBlank()) return@withContext Result.success(cached.text)
                }
                val parts = verseKey.split(":")
                val sura = parts.getOrNull(0)?.toIntOrNull() ?: 1
                val aya = parts.getOrNull(1)?.toIntOrNull() ?: 1
                val qEncRes = quranEncApi.getAyaTafsir(qEncTafsirKey, sura, aya)
                val combined = qEncRes.result
                    .map { it.text.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString("\n\n")
                if (combined.isNotBlank()) {
                    dao.insertTafsir(TafsirEntity(cacheId, verseKey, combined))
                    return@withContext Result.success(combined)
                }
                return@withContext Result.failure(Exception("Tafsir not available for $verseKey in $qEncTafsirKey."))
            }

            val resourceId = userPrefs.tafsirId

            // 1. Check Room cache
            dao.getCachedTafsir(resourceId, verseKey)?.let { cached ->
                if (cached.text.isNotBlank()) return@withContext Result.success(cached.text)
            }

            // 2. Check bundled offline asset
            val bundled = getTafsirFromAssetSafely(resourceId, verseKey)
            if (!bundled.isNullOrBlank()) {
                return@withContext Result.success(bundled)
            }

            // 3. Fetch online from Quran.com v4 API and cache locally
            val apiResponse = api.getTafsir(resourceId, verseKey)
            val remoteText = apiResponse.tafsir?.text
            if (!remoteText.isNullOrBlank()) {
                dao.insertTafsir(TafsirEntity(resourceId, verseKey, remoteText))
                return@withContext Result.success(remoteText)
            }

            Result.failure(Exception("Tafsir not available for $verseKey. Connect to internet once to fetch."))
        } catch (e: Exception) {
            Log.e("QuranRepo", "Tafsir fetch failed for $verseKey", e)
            Result.failure(Exception("Could not load Tafsir (${e.message ?: "Offline"})."))
        }
    }

    override suspend fun syncQuranData(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // 1. Sync Surahs (offline-safe fallback via SurahCatalog)
            val surahCount = dao.getSurahCount()
            if (surahCount == 0) {
                val surahEntities = try {
                    val chaptersResponse = api.getChapters()
                    chaptersResponse.chapters.map { dto ->
                        SurahEntity(
                            id = dto.id,
                            nameSimple = dto.name_simple,
                            nameArabic = dto.name_arabic,
                            versesCount = dto.verses_count
                        )
                    }
                } catch (e: Exception) {
                    Log.w("QuranRepo", "API chapters fetch failed, using offline SurahCatalog", e)
                    SurahCatalog.allSurahs
                }
                if (surahEntities.isNotEmpty()) {
                    dao.insertSurahs(surahEntities)
                }
            }

            // 2. Sync Ayahs (and Repair Juz Data)
            val ayahCount = dao.getAyahCount()
            if (ayahCount == 0) {
                Log.d("QuranRepo", "Loading Uthmani verses from assets...")
                val response = context.assets.open("uthmani_verses.json").use { inputStream ->
                    Gson().fromJson(inputStream.reader(), QuranResponse::class.java)
                }

                val entities = response.verses?.map { dto ->
                    val parts = dto.verse_key.split(":")
                    val surahId = parts.getOrNull(0)?.toIntOrNull() ?: 1
                    val ayahNum = parts.getOrNull(1)?.toIntOrNull() ?: 1
                    val juzNum = JuzHelper.getJuzForAyah(surahId, ayahNum)

                    AyahEntity(
                        surahId = surahId,
                        ayahNumber = ayahNum,
                        textUthmani = dto.text_uthmani,
                        textTranslation = null,
                        pageNumber = 0,
                        juzzyNumber = juzNum
                    )
                } ?: emptyList()

                if (entities.isNotEmpty()) {
                    dao.insertAyahs(entities)
                }
            } else {
                val checkAyah = dao.getAyahsBySurah(2).firstOrNull()?.find { it.ayahNumber == 142 }
                if (checkAyah != null && checkAyah.juzzyNumber == 0) {
                    Log.d("QuranRepo", "Repairing Juz Data...")
                    val allAyahs = dao.getAllAyahs()
                    val updatedAyahs = allAyahs.map { ayah ->
                        val juzNum = JuzHelper.getJuzForAyah(ayah.surahId, ayah.ayahNumber)
                        ayah.copy(juzzyNumber = juzNum)
                    }
                    dao.updateAyahs(updatedAyahs)
                }
            }

            // 3. Sync Bundled Translation
            val firstAyah = dao.getAyahsBySurah(1).firstOrNull()?.firstOrNull()
            if (firstAyah?.textTranslation.isNullOrEmpty() || userPrefs.lastSyncedTranslationId != userPrefs.translationId) {
                val translationId = userPrefs.translationId
                Log.d("QuranRepo", "Syncing Translation... ID: $translationId")
                try {
                    val fileName = "translation_$translationId.json"
                    val translationResponse = context.assets.open(fileName).use { inputStream ->
                        Gson().fromJson(inputStream.reader(), TranslationResponse::class.java)
                    }
                    val translationsList = translationResponse.translations ?: emptyList()

                    if (translationsList.isNotEmpty()) {
                        val allAyahs = dao.getAllAyahs()
                        if (allAyahs.size == translationsList.size) {
                            val updatedAyahs = allAyahs.zip(translationsList).mapNotNull { (ayah, translationDto) ->
                                val newTrans = translationDto.text
                                if (newTrans != ayah.textTranslation) {
                                    ayah.copy(textTranslation = newTrans)
                                } else {
                                    null
                                }
                            }
                            if (updatedAyahs.isNotEmpty()) {
                                dao.updateAyahs(updatedAyahs)
                            }
                            userPrefs.lastSyncedTranslationId = translationId
                        }
                    }
                } catch (e: Exception) {
                    Log.e("QuranRepo", "Translation sync failed from assets", e)
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("QuranRepo", "Sync failed", e)
            Result.failure(e)
        }
    }

    // Multi-Bookmarks
    override fun getAllBookmarks(): Flow<List<BookmarkEntity>> = dao.getAllBookmarks()

    override suspend fun toggleBookmark(surahId: Int, ayahNumber: Int, surahName: String, note: String) {
        if (dao.isBookmarked(surahId, ayahNumber)) {
            dao.deleteBookmark(surahId, ayahNumber)
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    surahId = surahId,
                    ayahNumber = ayahNumber,
                    surahName = surahName,
                    note = note
                )
            )
        }
    }

    override suspend fun isBookmarked(surahId: Int, ayahNumber: Int): Boolean =
        dao.isBookmarked(surahId, ayahNumber)

    // QuranEnc Multilingual Translations
    override suspend fun getAvailableQuranEncTranslations(localization: String): Result<List<QuranEncTranslationMeta>> =
        withContext(Dispatchers.IO) {
            try {
                val res = quranEncApi.getTranslationsList(localization)
                Result.success(res.translations)
            } catch (e: Exception) {
                Log.e("QuranRepo", "Failed to load QuranEnc translations list", e)
                Result.failure(e)
            }
        }

    override fun getQuranEncBySurah(translationKey: String, surahId: Int): Flow<List<QuranEncTranslationEntity>> =
        dao.getQuranEncBySurah(translationKey, surahId)

    override suspend fun downloadQuranEncSurah(translationKey: String, surahId: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = quranEncApi.getSuraTranslation(translationKey, surahId)
                val entities = response.result.mapNotNull { dto ->
                    val s = dto.sura.toIntOrNull() ?: surahId
                    val a = dto.aya.toIntOrNull() ?: return@mapNotNull null
                    if (dto.translation.isBlank()) return@mapNotNull null
                    QuranEncTranslationEntity(
                        translationKey = translationKey,
                        surahId = s,
                        ayahNumber = a,
                        text = dto.translation,
                        footnotes = dto.footnotes.orEmpty()
                    )
                }
                if (entities.isNotEmpty()) {
                    dao.insertQuranEncTranslations(entities)
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Log.e("QuranRepo", "Failed to download QuranEnc surah $surahId for $translationKey", e)
                Result.failure(e)
            }
        }

    override suspend fun downloadQuranEncFull(
        translationKey: String,
        onProgress: (Int, Int) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            for (surahId in 1..114) {
                downloadQuranEncSurah(translationKey, surahId).getOrThrow()
                onProgress(surahId, 114)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getQuranEncCachedSurahCount(translationKey: String): Int =
        dao.getQuranEncCachedSurahCount(translationKey)

    override fun getQuranEncDownloadCounts(): Flow<List<QuranEncDownloadCount>> =
        dao.getQuranEncDownloadCounts()

    override suspend fun getAvailableQuranComTafsirs(): Result<List<TafsirResourceMetaDto>> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(api.getTafsirsList().tafsirs)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun getAvailableQuranEncTafsirs(): Result<List<QuranEncTafsirMeta>> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(quranEncApi.getTafsirsList().tafsirs)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
