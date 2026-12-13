package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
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
        val rawW = (widthDp * density).coerceAtLeast(320f)
        val rawH = (heightDp * density).coerceAtLeast(200f)
        // Preserve exact widget aspect ratio while keeping ARGB_8888 safely within RemoteViews IPC limits
        val maxArea = 380_000f
        val areaScale = if (rawW * rawH > maxArea) sqrt(maxArea / (rawW * rawH)) else 1f
        val widthPx = (rawW * areaScale).toInt().coerceAtLeast(240)
        val heightPx = (rawH * areaScale).toInt().coerceAtLeast(160)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val hasCard = config.textureTarget != TextureTarget.DIGITS
        val pad = if (hasCard) 12f else 4f
        val cardRect = RectF(pad, pad, widthPx - pad, heightPx - pad)
        val cornerPx = (config.cardCornerRadiusDp * density * areaScale).coerceIn(12f, 64f)

        if (hasCard) {
            drawCardBackground(canvas, cardRect, cornerPx, config)
        }

        val cal = Calendar.getInstance()
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val displayHour = if (config.is24Hour) hour24 else hour12
        val hourText = if (config.leadingZero) String.format(Locale.US, "%02d", displayHour) else displayHour.toString()
        val minuteInt = cal.get(Calendar.MINUTE)
        val minuteText = String.format(Locale.US, "%02d", minuteInt)
        val secondInt = cal.get(Calendar.SECOND)
        val secondText = String.format(Locale.US, "%02d", secondInt)
        val amPmText = if (config.is24Hour || !config.showAmPm || config.clearClockMode) {
            ""
        } else if (hour24 < 12) "AM" else "PM"
        val showDateEffective = config.showDate && !config.clearClockMode
        val showSecondsEffective = config.showSeconds && !config.clearClockMode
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
        val applyDigitTexture = config.textureTarget != TextureTarget.CARD
        val innerPad = if (hasCard) 10f else 2f
        val userFontPx = (config.fontSizeSp * density * areaScale).coerceAtLeast(24f)

        when (config.layoutStyle) {
            ClockLayoutStyle.STACKED -> {
                val topReserve = if (showDateEffective || amPmText.isNotEmpty()) 44f else 4f
                val availH = (cardRect.height() - topReserve - innerPad * 2).coerceAtLeast(80f)
                val rowH = availH * 0.49f
                val centerX = if (showSecondsEffective) cardRect.centerX() - cardRect.width() * 0.11f else cardRect.centerX()
                val hourCenterY = cardRect.top + topReserve + innerPad + rowH * 0.50f
                val minCenterY = cardRect.top + topReserve + innerPad + availH - rowH * 0.50f
                val maxW = cardRect.width() * (if (showSecondsEffective) 0.72f else 0.96f)

                drawStyledText(
                    canvas = canvas,
                    text = hourText,
                    centerX = centerX,
                    centerY = hourCenterY,
                    maxWidth = maxW,
                    maxHeight = rowH * 0.96f,
                    baseTextSize = maxOf(userFontPx, rowH * 1.45f),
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
                    maxWidth = maxW,
                    maxHeight = rowH * 0.96f,
                    baseTextSize = maxOf(userFontPx, rowH * 1.45f),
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
                        centerX = cardRect.right - cardRect.width() * 0.14f,
                        centerY = minCenterY + rowH * 0.12f,
                        maxWidth = cardRect.width() * 0.24f,
                        maxHeight = rowH * 0.48f,
                        baseTextSize = rowH * 0.52f,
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
                    drawMetaText(canvas, meta, cardRect.centerX(), cardRect.top + 30f, primaryColor, 20f)
                }
            }

            ClockLayoutStyle.INLINE -> {
                val timeStr = if (showSecondsEffective) "$hourText:$minuteText:$secondText" else "$hourText:$minuteText"
                val bottomReserve = if (showDateEffective || amPmText.isNotEmpty()) 38f else 4f
                val availH = (cardRect.height() - bottomReserve - innerPad * 2).coerceAtLeast(60f)
                val targetCenterY = cardRect.top + innerPad + availH * 0.5f

                drawStyledText(
                    canvas = canvas,
                    text = timeStr,
                    centerX = cardRect.centerX(),
                    centerY = targetCenterY,
                    maxWidth = cardRect.width() * 0.96f,
                    maxHeight = availH * 0.96f,
                    baseTextSize = maxOf(userFontPx, availH * 1.45f),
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

            ClockLayoutStyle.HANDS -> {
                val bottomReserve = if (showDateEffective || amPmText.isNotEmpty()) 34f else 4f
                val availH = (cardRect.height() - bottomReserve - innerPad * 2).coerceAtLeast(80f)
                val radius = min(cardRect.width() * 0.48f, availH * 0.48f)
                val cx = cardRect.centerX()
                val cy = cardRect.top + innerPad + availH * 0.5f

                drawAnalogClockBitmap(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    radius = radius,
                    hour12 = hour12,
                    minuteInt = minuteInt,
                    secondInt = secondInt,
                    showSeconds = showSecondsEffective,
                    config = config,
                    applyTexture = applyDigitTexture
                )

                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, cardRect.centerX(), cardRect.bottom - 14f, primaryColor, 20f)
                }
            }
        }

        return bitmap
    }

    private fun drawAnalogClockBitmap(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        hour12: Int,
        minuteInt: Int,
        secondInt: Int,
        showSeconds: Boolean,
        config: ClockConfig,
        applyTexture: Boolean
    ) {
        val primary = config.primaryColorHex.toInt()
        val secondary = config.secondaryColorHex.toInt()
        val texture = if (applyTexture) config.textureType else ClockTextureType.SOLID
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val rim = config.specularRim.coerceIn(0f, 1f)
        val prism = config.chromaticDispersion.coerceIn(0f, 1f)
        val darkness = config.glassDarkness.coerceIn(0f, 1f)
        val blurPx = config.blurRadiusDp.coerceIn(2f, 28f)
        val shadedPrimary = shadeIntColor(primary, darkness)
        val shadedSecondary = if (config.useGradient) shadeIntColor(secondary, darkness) else shadedPrimary
        val angleRad = config.sheenAngleDeg * (PI / 180.0)
        val gx1 = cx - (cos(angleRad) * radius).toFloat()
        val gy1 = cy - (sin(angleRad) * radius).toFloat()
        val gx2 = cx + (cos(angleRad) * radius).toFloat()
        val gy2 = cy + (sin(angleRad) * radius).toFloat()

        val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val bezelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }

        when (texture) {
            ClockTextureType.SOLID -> {
                dialPaint.color = adjustAlpha(primary, 0.08f * alpha)
                canvas.drawCircle(cx, cy, radius, dialPaint)
                bezelPaint.color = adjustAlpha(primary, 0.42f + rim * 0.45f)
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
            ClockTextureType.GLASS -> {
                if (config.sheenEnabled) {
                    dialPaint.shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        intArrayOf(
                            adjustAlpha(shadedPrimary, (0.20f + darkness * 0.45f) * alpha),
                            adjustAlpha(shadeIntColor(0xFF101622.toInt(), darkness), (0.06f + darkness * 0.56f) * alpha),
                            adjustAlpha(shadedSecondary, (0.18f + darkness * 0.36f) * alpha)
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    dialPaint.shader = null
                    dialPaint.color = adjustAlpha(shadeIntColor(primary, (darkness + 0.25f).coerceIn(0f, 1f)), (0.18f + darkness * 0.48f) * alpha)
                }
                canvas.drawCircle(cx, cy, radius, dialPaint)
                if (config.sheenEnabled) {
                    val midBezelAlpha = if (config.useGradient) (0.22f + prism * 0.32f) * rim else 0.72f * rim
                    val bezelColors = if (prism > 0.03f) {
                        intArrayOf(
                            adjustAlpha(shadedPrimary, 0.92f * rim),
                            adjustAlpha(shadeIntColor(0xFF5CE1FF.toInt(), darkness * 0.85f), prism * 0.65f * rim),
                            adjustAlpha(shadeIntColor(0xFFC084FC.toInt(), darkness * 0.85f), prism * 0.55f * rim),
                            adjustAlpha(shadedSecondary, 0.78f * rim)
                        )
                    } else {
                        intArrayOf(
                            adjustAlpha(shadedPrimary, 0.92f * rim),
                            adjustAlpha(shadedPrimary, midBezelAlpha),
                            adjustAlpha(shadedSecondary, midBezelAlpha),
                            adjustAlpha(shadedSecondary, 0.78f * rim)
                        )
                    }
                    bezelPaint.shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        bezelColors,
                        floatArrayOf(0f, 0.4f, 0.72f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    bezelPaint.shader = null
                    bezelPaint.color = adjustAlpha(shadedPrimary, 0.86f * rim)
                }
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
            ClockTextureType.LIQUID_BEVEL -> {
                dialPaint.shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(
                        adjustAlpha(0xFF06090F.toInt(), (0.45f + darkness * 0.45f) * alpha),
                        adjustAlpha(shadeIntColor(0xFF1E293B.toInt(), darkness), (0.60f + darkness * 0.32f) * alpha),
                        adjustAlpha(shadedPrimary, 0.22f * alpha)
                    ),
                    floatArrayOf(0f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, radius, dialPaint)
                if (config.sheenEnabled) {
                    val bevelMidAlpha = if (config.useGradient) 0.18f * rim else 0.72f * rim
                    bezelPaint.shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        intArrayOf(
                            adjustAlpha(shadedPrimary, 0.95f * rim),
                            adjustAlpha(shadedPrimary, bevelMidAlpha),
                            adjustAlpha(shadedSecondary, 0.82f * rim)
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    bezelPaint.shader = null
                    bezelPaint.color = adjustAlpha(shadedPrimary, 0.86f * rim)
                }
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
            ClockTextureType.BLUR -> {
                dialPaint.color = adjustAlpha(secondary, 0.22f * alpha)
                dialPaint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                canvas.drawCircle(cx, cy, radius, dialPaint)
                bezelPaint.color = adjustAlpha(Color.WHITE, 0.34f * rim)
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
            ClockTextureType.MICA -> {
                dialPaint.shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(
                        adjustAlpha(secondary, 0.30f * alpha),
                        adjustAlpha(primary, 0.16f * alpha),
                        adjustAlpha(0xFF0E1420.toInt(), 0.55f * alpha)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, radius, dialPaint)
                bezelPaint.color = adjustAlpha(secondary, 0.45f * rim)
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
        }

        // 12 precision dial hour markers
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        for (i in 0 until 12) {
            val angleRad = (i * 30.0 - 90.0) * (PI / 180.0)
            val isQuarter = i % 3 == 0
            val outerR = radius * 0.88f
            val innerR = radius * (if (isQuarter) 0.72f else 0.79f)
            tickPaint.color = adjustAlpha(primary, (if (isQuarter) 0.90f else 0.45f) * alpha)
            tickPaint.strokeWidth = if (isQuarter) 6f else 3.2f
            canvas.drawLine(
                cx + (cos(angleRad) * innerR).toFloat(),
                cy + (sin(angleRad) * innerR).toFloat(),
                cx + (cos(angleRad) * outerR).toFloat(),
                cy + (sin(angleRad) * outerR).toFloat(),
                tickPaint
            )
        }

        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            color = adjustAlpha(primary, alpha)
            if (texture == ClockTextureType.BLUR) {
                maskFilter = BlurMaskFilter(blurPx * 0.45f, BlurMaskFilter.Blur.NORMAL)
            }
        }

        val hourAngleRad = (((hour12 % 12) + minuteInt / 60f) * 30f - 90f) * (PI / 180.0)
        handPaint.strokeWidth = 12f
        canvas.drawLine(
            cx,
            cy,
            cx + (cos(hourAngleRad) * radius * 0.50f).toFloat(),
            cy + (sin(hourAngleRad) * radius * 0.50f).toFloat(),
            handPaint
        )

        val minAngleRad = ((minuteInt + secondInt / 60f) * 6f - 90f) * (PI / 180.0)
        handPaint.strokeWidth = 8f
        canvas.drawLine(
            cx,
            cy,
            cx + (cos(minAngleRad) * radius * 0.74f).toFloat(),
            cy + (sin(minAngleRad) * radius * 0.74f).toFloat(),
            handPaint
        )

        if (showSeconds) {
            val secAngleRad = (secondInt * 6f - 90f) * (PI / 180.0)
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeCap = Paint.Cap.ROUND
                strokeWidth = 3.5f
                color = secondary
            }
            canvas.drawLine(
                cx - (cos(secAngleRad) * radius * 0.18f).toFloat(),
                cy - (sin(secAngleRad) * radius * 0.18f).toFloat(),
                cx + (cos(secAngleRad) * radius * 0.82f).toFloat(),
                cy + (sin(secAngleRad) * radius * 0.82f).toFloat(),
                secPaint
            )
        }

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (showSeconds) secondary else primary
        }
        canvas.drawCircle(cx, cy, 9f, capPaint)
    }

    private fun drawCardBackground(canvas: Canvas, rect: RectF, corner: Float, config: ClockConfig) {
        val primary = config.primaryColorHex.toInt()
        val secondary = config.secondaryColorHex.toInt()
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val blurPx = config.blurRadiusDp.coerceIn(2f, 28f) * 1.15f
        val prism = config.chromaticDispersion.coerceIn(0f, 1f)
        val rim = config.specularRim.coerceIn(0f, 1f)
        val darkness = config.glassDarkness.coerceIn(0f, 1f)
        val shadedPrimary = shadeIntColor(primary, darkness)
        val shadedSecondary = if (config.useGradient) shadeIntColor(secondary, darkness) else shadedPrimary
        val angleRad = config.sheenAngleDeg * (PI / 180.0)
        val gx1 = rect.centerX() - (cos(angleRad) * rect.width() * 0.5f).toFloat()
        val gy1 = rect.centerY() - (sin(angleRad) * rect.height() * 0.5f).toFloat()
        val gx2 = rect.centerX() + (cos(angleRad) * rect.width() * 0.5f).toFloat()
        val gy2 = rect.centerY() + (sin(angleRad) * rect.height() * 0.5f).toFloat()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        when (config.textureType) {
            ClockTextureType.SOLID -> {
                fillPaint.color = adjustAlpha(0xFF151C2B.toInt(), alpha.coerceAtLeast(0.85f))
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
            }
            ClockTextureType.GLASS -> {
                if (config.sheenEnabled) {
                    val midColor = if (prism > 0.03f) {
                        adjustAlpha(shadeIntColor(0xFF5CE1FF.toInt(), darkness * 0.85f), 0.14f * prism * alpha)
                    } else {
                        adjustAlpha(shadeIntColor(0xFF101622.toInt(), darkness * 0.6f), (0.06f + darkness * 0.58f) * alpha)
                    }
                    fillPaint.shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        intArrayOf(
                            adjustAlpha(shadedPrimary, (0.20f + darkness * 0.42f) * alpha),
                            adjustAlpha(shadeIntColor(0xFF101622.toInt(), darkness * 0.6f), (0.06f + darkness * 0.58f) * alpha),
                            midColor,
                            adjustAlpha(shadedSecondary, (0.18f + darkness * 0.36f) * alpha)
                        ),
                        floatArrayOf(0f, 0.42f, 0.72f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    fillPaint.shader = null
                    fillPaint.color = adjustAlpha(shadeIntColor(primary, (darkness + 0.25f).coerceIn(0f, 1f)), (0.20f + darkness * 0.48f) * alpha)
                }
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
            }
            ClockTextureType.LIQUID_BEVEL -> {
                fillPaint.shader = RadialGradient(
                    rect.centerX(), rect.centerY(), rect.width() * 0.7f,
                    intArrayOf(
                        adjustAlpha(0xFF06090F.toInt(), (0.42f + darkness * 0.46f) * alpha),
                        adjustAlpha(shadeIntColor(0xFF1A2538.toInt(), darkness), (0.58f + darkness * 0.34f) * alpha),
                        adjustAlpha(shadedPrimary, 0.22f * alpha)
                    ),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, corner, corner, fillPaint)

                // Soft inward bevel
                val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 18f + rim * 12f
                    if (config.sheenEnabled) {
                        shader = LinearGradient(
                            gx1, gy1, gx2, gy2,
                            adjustAlpha(shadedPrimary, 0.24f * rim),
                            adjustAlpha(shadedSecondary, 0.22f * rim),
                            Shader.TileMode.CLAMP
                        )
                    } else {
                        color = adjustAlpha(shadedPrimary, 0.16f * rim)
                    }
                    maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawRoundRect(rect, corner, corner, bevelPaint)
            }
            ClockTextureType.BLUR -> {
                val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        adjustAlpha(primary, 0.26f * alpha),
                        adjustAlpha(if (config.useGradient) secondary else primary, 0.28f * alpha),
                        Shader.TileMode.CLAMP
                    )
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawRoundRect(rect, corner, corner, frostPaint)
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
            strokeWidth = 2.2f + rim * 1.6f
            if (config.sheenEnabled) {
                val borderMidColor = if (config.textureType == ClockTextureType.GLASS && prism > 0.03f) {
                    adjustAlpha(shadeIntColor(0xFF7CE7FF.toInt(), darkness * 0.85f), prism * 0.58f * rim)
                } else {
                    val midAlpha = if (config.useGradient) 0.20f * rim else 0.76f * rim
                    adjustAlpha(shadedPrimary, midAlpha)
                }
                shader = LinearGradient(
                    gx1, gy1, gx2, gy2,
                    intArrayOf(
                        adjustAlpha(shadedPrimary, 0.94f * rim),
                        borderMidColor,
                        adjustAlpha(shadedSecondary, 0.78f * rim)
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            } else {
                color = adjustAlpha(shadedPrimary, 0.85f * rim)
            }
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
        if (text.isEmpty()) return
        val primary = config.primaryColorHex.toInt()
        val secondary = config.secondaryColorHex.toInt()
        val rim = config.specularRim.coerceIn(0f, 1f)
        val rimMargin = 2f + rim * 5f
        val safeW = (maxWidth - rimMargin * 2f).coerceAtLeast(16f)
        val safeH = (maxHeight - rimMargin * 2f).coerceAtLeast(16f)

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

        // Fit tightly to actual inked glyph bounds so the clock fills the full widget box
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val measuredW = maxOf(bounds.width().toFloat(), paint.measureText(text))
        val measuredH = bounds.height().toFloat().coerceAtLeast((paint.fontMetrics.descent - paint.fontMetrics.ascent) * 0.75f)
        if (measuredW > 0f && measuredH > 0f) {
            val scaleToFit = min(safeW / measuredW, safeH / measuredH)
            paint.textSize = (paint.textSize * scaleToFit).coerceAtLeast(12f)
        }
        paint.getTextBounds(text, 0, text.length, bounds)
        val finalW = maxOf(bounds.width().toFloat(), paint.measureText(text))
        val finalH = bounds.height().toFloat()
        if (finalW > safeW && finalW > 0f) {
            paint.textSize *= (safeW / finalW)
        }
        if (finalH > safeH && finalH > 0f) {
            paint.textSize *= (safeH / finalH)
        }
        paint.getTextBounds(text, 0, text.length, bounds)

        val fm = paint.fontMetrics
        val baselineY = if (bounds.height() > 0) {
            centerY - (bounds.top + bounds.bottom) / 2f
        } else {
            centerY - (fm.ascent + fm.descent) / 2f
        }

        val texture = if (applyTexture) config.textureType else ClockTextureType.SOLID
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val blurPx = config.blurRadiusDp.coerceIn(2f, 28f) * 0.85f
        val prism = config.chromaticDispersion.coerceIn(0f, 1f)
        val darkness = config.glassDarkness.coerceIn(0f, 1f)
        val shadedPrimary = shadeIntColor(primary, darkness)
        val shadedSecondary = if (config.useGradient) shadeIntColor(secondary, darkness) else shadedPrimary

        val topY = baselineY + bounds.top
        val botY = baselineY + bounds.bottom
        val midY = (topY + botY) / 2f
        val halfW = (bounds.width() * 0.52f).coerceAtLeast(32f)
        val halfH = ((botY - topY) * 0.54f).coerceAtLeast(24f)
        val angleRad = config.sheenAngleDeg * (PI / 180.0)
        val gx1 = centerX - (cos(angleRad) * halfW).toFloat()
        val gy1 = midY - (sin(angleRad) * halfH).toFloat()
        val gx2 = centerX + (cos(angleRad) * halfW).toFloat()
        val gy2 = midY + (sin(angleRad) * halfH).toFloat()

        when (texture) {
            ClockTextureType.SOLID -> {
                paint.style = Paint.Style.FILL
                if (config.useGradient) {
                    paint.shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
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
                if (config.sheenEnabled) {
                    val topAlpha = (alpha * (0.34f + darkness * 0.50f)).coerceIn(0.10f, 0.92f)
                    val midAlpha = (alpha * (0.08f + darkness * 0.62f)).coerceIn(0.03f, 0.88f)
                    val botAlpha = (alpha * (0.28f + darkness * 0.52f)).coerceIn(0.08f, 0.90f)
                    val coreMid = shadeIntColor(primary, (darkness + 0.45f).coerceIn(0f, 1f))
                    paint.shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        intArrayOf(
                            adjustAlpha(shadedPrimary, topAlpha),
                            adjustAlpha(coreMid, midAlpha),
                            adjustAlpha(shadedSecondary, botAlpha)
                        ),
                        floatArrayOf(0f, 0.48f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    paint.shader = null
                    val flatCore = shadeIntColor(primary, (darkness + 0.25f).coerceIn(0f, 1f))
                    paint.color = adjustAlpha(flatCore, (alpha * (0.22f + darkness * 0.56f)).coerceIn(0.08f, 0.92f))
                }
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        18f * config.shadowDepth,
                        0f,
                        6f * config.shadowDepth,
                        adjustAlpha(Color.BLACK, 0.46f * config.shadowDepth)
                    )
                }
                canvas.drawText(text, centerX, baselineY, paint)

                if (prism > 0.03f && rim > 0.05f) {
                    val prismCyan = shadeIntColor(0xFF5CE1FF.toInt(), darkness * 0.85f)
                    val prismViolet = shadeIntColor(0xFFC084FC.toInt(), darkness * 0.85f)
                    val caustic = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.0f + rim * 1.5f
                        clearShadowLayer()
                        shader = LinearGradient(
                            gx1, gy1, gx2, gy2,
                            intArrayOf(
                                adjustAlpha(Color.TRANSPARENT, 0f),
                                adjustAlpha(prismCyan, prism * 0.82f * rim),
                                adjustAlpha(shadedSecondary, 0.65f * rim),
                                adjustAlpha(prismViolet, prism * 0.72f * rim)
                            ),
                            floatArrayOf(0f, 0.45f, 0.78f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    val shift = 1.2f + prism * 1.4f
                    canvas.drawText(text, centerX + shift, baselineY + shift, caustic)
                }

                if (rim > 0.03f) {
                    val specular = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.2f + rim * 2.0f
                        clearShadowLayer()
                        if (config.sheenEnabled) {
                            val sliceMidAlpha = if (config.useGradient) 0.18f * rim else 0.75f * rim
                            shader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    adjustAlpha(shadedPrimary, 0.95f * rim),
                                    adjustAlpha(shadedPrimary, sliceMidAlpha),
                                    adjustAlpha(shadedSecondary, 0.78f * rim)
                                ),
                                floatArrayOf(0f, 0.48f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        } else {
                            shader = null
                            color = adjustAlpha(shadedPrimary, 0.85f * rim)
                        }
                    }
                    canvas.drawText(text, centerX - if (config.sheenEnabled) 1.1f else 0f, baselineY - if (config.sheenEnabled) 1.1f else 0f, specular)
                }
            }

            ClockTextureType.LIQUID_BEVEL -> {
                paint.style = Paint.Style.FILL
                if (config.sheenEnabled) {
                    val centerDark = adjustAlpha(0xFF06090F.toInt(), (0.36f + darkness * 0.56f) * alpha)
                    val edgeTintA = adjustAlpha(
                        shadeIntColor(primary, (0.35f + darkness * 0.60f).coerceIn(0f, 1f)),
                        (0.42f + darkness * 0.45f) * alpha
                    )
                    val edgeTintB = if (config.useGradient) {
                        adjustAlpha(
                            shadeIntColor(secondary, (0.25f + darkness * 0.65f).coerceIn(0f, 1f)),
                            (0.34f + darkness * 0.48f) * alpha
                        )
                    } else edgeTintA

                    paint.shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        intArrayOf(edgeTintA, centerDark, edgeTintB),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    paint.shader = null
                    paint.color = adjustAlpha(
                        shadeIntColor(0xFF0A0F18.toInt(), darkness),
                        (0.45f + darkness * 0.42f) * alpha
                    )
                }
                canvas.drawText(text, centerX, baselineY, paint)

                if (rim > 0.05f) {
                    val bevel = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 4.2f + rim * 3.2f
                        if (config.sheenEnabled) {
                            shader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    adjustAlpha(shadedPrimary, 0.28f * rim),
                                    adjustAlpha(Color.TRANSPARENT, 0f),
                                    adjustAlpha(shadedSecondary, 0.24f * rim)
                                ),
                                floatArrayOf(0f, 0.5f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        } else {
                            shader = null
                            color = adjustAlpha(shadedPrimary, 0.20f * rim)
                        }
                    }
                    canvas.drawText(text, centerX, baselineY, bevel)

                    val edge = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.8f + rim * 1.4f
                        if (config.sheenEnabled) {
                            val midAlpha = if (config.useGradient) 0.18f * rim else 0.72f * rim
                            shader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    adjustAlpha(shadedPrimary, 0.96f * rim),
                                    adjustAlpha(shadedPrimary, midAlpha),
                                    adjustAlpha(shadedSecondary, 0.42f * rim),
                                    adjustAlpha(shadedPrimary, 0.88f * rim)
                                ),
                                floatArrayOf(0f, 0.42f, 0.72f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        } else {
                            shader = null
                            color = adjustAlpha(shadedPrimary, 0.86f * rim)
                        }
                    }
                    canvas.drawText(text, centerX, baselineY, edge)
                }
            }

            ClockTextureType.BLUR -> {
                val frostPaint = Paint(paint).apply {
                    style = Paint.Style.FILL
                    shader = LinearGradient(
                        gx1, gy1, gx2, gy2,
                        adjustAlpha(primary, 0.72f * alpha),
                        adjustAlpha(if (config.useGradient) secondary else primary, 0.65f * alpha),
                        Shader.TileMode.CLAMP
                    )
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, centerX, baselineY, frostPaint)

                if (rim > 0.1f) {
                    val edge = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.2f
                        color = adjustAlpha(Color.WHITE, 0.22f * rim)
                    }
                    canvas.drawText(text, centerX, baselineY, edge)
                }
            }

            ClockTextureType.MICA -> {
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    gx1, gy1, gx2, gy2,
                    adjustAlpha(primary, alpha * 0.8f),
                    adjustAlpha(if (config.useGradient) secondary else primary, alpha * 0.58f),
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

    private fun shadeIntColor(color: Int, darkness: Float): Int {
        val d = darkness.coerceIn(0f, 1f) * 0.90f
        val r = (Color.red(color) * (1f - d) + 6f * d).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * (1f - d) + 9f * d).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * (1f - d) + 15f * d).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }
}
