package com.haseeb.quranapp.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "quranenc_translations",
    primaryKeys = ["translationKey", "surahId", "ayahNumber"]
)
data class QuranEncTranslationEntity(
    val translationKey: String,
    val surahId: Int,
    val ayahNumber: Int,
    val text: String,
    val footnotes: String = ""
)
