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

class DailyAyahWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ayah = WidgetDataHelper.getDailyAyah(context)
        provideContent {
            GlanceTheme {
                DailyAyahContent(context, ayah)
            }
        }
    }

    @Composable
    private fun DailyAyahContent(context: Context, ayah: DailyAyahData) {
        val intent = WidgetDataHelper.createLaunchIntent(context, "reader", ayah.surahId, ayah.ayahNumber)
        val onSurfaceColor = GlanceTheme.colors.onSurface.getColor(context).toArgb()
        val containerColor = GlanceTheme.colors.primaryContainer.getColor(context).toArgb()
        val onContainerColor = GlanceTheme.colors.onPrimaryContainer.getColor(context).toArgb()

        val starBitmap = WidgetArtRenderer.renderIslamicStarBadge(context, 28f, containerColor, onContainerColor, "${ayah.ayahNumber}")
        val arabicBitmap = WidgetArtRenderer.renderArabicCalligraphy(
            context = context,
            text = ayah.arabicText,
            widthDp = 280f,
            textSizeSp = 22f,
            color = onSurfaceColor,
            maxLines = 2
        )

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
                    provider = ImageProvider(starBitmap),
                    contentDescription = "Ayah",
                    modifier = GlanceModifier.size(26.dp)
                )
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(99.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${ayah.surahName} • ${ayah.surahId}:${ayah.ayahNumber}",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    text = "Read →",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(GlanceModifier.height(6.dp))

            Image(
                provider = ImageProvider(arabicBitmap),
                contentDescription = ayah.arabicText,
                modifier = GlanceModifier.fillMaxWidth()
            )

            Spacer(GlanceModifier.height(8.dp))

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = ayah.translationText,
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                    maxLines = 2
                )
            }

            Spacer(GlanceModifier.height(6.dp))

            Text(
                text = ayah.attribution,
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                maxLines = 1
            )
        }
    }
}

class DailyAyahWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyAyahWidget()
}
