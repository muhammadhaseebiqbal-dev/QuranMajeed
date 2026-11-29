package com.haseeb.quranapp.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.Prayer
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.Qibla
import com.batoulapps.adhan2.data.DateComponents
import com.batoulapps.adhan2.model.Rounding
import com.haseeb.quranapp.data.local.prefs.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.Instant
import java.text.SimpleDateFormat
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

data class CityPreset(val name: String, val lat: Double, val lng: Double)

data class PrayerSchedule(
    val cityName: String,
    val hijriDate: String,
    val hijriDay: String,
    val gregorianDate: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val nextPrayerName: String,
    val nextPrayerTime: String,
    val countdownText: String,
    val followingPrayerName: String,
    val followingPrayerTime: String,
    val progressFraction: Float,
    val qiblaDegrees: Double,
    val latitude: Double,
    val longitude: Double
)

object PrayerTimesHelper {

    val presetCities = listOf(
        CityPreset("Lahore", 31.5204, 74.3587),
        CityPreset("Karachi", 24.8607, 67.0011),
        CityPreset("Islamabad", 33.6844, 73.0479),
        CityPreset("Rawalpindi", 33.5651, 73.0169),
        CityPreset("Faisalabad", 31.4504, 73.1350),
        CityPreset("Multan", 30.1575, 71.5249),
        CityPreset("Peshawar", 34.0151, 71.5249),
        CityPreset("Makkah", 21.4225, 39.8262),
        CityPreset("Madinah", 24.5247, 39.5692),
        CityPreset("Riyadh", 24.7136, 46.6753),
        CityPreset("Dubai", 25.2048, 55.2708),
        CityPreset("Istanbul", 41.0082, 28.9784),
        CityPreset("Cairo", 30.0444, 31.2357),
        CityPreset("London", 51.5072, -0.1276),
        CityPreset("New York", 40.7128, -74.0060),
        CityPreset("Toronto", 43.6532, -79.3832),
        CityPreset("Jakarta", -6.2088, 106.8456),
        CityPreset("Kuala Lumpur", 3.1390, 101.6869)
    )

