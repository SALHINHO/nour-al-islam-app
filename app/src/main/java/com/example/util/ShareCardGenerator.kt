package com.example.util

import android.content.Context
import android.content.Intent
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
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

data class ShareCardContent(
    val title: String,
    val mainText: String,
    val noteText: String = "",
    val source: String = ""
)

/**
 * Pure Android Canvas generator for dark obsidian & gold/bronze Islamic share cards.
 * Uses bundled Arabic fonts (amiri.ttf / cairo.ttf) and shares via FileProvider
 * with zero storage permissions.
 */
object ShareCardGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun renderCardBitmap(context: Context, content: ShareCardContent): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Rich dark obsidian background with subtle warm bronze radial glow
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(
                    Color.parseColor("#0A0C0B"),
                    Color.parseColor("#111513"),
                    Color.parseColor("#070808")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH / 2f, HEIGHT * 0.38f, WIDTH * 0.62f,
                intArrayOf(
                    Color.parseColor("#2A2212"),
                    Color.parseColor("#00000000")
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), glowPaint)

        // 2. Gold/bronze metallic gradient for borders & ornaments
        val goldShader = LinearGradient(
            0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
            intArrayOf(
                Color.parseColor("#E3C57E"),
                Color.parseColor("#B5893F"),
                Color.parseColor("#F0D999"),
                Color.parseColor("#8E682B")
            ),
            null,
            Shader.TileMode.CLAMP
        )

        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = goldShader
        }
        canvas.drawRoundRect(RectF(42f, 42f, WIDTH - 42f, HEIGHT - 42f), 36f, 36f, outerBorder)

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.parseColor("#80C9A45A")
        }
        canvas.drawRoundRect(RectF(62f, 62f, WIDTH - 62f, HEIGHT - 62f), 26f, 26f, innerBorder)

        // Subtle diamond ornament at top center
        drawDiamondOrnament(canvas, WIDTH / 2f, 128f, 18f, Color.parseColor("#D4AF5A"))

        val amiriTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.amiri)
        }.getOrNull() ?: Typeface.SERIF
        val cairoTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.cairo)
        }.getOrNull() ?: Typeface.SANS_SERIF

        // 3. Title pill
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6C87E")
            textSize = 34f
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(content.title.ifBlank { "نور الإسلام" }, WIDTH / 2f, 212f, titlePaint)

        // Thin horizontal gold divider beneath title
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2f
            color = Color.parseColor("#66D4AF5A")
        }
        canvas.drawLine(WIDTH * 0.25f, 248f, WIDTH * 0.75f, 248f, divPaint)

        // 4. Main Verse / Hadith body (RTL StaticLayout)
        val contentWidth = WIDTH - 190
        val mainFontSize = when {
            content.mainText.length > 520 -> 34f
            content.mainText.length > 340 -> 40f
            content.mainText.length > 180 -> 46f
            else -> 54f
        }
        val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F3E6")
            textSize = mainFontSize
            typeface = amiriTypeface
        }
        val mainLayout = StaticLayout.Builder
            .obtain(content.mainText, 0, content.mainText.length, mainPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(14f, 1.32f)
            .setMaxLines(14)
            .build()

        var noteLayout: StaticLayout? = null
        val noteText = content.noteText.trim()
        if (noteText.isNotEmpty()) {
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C7C0AE")
                textSize = if (noteText.length > 260) 26f else 30f
                typeface = cairoTypeface
            }
            noteLayout = StaticLayout.Builder
                .obtain(noteText, 0, noteText.length, notePaint, contentWidth - 40)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(8f, 1.25f)
                .setMaxLines(6)
                .build()
        }

        val availableTop = 290f
        val availableBottom = HEIGHT - 220f
        val totalTextHeight = mainLayout.height + (noteLayout?.let { it.height + 54 } ?: 0)
        val startY = (availableTop + (availableBottom - availableTop - totalTextHeight) / 2f)
            .coerceAtLeast(availableTop)

        canvas.save()
        canvas.translate((WIDTH - contentWidth) / 2f, startY)
        mainLayout.draw(canvas)
        canvas.restore()

        if (noteLayout != null) {
            val noteDividerY = startY + mainLayout.height + 24f
            canvas.drawLine(WIDTH * 0.36f, noteDividerY, WIDTH * 0.64f, noteDividerY, divPaint)
            canvas.save()
            canvas.translate((WIDTH - (contentWidth - 40)) / 2f, noteDividerY + 26f)
            noteLayout.draw(canvas)
            canvas.restore()
        }

        // 5. Source & brand footer
        if (content.source.isNotBlank()) {
            val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C9A45A")
                textSize = 28f
                typeface = cairoTypeface
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(content.source.take(64), WIDTH / 2f, HEIGHT - 166f, sourcePaint)
        }

        drawDiamondOrnament(canvas, WIDTH / 2f, HEIGHT - 118f, 10f, Color.parseColor("#B5893F"))

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9B8C68")
            textSize = 24f
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("تطبيق نور الإسلام", WIDTH / 2f, HEIGHT - 78f, brandPaint)

        return bitmap
    }

    private fun drawDiamondOrnament(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            moveTo(cx, cy - radius)
            lineTo(cx + radius, cy)
            lineTo(cx, cy + radius)
            lineTo(cx - radius, cy)
            close()
        }
        canvas.drawPath(path, paint)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 140
            strokeWidth = 2f
        }
        canvas.drawLine(cx - 120f, cy, cx - radius - 14f, cy, linePaint)
        canvas.drawLine(cx + radius + 14f, cy, cx + 120f, cy, linePaint)
    }

    fun exportAndShareCard(context: Context, content: ShareCardContent): Result<Uri> = runCatching {
        val bitmap = renderCardBitmap(context, content)
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(dir, "noor_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                buildString {
                    append(content.mainText)
                    if (content.noteText.isNotBlank()) {
                        append("\n\n")
                        append(content.noteText)
                    }
                    if (content.source.isNotBlank()) {
                        append("\n(")
                        append(content.source)
                        append(")")
                    }
                }
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "مشاركة بطاقة نور الإسلام").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        uri
    }
}
