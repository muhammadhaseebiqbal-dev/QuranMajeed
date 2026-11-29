package com.haseeb.quranapp.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.haseeb.quranapp.util.PrayerSchedule

class IslamicDashboardWidget : GlanceAppWidget() {

    companion object {
        private val DOCK_SIZE = DpSize(250.dp, 60.dp)
        private val FULL_SIZE = DpSize(250.dp, 190.dp)
    }

    override val sizeMode = SizeMode.Responsive(setOf(DOCK_SIZE, FULL_SIZE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val schedule = WidgetDataHelper.getPrayerSchedule(context)
        val (surahId, ayahNum, surahName) = WidgetDataHelper.getResumeBookmark(context)
        val ayah = WidgetDataHelper.getDailyAyah(context)
        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                if (size.height < 130.dp) {
                    CompactResumeDockContent(context, surahId, ayahNum, surahName, schedule)
                } else {
                    FullDashboardContent(context, schedule, surahId, ayahNum, surahName, ayah)
                }
            }
        }
    }

    @Composable
    private fun CompactResumeDockContent(
        context: Context,
        surahId: Int,
        ayahNum: Int,
        surahName: String,
        schedule: PrayerSchedule
    ) {
        val resumeIntent = WidgetDataHelper.createLaunchIntent(context, "reader", surahId, ayahNum)
        val tertiaryBg = GlanceTheme.colors.tertiaryContainer.getColor(context).toArgb()
        val onTertiary = GlanceTheme.colors.onTertiaryContainer.getColor(context).toArgb()
        val starBitmap = WidgetArtRenderer.renderIslamicStarBadge(context, 40f, tertiaryBg, onTertiary, "$surahId")

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(30.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity(resumeIntent))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Image(
                provider = ImageProvider(starBitmap),
                contentDescription = "Surah $surahId",
                modifier = GlanceModifier.size(38.dp)
            )
            Spacer(GlanceModifier.width(12.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "$surahName • Ayah $ayahNum",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "${schedule.nextPrayerName} ${schedule.nextPrayerTime} (${schedule.countdownText})",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                    maxLines = 1
                )
            }
            Box(
                modifier = GlanceModifier
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.primary)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Read ▶",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }

    @Composable
    private fun FullDashboardContent(
        context: Context,
        schedule: PrayerSchedule,
        surahId: Int,
        ayahNum: Int,
        surahName: String,
        ayah: DailyAyahData
    ) {
        val prayerIntent = WidgetDataHelper.createLaunchIntent(context, "prayer")
        val resumeIntent = WidgetDataHelper.createLaunchIntent(context, "reader", surahId, ayahNum)
        val ayahIntent = WidgetDataHelper.createLaunchIntent(context, "reader", ayah.surahId, ayah.ayahNumber)

        val primaryColor = GlanceTheme.colors.primary.getColor(context).toArgb()
        val trackColor = GlanceTheme.colors.onSurfaceVariant.getColor(context).toArgb()
        val onSurfaceColor = GlanceTheme.colors.onSurface.getColor(context).toArgb()

        val waveBitmap = WidgetArtRenderer.renderWavyProgressBar(context, 280f, 10f, schedule.progressFraction, primaryColor, trackColor)
        val arabicBitmap = WidgetArtRenderer.renderArabicCalligraphy(context, ayah.arabicText, 260f, 17f, onSurfaceColor, maxLines = 1)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(32.dp)
                .background(GlanceTheme.colors.surface)
                .padding(14.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .cornerRadius(22.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .clickable(actionStartActivity(prayerIntent))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${schedule.hijriDate} • ${schedule.cityName}",
                        style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontSize = 10.sp),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${schedule.nextPrayerName} ${schedule.nextPrayerTime}",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = schedule.countdownText,
                        style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontSize = 11.sp)
                    )
                }

                Spacer(GlanceModifier.width(8.dp))

                Column(
                    modifier = GlanceModifier
                        .cornerRadius(22.dp)
                        .background(GlanceTheme.colors.tertiaryContainer)
                        .clickable(actionStartActivity(resumeIntent))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.Horizontal.End
                ) {
                    Text(
                        text = "RESUME",
                        style = TextStyle(
                            color = GlanceTheme.colors.onTertiaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "$surahName $ayahNum",
                        style = TextStyle(
                            color = GlanceTheme.colors.onTertiaryContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Read ▶",
                        style = TextStyle(color = GlanceTheme.colors.onTertiaryContainer, fontSize = 11.sp)
                    )
                }
            }

            Spacer(GlanceModifier.height(6.dp))

            Image(
                provider = ImageProvider(waveBitmap),
                contentDescription = "Prayer progress",
                modifier = GlanceModifier.fillMaxWidth().height(10.dp)
            )

            Spacer(GlanceModifier.height(6.dp))

            val prayers = listOf(
                "Fajr" to schedule.fajr,
                "Dhuhr" to schedule.dhuhr,
                "Asr" to schedule.asr,
                "Maghrib" to schedule.maghrib,
                "Isha" to schedule.isha
            )
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                prayers.forEach { (name, time) ->
                    val isActive = name == schedule.nextPrayerName
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .padding(horizontal = 2.dp)
                            .cornerRadius(14.dp)
                            .background(if (isActive) GlanceTheme.colors.primary else GlanceTheme.colors.surfaceVariant)
                            .clickable(actionStartActivity(prayerIntent))
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        Text(
                            text = name,
                            style = TextStyle(
                                color = if (isActive) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = time,
                            style = TextStyle(
                                color = if (isActive) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(GlanceModifier.height(6.dp))

            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .clickable(actionStartActivity(ayahIntent))
                    .padding(10.dp)
            ) {
                Image(
                    provider = ImageProvider(arabicBitmap),
                    contentDescription = ayah.arabicText,
                    modifier = GlanceModifier.fillMaxWidth()
                )
                Spacer(GlanceModifier.height(3.dp))
                Text(
                    text = "${ayah.surahName} ${ayah.surahId}:${ayah.ayahNumber} • ${ayah.translationText}",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                    maxLines = 1
                )
            }
        }
    }
}

class IslamicDashboardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = IslamicDashboardWidget()
}
