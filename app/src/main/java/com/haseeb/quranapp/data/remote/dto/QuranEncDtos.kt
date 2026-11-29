package com.haseeb.quranapp.data.remote.dto

data class QuranEncTranslationsListResponse(
    val translations: List<QuranEncTranslationMeta> = emptyList()
)

data class QuranEncTranslationMeta(
    val key: String = "",
    val language_iso_code: String = "",
    val version: String = "",
    val last_update: Long = 0L,
    val title: String = "",
    val description: String = "",
    val direction: String = "ltr"
)

data class QuranEncSuraResponse(
    val result: List<QuranEncAyahDto> = emptyList()
)

data class QuranEncAyahDto(
    val id: String? = null,
    val sura: String = "",
    val aya: String = "",
    val arabic_text: String? = null,
    val translation: String = "",
    val footnotes: String? = null
)

data class QuranEncTafsirsListResponse(
    val tafsirs: List<QuranEncTafsirMeta> = emptyList()
)

data class QuranEncTafsirMeta(
    val key: String = "",
    val direction: String = "ltr",
    val language_iso_code: String = "",
    val title: String = "",
    val description: String = ""
)

data class QuranEncAyaTafsirResponse(
    val result: List<QuranEncTafsirBlockDto> = emptyList()
)

data class QuranEncTafsirBlockDto(
    val id: Int = 0,
    val sura: Int = 0,
    val from_aya: Int = 0,
    val to_aya: Int = 0,
    val type: String = "",
    val text: String = ""
)
