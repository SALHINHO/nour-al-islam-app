package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.toArabicDigits
import kotlin.math.cos
import kotlin.math.sin

data class WidgetColorPalette(
    val bgDrawableRes: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int,
    val accentSecondary: Int,
    val accentGlow: Int,
    val trackColor: Int,
    val patternLineColor: Int
)

object WidgetVisualRenderer {

    fun paletteFor(theme: WidgetThemeStyle): WidgetColorPalette = when (theme) {
        WidgetThemeStyle.DARK -> WidgetColorPalette(
            bgDrawableRes = R.drawable.widget_bg_home,
            primaryText = Color.parseColor("#F5F2FB"),
            secondaryText = Color.parseColor("#B0A9C4"),
            accent = Color.parseColor("#B9A8FA"),
            accentSecondary = Color.parseColor("#E3C98D"),
            accentGlow = Color.parseColor("#55A28DF0"),
            trackColor = Color.parseColor("#3B354E"),
            patternLineColor = Color.TRANSPARENT
        )
        WidgetThemeStyle.TRANSPARENT -> WidgetColorPalette(
            bgDrawableRes = R.drawable.widget_bg_transparent,
            primaryText = Color.parseColor("#FFFFFF"),
            secondaryText = Color.parseColor("#E2E4EE"),
            accent = Color.parseColor("#CFC2FF"),
            accentSecondary = Color.parseColor("#F0D9A0"),
            accentGlow = Color.parseColor("#66B4A4F5"),
            trackColor = Color.parseColor("#55FFFFFF"),
            patternLineColor = Color.TRANSPARENT
        )
        WidgetThemeStyle.LIGHT -> WidgetColorPalette(
            bgDrawableRes = R.drawable.widget_bg_light,
            primaryText = Color.parseColor("#1B1628"),
            secondaryText = Color.parseColor("#5F5674"),
            accent = Color.parseColor("#6B4FD8"),
            accentSecondary = Color.parseColor("#B08B46"),
            accentGlow = Color.parseColor("#336F53D9"),
            trackColor = Color.parseColor("#CFC7E6"),
            patternLineColor = Color.TRANSPARENT
        )
        WidgetThemeStyle.ISLAMIC_PATTERN -> WidgetColorPalette(
            bgDrawableRes = R.drawable.widget_bg_islamic_pattern,
            primaryText = Color.parseColor("#FBF7FF"),
            secondaryText = Color.parseColor("#C9BFE0"),
            accent = Color.parseColor("#E2CA8E"),
            accentSecondary = Color.parseColor("#B9A8FA"),
            accentGlow = Color.parseColor("#55E2CA8E"),
            trackColor = Color.parseColor("#3D3352"),
            patternLineColor = Color.parseColor("#24E2CA8E")
        )
    }

    private fun loadFont(context: Context, resId: Int, fallback: Typeface): Typeface {
        return runCatching { ResourcesCompat.getFont(context, resId) ?: fallback }
            .getOrDefault(fallback)
    }

    /**
     * Renders a serene 8-pointed Islamic star lattice overlay bitmap when ISLAMIC_PATTERN theme is active.
     */
    fun renderIslamicPatternBitmap(
        widthPx: Int = 520,
        heightPx: Int = 260,
        theme: WidgetThemeStyle
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val palette = paletteFor(theme)
        if (palette.patternLineColor == Color.TRANSPARENT) return bitmap

        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.patternLineColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val step = 96f
        var y = 0f
        while (y <= heightPx + step) {
            var x = 0f
            while (x <= widthPx + step) {
                drawEightPointStar(canvas, x, y, 28f, paint)
                x += step
            }
            y += step
        }
        return bitmap
    }

    private fun drawEightPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val path = Path()
        val half = r * 0.72f
        path.moveTo(cx - half, cy - half)
        path.lineTo(cx + half, cy - half)
        path.lineTo(cx + half, cy + half)
        path.lineTo(cx - half, cy + half)
        path.close()
        canvas.drawPath(path, paint)

