package com.haseeb.quranapp.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "tafsirs",
    primaryKeys = ["tafsirId", "verseKey"]
)
data class TafsirEntity(
    val tafsirId: Int,
    val verseKey: String,
    val text: String
)
