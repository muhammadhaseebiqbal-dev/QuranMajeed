package com.haseeb.quranapp.data.remote.dto

data class HadeethEncCategoryDto(
    val id: String = "",
    val title: String = "",
    val hadeeths_count: String = "0",
    val parent_id: String? = null
)

data class HadeethEncListResponse(
    val data: List<HadeethEncSummaryDto> = emptyList(),
    val meta: HadeethEncMetaDto? = null
)

data class HadeethEncSummaryDto(
    val id: String = "",
    val title: String = "",
    val preview: String? = null,
    val translations: List<String> = emptyList()
)

data class HadeethEncSearchDto(
    val id: String = "",
    val title: String = "",
    val hadith_text: String? = null,
    val hadith_text_highlights: String? = null
)

data class HadeethEncMetaDto(
    val current_page: String? = null,
    val last_page: Int = 1,
    val total_items: Int = 0
)

data class HadeethEncDetailDto(
    val id: String = "",
    val title: String = "",
    val hadeeth: String = "",
    val attribution: String = "",
    val grade: String = "",
    val explanation: String = "",
    val hints: List<String> = emptyList(),
    val hadeeth_ar: String? = null,
    val reference: String? = null
)
