package com.haseeb.quranapp.data.remote.api

import com.haseeb.quranapp.data.remote.dto.QuranResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface QuranApiService {
    @GET("v4/quran/verses/uthmani")
    suspend fun getUthmaniVerses(
        @Query("limit") limit: Int = 10000 
    ): QuranResponse

    @GET("v4/chapters")
    suspend fun getChapters(): ChapterResponse

    // Fetch generic resource URL
    @GET("v4/quran/translations/{resourceId}")
    suspend fun getTranslation(
        @retrofit2.http.Path("resourceId") resourceId: Int,
        @Query("chapter_number") chapterNumber: Int? = null
    ): com.haseeb.quranapp.data.remote.dto.TranslationResponse

    @GET("v4/tafsirs/{resourceId}/by_ayah/{verseKey}")
    suspend fun getTafsir(
        @retrofit2.http.Path("resourceId") resourceId: Int,
        @retrofit2.http.Path("verseKey") verseKey: String
    ): com.haseeb.quranapp.data.remote.dto.TafsirResponse

    @GET("v4/tafsirs/{resourceId}/by_chapter/{chapterId}")
    suspend fun getTafsirsByChapter(
        @retrofit2.http.Path("resourceId") resourceId: Int,
        @retrofit2.http.Path("chapterId") chapterId: Int
    ): com.haseeb.quranapp.data.remote.dto.TafsirChapterResponse

    @GET("v4/resources/tafsirs")
    suspend fun getTafsirsList(): com.haseeb.quranapp.data.remote.dto.TafsirsListResponse

    // Fetch Audio Files (Verse by Verse) for a Chapter
    @GET("v4/recitations/{recitationId}/by_chapter/{chapterId}")
    suspend fun getRecitationByChapter(
        @retrofit2.http.Path("recitationId") recitationId: Int,
        @retrofit2.http.Path("chapterId") chapterId: Int,
        @Query("per_page") perPage: Int = 300
    ): com.haseeb.quranapp.data.remote.dto.RecitationResponse
}
