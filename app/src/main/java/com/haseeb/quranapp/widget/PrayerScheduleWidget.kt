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

class PrayerScheduleWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(140.dp, 120.dp)
        private val WIDE_SIZE = DpSize(250.dp, 120.dp)
    }

    override val sizeMode = SizeMode.Responsive(setOf(COMPACT_SIZE, WIDE_SIZE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val schedule = WidgetDataHelper.getPrayerSchedule(context)
        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                if (size.width < 220.dp) {
                    CompactPrayerContent(context, schedule)
                } else {
                    WidePrayerScheduleContent(context, schedule)
                }
            }
        }
    }

    @Composable
    private fun CompactPrayerContent(context: Context, schedule: PrayerSchedule) {
        val intent = WidgetDataHelper.createLaunchIntent(context, "prayer")
        val primaryColor = GlanceTheme.colors.primary.getColor(context).toArgb()
        val containerColor = GlanceTheme.colors.primaryContainer.getColor(context).toArgb()
        val onContainerColor = GlanceTheme.colors.onPrimaryContainer.getColor(context).toArgb()
        val trackColor = GlanceTheme.colors.onSurfaceVariant.getColor(context).toArgb()

        val starBitmap = WidgetArtRenderer.renderIslamicStarBadge(context, 34f, containerColor, onContainerColor, schedule.hijriDay)
        val waveBitmap = WidgetArtRenderer.renderWavyProgressBar(context, 150f, 14f, schedule.progressFraction, primaryColor, trackColor)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(30.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity(intent))
                .padding(14.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(starBitmap),
                    contentDescription = "Hijri Day",
                    modifier = GlanceModifier.size(32.dp)
                )
                Spacer(GlanceModifier.width(8.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = schedule.nextPrayerName.uppercase(),
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = schedule.cityName,
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                        maxLines = 1
                    )
                }
            }

            Spacer(GlanceModifier.height(6.dp))

            Text(
                text = schedule.nextPrayerTime,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            Spacer(GlanceModifier.height(6.dp))

            Image(
                provider = ImageProvider(waveBitmap),
                contentDescription = "Prayer progress",
                modifier = GlanceModifier.fillMaxWidth().height(14.dp)
            )

            Spacer(GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(99.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = schedule.countdownText,
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    text = "${schedule.followingPrayerName} ${schedule.followingPrayerTime}",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                    maxLines = 1
                )
            }
        }
    }

    @Composable
    private fun WidePrayerScheduleContent(context: Context, schedule: PrayerSchedule) {
        val intent = WidgetDataHelper.createLaunchIntent(context, "prayer")
        val primaryColor = GlanceTheme.colors.primary.getColor(context).toArgb()
        val containerColor = GlanceTheme.colors.primaryContainer.getColor(context).toArgb()
        val onContainerColor = GlanceTheme.colors.onPrimaryContainer.getColor(context).toArgb()
        val trackColor = GlanceTheme.colors.onSurfaceVariant.getColor(context).toArgb()

        val starBitmap = WidgetArtRenderer.renderIslamicStarBadge(context, 36f, containerColor, onContainerColor, schedule.hijriDay)
        val waveBitmap = WidgetArtRenderer.renderWavyProgressBar(context, 280f, 12f, schedule.progressFraction, primaryColor, trackColor)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(32.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity(intent))
                .padding(14.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(starBitmap),
                    contentDescription = "Hijri",
                    modifier = GlanceModifier.size(34.dp)
                )
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = schedule.hijriDate,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "${schedule.gregorianDate} • ${schedule.cityName}",
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                        maxLines = 1
                    )
                }
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(99.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${schedule.nextPrayerName} ${schedule.countdownText}",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(GlanceModifier.height(6.dp))

            Image(
                provider = ImageProvider(waveBitmap),
                contentDescription = "Day progress",
                modifier = GlanceModifier.fillMaxWidth().height(12.dp)
            )

            Spacer(GlanceModifier.height(8.dp))

            val items = listOf(
                "Fajr" to schedule.fajr,
                "Shuruq" to schedule.sunrise,
                "Dhuhr" to schedule.dhuhr,
                "Asr" to schedule.asr,
                "Maghrib" to schedule.maghrib,
                "Isha" to schedule.isha
            )
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                items.forEach { (name, time) ->
                    val isActive = name == schedule.nextPrayerName
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .padding(horizontal = 2.dp)
                            .cornerRadius(16.dp)
                            .background(
                                if (isActive) GlanceTheme.colors.primary
                                else GlanceTheme.colors.surfaceVariant
                            )
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                    ) {
                        Text(
                            text = name,
                            style = TextStyle(
                                color = if (isActive) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.height(2.dp))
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
        }
    }
}

class PrayerScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerScheduleWidget()
}
