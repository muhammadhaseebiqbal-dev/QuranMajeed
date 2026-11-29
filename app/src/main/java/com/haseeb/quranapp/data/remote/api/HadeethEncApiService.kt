package com.haseeb.quranapp.data.remote.api

import com.google.gson.JsonElement
import com.haseeb.quranapp.data.remote.dto.HadeethEncCategoryDto
import com.haseeb.quranapp.data.remote.dto.HadeethEncDetailDto
import com.haseeb.quranapp.data.remote.dto.HadeethEncListResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface HadeethEncApiService {
    @GET("categories/list/")
    suspend fun getAllCategories(
        @Query("language") language: String = "en"
    ): List<HadeethEncCategoryDto>

    @GET("categories/roots/")
    suspend fun getRootCategories(
        @Query("language") language: String = "en"
    ): List<HadeethEncCategoryDto>

    @GET("hadeeths/list/")
    suspend fun getHadithsByCategory(
        @Query("language") language: String = "en",
        @Query("category_id") categoryId: String,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 30
    ): HadeethEncListResponse

    @GET("hadeeths/one/")
    suspend fun getHadithDetail(
        @Query("id") id: String,
        @Query("language") language: String = "en"
    ): HadeethEncDetailDto

    @GET("hadeeths/search/")
    suspend fun searchHadithsRaw(
        @Query("phrase") phrase: String,
        @Query("language") language: String = "en"
    ): JsonElement
}
