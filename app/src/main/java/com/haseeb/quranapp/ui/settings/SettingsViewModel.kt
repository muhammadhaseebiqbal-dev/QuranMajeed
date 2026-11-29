package com.haseeb.quranapp.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haseeb.quranapp.data.download.SurahDownloadManager
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.data.remote.dto.QuranEncTranslationMeta
import com.haseeb.quranapp.domain.repository.QuranRepository
import com.haseeb.quranapp.util.AppUpdateInfo
import com.haseeb.quranapp.util.AppUpdateManager
import com.haseeb.quranapp.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SelectionOption(val id: Int, val name: String)

data class TafsirOptionItem(
    val id: Int? = null,
    val quranEncKey: String? = null,
    val title: String,
    val language: String,
    val direction: String = "ltr",
    val isBundledOffline: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPrefs: UserPreferences,
    private val repository: QuranRepository,
    private val downloadManager: SurahDownloadManager,
    val appUpdateManager: AppUpdateManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _selectedReciterId = MutableStateFlow(userPrefs.reciterId)
    val selectedReciterId: StateFlow<Int> = _selectedReciterId.asStateFlow()

    private val _selectedTranslationId = MutableStateFlow(userPrefs.translationId.takeIf { it != 131 } ?: 54)
    val selectedTranslationId: StateFlow<Int> = _selectedTranslationId.asStateFlow()

    private val _selectedTafsirId = MutableStateFlow(userPrefs.tafsirId)
    val selectedTafsirId: StateFlow<Int> = _selectedTafsirId.asStateFlow()

    private val _activeQuranEncTafsirKey = MutableStateFlow(userPrefs.quranEncTafsirKey)
    val activeQuranEncTafsirKey: StateFlow<String?> = _activeQuranEncTafsirKey.asStateFlow()

    private val _activeQuranEncTafsirTitle = MutableStateFlow(userPrefs.quranEncTafsirTitle)
    val activeQuranEncTafsirTitle: StateFlow<String?> = _activeQuranEncTafsirTitle.asStateFlow()

    private val _activeQuranEncKey = MutableStateFlow(userPrefs.quranEncTranslationKey)
    val activeQuranEncKey: StateFlow<String?> = _activeQuranEncKey.asStateFlow()

    private val _activeQuranEncTitle = MutableStateFlow(userPrefs.quranEncTranslationTitle)
    val activeQuranEncTitle: StateFlow<String?> = _activeQuranEncTitle.asStateFlow()

    private val _quranEncList = MutableStateFlow<List<QuranEncTranslationMeta>>(emptyList())
    val quranEncList: StateFlow<List<QuranEncTranslationMeta>> = _quranEncList.asStateFlow()

    private val _allTafsirs = MutableStateFlow<List<TafsirOptionItem>>(defaultTafsirCatalog())
    val allTafsirs: StateFlow<List<TafsirOptionItem>> = _allTafsirs.asStateFlow()

    private val _isLoadingTafsirs = MutableStateFlow(false)
    val isLoadingTafsirs: StateFlow<Boolean> = _isLoadingTafsirs.asStateFlow()

    private val _downloadedQuranEncCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val downloadedQuranEncCounts: StateFlow<Map<String, Int>> = _downloadedQuranEncCounts.asStateFlow()

    private val _isLoadingQuranEnc = MutableStateFlow(false)
    val isLoadingQuranEnc: StateFlow<Boolean> = _isLoadingQuranEnc.asStateFlow()

    private val _quranEncProgress = MutableStateFlow<String?>(null)
    val quranEncProgress: StateFlow<String?> = _quranEncProgress.asStateFlow()

    val reciterOptions = listOf(
        SelectionOption(10, "Saud ash-Shuraym (Arabic) (Default)"),
        SelectionOption(7, "Mishari Rashid Al-Afasy (Arabic)"),
        SelectionOption(2, "AbdulBaset AbdulSamad (Arabic)"),
        SelectionOption(3, "Abdur-Rahman as-Sudais (Arabic)"),
        SelectionOption(4, "Abu Bakr al-Shatri (Arabic)")
    )

    val translationOptions = listOf(
        SelectionOption(54, "Urdu (Jalandhry) (Default)"),
        SelectionOption(97, "Urdu (Tahir ul Qadri)"),
        SelectionOption(20, "English (Saheeh International)"),
        SelectionOption(85, "English (Pickthall)")
    )

    val tafsirOptions = listOf(
        SelectionOption(160, "Urdu (Tafsir Ibn Kathir) (Default)"),
        SelectionOption(159, "Urdu (Bayan ul Quran)"),
        SelectionOption(169, "English (Tafsir Ibn Kathir)"),
        SelectionOption(16, "Arabic (Tafsir Muyassar)")
    )

    private fun defaultTafsirCatalog(): List<TafsirOptionItem> = listOf(
        TafsirOptionItem(160, null, "Tafsir Ibn Kathir", "Urdu", "rtl", isBundledOffline = true),
        TafsirOptionItem(159, null, "Bayan ul Quran", "Urdu", "rtl", isBundledOffline = true),
        TafsirOptionItem(157, null, "Fi Zilal al-Quran", "Urdu", "rtl"),
        TafsirOptionItem(818, null, "Tazkir ul Quran", "Urdu", "rtl"),
        TafsirOptionItem(null, "urdu_saadi", "Tafsir As-Sa'di (QuranEnc)", "Urdu", "rtl"),
        TafsirOptionItem(169, null, "Tafsir Ibn Kathir (Abridged)", "English", "ltr", isBundledOffline = true),
        TafsirOptionItem(168, null, "Ma'arif al-Qur'an", "English", "ltr"),
        TafsirOptionItem(817, null, "Tazkirul Quran", "English", "ltr"),
        TafsirOptionItem(16, null, "Tafsir Muyassar", "Arabic", "rtl", isBundledOffline = true),
        TafsirOptionItem(14, null, "Tafsir Ibn Kathir", "Arabic", "rtl"),
        TafsirOptionItem(15, null, "Tafsir al-Tabari", "Arabic", "rtl"),
        TafsirOptionItem(90, null, "Tafsir al-Qurtubi", "Arabic", "rtl"),
        TafsirOptionItem(91, null, "Tafsir al-Sa'di", "Arabic", "rtl"),
        TafsirOptionItem(93, null, "Al-Tafsir al-Wasit", "Arabic", "rtl"),
        TafsirOptionItem(94, null, "Tafsir al-Baghawi", "Arabic", "rtl"),
        TafsirOptionItem(null, "turkish_saadi", "Tafsir As-Sa'di (QuranEnc)", "Turkish", "ltr"),
        TafsirOptionItem(null, "persian_saadi", "Tafsir As-Sa'di (QuranEnc)", "Persian", "rtl"),
        TafsirOptionItem(null, "indonesian_saadi", "Tafsir As-Sa'di (QuranEnc)", "Indonesian", "ltr"),
        TafsirOptionItem(164, null, "Tafseer Ibn Kathir", "Bengali", "ltr"),
        TafsirOptionItem(165, null, "Tafsir Ahsanul Bayaan", "Bengali", "ltr"),
        TafsirOptionItem(166, null, "Tafsir Abu Bakr Zakaria", "Bengali", "ltr"),
        TafsirOptionItem(381, null, "Tafsir Fathul Majid", "Bengali", "ltr"),
        TafsirOptionItem(170, null, "Tafsir Al-Sa'di", "Russian", "ltr"),
        TafsirOptionItem(804, null, "Rebar Kurdish Tafsir", "Kurdish", "rtl"),
        TafsirOptionItem(null, "swahili_saadi", "Tafsir As-Sa'di (QuranEnc)", "Swahili", "ltr"),
        TafsirOptionItem(null, "chinese_saadi", "Tafsir As-Sa'di (QuranEnc)", "Chinese", "ltr")
    )

    init {
        viewModelScope.launch {
            repository.getQuranEncDownloadCounts().collectLatest { counts ->
                _downloadedQuranEncCounts.value = counts.associate { it.translationKey to it.surahCount }
            }
        }
    }

    fun updateReciter(id: Int) {
        userPrefs.reciterId = id
        _selectedReciterId.value = id
        downloadManager.refreshDownloadStates()
    }

    fun updateTranslation(id: Int) {
        userPrefs.quranEncTranslationKey = null
        userPrefs.quranEncTranslationTitle = null
        userPrefs.quranEncTranslationLang = null
        _activeQuranEncKey.value = null
        _activeQuranEncTitle.value = null

        userPrefs.translationId = id
        _selectedTranslationId.value = id

        viewModelScope.launch {
            repository.syncQuranData()
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    fun updateTafsir(id: Int) {
        userPrefs.quranEncTafsirKey = null
        userPrefs.quranEncTafsirTitle = null
        _activeQuranEncTafsirKey.value = null
        _activeQuranEncTafsirTitle.value = null
        userPrefs.tafsirId = id
        _selectedTafsirId.value = id
    }

    fun loadAllTafsirs() {
        viewModelScope.launch {
            _isLoadingTafsirs.value = true
            val combined = mutableListOf<TafsirOptionItem>()
            val bundledIds = setOf(16, 159, 160, 169)

            repository.getAvailableQuranComTafsirs().onSuccess { list ->
                list.forEach { dto ->
                    val lang = dto.language_name.replaceFirstChar { it.uppercase() }
                    val rtl = dto.language_name.lowercase() in listOf("arabic", "urdu", "kurdish", "persian")
                    combined.add(
                        TafsirOptionItem(
                            id = dto.id,
                            title = dto.translated_name?.name?.takeIf { it.isNotBlank() } ?: dto.name,
                            language = lang,
                            direction = if (rtl) "rtl" else "ltr",
                            isBundledOffline = dto.id in bundledIds
                        )
                    )
                }
            }

            repository.getAvailableQuranEncTafsirs().onSuccess { list ->
                list.forEach { dto ->
                    val langLabel = when (dto.language_iso_code.lowercase()) {
                        "ar" -> "Arabic"
                        "ur" -> "Urdu"
                        "tr" -> "Turkish"
                        "fa" -> "Persian"
                        "id" -> "Indonesian"
                        "ru" -> "Russian"
                        "sw" -> "Swahili"
                        "zh" -> "Chinese"
                        else -> dto.language_iso_code.uppercase()
                    }
                    combined.add(
                        TafsirOptionItem(
                            quranEncKey = dto.key,
                            title = "As-Sa'di (${dto.title})",
                            language = "$langLabel • QuranEnc",
                            direction = dto.direction,
                            isBundledOffline = false
                        )
                    )
                }
            }

            if (combined.isNotEmpty()) {
                _allTafsirs.value = combined.sortedBy { it.language }
            }
            _isLoadingTafsirs.value = false
        }
    }

    fun selectTafsirItem(item: TafsirOptionItem) {
        if (item.quranEncKey != null) {
            userPrefs.quranEncTafsirKey = item.quranEncKey
            userPrefs.quranEncTafsirTitle = "${item.language}: ${item.title}"
            userPrefs.quranEncTafsirDirection = item.direction
            _activeQuranEncTafsirKey.value = item.quranEncKey
            _activeQuranEncTafsirTitle.value = "${item.language}: ${item.title}"
        } else if (item.id != null) {
            updateTafsir(item.id)
        }
    }

    fun loadQuranEncTranslations() {
        viewModelScope.launch {
            _isLoadingQuranEnc.value = true
            repository.getAvailableQuranEncTranslations("en").onSuccess { list ->
                _quranEncList.value = list
            }
            _isLoadingQuranEnc.value = false
        }
    }

    fun selectAndDownloadQuranEnc(meta: QuranEncTranslationMeta) {
        viewModelScope.launch {
            userPrefs.quranEncTranslationKey = meta.key
            userPrefs.quranEncTranslationTitle = meta.title
            userPrefs.quranEncTranslationLang = meta.language_iso_code
            _activeQuranEncKey.value = meta.key
            _activeQuranEncTitle.value = meta.title
            _quranEncProgress.value = "Syncing ${meta.title}..."
            val cached = repository.getQuranEncCachedSurahCount(meta.key)
            if (cached < 114) {
                repository.downloadQuranEncFull(meta.key) { done, total ->
                    _quranEncProgress.value = "Downloading ${meta.title}: $done/$total Surahs"
                }
            }
            _quranEncProgress.value = null
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    fun clearQuranEnc() {
        userPrefs.quranEncTranslationKey = null
        userPrefs.quranEncTranslationTitle = null
        userPrefs.quranEncTranslationLang = null
        _activeQuranEncKey.value = null
        _activeQuranEncTitle.value = null
        viewModelScope.launch {
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    fun checkForAppUpdates() {
        viewModelScope.launch {
            appUpdateManager.checkForUpdates(force = true)
        }
    }

    fun startAppUpdate(info: AppUpdateInfo) {
        viewModelScope.launch {
            appUpdateManager.downloadAndInstallUpdate(info)
        }
    }
}
