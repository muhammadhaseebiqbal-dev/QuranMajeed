package com.haseeb.quranapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.haseeb.quranapp.data.local.dao.QuranDao
import com.haseeb.quranapp.data.local.entity.AyahEntity
import com.haseeb.quranapp.data.local.entity.BookmarkEntity
import com.haseeb.quranapp.data.local.entity.QuranEncTranslationEntity
import com.haseeb.quranapp.data.local.entity.SurahEntity
import com.haseeb.quranapp.data.local.entity.TafsirEntity

@Database(
    entities = [
        AyahEntity::class,
        SurahEntity::class,
        BookmarkEntity::class,
        QuranEncTranslationEntity::class,
        TafsirEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
}
