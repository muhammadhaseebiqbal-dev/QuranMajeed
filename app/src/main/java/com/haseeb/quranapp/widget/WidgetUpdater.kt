package com.haseeb.quranapp.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun updateAllWidgets(context: Context) {
        runCatching { PrayerScheduleWidget().updateAll(context) }
        runCatching { DailyHadithGlanceWidget().updateAll(context) }
        runCatching { DailyAyahWidget().updateAll(context) }
        runCatching { IslamicDashboardWidget().updateAll(context) }
    }
}
