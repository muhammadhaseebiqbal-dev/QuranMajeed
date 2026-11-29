package com.haseeb.quranapp.data.remote.api

import retrofit2.http.GET

data class GitHubAssetDto(
    val name: String = "",
    val browser_download_url: String = "",
    val size: Long = 0L
)

data class GitHubReleaseDto(
    val tag_name: String = "",
    val name: String? = null,
    val body: String? = null,
    val html_url: String = "",
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

interface GitHubReleaseApiService {
    @GET("repos/muhammadhaseebiqbal-dev/QuranMajeed/releases/latest")
    suspend fun getLatestRelease(): GitHubReleaseDto
}
