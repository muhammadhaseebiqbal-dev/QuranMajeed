package com.haseeb.quranapp.domain.repository

import com.haseeb.quranapp.data.local.dao.QuranEncDownloadCount
import com.haseeb.quranapp.data.local.entity.AyahEntity
import com.haseeb.quranapp.data.local.entity.BookmarkEntity
import com.haseeb.quranapp.data.local.entity.QuranEncTranslationEntity
import com.haseeb.quranapp.data.local.entity.SurahEntity
import com.haseeb.quranapp.data.remote.dto.QuranEncTafsirMeta
import com.haseeb.quranapp.data.remote.dto.QuranEncTranslationMeta
import com.haseeb.quranapp.data.remote.dto.TafsirResourceMetaDto
import kotlinx.coroutines.flow.Flow

interface QuranRepository {
    fun getAllSurahs(): Flow<List<SurahEntity>>
    fun getAyahsBySurah(surahId: Int): Flow<List<AyahEntity>>
    fun getAyahsByJuz(juzId: Int): Flow<List<AyahEntity>>
    suspend fun syncQuranData(): Result<Unit>
    suspend fun searchAyahs(query: String): List<AyahEntity>
    suspend fun getTafsir(verseKey: String): Result<String>

    // Multi-Bookmarks
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>
    suspend fun toggleBookmark(surahId: Int, ayahNumber: Int, surahName: String, note: String = "")
    suspend fun isBookmarked(surahId: Int, ayahNumber: Int): Boolean

    // QuranEnc Multilingual Translations
    suspend fun getAvailableQuranEncTranslations(localization: String = "en"): Result<List<QuranEncTranslationMeta>>
    fun getQuranEncBySurah(translationKey: String, surahId: Int): Flow<List<QuranEncTranslationEntity>>
    suspend fun downloadQuranEncSurah(translationKey: String, surahId: Int): Result<Unit>
    suspend fun downloadQuranEncFull(translationKey: String, onProgress: (Int, Int) -> Unit = { _, _ -> }): Result<Unit>
    suspend fun getQuranEncCachedSurahCount(translationKey: String): Int
    fun getQuranEncDownloadCounts(): Flow<List<QuranEncDownloadCount>>

    // Multi-language Tafsirs
    suspend fun getAvailableQuranComTafsirs(): Result<List<TafsirResourceMetaDto>>
    suspend fun getAvailableQuranEncTafsirs(): Result<List<QuranEncTafsirMeta>>
}
