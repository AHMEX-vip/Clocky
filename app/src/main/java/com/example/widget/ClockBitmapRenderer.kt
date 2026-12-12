package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import com.example.data.FontManager
import com.example.model.ClockConfig
import com.example.model.ClockFontItem
import com.example.model.ClockLayoutStyle
import com.example.model.ClockTextureType
import com.example.model.TextureTarget
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min
import kotlin.random.Random

object ClockBitmapRenderer {

    fun renderClockBitmap(
        context: Context,
        config: ClockConfig,
        activeFont: ClockFontItem?,
        fontManager: FontManager,
        widthDp: Int,
        heightDp: Int
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val rawW = (widthDp * density).toInt().coerceIn(360, 820)
        val rawH = (heightDp * density).toInt().coerceIn(220, 560)
        // Keep bitmap safely below Android RemoteViews Binder transaction limits
        val scaleDown = min(1f, 820f / maxOf(rawW, rawH).toFloat())
        val widthPx = (rawW * scaleDown).toInt().coerceAtLeast(320)
        val heightPx = (rawH * scaleDown).toInt().coerceAtLeast(200)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cardRect = RectF(10f, 10f, widthPx - 10f, heightPx - 10f)
        val cornerPx = (config.cardCornerRadiusDp * density * scaleDown).coerceIn(12f, 64f)

        if (config.textureTarget != TextureTarget.DIGITS) {
            drawCardBackground(canvas, cardRect, cornerPx, config)
        }

        val cal = Calendar.getInstance()
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val displayHour = if (config.is24Hour) hour24 else hour12
        val hourText = if (config.leadingZero) String.format(Locale.US, "%02d", displayHour) else displayHour.toString()
        val minuteText = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))
        val amPmText = if (config.is24Hour || !config.showAmPm || config.clearClockMode) {
            ""
        } else if (hour24 < 12) "AM" else "PM"
        val showDateEffective = config.showDate && !config.clearClockMode
        val dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)

        val typeface = fontManager.resolveStyledTypeface(
            fontItem = activeFont,
            weight = config.fontWeight,
            widthPercent = config.fontWidthPercent,
            isItalic = config.isItalic
        )

        val glyphScaleX = if (activeFont?.supportsVariableWidth == true) {
            if (config.fontWidthPercent > 150f) config.fontWidthPercent / 150f else 1.0f
        } else {
            config.fontWidthPercent / 100f
        }

        val primaryColor = config.primaryColorHex.toInt()
        val secondaryColor = config.secondaryColorHex.toInt()
        val applyDigitTexture = config.textureTarget != TextureTarget.CARD

        val showSecondsEffective = config.showSeconds && !config.clearClockMode
        val secondText = String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))

        when (config.layoutStyle) {
            ClockLayoutStyle.STACKED -> {
                val mainSize = min(cardRect.height() * 0.34f, cardRect.width() * 0.36f)
                val centerX = if (showSecondsEffective) cardRect.centerX() - mainSize * 0.25f else cardRect.centerX()
                val hourY = cardRect.centerY() - mainSize * 0.25f
                val minY = cardRect.centerY() + mainSize * 0.65f
                drawStyledText(canvas, hourText, centerX, hourY, cardRect.width() * 0.72f, mainSize, typeface, glyphScaleX, config, applyDigitTexture)
                drawStyledText(canvas, minuteText, centerX, minY, cardRect.width() * 0.72f, mainSize, typeface, glyphScaleX, config, applyDigitTexture)
                if (showSecondsEffective) {
                    drawStyledText(canvas, ":$secondText", cardRect.centerX() + mainSize * 0.72f, minY, cardRect.width() * 0.28f, mainSize * 0.38f, typeface, glyphScaleX, config, applyDigitTexture)
                }
                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, cardRect.centerX(), cardRect.top + 38f, primaryColor, 22f)
                }
            }
            ClockLayoutStyle.INLINE, ClockLayoutStyle.EDITORIAL -> {
                val timeStr = if (showSecondsEffective) "$hourText:$minuteText:$secondText" else "$hourText:$minuteText"
                val mainSize = min(cardRect.height() * 0.48f, cardRect.width() * 0.30f)
                drawStyledText(canvas, timeStr, cardRect.centerX(), cardRect.centerY() + mainSize * 0.22f, cardRect.width() * 0.86f, mainSize, typeface, glyphScaleX, config, applyDigitTexture)
                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, cardRect.centerX(), cardRect.bottom - 26f, primaryColor, 24f)
                }
            }
            ClockLayoutStyle.ORBITAL -> {
                val radius = min(cardRect.width(), cardRect.height()) * 0.40f
                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 8f
                    color = adjustAlpha(secondaryColor, 0.72f)
                }
                canvas.drawCircle(cardRect.centerX(), cardRect.centerY(), radius, ringPaint)
                val timeStr = if (showSecondsEffective) "$hourText:$minuteText:$secondText" else "$hourText:$minuteText"
                val mainSize = radius * (if (showSecondsEffective) 0.44f else 0.56f)
                drawStyledText(canvas, timeStr, cardRect.centerX(), cardRect.centerY() + mainSize * 0.32f, radius * 1.65f, mainSize, typeface, glyphScaleX, config, applyDigitTexture)
            }
        }

        return bitmap
    }

    private fun drawCardBackground(canvas: Canvas, rect: RectF, corner: Float, config: ClockConfig) {
        val primary = config.primaryColorHex.toInt()
        val secondary = config.secondaryColorHex.toInt()
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        when (config.textureType) {
            ClockTextureType.SOLID -> {
                fillPaint.color = adjustAlpha(0xFF151C2B.toInt(), alpha.coerceAtLeast(0.85f))
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
            }
            ClockTextureType.GLASS -> {
                fillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    adjustAlpha(Color.WHITE, 0.28f * alpha),
                    adjustAlpha(secondary, 0.18f * alpha),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
            }
            ClockTextureType.MICA -> {
                fillPaint.shader = RadialGradient(
                    rect.centerX(), rect.centerY(), rect.width() * 0.75f,
                    intArrayOf(
                        adjustAlpha(secondary, 0.35f * alpha),
                        adjustAlpha(primary, 0.22f * alpha),
                        adjustAlpha(0xFF0E1420.toInt(), 0.58f * alpha)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, corner, corner, fillPaint)

                val grainAlpha = (config.mineralGrain * 0.18f).coerceIn(0f, 0.22f)
                if (grainAlpha > 0.01f) {
                    val rng = Random(42)
                    val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    for (i in 0 until 280) {
                        val gx = rect.left + rng.nextFloat() * rect.width()
                        val gy = rect.top + rng.nextFloat() * rect.height()
                        grainPaint.color = adjustAlpha(if (i % 2 == 0) Color.WHITE else Color.BLACK, grainAlpha)
                        canvas.drawCircle(gx, gy, 1.4f, grainPaint)
                    }
                }
            }
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f + config.specularRim * 1.5f
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                adjustAlpha(Color.WHITE, 0.65f * config.specularRim),
                adjustAlpha(secondary, 0.45f * config.specularRim),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
    }

    private fun drawStyledText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baselineY: Float,
        maxWidth: Float,
        baseTextSize: Float,
        typeface: Typeface,
        glyphScaleX: Float,
        config: ClockConfig,
        applyTexture: Boolean
    ) {
        val primary = config.primaryColorHex.toInt()
        val secondary = config.secondaryColorHex.toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = baseTextSize
            textScaleX = glyphScaleX
            letterSpacing = config.letterSpacingSp / 100f
            textAlign = Paint.Align.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                fontVariationSettings = "'wght' ${config.fontWeight}, 'wdth' ${config.fontWidthPercent.coerceIn(50f, 150f)}"
            }
            if (config.fontWeight >= 750) isFakeBoldText = true
        }

        val measured = paint.measureText(text)
        if (measured > maxWidth && measured > 0f) {
            paint.textSize = baseTextSize * (maxWidth / measured)
        }

        val fm = paint.fontMetrics
        val texture = if (applyTexture) config.textureType else ClockTextureType.SOLID
        val alpha = config.translucency.coerceIn(0.2f, 1f)

        when (texture) {
            ClockTextureType.SOLID -> {
                paint.style = Paint.Style.FILL
                if (config.useGradient) {
                    paint.shader = LinearGradient(
                        0f, baselineY + fm.ascent,
                        canvas.width.toFloat(), baselineY + fm.descent,
                        adjustAlpha(primary, alpha),
                        adjustAlpha(secondary, alpha),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    paint.color = adjustAlpha(primary, alpha)
                }
                canvas.drawText(text, centerX, baselineY, paint)
            }
            ClockTextureType.GLASS -> {
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    centerX, baselineY + fm.ascent,
                    centerX, baselineY + fm.descent,
                    adjustAlpha(primary, alpha * 0.58f),
                    adjustAlpha(secondary, alpha * 0.24f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawText(text, centerX, baselineY, paint)

                val rim = Paint(paint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.4f + config.specularRim * 2.2f
                    shader = LinearGradient(
                        0f, baselineY + fm.ascent,
                        canvas.width.toFloat(), baselineY + fm.descent,
                        adjustAlpha(Color.WHITE, 0.85f * config.specularRim),
                        adjustAlpha(secondary, 0.55f * config.specularRim),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawText(text, centerX, baselineY, rim)
            }
            ClockTextureType.MICA -> {
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    0f, baselineY + fm.ascent,
                    canvas.width.toFloat(), baselineY + fm.descent,
                    adjustAlpha(primary, alpha * 0.8f),
                    adjustAlpha(secondary, alpha * 0.58f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawText(text, centerX, baselineY, paint)

                if (config.specularRim > 0.1f) {
                    val edge = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f
                        shader = null
                        color = adjustAlpha(Color.WHITE, 0.35f * config.specularRim)
                        maskFilter = BlurMaskFilter(2f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawText(text, centerX, baselineY, edge)
                }
            }
        }
    }

    private fun drawMetaText(canvas: Canvas, text: String, x: Float, y: Float, color: Int, sizePx: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = adjustAlpha(color, 0.88f)
            textSize = sizePx
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(text, x, y, paint)
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
