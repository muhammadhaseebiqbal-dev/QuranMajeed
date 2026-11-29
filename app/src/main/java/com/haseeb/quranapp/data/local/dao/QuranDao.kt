package com.haseeb.quranapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.haseeb.quranapp.data.local.entity.AyahEntity
import com.haseeb.quranapp.data.local.entity.BookmarkEntity
import com.haseeb.quranapp.data.local.entity.QuranEncTranslationEntity
import com.haseeb.quranapp.data.local.entity.SurahEntity
import com.haseeb.quranapp.data.local.entity.TafsirEntity
import kotlinx.coroutines.flow.Flow

data class QuranEncDownloadCount(
    val translationKey: String,
    val surahCount: Int
)

@Dao
interface QuranDao {
    @Query("SELECT * FROM ayahs WHERE surahId = :surahId ORDER BY ayahNumber ASC")
    fun getAyahsBySurah(surahId: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE juzzyNumber = :juzId ORDER BY surahId, ayahNumber ASC")
    fun getAyahsByJuz(juzId: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE textTranslation LIKE '%' || :query || '%' OR textUthmani LIKE '%' || :query || '%' LIMIT 100")
    suspend fun searchAyahs(query: String): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE surahId = :surahId AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getAyah(surahId: Int, ayahNumber: Int): AyahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("UPDATE ayahs SET textTranslation = :translation WHERE surahId = :surahId AND ayahNumber = :ayahNumber")
    suspend fun updateAyahTranslation(surahId: Int, ayahNumber: Int, translation: String)

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getAyahCount(): Int

    // Surah Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT * FROM surahs ORDER BY id ASC")
    fun getAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs WHERE id = :surahId LIMIT 1")
    suspend fun getSurahById(surahId: Int): SurahEntity?

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahCount(): Int

    // Batch Operations
    @Query("SELECT * FROM ayahs")
    suspend fun getAllAyahs(): List<AyahEntity>

    @Update
    suspend fun updateAyahs(ayahs: List<AyahEntity>)

    // Multi-Bookmark Operations
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE surahId = :surahId AND ayahNumber = :ayahNumber")
    suspend fun deleteBookmark(surahId: Int, ayahNumber: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE surahId = :surahId AND ayahNumber = :ayahNumber)")
    suspend fun isBookmarked(surahId: Int, ayahNumber: Int): Boolean

    // QuranEnc Cached Translations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuranEncTranslations(items: List<QuranEncTranslationEntity>)

    @Query("SELECT * FROM quranenc_translations WHERE translationKey = :key AND surahId = :surahId ORDER BY ayahNumber ASC")
    fun getQuranEncBySurah(key: String, surahId: Int): Flow<List<QuranEncTranslationEntity>>

    @Query("SELECT * FROM quranenc_translations WHERE translationKey = :key AND surahId = :surahId AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getQuranEncAyah(key: String, surahId: Int, ayahNumber: Int): QuranEncTranslationEntity?

    @Query("SELECT COUNT(DISTINCT surahId) FROM quranenc_translations WHERE translationKey = :key")
    suspend fun getQuranEncCachedSurahCount(key: String): Int

    @Query("SELECT translationKey, COUNT(DISTINCT surahId) AS surahCount FROM quranenc_translations GROUP BY translationKey")
    fun getQuranEncDownloadCounts(): Flow<List<QuranEncDownloadCount>>

    // Tafsir Cache
    @Query("SELECT * FROM tafsirs WHERE tafsirId = :tafsirId AND verseKey = :verseKey LIMIT 1")
    suspend fun getCachedTafsir(tafsirId: Int, verseKey: String): TafsirEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTafsir(tafsir: TafsirEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTafsirs(tafsirs: List<TafsirEntity>)
}