        canvas.save()
        canvas.rotate(45f, cx, cy)
        canvas.drawPath(path, paint)
        canvas.restore()
    }

    /**
     * Signature ornate Islamic star rosette medallion framing Arabic-Indic day numbers (e.g. ١٣, ٢٩).
     */
    fun renderOrnateDayMedallion(
        context: Context,
        day: Int,
        theme: WidgetThemeStyle,
        sizePx: Int = 180
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = paletteFor(theme)
        val amiri = loadFont(context, R.font.amiri, Typeface.SERIF)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.40f

        // Soft ambient radial glow behind medallion
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, sizePx * 0.48f,
                Color.argb(72, Color.red(palette.accentSecondary), Color.green(palette.accentSecondary), Color.blue(palette.accentSecondary)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, sizePx * 0.48f, glowPaint)

        // Inner deep fill inside the star
        val innerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme == WidgetThemeStyle.LIGHT) {
                Color.argb(230, 255, 252, 255)
            } else {
                Color.argb(215, 23, 20, 32)
            }
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 0.88f, innerFill)

        // Outer ornate 8-pointed Rub el Hizb double frame
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentSecondary
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.018f
        }
        drawEightPointStar(canvas, cx, cy, radius, starPaint)

        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, Color.red(palette.accent), Color.green(palette.accent), Color.blue(palette.accent))
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.012f
        }
        canvas.drawCircle(cx, cy, radius * 0.72f, innerRing)

        // Tiny glowing beads on the 8 star tips
        val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentSecondary
            style = Paint.Style.FILL
        }
        for (i in 0 until 8) {
            val angleRad = Math.toRadians((i * 45).toDouble())
            val tx = cx + (radius * 1.03f * cos(angleRad)).toFloat()
            val ty = cy + (radius * 1.03f * sin(angleRad)).toFloat()
            canvas.drawCircle(tx, ty, sizePx * 0.018f, tipPaint)
        }

        // Bold calligraphic Arabic-Indic day numeral in center
        val dayText = day.toArabicDigits()
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = if (dayText.length >= 2) sizePx * 0.34f else sizePx * 0.39f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(amiri, Typeface.BOLD)
            shader = LinearGradient(
                cx, cy - sizePx * 0.18f, cx, cy + sizePx * 0.20f,
                palette.primaryText,
                palette.accentSecondary,
                Shader.TileMode.CLAMP
            )
        }
        val fontMetrics = numPaint.fontMetrics
        val baseline = cy - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(dayText, cx, baseline, numPaint)

        return bitmap
    }

    /**
     * Circular prayer countdown ring with delicate compass tick marks, glowing lavender-to-gold arc,
     * and bold calligraphic Arabic prayer name inside.
     */
    fun renderCircularPrayerArc(
        context: Context,
        prayerName: String,
        remainingText: String,
        progressFraction: Float,
        theme: WidgetThemeStyle,
        sizePx: Int = 360
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = paletteFor(theme)
        val amiri = loadFont(context, R.font.amiri, Typeface.SERIF)
        val cairo = loadFont(context, R.font.cairo, Typeface.SANS_SERIF)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val stroke = sizePx * 0.062f
        val inset = stroke * 1.45f
        val arcRect = RectF(inset, inset, sizePx - inset, sizePx - inset)

        // Subtle outer hairline compass ring with tick marks
        val outerR = sizePx * 0.47f
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(75, Color.red(palette.accentSecondary), Color.green(palette.accentSecondary), Color.blue(palette.accentSecondary))
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0..18) {
            val deg = 135.0 + (270.0 * i / 18.0)
            val rad = Math.toRadians(deg)
            val innerLen = if (i % 3 == 0) outerR - 11f else outerR - 6f
            canvas.drawLine(
                cx + (innerLen * cos(rad)).toFloat(),
                cy + (innerLen * sin(rad)).toFloat(),
                cx + (outerR * cos(rad)).toFloat(),
                cy + (outerR * sin(rad)).toFloat(),
                tickPaint
            )
        }

        // Ambient glow inside arc center
        val innerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, sizePx * 0.36f,
                Color.argb(42, Color.red(palette.accent), Color.green(palette.accent), Color.blue(palette.accent)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, sizePx * 0.36f, innerGlow)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.trackColor
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcRect, 135f, 270f, false, trackPaint)

        val sweep = (270f * progressFraction.coerceIn(0.06f, 1f))
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentGlow
            style = Paint.Style.STROKE
            strokeWidth = stroke * 1.7f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcRect, 135f, sweep, false, glowPaint)

        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                inset, sizePx - inset, sizePx - inset, inset,
                palette.accent,
                palette.accentSecondary,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawArc(arcRect, 135f, sweep, false, progressPaint)

        // Glowing bead at arc tip
        val tipRad = Math.toRadians((135f + sweep).toDouble())
        val arcRadius = (arcRect.width() / 2f)
        val tipX = cx + (arcRadius * cos(tipRad)).toFloat()
        val tipY = cy + (arcRadius * sin(tipRad)).toFloat()
        val tipDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            style = Paint.Style.FILL
        }
        canvas.drawCircle(tipX, tipY, stroke * 0.36f, tipDot)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = sizePx * 0.082f
            textAlign = Paint.Align.CENTER
            typeface = cairo
        }
        canvas.drawText("تبقى على", cx, cy - sizePx * 0.145f, labelPaint)

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = sizePx * 0.24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(amiri, Typeface.BOLD)
        }
        canvas.drawText(prayerName, cx, cy + sizePx * 0.075f, namePaint)

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentSecondary
            textSize = sizePx * 0.12f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(cairo, Typeface.BOLD)
        }
        canvas.drawText(remainingText, cx, cy + sizePx * 0.28f, timePaint)

        return bitmap
    }

    /**
     * Iconic layered clock digits behind bold calligraphic Arabic weekday name,
     * crowned with a subtle radial glow and delicate diamond filigree divider.
     */
    fun renderLuxuryClockHero(
        context: Context,
        timeText: String,
        arabicDayName: String,
        theme: WidgetThemeStyle,
        widthPx: Int = 680,
        heightPx: Int = 270,
        hijriDayNumber: Int? = null
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = paletteFor(theme)
        val amiri = loadFont(context, R.font.amiri, Typeface.SERIF)
        val cairo = loadFont(context, R.font.cairo, Typeface.SANS_SERIF)

        val cx = widthPx / 2f

        // Soft halo aura behind clock numerals
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, heightPx * 0.42f, widthPx * 0.42f,
                Color.argb(56, Color.red(palette.accent), Color.green(palette.accent), Color.blue(palette.accent)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, heightPx * 0.42f, widthPx * 0.42f, auraPaint)

        val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = heightPx * 0.74f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(cairo, Typeface.BOLD)
            shader = LinearGradient(
                0f, 8f, 0f, heightPx * 0.78f,
                palette.primaryText,
                Color.argb(55, Color.red(palette.accentSecondary), Color.green(palette.accentSecondary), Color.blue(palette.accentSecondary)),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(timeText, cx, heightPx * 0.65f, clockPaint)

        // Ornate calligraphic Arabic weekday with tashkeel & kashida
        val ornateDay = WidgetContentProvider.ornateWeekday(arabicDayName)
        val displayDay = if (hijriDayNumber != null) {
            "$ornateDay  •  ${hijriDayNumber.toArabicDigits()}"
        } else {
            ornateDay
        }
        val dayTextSize = if (hijriDayNumber != null) heightPx * 0.28f else heightPx * 0.34f
        val dayBaselineY = heightPx * 0.80f

        // Dark translucent ribbon behind weekday calligraphy for razor-sharp contrast
        val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dayTextSize
            typeface = Typeface.create(amiri, Typeface.BOLD)
        }
        val textHalfW = (measurePaint.measureText(displayDay) / 2f).coerceAtLeast(110f)
        val ribbonCenterY = dayBaselineY - dayTextSize * 0.30f

        // Flowing arabesque scrollwork curls flanking both sides of the weekday name
        val scrollPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(205, Color.red(palette.accentSecondary), Color.green(palette.accentSecondary), Color.blue(palette.accentSecondary))
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
        }
        val diamondFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentSecondary
            style = Paint.Style.FILL
        }

        // Left & Right symmetric calligraphic flourishes
        listOf(-1f, 1f).forEach { dir ->
            val startX = cx + dir * (textHalfW + 14f)
            val endX = cx + dir * (textHalfW + 92f)
            val curlPath = Path().apply {
                moveTo(startX, ribbonCenterY)
                cubicTo(
                    startX + dir * 24f, ribbonCenterY - 22f,
                    startX + dir * 50f, ribbonCenterY + 20f,
                    endX, ribbonCenterY
                )
            }
            canvas.drawPath(curlPath, scrollPaint)

            val dotX = startX + dir * 6f
            val diamond = Path().apply {
                moveTo(dotX, ribbonCenterY - 6f)
                lineTo(dotX + 6f, ribbonCenterY)
                lineTo(dotX, ribbonCenterY + 6f)
                lineTo(dotX - 6f, ribbonCenterY)
                close()
            }
            canvas.drawPath(diamond, diamondFill)
            canvas.drawCircle(endX + dir * 5f, ribbonCenterY, 3.5f, diamondFill)
        }

        // Layered soft shadow + glowing outer halo under the weekday calligraphy
        val haloTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dayTextSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(amiri, Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = if (theme == WidgetThemeStyle.LIGHT) Color.parseColor("#AAFFFFFF") else Color.parseColor("#DD0D0C14")
        }
        canvas.drawText(displayDay, cx, dayBaselineY, haloTextPaint)

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = dayTextSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(amiri, Typeface.BOLD)
            shader = LinearGradient(
                cx - textHalfW, dayBaselineY - dayTextSize,
                cx + textHalfW, dayBaselineY + 8f,
                palette.primaryText,
                palette.accentSecondary,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(displayDay, cx, dayBaselineY, dayPaint)

        // Fine ornamental double underline flanking a center diamond
        val lineY = heightPx * 0.94f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, Color.red(palette.accentSecondary), Color.green(palette.accentSecondary), Color.blue(palette.accentSecondary))
            strokeWidth = 2.2f
        }
        canvas.drawLine(cx - 175f, lineY, cx - 18f, lineY, linePaint)
        canvas.drawLine(cx + 18f, lineY, cx + 175f, lineY, linePaint)
        val centerDiamond = Path().apply {
            moveTo(cx, lineY - 7f)
            lineTo(cx + 7f, lineY)
            lineTo(cx, lineY + 7f)
            lineTo(cx - 7f, lineY)
            close()
        }
        canvas.drawPath(centerDiamond, diamondFill)
        canvas.drawCircle(cx - 182f, lineY, 2.8f, diamondFill)
        canvas.drawCircle(cx + 182f, lineY, 2.8f, diamondFill)

        return bitmap
    }

    /**
     * Connected 5-prayer timeline bar with soft glowing active prayer indicator.
     */
    fun renderPrayerTimelineStrip(
        context: Context,
        prayers: List<Triple<String, String, String>>,
        activeKey: String,
        theme: WidgetThemeStyle,
        widthPx: Int = 780,
        heightPx: Int = 140
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = paletteFor(theme)
        val cairo = loadFont(context, R.font.cairo, Typeface.SANS_SERIF)

        if (prayers.isEmpty()) return bitmap
        val count = prayers.size
        val sidePad = widthPx * 0.10f
        val usableW = widthPx - sidePad * 2f
        val lineY = heightPx * 0.50f

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.trackColor
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(sidePad, lineY, widthPx - sidePad, lineY, linePaint)

        val activeIdx = prayers.indexOfFirst { it.first == activeKey }.takeIf { it >= 0 } ?: 0
        if (activeIdx > 0) {
            val activeX = sidePad + (usableW * activeIdx / (count - 1).coerceAtLeast(1))
            val passedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    widthPx - sidePad, lineY, widthPx - activeX, lineY,
                    palette.accent,
                    palette.accentSecondary,
                    Shader.TileMode.CLAMP
                )
                strokeWidth = 5f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(widthPx - sidePad, lineY, widthPx - activeX, lineY, passedPaint)
        }

        prayers.forEachIndexed { idx, (key, arName, time24) ->
            val x = widthPx - (sidePad + (usableW * idx / (count - 1).coerceAtLeast(1)))
            val isActive = key == activeKey

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isActive) palette.accentSecondary else palette.secondaryText
                textSize = if (isActive) 28f else 24f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(cairo, if (isActive) Typeface.BOLD else Typeface.NORMAL)
            }
            canvas.drawText(arName, x, heightPx * 0.28f, namePaint)

            if (isActive) {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentGlow
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(x, lineY, 22f, glow)
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accentSecondary
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(x, lineY, 11.5f, dot)
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.primaryText
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(x, lineY, 4.5f, core)
            } else {
                val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.trackColor
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(x, lineY, 9f, outer)
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (theme == WidgetThemeStyle.LIGHT) Color.WHITE else Color.parseColor("#1A1920")
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(x, lineY, 4.5f, inner)
            }

            val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isActive) palette.primaryText else palette.secondaryText
                textSize = if (isActive) 26f else 23f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(cairo, if (isActive) Typeface.BOLD else Typeface.NORMAL)
            }
            canvas.drawText(time24, x, heightPx * 0.87f, timePaint)
        }
        return bitmap
    }
}
