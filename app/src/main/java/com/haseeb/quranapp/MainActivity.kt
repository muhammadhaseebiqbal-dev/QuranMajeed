package com.haseeb.quranapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.haseeb.quranapp.ui.hadith.HadithScreen
import com.haseeb.quranapp.ui.home.MainScreen
import com.haseeb.quranapp.ui.navigation.Screen
import com.haseeb.quranapp.ui.prayer.PrayerTimesScreen
import com.haseeb.quranapp.ui.reader.ReaderScreen
import com.haseeb.quranapp.ui.settings.SettingsScreen
import com.haseeb.quranapp.ui.theme.QuranAppTheme
import com.haseeb.quranapp.worker.DailyHadithWorker
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val modes = windowManager.defaultDisplay.supportedModes
            modes.maxByOrNull { it.refreshRate }?.let { maxMode ->
                val params = window.attributes
                params.preferredDisplayModeId = maxMode.modeId
                window.attributes = params
            }
        }

        val dailyWorkRequest = PeriodicWorkRequestBuilder<DailyHadithWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(2, TimeUnit.HOURS)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "DailyHadithRoutine",
            ExistingPeriodicWorkPolicy.KEEP,
            dailyWorkRequest
        )

        val widgetDest = intent?.getStringExtra("widget_destination")
        val widgetSurahId = intent?.getIntExtra("widget_surah_id", -1) ?: -1
        val widgetAyahNum = intent?.getIntExtra("widget_ayah_num", -1) ?: -1

        setContent {
            QuranAppTheme {
                val navController = rememberNavController()

                LaunchedEffect(widgetDest, widgetSurahId, widgetAyahNum) {
                    when (widgetDest) {
                        "prayer" -> navController.navigate(Screen.PrayerTimes.route)
                        "hadith" -> navController.navigate(Screen.Hadith.route)
                        "reader" -> if (widgetSurahId != -1) {
                            navController.navigate(Screen.Reader.createRoute(widgetSurahId, widgetAyahNum))
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route
                ) {
                    composable(Screen.Home.route) {
                        MainScreen(
                            onSurahClick = { surahId ->
                                navController.navigate(Screen.Reader.createRoute(surahId))
                            },
                            onJuzClick = { juzId ->
                                navController.navigate(Screen.JuzReader.createRoute(juzId))
                            },
                            onResumeClick = { surahId, ayahNum ->
                                navController.navigate(Screen.Reader.createRoute(surahId, ayahNum))
                            },
                            onPrayerTimesClick = {
                                navController.navigate(Screen.PrayerTimes.route)
                            },
                            onHadithClick = {
                                navController.navigate(Screen.Hadith.route)
                            },
                            onSettingsClick = {
                                navController.navigate(Screen.Settings.route)
                            }
                        )
                    }

                    composable(Screen.Settings.route) {
                        SettingsScreen(
                            onBackClick = { navController.popBackStack() },
                            onPrayerSettingsClick = { navController.navigate(Screen.PrayerTimes.route) }
                        )
                    }

                    composable(Screen.PrayerTimes.route) {
                        PrayerTimesScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(Screen.Hadith.route) {
                        HadithScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Screen.Reader.route,
                        arguments = listOf(
                            navArgument("surahId") { type = NavType.IntType },
                            navArgument("scrollToAyah") { type = NavType.IntType; defaultValue = -1 }
                        )
                    ) { backStackEntry ->
                        val scrollToAyah = backStackEntry.arguments?.getInt("scrollToAyah") ?: -1
                        ReaderScreen(
                            onBackClick = { navController.popBackStack() },
                            scrollToAyah = if (scrollToAyah != -1) scrollToAyah else null
                        )
                    }

                    composable(
                        route = Screen.JuzReader.route,
                        arguments = listOf(
                            navArgument("juzId") { type = NavType.IntType },
                            navArgument("scrollToAyah") { type = NavType.IntType; defaultValue = -1 }
                        )
                    ) { backStackEntry ->
                        val scrollToAyah = backStackEntry.arguments?.getInt("scrollToAyah") ?: -1
                        ReaderScreen(
                            onBackClick = { navController.popBackStack() },
                            scrollToAyah = if (scrollToAyah != -1) scrollToAyah else null
                        )
                    }
                }
            }
        }
    }
}
