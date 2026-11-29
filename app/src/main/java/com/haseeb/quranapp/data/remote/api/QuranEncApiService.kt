package com.haseeb.quranapp.data.remote.api

import com.haseeb.quranapp.data.remote.dto.QuranEncAyaTafsirResponse
import com.haseeb.quranapp.data.remote.dto.QuranEncSuraResponse
import com.haseeb.quranapp.data.remote.dto.QuranEncTafsirsListResponse
import com.haseeb.quranapp.data.remote.dto.QuranEncTranslationsListResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface QuranEncApiService {
    @GET("translations/list/")
    suspend fun getTranslationsList(
        @Query("localization") localization: String = "en"
    ): QuranEncTranslationsListResponse

    @GET("translation/sura/{translationKey}/{suraNumber}")
    suspend fun getSuraTranslation(
        @Path("translationKey") translationKey: String,
        @Path("suraNumber") suraNumber: Int
    ): QuranEncSuraResponse

    @GET("tafsirs/list/")
    suspend fun getTafsirsList(): QuranEncTafsirsListResponse

    @GET("tafsir/aya/{tafsirKey}/{suraNumber}/{ayaNumber}")
    suspend fun getAyaTafsir(
        @Path("tafsirKey") tafsirKey: String,
        @Path("suraNumber") suraNumber: Int,
        @Path("ayaNumber") ayaNumber: Int
    ): QuranEncAyaTafsirResponse
}
