package com.haseeb.quranapp.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haseeb.quranapp.data.download.SurahDownloadManager
import com.haseeb.quranapp.data.local.entity.AyahEntity
import com.haseeb.quranapp.data.local.entity.BookmarkEntity
import com.haseeb.quranapp.data.local.entity.SurahEntity
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.domain.repository.QuranRepository
import com.haseeb.quranapp.util.AppUpdateInfo
import com.haseeb.quranapp.util.AppUpdateManager
import com.haseeb.quranapp.util.PrayerSchedule
import com.haseeb.quranapp.util.PrayerTimesHelper
import com.haseeb.quranapp.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: QuranRepository,
    private val userPrefs: UserPreferences,
    val downloadManager: SurahDownloadManager,
    val appUpdateManager: AppUpdateManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _surahs = MutableStateFlow<List<SurahEntity>>(emptyList())
    val surahs: StateFlow<List<SurahEntity>> = _surahs.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<BookmarkEntity>>(emptyList())
    val bookmarks: StateFlow<List<BookmarkEntity>> = _bookmarks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _bookmarkedSurahId = MutableStateFlow(userPrefs.bookmarkedSurahId)
    val bookmarkedSurahId: StateFlow<Int> = _bookmarkedSurahId.asStateFlow()

    private val _bookmarkedAyahNum = MutableStateFlow(userPrefs.bookmarkedAyahNum)
    val bookmarkedAyahNum: StateFlow<Int> = _bookmarkedAyahNum.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<AyahEntity>>(emptyList())
    val searchResults: StateFlow<List<AyahEntity>> = _searchResults.asStateFlow()

    private val _prayerSchedule = MutableStateFlow(computeSchedule())
    val prayerSchedule: StateFlow<PrayerSchedule> = _prayerSchedule.asStateFlow()

    private var searchJob: Job? = null

    fun refreshBookmarks() {
        _bookmarkedSurahId.value = userPrefs.bookmarkedSurahId
        _bookmarkedAyahNum.value = userPrefs.bookmarkedAyahNum
        _prayerSchedule.value = computeSchedule()
        if (PrayerTimesHelper.hasLocationPermission(context)) {
            viewModelScope.launch {
                val city = PrayerTimesHelper.fetchFreshGpsAndSave(context, userPrefs)
                if (city != null) {
                    _prayerSchedule.value = computeSchedule()
                    WidgetUpdater.updateAllWidgets(context)
                }
            }
        }
    }

    private fun computeSchedule(): PrayerSchedule {
        return PrayerTimesHelper.calculateSchedule(
            lat = userPrefs.prayerLatitude,
            lng = userPrefs.prayerLongitude,
            cityName = userPrefs.prayerCityName,
            methodKey = userPrefs.prayerCalculationMethod,
            madhabKey = userPrefs.prayerMadhab,
            minuteOffset = userPrefs.prayerMinuteOffset,
            hijriOffset = userPrefs.hijriDayOffset
        )
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(250)
            _searchResults.value = repository.searchAyahs(query.trim())
        }
    }

    init {
        fetchSurahs()
        fetchBookmarks()
        syncData()
        viewModelScope.launch {
            appUpdateManager.checkForUpdates(force = false)
        }
    }

    fun startAppUpdate(info: AppUpdateInfo) {
        viewModelScope.launch {
            appUpdateManager.downloadAndInstallUpdate(info)
        }
    }

    private fun fetchSurahs() {
        viewModelScope.launch {
            repository.getAllSurahs().collectLatest { list ->
                _surahs.value = list
            }
        }
    }

    private fun fetchBookmarks() {
        viewModelScope.launch {
            repository.getAllBookmarks().collectLatest { list ->
                _bookmarks.value = list
            }
        }
    }

    private fun syncData() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.syncQuranData()
            result.onFailure {
                _error.value = "Failed to sync data: ${it.message}"
            }
            _isLoading.value = false
        }
    }
}