    private val hijriMonths = arrayOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
        "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhul Qi'dah", "Dhul Hijjah"
    )

    fun getHijriDateParts(dayOffset: Int = 0): Pair<String, String> {
        val hijri = HijrahDate.now().plus(dayOffset.toLong(), ChronoUnit.DAYS)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val monthIdx = (hijri.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
        val year = hijri.get(ChronoField.YEAR)
        return "$day ${hijriMonths[monthIdx]} $year AH" to day.toString()
    }

    fun calculateSchedule(
        lat: Double,
        lng: Double,
        cityName: String,
        methodKey: String,
        madhabKey: String,
        minuteOffset: Int = 0,
        hijriOffset: Int = 0
    ): PrayerSchedule {
        val nowMillis = System.currentTimeMillis()
        val tz = TimeZone.getDefault()
        val cal = Calendar.getInstance(tz)
        val dateComponents = DateComponents(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )

        val method = when (methodKey) {
            "MUSLIM_WORLD_LEAGUE" -> CalculationMethod.MUSLIM_WORLD_LEAGUE
            "UMM_AL_QURA" -> CalculationMethod.UMM_AL_QURA
            "NORTH_AMERICA" -> CalculationMethod.NORTH_AMERICA
            "EGYPTIAN" -> CalculationMethod.EGYPTIAN
            else -> CalculationMethod.KARACHI
        }

        val madhab = if (madhabKey == "SHAFI") Madhab.SHAFI else Madhab.HANAFI
        val coords = Coordinates(lat, lng)
        val adjustments = PrayerAdjustments(
            fajr = minuteOffset,
            sunrise = minuteOffset,
            dhuhr = minuteOffset,
            asr = minuteOffset,
            maghrib = minuteOffset,
            isha = minuteOffset
        )
        val highLatRule = if (kotlin.math.abs(lat) > 48.5) {
            HighLatitudeRule.SEVENTH_OF_THE_NIGHT
        } else {
            HighLatitudeRule.MIDDLE_OF_THE_NIGHT
        }
        val params = method.parameters.copy(
            madhab = madhab,
            highLatitudeRule = highLatRule,
            prayerAdjustments = adjustments,
            rounding = Rounding.NEAREST
        )
        val times = PrayerTimes(coords, dateComponents, params)

        val fmt12 = SimpleDateFormat("h:mm a", Locale.getDefault()).apply { timeZone = tz }
        val fmtCompact = SimpleDateFormat("h:mm", Locale.getDefault()).apply { timeZone = tz }
        val gregFmt = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).apply { timeZone = tz }

        fun Instant.toMillis(): Long = this.toEpochMilliseconds()
        fun Instant.format12(): String = fmt12.format(Date(this.toMillis()))
        fun Instant.formatCompact(): String = fmtCompact.format(Date(this.toMillis()))

        val nowInstant = Instant.fromEpochMilliseconds(nowMillis)
        val nextPrayer = times.nextPrayer(nowInstant)

        val (nextName, nextInstant, prevInstant, followingPair) = when (nextPrayer) {
            Prayer.FAJR -> Quad("Fajr", times.fajr, times.isha.toMillis() - 86_400_000L, "Dhuhr" to times.dhuhr.formatCompact())
            Prayer.SUNRISE -> Quad("Shuruq", times.sunrise, times.fajr.toMillis(), "Dhuhr" to times.dhuhr.formatCompact())
            Prayer.DHUHR -> Quad("Dhuhr", times.dhuhr, times.sunrise.toMillis(), "Asr" to times.asr.formatCompact())
            Prayer.ASR -> Quad("Asr", times.asr, times.dhuhr.toMillis(), "Maghrib" to times.maghrib.formatCompact())
            Prayer.MAGHRIB -> Quad("Maghrib", times.maghrib, times.asr.toMillis(), "Isha" to times.isha.formatCompact())
            Prayer.ISHA -> Quad("Isha", times.isha, times.maghrib.toMillis(), "Fajr" to times.fajr.formatCompact())
            Prayer.NONE -> {
                val tomorrowCal = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_MONTH, 1) }
                val tomorrowComp = DateComponents(
                    tomorrowCal.get(Calendar.YEAR),
                    tomorrowCal.get(Calendar.MONTH) + 1,
                    tomorrowCal.get(Calendar.DAY_OF_MONTH)
                )
                val tomorrowTimes = PrayerTimes(coords, tomorrowComp, params)
                Quad("Fajr", tomorrowTimes.fajr, times.isha.toMillis(), "Dhuhr" to tomorrowTimes.dhuhr.formatCompact())
            }
        }

        val diffMillis = (nextInstant.toMillis() - nowMillis).coerceAtLeast(0L)
        val totalSpan = (nextInstant.toMillis() - prevInstant).coerceAtLeast(1L)
        val progress = (1f - (diffMillis.toFloat() / totalSpan.toFloat())).coerceIn(0f, 1f)

        val totalMinutes = (diffMillis + 30_000L) / 60_000L
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        val countdown = if (hours > 0) "in ${hours}h ${mins}m" else "in ${mins}m"

        val (hijriFull, hijriDay) = getHijriDateParts(hijriOffset)
        val qibla = Qibla(coords).direction

        return PrayerSchedule(
            cityName = cityName,
            hijriDate = hijriFull,
            hijriDay = hijriDay,
            gregorianDate = gregFmt.format(Date(nowMillis)),
            fajr = times.fajr.formatCompact(),
            sunrise = times.sunrise.formatCompact(),
            dhuhr = times.dhuhr.formatCompact(),
            asr = times.asr.formatCompact(),
            maghrib = times.maghrib.formatCompact(),
            isha = times.isha.formatCompact(),
            nextPrayerName = nextName,
            nextPrayerTime = nextInstant.format12(),
            countdownText = countdown,
            followingPrayerName = followingPair.first,
            followingPrayerTime = followingPair.second,
            progressFraction = progress,
            qiblaDegrees = qibla,
            latitude = lat,
            longitude = lng
        )
    }

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchFreshGpsAndSave(context: Context, userPrefs: UserPreferences): String? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        suspend fun requestFromProvider(provider: String): Location? {
            if (!lm.isProviderEnabled(provider)) return null
            return withTimeoutOrNull(8000L) {
                suspendCancellableCoroutine { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    try {
                        LocationManagerCompat.getCurrentLocation(
                            lm,
                            provider,
                            signal,
                            ContextCompat.getMainExecutor(context)
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }

        val location = requestFromProvider(LocationManager.GPS_PROVIDER)
            ?: requestFromProvider(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            ?: return null

        userPrefs.prayerLatitude = location.latitude
        userPrefs.prayerLongitude = location.longitude

        val city = withContext(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                val addresses = Geocoder(context, Locale.getDefault())
                    .getFromLocation(location.latitude, location.longitude, 1)
                addresses?.firstOrNull()?.locality
                    ?: addresses?.firstOrNull()?.subAdminArea
                    ?: addresses?.firstOrNull()?.adminArea
                    ?: String.format(Locale.US, "%.2f, %.2f", location.latitude, location.longitude)
            } catch (_: Exception) {
                String.format(Locale.US, "%.2f, %.2f", location.latitude, location.longitude)
            }
        }
        userPrefs.prayerCityName = city
        return city
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
