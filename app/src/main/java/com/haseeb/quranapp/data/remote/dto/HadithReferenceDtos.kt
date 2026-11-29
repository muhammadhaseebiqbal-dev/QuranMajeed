package com.haseeb.quranapp.data.remote.dto

data class HadithRefMetadataDto(
    val name: String = "",
    val section: Map<String, String> = emptyMap()
)

data class HadithRefGradeDto(
    val name: String = "",
    val grade: String = ""
)

data class HadithRefItemDto(
    val hadithnumber: Int = 0,
    val arabicnumber: Int = 0,
    val text: String = "",
    val grades: List<HadithRefGradeDto> = emptyList()
)

data class HadithRefResponseDto(
    val metadata: HadithRefMetadataDto = HadithRefMetadataDto(),
    val hadiths: List<HadithRefItemDto> = emptyList()
)
