package com.haseeb.quranapp.data.remote.dto

data class TafsirResponse(
    val tafsir: TafsirItemDto?
)

data class TafsirChapterResponse(
    val tafsirs: List<TafsirItemDto>?
)

data class TafsirItemDto(
    val resource_id: Int,
    val resource_name: String?,
    val text: String,
    val verse_key: String
)

data class TafsirsListResponse(
    val tafsirs: List<TafsirResourceMetaDto> = emptyList()
)

data class TafsirResourceMetaDto(
    val id: Int = 0,
    val name: String = "",
    val language_name: String = "",
    val translated_name: TranslatedNameDto? = null
)

data class TranslatedNameDto(
    val name: String = "",
    val language_name: String = ""
)
