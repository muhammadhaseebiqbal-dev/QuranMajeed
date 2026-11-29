package com.haseeb.quranapp.ui.prayer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import com.haseeb.quranapp.util.CityPreset
import com.haseeb.quranapp.util.PrayerSchedule
import com.haseeb.quranapp.util.PrayerTimesHelper
import com.haseeb.quranapp.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PrayerTimesViewModel @Inject constructor(
    private val userPrefs: UserPreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _schedule = MutableStateFlow(computeCurrentSchedule())
    val schedule: StateFlow<PrayerSchedule> = _schedule.asStateFlow()

    private val _selectedMethod = MutableStateFlow(userPrefs.prayerCalculationMethod)
    val selectedMethod: StateFlow<String> = _selectedMethod.asStateFlow()

    private val _selectedMadhab = MutableStateFlow(userPrefs.prayerMadhab)
    val selectedMadhab: StateFlow<String> = _selectedMadhab.asStateFlow()

    private val _minuteOffset = MutableStateFlow(userPrefs.prayerMinuteOffset)
    val minuteOffset: StateFlow<Int> = _minuteOffset.asStateFlow()

    private val _hijriOffset = MutableStateFlow(userPrefs.hijriDayOffset)
    val hijriOffset: StateFlow<Int> = _hijriOffset.asStateFlow()

    private val _isDetectingGps = MutableStateFlow(false)
    val isDetectingGps: StateFlow<Boolean> = _isDetectingGps.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        if (PrayerTimesHelper.hasLocationPermission(context)) {
            detectLocationGps(silent = true)
        }
    }

    private fun computeCurrentSchedule(): PrayerSchedule {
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

    fun selectCity(city: CityPreset) {
        userPrefs.prayerLatitude = city.lat
        userPrefs.prayerLongitude = city.lng
        userPrefs.prayerCityName = city.name
        _statusMessage.value = "City set to ${city.name}"
        refreshAll()
    }

    fun updateMethod(method: String) {
        userPrefs.prayerCalculationMethod = method
        _selectedMethod.value = method
        refreshAll()
    }

    fun updateMadhab(madhab: String) {
        userPrefs.prayerMadhab = madhab
        _selectedMadhab.value = madhab
        refreshAll()
    }

    fun updateMinuteOffset(offset: Int) {
        val clamped = offset.coerceIn(-10, 10)
        userPrefs.prayerMinuteOffset = clamped
        _minuteOffset.value = clamped
        refreshAll()
    }

    fun updateHijriOffset(offset: Int) {
        val clamped = offset.coerceIn(-2, 2)
        userPrefs.hijriDayOffset = clamped
        _hijriOffset.value = clamped
        refreshAll()
    }

    fun detectLocationGps(silent: Boolean = false) {
        if (_isDetectingGps.value) return
        viewModelScope.launch {
            _isDetectingGps.value = true
            val detectedCity = PrayerTimesHelper.fetchFreshGpsAndSave(context, userPrefs)
            _isDetectingGps.value = false
            if (detectedCity != null) {
                if (!silent) {
                    _statusMessage.value = "GPS updated: $detectedCity"
                }
                refreshAll()
            } else if (!silent) {
                _statusMessage.value = "Could not get GPS fix. Make sure Location is turned on or select a city."
            }
        }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    private fun refreshAll() {
        _schedule.value = computeCurrentSchedule()
        viewModelScope.launch {
            WidgetUpdater.updateAllWidgets(context)
        }
    }
}
