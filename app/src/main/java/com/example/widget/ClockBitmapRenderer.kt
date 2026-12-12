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
        val scaleDown = min(1f, 820f / maxOf(rawW, rawH).toFloat())
        val widthPx = (rawW * scaleDown).toInt().coerceAtLeast(320)
        val heightPx = (rawH * scaleDown).toInt().coerceAtLeast(200)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val pad = 16f
        val cardRect = RectF(pad, pad, widthPx - pad, heightPx - pad)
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
        val showSecondsEffective = config.showSeconds && !config.clearClockMode
        val secondText = String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))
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

        val supportsVariableAxes = (activeFont?.supportsVariableWidth == true) ||
            (activeFont?.supportsVariableWeight == true)
        val primaryColor = config.primaryColorHex.toInt()
        val secondaryColor = config.secondaryColorHex.toInt()
        val applyDigitTexture = config.textureTarget != TextureTarget.CARD
        val innerPad = 14f

        when (config.layoutStyle) {
            ClockLayoutStyle.STACKED -> {
                val topReserve = if (showDateEffective || amPmText.isNotEmpty()) 44f else 10f
                val availH = (cardRect.height() - topReserve - innerPad * 2).coerceAtLeast(80f)
                val rowH = availH * 0.46f
                val centerX = if (showSecondsEffective) cardRect.centerX() - cardRect.width() * 0.11f else cardRect.centerX()
                val hourCenterY = cardRect.top + topReserve + rowH * 0.52f
                val minCenterY = cardRect.top + topReserve + availH - rowH * 0.52f

                drawStyledText(
                    canvas = canvas,
                    text = hourText,
                    centerX = centerX,
                    centerY = hourCenterY,
                    maxWidth = cardRect.width() * (if (showSecondsEffective) 0.68f else 0.86f),
                    maxHeight = rowH,
                    baseTextSize = rowH * 0.92f,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    config = config,
                    applyTexture = applyDigitTexture
                )
                drawStyledText(
                    canvas = canvas,
                    text = minuteText,
                    centerX = centerX,
                    centerY = minCenterY,
                    maxWidth = cardRect.width() * (if (showSecondsEffective) 0.68f else 0.86f),
                    maxHeight = rowH,
                    baseTextSize = rowH * 0.92f,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    config = config,
                    applyTexture = applyDigitTexture
                )
                if (showSecondsEffective) {
                    drawStyledText(
                        canvas = canvas,
                        text = ":$secondText",
                        centerX = cardRect.right - cardRect.width() * 0.16f,
                        centerY = minCenterY + rowH * 0.12f,
                        maxWidth = cardRect.width() * 0.24f,
                        maxHeight = rowH * 0.46f,
                        baseTextSize = rowH * 0.42f,
                        typeface = typeface,
                        glyphScaleX = glyphScaleX,
                        supportsVariableAxes = supportsVariableAxes,
                        config = config,
                        applyTexture = applyDigitTexture
                    )
                }
                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, cardRect.centerX(), cardRect.top + 32f, primaryColor, 20f)
                }
            }

            ClockLayoutStyle.INLINE, ClockLayoutStyle.EDITORIAL -> {
                val timeStr = if (showSecondsEffective) "$hourText:$minuteText:$secondText" else "$hourText:$minuteText"
                val bottomReserve = if (showDateEffective || amPmText.isNotEmpty()) 38f else 8f
                val availH = (cardRect.height() - bottomReserve - innerPad * 2).coerceAtLeast(60f)
                val targetCenterY = cardRect.top + innerPad + availH * 0.5f

                drawStyledText(
                    canvas = canvas,
                    text = timeStr,
                    centerX = cardRect.centerX(),
                    centerY = targetCenterY,
                    maxWidth = cardRect.width() * 0.88f,
                    maxHeight = availH * 0.90f,
                    baseTextSize = availH * 0.86f,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    config = config,
                    applyTexture = applyDigitTexture
                )
                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, cardRect.centerX(), cardRect.bottom - 18f, primaryColor, 22f)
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
                drawStyledText(
                    canvas = canvas,
                    text = timeStr,
                    centerX = cardRect.centerX(),
                    centerY = cardRect.centerY(),
                    maxWidth = radius * 1.56f,
                    maxHeight = radius * 0.82f,
                    baseTextSize = radius * 0.56f,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    config = config,
                    applyTexture = applyDigitTexture
                )
            }
        }

        return bitmap
    }

    private fun drawCardBackground(canvas: Canvas, rect: RectF, corner: Float, config: ClockConfig) {
        val primary = config.primaryColorHex.toInt()
        val secondary = config.secondaryColorHex.toInt()
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val blurPx = config.blurRadiusDp.coerceIn(0f, 24f) * 1.15f
        val prism = config.chromaticDispersion.coerceIn(0f, 1f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        when (config.textureType) {
            ClockTextureType.SOLID -> {
                fillPaint.color = adjustAlpha(0xFF151C2B.toInt(), alpha.coerceAtLeast(0.85f))
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
            }
            ClockTextureType.GLASS -> {
                if (blurPx > 1f) {
                    val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = adjustAlpha(secondary, (0.16f + blurPx * 0.004f) * alpha)
                        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawRoundRect(rect, corner, corner, frostPaint)
                }
                // iPhone Liquid Glass translucent card body with diagonal sheen + prism tint
                fillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(
                        adjustAlpha(Color.WHITE, 0.24f * alpha),
                        adjustAlpha(Color.WHITE, 0.05f * alpha),
                        adjustAlpha(0xFF5CE1FF.toInt(), 0.10f * prism * alpha),
                        adjustAlpha(secondary, 0.20f * alpha)
                    ),
                    floatArrayOf(0f, 0.42f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
            }
            ClockTextureType.MICA -> {
                if (blurPx > 1f) {
                    val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = adjustAlpha(secondary, 0.24f * alpha)
                        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawRoundRect(rect, corner, corner, frostPaint)
                }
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
                    for (i in 0 until 240) {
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
            strokeWidth = 2.2f + config.specularRim * 1.6f
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(
                    adjustAlpha(Color.WHITE, 0.90f * config.specularRim),
                    adjustAlpha(0xFF7CE7FF.toInt(), (0.18f + prism * 0.42f) * config.specularRim),
                    adjustAlpha(0xFFC084FC.toInt(), (0.14f + prism * 0.35f) * config.specularRim),
                    adjustAlpha(secondary, 0.72f * config.specularRim)
                ),
                floatArrayOf(0f, 0.36f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
    }

    private fun drawStyledText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        maxWidth: Float,
        maxHeight: Float,
        baseTextSize: Float,
        typeface: Typeface,
        glyphScaleX: Float,
        supportsVariableAxes: Boolean,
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && supportsVariableAxes) {
                fontVariationSettings = "'wght' ${config.fontWeight}, 'wdth' ${config.fontWidthPercent.coerceIn(50f, 150f)}"
            }
            if (config.fontWeight >= 750) isFakeBoldText = true
        }

        // Fit both horizontally AND vertically so tall/condensed custom fonts never clip!
        val measuredW = paint.measureText(text)
        if (measuredW > maxWidth && measuredW > 0f) {
            paint.textSize *= (maxWidth / measuredW)
        }
        val fmCheck = paint.fontMetrics
        val glyphHeight = fmCheck.descent - fmCheck.ascent
        if (glyphHeight > maxHeight && glyphHeight > 0f) {
            paint.textSize *= (maxHeight / glyphHeight) * 0.94f
        }

        val fm = paint.fontMetrics
        val baselineY = centerY - (fm.ascent + fm.descent) / 2f
        val texture = if (applyTexture) config.textureType else ClockTextureType.SOLID
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val blurPx = config.blurRadiusDp.coerceIn(0f, 24f) * 0.85f
        val prism = config.chromaticDispersion.coerceIn(0f, 1f)
        val rim = config.specularRim.coerceIn(0f, 1f)

        // Subsurface optical blur glow for Liquid Glass & Mica
        if (texture != ClockTextureType.SOLID && blurPx > 0.8f) {
            val blurPaint = Paint(paint).apply {
                style = Paint.Style.FILL
                shader = null
                color = adjustAlpha(secondary, (0.28f + alpha * 0.22f).coerceIn(0.18f, 0.54f))
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawText(text, centerX, baselineY, blurPaint)
        }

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
                // True iPhone Liquid Glass multi-pass optical refraction + prism dispersion + specular meniscus
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    centerX - 30f, baselineY + fm.ascent,
                    centerX + 46f, baselineY + fm.descent,
                    intArrayOf(
                        adjustAlpha(Color.WHITE, 0.42f * alpha),
                        adjustAlpha(primary, 0.10f * alpha),
                        adjustAlpha(secondary, 0.28f * alpha)
                    ),
                    floatArrayOf(0f, 0.46f, 1f),
                    Shader.TileMode.CLAMP
                )
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        18f * config.shadowDepth,
                        0f,
                        6f * config.shadowDepth,
                        adjustAlpha(Color.BLACK, 0.46f * config.shadowDepth)
                    )
                }
                canvas.drawText(text, centerX, baselineY, paint)

                // Chromatic prism caustic bounce bottom-right
                if (prism > 0.05f || rim > 0.05f) {
                    val caustic = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.0f + rim * 1.5f
                        clearShadowLayer()
                        shader = LinearGradient(
                            0f, baselineY + fm.ascent,
                            canvas.width.toFloat(), baselineY + fm.descent,
                            intArrayOf(
                                adjustAlpha(Color.TRANSPARENT, 0f),
                                adjustAlpha(0xFF5CE1FF.toInt(), (0.32f + prism * 0.55f) * rim),
                                adjustAlpha(secondary, 0.65f * rim),
                                adjustAlpha(0xFFC084FC.toInt(), (0.20f + prism * 0.48f) * rim)
                            ),
                            floatArrayOf(0f, 0.45f, 0.78f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    val shift = 1.2f + prism * 1.4f
                    canvas.drawText(text, centerX + shift, baselineY + shift, caustic)
                }

                // Top-left bright specular meniscus highlight
                if (rim > 0.03f) {
                    val specular = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.2f + rim * 2.0f
                        clearShadowLayer()
                        shader = LinearGradient(
                            0f, baselineY + fm.ascent,
                            canvas.width.toFloat(), baselineY + fm.descent,
                            intArrayOf(
                                adjustAlpha(Color.WHITE, 0.96f * rim),
                                adjustAlpha(Color.WHITE, 0.16f * rim),
                                adjustAlpha(secondary, 0.50f * rim)
                            ),
                            floatArrayOf(0f, 0.48f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawText(text, centerX - 1.1f, baselineY - 1.1f, specular)
                }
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

                if (rim > 0.08f) {
                    val edge = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f
                        shader = null
                        color = adjustAlpha(Color.WHITE, 0.35f * rim)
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
