package com.haseeb.quranapp.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

class DailyHadithGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val hadith = WidgetDataHelper.getDailyHadith(context)
        provideContent {
            GlanceTheme {
                DailyHadithContent(context, hadith)
            }
        }
    }

    @Composable
    private fun DailyHadithContent(context: Context, hadith: DailyHadithData) {
        val intent = WidgetDataHelper.createLaunchIntent(context, "hadith")
        val tertiaryBg = GlanceTheme.colors.tertiaryContainer.getColor(context).toArgb()
        val onTertiary = GlanceTheme.colors.onTertiaryContainer.getColor(context).toArgb()
        val badgeBitmap = WidgetArtRenderer.renderIslamicStarBadge(context, 28f, tertiaryBg, onTertiary, "ﷺ")

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(32.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity(intent))
                .padding(16.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(badgeBitmap),
                    contentDescription = "Hadith",
                    modifier = GlanceModifier.size(26.dp)
                )
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(99.dp)
                        .background(GlanceTheme.colors.tertiaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Daily Hadith",
                        style = TextStyle(
                            color = GlanceTheme.colors.onTertiaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    text = "Sharh →",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(GlanceModifier.height(8.dp))

            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(20.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .padding(12.dp)
            ) {
                Text(
                    text = "\"${hadith.textEn}\"",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 3
                )
                if (hadith.textUr.isNotBlank()) {
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = "\"${hadith.textUr}\"",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp
                        ),
                        maxLines = 2
                    )
                }
            }

            Spacer(GlanceModifier.height(8.dp))

            Text(
                text = hadith.source,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

class DailyHadithGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyHadithGlanceWidget()
}
