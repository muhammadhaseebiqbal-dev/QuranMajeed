package com.haseeb.quranapp.util

import com.haseeb.quranapp.data.local.prefs.UserPreferences

data class TranslationAudioEdition(
    val identifier: String,
    val bitrate: String,
    val displayLabel: String
)

object TranslationAudioHelper {
    fun resolve(userPrefs: UserPreferences): TranslationAudioEdition {
        val qEncKey = userPrefs.quranEncTranslationKey
        val qEncLang = userPrefs.quranEncTranslationLang?.lowercase()
        val detectedLang = when {
            !qEncLang.isNullOrBlank() -> qEncLang
            !qEncKey.isNullOrBlank() -> when {
                qEncKey.startsWith("urdu") -> "ur"
                qEncKey.startsWith("french") -> "fr"
                qEncKey.startsWith("turkish") -> "tr"
                qEncKey.startsWith("persian") -> "fa"
                qEncKey.startsWith("russian") -> "ru"
                qEncKey.startsWith("chinese") -> "zh"
                qEncKey.startsWith("kazakh") -> "kk"
                qEncKey.startsWith("uzbek") -> "uz"
                else -> "en"
            }
            userPrefs.translationId in listOf(54, 97) -> "ur"
            else -> "en"
        }

        return when (detectedLang) {
            "ur" -> TranslationAudioEdition("ur.khan", "64", "Urdu (Shamshad Ali Khan)")
            "fr" -> TranslationAudioEdition("fr.leclerc", "128", "French (Youssouf Leclerc)")
            "tr" -> TranslationAudioEdition("tr.vakfi-audio", "128", "Turkish (Diyanet Vakfı)")
            "fa" -> TranslationAudioEdition("fa.hedayatfarfooladvand", "40", "Persian (Fooladvand)")
            "ru" -> TranslationAudioEdition("ru.kuliev-audio", "128", "Russian (Elmir Kuliev)")
            "zh" -> TranslationAudioEdition("zh.chinese", "128", "Chinese")
            "kk" -> TranslationAudioEdition("kk.khalifahaltai-audio", "128", "Kazakh (Khalifah Altai)")
            "uz" -> TranslationAudioEdition("uz.sodik-audio", "128", "Uzbek (M. Sodik)")
            "en" -> TranslationAudioEdition("en.walk", "192", "English (Ibrahim Walk)")
            else -> TranslationAudioEdition("en.walk", "192", "English fallback (no audio for ${detectedLang.uppercase()})")
        }
    }
}
