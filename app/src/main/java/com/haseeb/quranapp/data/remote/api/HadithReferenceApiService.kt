package com.haseeb.quranapp.data.remote.api

import com.haseeb.quranapp.data.remote.dto.HadithRefResponseDto
import retrofit2.http.GET
import retrofit2.http.Path

interface HadithReferenceApiService {
    @GET("editions/{edition}/{hadithNumber}.json")
    suspend fun getHadithByNumber(
        @Path("edition") edition: String,
        @Path("hadithNumber") hadithNumber: Int
    ): HadithRefResponseDto
}
