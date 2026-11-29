package com.haseeb.quranapp.widget

import android.content.Context
import android.content.Intent
import com.haseeb.quranapp.MainActivity
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.util.PrayerSchedule
import com.haseeb.quranapp.util.PrayerTimesHelper
import com.haseeb.quranapp.util.SurahCatalog
import org.json.JSONArray
import java.util.Calendar

data class DailyAyahData(
    val surahId: Int,
    val ayahNumber: Int,
    val surahName: String,
    val arabicText: String,
    val translationText: String,
    val attribution: String
)

data class DailyHadithData(
    val textEn: String,
    val textUr: String,
    val source: String
)

object WidgetDataHelper {

    fun getPrayerSchedule(context: Context): PrayerSchedule {
        val prefs = UserPreferences(context)
        return PrayerTimesHelper.calculateSchedule(
            lat = prefs.prayerLatitude,
            lng = prefs.prayerLongitude,
            cityName = prefs.prayerCityName,
            methodKey = prefs.prayerCalculationMethod,
            madhabKey = prefs.prayerMadhab,
            minuteOffset = prefs.prayerMinuteOffset,
            hijriOffset = prefs.hijriDayOffset
        )
    }

    fun getResumeBookmark(context: Context): Triple<Int, Int, String> {
        val prefs = UserPreferences(context)
        val surahId = prefs.bookmarkedSurahId.takeIf { it in 1..114 } ?: 18
        val ayahNum = prefs.bookmarkedAyahNum.takeIf { it > 0 } ?: 1
        val surahName = SurahCatalog.allSurahs.find { it.id == surahId }?.nameSimple ?: "Surah $surahId"
        return Triple(surahId, ayahNum, surahName)
    }

    private val curatedAyahs = listOf(
        DailyAyahData(94, 6, "Ash-Sharh", "إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Indeed, with hardship [will be] ease.", "بیشک دشواری کے ساتھ آسانی ہے۔"),
        DailyAyahData(55, 13, "Ar-Rahman", "فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ", "So which of the favors of your Lord would you deny?", "تو تم اپنے پروردگار کی کون کون سی نعمتوں کو جھٹلاؤ گے؟"),
        DailyAyahData(2, 286, "Al-Baqarah", "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا", "Allah does not charge a soul except [with that within] its capacity.", "اللہ کسی جان پر اس کی طاقت سے بڑھ کر بوجھ نہیں ڈالتا۔"),
        DailyAyahData(13, 28, "Ar-Ra'd", "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", "Unquestionably, by the remembrance of Allah hearts are assured.", "یاد رکھو اللہ کے ذکر ہی سے دلوں کو اطمینان نصیب ہوتا ہے۔"),
        DailyAyahData(39, 53, "Az-Zumar", "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ", "Do not despair of the mercy of Allah.", "اللہ کی رحمت سے ناامید نہ ہو۔"),
        DailyAyahData(65, 3, "At-Talaq", "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ", "And whoever relies upon Allah – then He is sufficient for him.", "اور جو اللہ پر بھروسہ کرے تو وہ اس کے لیے کافی ہے۔"),
        DailyAyahData(2, 152, "Al-Baqarah", "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي", "So remember Me; I will remember you. And be grateful to Me.", "پس تم مجھے یاد کرو میں تمہیں یاد کروں گا اور میرا شکر ادا کرو۔")
    )

    fun getDailyAyah(context: Context): DailyAyahData {
        val prefs = UserPreferences(context)
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val base = curatedAyahs[dayOfYear % curatedAyahs.size]
        val isUrdu = prefs.quranEncTranslationKey?.startsWith("urdu") == true ||
            (prefs.quranEncTranslationKey == null && prefs.translationId in listOf(54, 97))
        val textToDisplay = if (isUrdu) base.attribution else base.translationText
        val quranEncTitle = prefs.quranEncTranslationTitle
        val attr = when {
            !quranEncTitle.isNullOrBlank() -> "Translation: QuranEnc.com ($quranEncTitle)"
            isUrdu -> "Quran ${base.surahId}:${base.ayahNumber} • Urdu"
            else -> "Quran ${base.surahId}:${base.ayahNumber} • Saheeh International"
        }
        return base.copy(translationText = textToDisplay, attribution = attr)
    }

    fun getDailyHadith(context: Context): DailyHadithData {
        return try {
            val json = context.assets.open("hadiths.json").bufferedReader().use { it.readText() }
            val array = JSONArray(json)
            if (array.length() > 0) {
                val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % array.length()
                val obj = array.getJSONObject(dayIdx)
                DailyHadithData(
                    textEn = obj.getString("text"),
                    textUr = obj.optString("text_ur", ""),
                    source = "${obj.getString("source")} • Source: HadeethEnc.com"
                )
            } else {
                DailyHadithData("Actions are judged by intentions.", "اعمال کا دارومدار نیتوں پر ہے۔", "Sahih al-Bukhari • Source: HadeethEnc.com")
            }
        } catch (_: Exception) {
            DailyHadithData("Actions are judged by intentions.", "اعمال کا دارومدار نیتوں پر ہے۔", "Sahih al-Bukhari • Source: HadeethEnc.com")
        }
    }

    fun createLaunchIntent(context: Context, destination: String, surahId: Int = -1, ayahNum: Int = -1): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("widget_destination", destination)
            if (surahId != -1) putExtra("widget_surah_id", surahId)
            if (ayahNum != -1) putExtra("widget_ayah_num", ayahNum)
        }
    }
}
