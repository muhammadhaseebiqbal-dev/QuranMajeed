package com.haseeb.quranapp.data.local.prefs

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("quran_prefs", Context.MODE_PRIVATE)

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    // Current Reciter ID (Default 10: Saud ash-Shuraym)
    var reciterId: Int
        get() = prefs.getInt("reciter_id", 10)
        set(value) = prefs.edit().putInt("reciter_id", value).apply()

    // Current Translation ID (Default 54: Urdu Jalandhry)
    var translationId: Int
        get() = prefs.getInt("translation_id", 54)
        set(value) = prefs.edit().putInt("translation_id", value).apply()

    // Last Synced Translation ID to trigger re-syncs
    var lastSyncedTranslationId: Int
        get() = prefs.getInt("last_synced_translation_id", -1)
        set(value) = prefs.edit().putInt("last_synced_translation_id", value).apply()

    // Active QuranEnc Translation Key (null = use bundled translation)
    var quranEncTranslationKey: String?
        get() = prefs.getString("quranenc_translation_key", null)
        set(value) = prefs.edit().putString("quranenc_translation_key", value).apply()

    var quranEncTranslationTitle: String?
        get() = prefs.getString("quranenc_translation_title", null)
        set(value) = prefs.edit().putString("quranenc_translation_title", value).apply()

    var quranEncTranslationLang: String?
        get() = prefs.getString("quranenc_translation_lang", null)
        set(value) = prefs.edit().putString("quranenc_translation_lang", value).apply()

    // Current Tafsir ID (Default 160: Urdu Tafsir Ibn Kathir)
    var tafsirId: Int
        get() = prefs.getInt("tafsir_id", 160)
        set(value) = prefs.edit().putInt("tafsir_id", value).apply()

    // Active QuranEnc Tafsir Key (null = use Quran.com / bundled tafsirId)
    var quranEncTafsirKey: String?
        get() = prefs.getString("quranenc_tafsir_key", null)
        set(value) = prefs.edit().putString("quranenc_tafsir_key", value).apply()

    var quranEncTafsirTitle: String?
        get() = prefs.getString("quranenc_tafsir_title", null)
        set(value) = prefs.edit().putString("quranenc_tafsir_title", value).apply()

    var quranEncTafsirDirection: String
        get() = prefs.getString("quranenc_tafsir_dir", "ltr") ?: "ltr"
        set(value) = prefs.edit().putString("quranenc_tafsir_dir", value).apply()

    // Play with Translation Toggle (Default false)
    var playWithTranslation: Boolean
        get() = prefs.getBoolean("play_with_translation", false)
        set(value) = prefs.edit().putBoolean("play_with_translation", value).apply()

    // Last-Read / Quick-Resume Bookmark
    var bookmarkedSurahId: Int
        get() = prefs.getInt("bookmarked_surah_id", -1)
        set(value) = prefs.edit().putInt("bookmarked_surah_id", value).apply()

    var bookmarkedAyahNum: Int
        get() = prefs.getInt("bookmarked_ayah_num", -1)
        set(value) = prefs.edit().putInt("bookmarked_ayah_num", value).apply()

    // Reader Typography & Display Controls
    var arabicFontSize: Float
        get() = prefs.getFloat("arabic_font_size", 28f)
        set(value) = prefs.edit().putFloat("arabic_font_size", value).apply()

    var translationFontSize: Float
        get() = prefs.getFloat("translation_font_size", 16f)
        set(value) = prefs.edit().putFloat("translation_font_size", value).apply()

    var showTranslation: Boolean
        get() = prefs.getBoolean("show_translation", true)
        set(value) = prefs.edit().putBoolean("show_translation", value).apply()

    // Prayer Timing Settings (Default: Lahore, Karachi, Hanafi)
    var prayerLatitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("prayer_lat", java.lang.Double.doubleToRawLongBits(31.5204)))
        set(value) = prefs.edit().putLong("prayer_lat", java.lang.Double.doubleToRawLongBits(value)).apply()

    var prayerLongitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("prayer_lng", java.lang.Double.doubleToRawLongBits(74.3587)))
        set(value) = prefs.edit().putLong("prayer_lng", java.lang.Double.doubleToRawLongBits(value)).apply()

    var prayerCityName: String
        get() = prefs.getString("prayer_city_name", "Lahore") ?: "Lahore"
        set(value) = prefs.edit().putString("prayer_city_name", value).apply()

    var prayerCalculationMethod: String
        get() = prefs.getString("prayer_calc_method", "KARACHI") ?: "KARACHI"
        set(value) = prefs.edit().putString("prayer_calc_method", value).apply()

    var prayerMadhab: String
        get() = prefs.getString("prayer_madhab", "HANAFI") ?: "HANAFI"
        set(value) = prefs.edit().putString("prayer_madhab", value).apply()

    var prayerMinuteOffset: Int
        get() = prefs.getInt("prayer_minute_offset", 0)
        set(value) = prefs.edit().putInt("prayer_minute_offset", value).apply()

    var hijriDayOffset: Int
        get() = prefs.getInt("hijri_day_offset", 0)
        set(value) = prefs.edit().putInt("hijri_day_offset", value).apply()

    // Hadith Language Preference (en, ur, ar)
    var hadithLanguage: String
        get() = prefs.getString("hadith_language", "en") ?: "en"
        set(value) = prefs.edit().putString("hadith_language", value).apply()
}
