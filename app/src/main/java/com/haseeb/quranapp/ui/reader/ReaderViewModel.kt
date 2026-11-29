package com.haseeb.quranapp.ui.reader

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haseeb.quranapp.data.local.entity.AyahEntity
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.domain.repository.QuranRepository
import com.haseeb.quranapp.util.SurahCatalog
import com.haseeb.quranapp.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val repository: QuranRepository,
    savedStateHandle: SavedStateHandle,
    private val userPrefs: UserPreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _ayahs = MutableStateFlow<List<AyahEntity>>(emptyList())
    val ayahs: StateFlow<List<AyahEntity>> = _ayahs.asStateFlow()

    private val _screenTitle = MutableStateFlow("Reader")
    val screenTitle: StateFlow<String> = _screenTitle.asStateFlow()

    private val _quranEncTranslations = MutableStateFlow<Map<Int, String>>(emptyMap())
    val quranEncTranslations: StateFlow<Map<Int, String>> = _quranEncTranslations.asStateFlow()

    private val _quranEncAttribution = MutableStateFlow<String?>(userPrefs.quranEncTranslationTitle)
    val quranEncAttribution: StateFlow<String?> = _quranEncAttribution.asStateFlow()

    private val _arabicFontSize = MutableStateFlow(userPrefs.arabicFontSize)
    val arabicFontSize: StateFlow<Float> = _arabicFontSize.asStateFlow()

    private val _translationFontSize = MutableStateFlow(userPrefs.translationFontSize)
    val translationFontSize: StateFlow<Float> = _translationFontSize.asStateFlow()

    private val _showTranslation = MutableStateFlow(userPrefs.showTranslation)
    val showTranslation: StateFlow<Boolean> = _showTranslation.asStateFlow()

    private var currentSurahId: Int? = null
    private var currentJuzId: Int? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "translation_id") {
            viewModelScope.launch {
                repository.syncQuranData()
            }
        } else if (key == "quranenc_translation_key" || key == "quranenc_translation_title") {
            _quranEncAttribution.value = userPrefs.quranEncTranslationTitle
            loadActiveQuranEncIfNeeded()
        }
    }

    init {
        userPrefs.registerListener(prefListener)

        val surahId = savedStateHandle.get<Int>("surahId")
        if (surahId != null && surahId != -1) {
            currentSurahId = surahId
            val name = SurahCatalog.allSurahs.find { it.id == surahId }?.nameSimple ?: "Surah $surahId"
            _screenTitle.value = name
            fetchVerses(surahId)
            loadActiveQuranEncIfNeeded()
        } else {
            val juzId = savedStateHandle.get<Int>("juzId")
            if (juzId != null && juzId != -1) {
                currentJuzId = juzId
                _screenTitle.value = "Juz $juzId"
                fetchVersesByJuz(juzId)
            }
        }
    }

    private fun loadActiveQuranEncIfNeeded() {
        val key = userPrefs.quranEncTranslationKey
        val surahId = currentSurahId
        if (key.isNullOrBlank() || surahId == null) {
            _quranEncTranslations.value = emptyMap()
            return
        }
        viewModelScope.launch {
            repository.getQuranEncBySurah(key, surahId).collectLatest { cached ->
                if (cached.isEmpty()) {
                    repository.downloadQuranEncSurah(key, surahId)
                } else {
                    _quranEncTranslations.value = cached.associate { it.ayahNumber to it.text }
                }
            }
        }
    }

    private fun fetchVerses(surahId: Int) {
        viewModelScope.launch {
            repository.getAyahsBySurah(surahId).collectLatest { list ->
                _ayahs.value = list
            }
        }
    }

    private fun fetchVersesByJuz(juzId: Int) {
        viewModelScope.launch {
            repository.getAyahsByJuz(juzId).collectLatest { list ->
                _ayahs.value = list
            }
        }
    }

    private val _tafsirState = MutableStateFlow<String?>(null)
    val tafsirState: StateFlow<String?> = _tafsirState.asStateFlow()

    fun fetchTafsir(surahId: Int, ayahNum: Int) {
        viewModelScope.launch {
            _tafsirState.value = "Loading Tafsir..."
            val verseKey = "$surahId:$ayahNum"
            repository.getTafsir(verseKey).fold(
                onSuccess = { _tafsirState.value = it },
                onFailure = { _tafsirState.value = "Failed to load Tafsir: ${it.message}" }
            )
        }
    }

    fun clearTafsir() {
        _tafsirState.value = null
    }

    val currentTafsirId: Int
        get() = userPrefs.tafsirId

    val activeQuranEncTafsirTitle: String?
        get() = userPrefs.quranEncTafsirTitle

    val isCurrentTafsirRtl: Boolean
        get() = if (!userPrefs.quranEncTafsirKey.isNullOrBlank()) {
            userPrefs.quranEncTafsirDirection == "rtl"
        } else {
            userPrefs.tafsirId in listOf(14, 15, 16, 90, 91, 93, 94, 157, 159, 160, 804, 818)
        }

    private val _bookmarkedSurahId = MutableStateFlow(userPrefs.bookmarkedSurahId)
    val bookmarkedSurahId: StateFlow<Int> = _bookmarkedSurahId.asStateFlow()

    private val _bookmarkedAyahNum = MutableStateFlow(userPrefs.bookmarkedAyahNum)
    val bookmarkedAyahNum: StateFlow<Int> = _bookmarkedAyahNum.asStateFlow()

    fun toggleBookmark(surahId: Int, ayahNum: Int) {
        val surahName = SurahCatalog.allSurahs.find { it.id == surahId }?.nameSimple ?: "Surah $surahId"
        if (_bookmarkedSurahId.value == surahId && _bookmarkedAyahNum.value == ayahNum) {
            userPrefs.bookmarkedSurahId = -1
            userPrefs.bookmarkedAyahNum = -1
            _bookmarkedSurahId.value = -1
            _bookmarkedAyahNum.value = -1
        } else {
            userPrefs.bookmarkedSurahId = surahId
            userPrefs.bookmarkedAyahNum = ayahNum
            _bookmarkedSurahId.value = surahId
            _bookmarkedAyahNum.value = ayahNum
        }
        viewModelScope.launch {
            repository.toggleBookmark(surahId, ayahNum, surahName)
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    fun updateArabicFontSize(size: Float) {
        val clamped = size.coerceIn(20f, 44f)
        userPrefs.arabicFontSize = clamped
        _arabicFontSize.value = clamped
    }

    fun updateTranslationFontSize(size: Float) {
        val clamped = size.coerceIn(12f, 26f)
        userPrefs.translationFontSize = clamped
        _translationFontSize.value = clamped
    }

    fun toggleShowTranslation() {
        val next = !_showTranslation.value
        userPrefs.showTranslation = next
        _showTranslation.value = next
    }

    override fun onCleared() {
        super.onCleared()
        userPrefs.unregisterListener(prefListener)
    }
}
