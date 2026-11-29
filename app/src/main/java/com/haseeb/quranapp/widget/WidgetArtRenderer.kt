package com.haseeb.quranapp.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.ColorInt
import androidx.core.content.res.ResourcesCompat
import com.haseeb.quranapp.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object WidgetArtRenderer {

    private fun dpToPx(context: Context, dp: Float): Int =
        (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

    private fun spToPx(context: Context, sp: Float): Float =
        sp * context.resources.displayMetrics.scaledDensity

    fun renderWavyProgressBar(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        progress: Float,
        @ColorInt activeColor: Int,
        @ColorInt trackColor: Int
    ): Bitmap {
        val w = dpToPx(context, widthDp)
        val h = dpToPx(context, heightDp)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val density = context.resources.displayMetrics.density
        val strokeW = 3f * density
        val padX = 6f * density
        val usableW = (w - padX * 2).coerceAtLeast(10f)
        val centerY = h / 2f
        val amp = (h * 0.28f).coerceAtMost(5f * density)
        val wavelength = 18f * density

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            alpha = 90
        }

        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = strokeW * 1.15f
            strokeCap = Paint.Cap.ROUND
        }

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.FILL
        }

        val clamped = progress.coerceIn(0.02f, 1f)
        val activeEndX = padX + usableW * clamped

        fun buildWavePath(endX: Float): Path {
            val path = Path()
            val step = 2f * density
            var x = padX
            var first = true
            while (x <= endX) {
                val y = centerY + sin(((x - padX) / wavelength) * 2.0 * PI).toFloat() * amp
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += step
            }
            val finalY = centerY + sin(((endX - padX) / wavelength) * 2.0 * PI).toFloat() * amp
            if (!first) path.lineTo(endX, finalY)
            return path
        }

        canvas.drawPath(buildWavePath(padX + usableW), trackPaint)
        canvas.drawPath(buildWavePath(activeEndX), activePaint)

        val thumbY = centerY + sin(((activeEndX - padX) / wavelength) * 2.0 * PI).toFloat() * amp
        canvas.drawCircle(activeEndX, thumbY, 4.5f * density, dotPaint)

        return bitmap
    }

    fun renderIslamicStarBadge(
        context: Context,
        sizeDp: Float,
        @ColorInt fillColor: Int,
        @ColorInt textColor: Int,
        label: String = ""
    ): Bitmap {
        val size = dpToPx(context, sizeDp)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = size / 2f
        val cy = size / 2f
        val outerR = size * 0.46f
        val innerR = size * 0.34f
        val points = 8

        val path = Path()
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * PI / points) - PI / 2.0
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)

        if (label.isNotBlank()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = size * 0.36f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            val fm = textPaint.fontMetrics
            val textY = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(label, cx, textY, textPaint)
        }

        return bitmap
    }

    fun renderArabicCalligraphy(
        context: Context,
        text: String,
        widthDp: Float,
        textSizeSp: Float,
        @ColorInt color: Int,
        maxLines: Int = 2
    ): Bitmap {
        val w = dpToPx(context, widthDp)
        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.amiri_quran) }.getOrNull()
            ?: Typeface.DEFAULT

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = spToPx(context, textSizeSp)
            this.typeface = typeface
        }

        val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, w)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(maxLines)
            .setIncludePad(true)
            .build()

        val h = layout.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        layout.draw(canvas)
        return bitmap
    }
}
