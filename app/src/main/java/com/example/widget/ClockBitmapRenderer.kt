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
import com.example.ui.ClockColorEngine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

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

        // Strictly Digits-only mode (no card background ever drawn)
        val pad = 4f
        val clockRect = RectF(pad, pad, widthPx - pad, heightPx - pad)

        val (adaptivePrimary, adaptiveSecondary) = ClockColorEngine.resolveAdaptiveColors(context)
        val colorStops = ClockColorEngine.resolveColorStops(config, adaptivePrimary, adaptiveSecondary)
        val resolvedPrimary = ClockColorEngine.resolvePrimaryTint(config, adaptivePrimary)
        val resolvedSecondary = ClockColorEngine.resolveSecondaryTint(config, adaptiveSecondary)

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
        val dateText = SimpleDateFormat(config.dateFormatStyle.pattern, Locale.getDefault()).format(cal.time)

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
        val pxScale = (density * areaScale).coerceAtLeast(1f)
        val innerPad = (config.widgetInnerPaddingDp * pxScale).coerceAtLeast(0f)
        val userFontPx = (config.fontSizeSp * pxScale).coerceAtLeast(24f)

        canvas.save()
        if (abs(config.clockTiltDeg) > 0.05f) {
            canvas.rotate(config.clockTiltDeg, clockRect.centerX(), clockRect.centerY())
        }

        if (config.sheenEnabled && (abs(config.sheenOffsetX) > 0.04f || abs(config.sheenOffsetY) > 0.04f || config.sheenSpread > 1.05f)) {
            drawExternalSheenBloomBitmap(
                canvas = canvas,
                clockRect = clockRect,
                config = config,
                resolvedPrimary = resolvedPrimary,
                resolvedSecondary = resolvedSecondary
            )
        }

        when (config.layoutStyle) {
            ClockLayoutStyle.STACKED -> {
                val topReserve = if (showDateEffective || amPmText.isNotEmpty()) 44f else 4f
                val availH = (clockRect.height() - topReserve - innerPad * 2).coerceAtLeast(80f)
                val rowH = availH * 0.49f
                val centerX = if (showSecondsEffective) clockRect.centerX() - clockRect.width() * 0.11f else clockRect.centerX()
                val hourCenterY = clockRect.top + topReserve + innerPad + rowH * 0.50f
                val minCenterY = clockRect.top + topReserve + innerPad + availH - rowH * 0.50f
                val maxW = clockRect.width() * (if (showSecondsEffective) 0.72f else 0.96f)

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
                    colorStops = colorStops,
                    resolvedPrimary = resolvedPrimary,
                    resolvedSecondary = resolvedSecondary,
                    pxScale = pxScale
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
                    colorStops = colorStops,
                    resolvedPrimary = resolvedPrimary,
                    resolvedSecondary = resolvedSecondary,
                    pxScale = pxScale
                )
                if (showSecondsEffective) {
                    val secRatio = config.secondsScale.coerceIn(0.22f, 0.68f)
                    drawStyledText(
                        canvas = canvas,
                        text = ":$secondText",
                        centerX = clockRect.right - clockRect.width() * 0.14f,
                        centerY = minCenterY + rowH * 0.12f,
                        maxWidth = clockRect.width() * 0.24f,
                        maxHeight = rowH * (secRatio + 0.16f).coerceAtMost(0.85f),
                        baseTextSize = rowH * (secRatio + 0.20f),
                        typeface = typeface,
                        glyphScaleX = glyphScaleX,
                        supportsVariableAxes = supportsVariableAxes,
                        config = config,
                        colorStops = colorStops,
                        resolvedPrimary = resolvedPrimary,
                        resolvedSecondary = resolvedSecondary,
                        pxScale = pxScale
                    )
                }
                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, clockRect.centerX(), clockRect.top + 30f, resolvedPrimary, 20f)
                }
            }

            ClockLayoutStyle.INLINE -> {
                val timeStr = if (showSecondsEffective) "$hourText:$minuteText:$secondText" else "$hourText:$minuteText"
                val bottomReserve = if (showDateEffective || amPmText.isNotEmpty()) 38f else 4f
                val availH = (clockRect.height() - bottomReserve - innerPad * 2).coerceAtLeast(60f)
                val targetCenterY = clockRect.top + innerPad + availH * 0.5f

                drawStyledText(
                    canvas = canvas,
                    text = timeStr,
                    centerX = clockRect.centerX(),
                    centerY = targetCenterY,
                    maxWidth = clockRect.width() * 0.96f,
                    maxHeight = availH * 0.96f,
                    baseTextSize = maxOf(userFontPx, availH * 1.45f),
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    config = config,
                    colorStops = colorStops,
                    resolvedPrimary = resolvedPrimary,
                    resolvedSecondary = resolvedSecondary,
                    pxScale = pxScale
                )
                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, clockRect.centerX(), clockRect.bottom - 18f, resolvedPrimary, 22f)
                }
            }

            ClockLayoutStyle.HANDS -> {
                val bottomReserve = if (showDateEffective || amPmText.isNotEmpty()) 34f else 4f
                val availH = (clockRect.height() - bottomReserve - innerPad * 2).coerceAtLeast(80f)
                val radius = min(clockRect.width() * 0.48f, availH * 0.48f)
                val cx = clockRect.centerX()
                val cy = clockRect.top + innerPad + availH * 0.5f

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
                    colorStops = colorStops,
                    resolvedPrimary = resolvedPrimary,
                    resolvedSecondary = resolvedSecondary
                )

                if (showDateEffective || amPmText.isNotEmpty()) {
                    val meta = listOfNotNull(
                        if (showDateEffective) dateText else null,
                        amPmText.ifEmpty { null }
                    ).joinToString(" • ")
                    drawMetaText(canvas, meta, clockRect.centerX(), clockRect.bottom - 14f, resolvedPrimary, 20f)
                }
            }
        }

        canvas.restore()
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
        colorStops: IntArray,
        resolvedPrimary: Int,
        resolvedSecondary: Int
    ) {
        val texture = config.textureType
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val rim = config.specularRim.coerceIn(0f, 1f)
        val prism = config.chromaticDispersion.coerceIn(0f, 1f)
        val darkness = config.glassDarkness.coerceIn(0f, 1f)
        val blurPx = config.blurRadiusDp.coerceIn(2f, 28f)
        val shadedPrimary = shadeIntColor(resolvedPrimary, darkness)
        val shadedSecondary = shadeIntColor(resolvedSecondary, darkness)
        val sheenGeom = ClockColorEngine.computeSheenGeometry(cx, cy, radius * 2f, radius * 2f, config)

        val rimScale = (config.rimStrokeWidthDp / 2f).coerceIn(0.25f, 4f)
        val bevelScale = (config.bevelDepthDp / 10f).coerceIn(0.2f, 2.8f)
        val coreContrast = config.glassCoreContrast.coerceIn(0f, 1f)
        val tintMix = config.frostTintStrength.coerceIn(0f, 1f)
        val handScale = config.handThicknessScale.coerceIn(0.4f, 2.2f)
        val ticksAlpha = config.dialTicksAlpha.coerceIn(0f, 1f)
        val flare = config.cornerFlareIntensity.coerceIn(0f, 1f)

        val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val bezelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f * rimScale
        }

        when (texture) {
            ClockTextureType.SOLID -> {
                dialPaint.color = adjustAlpha(resolvedPrimary, 0.08f * alpha)
                canvas.drawCircle(cx, cy, radius, dialPaint)
                bezelPaint.color = adjustAlpha(resolvedPrimary, 0.42f + rim * 0.45f)
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
            ClockTextureType.GLASS -> {
                dialPaint.shader = ClockColorEngine.buildShader(
                    centerX = cx,
                    centerY = cy,
                    spanW = radius * 2f,
                    spanH = radius * 2f,
                    config = config,
                    stops = colorStops,
                    alphaMultiplier = (0.14f + darkness * 0.42f) * alpha,
                    darkness = darkness * 0.85f
                )
                canvas.drawCircle(cx, cy, radius, dialPaint)

                if (config.sheenEnabled) {
                    val meniscusColors = intArrayOf(
                        adjustAlpha(Color.WHITE, (0.32f * alpha * (1f - coreContrast * 0.5f)).coerceIn(0.05f, 0.45f)),
                        Color.TRANSPARENT,
                        adjustAlpha(shadedSecondary, 0.22f * alpha)
                    )
                    val meniscus = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        shader = if (sheenGeom.isOffCenter) {
                            ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = meniscusColors,
                                positions = floatArrayOf(0f, 0.52f, 1f)
                            )
                        } else {
                            LinearGradient(
                                cx, cy - radius, cx, cy + radius,
                                meniscusColors,
                                floatArrayOf(0f, 0.52f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                    }
                    canvas.drawCircle(cx, cy, radius, meniscus)
                }

                if (config.sheenEnabled && prism > 0.03f && rim > 0.05f) {
                    val causticBezel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 3.2f * rimScale
                        shader = ClockColorEngine.buildSheenRimShader(
                            geom = sheenGeom,
                            colors = intArrayOf(
                                Color.TRANSPARENT,
                                adjustAlpha(shadeIntColor(0xFF5CE1FF.toInt(), darkness * 0.75f), prism * 0.82f * rim),
                                adjustAlpha(shadeIntColor(0xFFC084FC.toInt(), darkness * 0.75f), prism * 0.72f * rim)
                            ),
                            positions = floatArrayOf(0f, 0.48f, 1f)
                        )
                    }
                    canvas.drawCircle(cx + 1.5f, cy + 1.5f, radius, causticBezel)
                }

                if (config.sheenEnabled) {
                    bezelPaint.shader = ClockColorEngine.buildSheenRimShader(
                        geom = sheenGeom,
                        colors = intArrayOf(
                            adjustAlpha(Color.WHITE, 0.95f * rim),
                            adjustAlpha(shadedPrimary, 0.22f * rim),
                            Color.TRANSPARENT,
                            adjustAlpha(shadedSecondary, 0.82f * rim)
                        ),
                        positions = floatArrayOf(0f, 0.34f, 0.62f, 1f)
                    )
                } else {
                    bezelPaint.shader = null
                    bezelPaint.color = adjustAlpha(shadedPrimary, 0.86f * rim)
                }
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
            ClockTextureType.LIQUID_BEVEL -> {
                dialPaint.shader = ClockColorEngine.buildShader(
                    centerX = cx,
                    centerY = cy,
                    spanW = radius * 2f,
                    spanH = radius * 2f,
                    config = config,
                    stops = colorStops,
                    alphaMultiplier = (0.46f + darkness * 0.44f) * alpha,
                    darkness = (0.45f + coreContrast * 0.45f).coerceIn(0f, 1f)
                )
                canvas.drawCircle(cx, cy, radius, dialPaint)

                if (config.sheenEnabled) {
                    val facetHalf = (radius * 0.42f * config.sheenSpread.coerceIn(0.35f, 2.5f)).coerceAtLeast(18f)
                    val fx = cx + (sheenGeom.originX - cx) * 0.35f
                    val fy = cy + (sheenGeom.originY - cy) * 0.35f
                    val facetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        shader = if (sheenGeom.isOutsideClock) {
                            ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = intArrayOf(
                                    adjustAlpha(Color.WHITE, 0.24f * rim * alpha),
                                    adjustAlpha(shadedPrimary, 0.28f * alpha),
                                    Color.TRANSPARENT
                                ),
                                positions = floatArrayOf(0f, 0.46f, 1f)
                            )
                        } else {
                            LinearGradient(
                                fx - facetHalf, fy - facetHalf * 0.6f,
                                fx + facetHalf, fy + facetHalf * 0.6f,
                                intArrayOf(
                                    Color.TRANSPARENT,
                                    adjustAlpha(shadedPrimary, 0.28f * alpha),
                                    adjustAlpha(Color.WHITE, 0.22f * rim * alpha),
                                    Color.TRANSPARENT
                                ),
                                floatArrayOf(0f, 0.42f, 0.52f, 1f),
                                Shader.TileMode.MIRROR
                            )
                        }
                    }
                    canvas.drawCircle(cx, cy, radius, facetPaint)

                    val chamferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (8f * bevelScale).coerceAtLeast(3f)
                        shader = ClockColorEngine.buildSheenRimShader(
                            geom = sheenGeom,
                            colors = intArrayOf(
                                adjustAlpha(shadedPrimary, 0.30f * rim),
                                Color.TRANSPARENT,
                                adjustAlpha(shadedSecondary, 0.26f * rim)
                            ),
                            positions = floatArrayOf(0f, 0.5f, 1f)
                        )
                    }
                    canvas.drawCircle(cx, cy, (radius - 6f).coerceAtLeast(8f), chamferPaint)
                }

                bezelPaint.shader = if (config.sheenEnabled) {
                    ClockColorEngine.buildSheenRimShader(
                        geom = sheenGeom,
                        colors = intArrayOf(
                            adjustAlpha(Color.WHITE, 0.98f * rim),
                            adjustAlpha(shadedPrimary, 0.24f * rim),
                            adjustAlpha(shadedSecondary, 0.58f * rim),
                            adjustAlpha(Color.WHITE, 0.90f * rim)
                        ),
                        positions = floatArrayOf(0f, 0.38f, 0.70f, 1f)
                    )
                } else {
                    null
                }
                if (bezelPaint.shader == null) {
                    bezelPaint.color = adjustAlpha(shadedPrimary, 0.86f * rim)
                }
                canvas.drawCircle(cx, cy, radius, bezelPaint)

                if (config.sheenEnabled && flare > 0.08f) {
                    drawDiamondStarFlareBitmap(
                        canvas = canvas,
                        cx = cx - radius * 0.68f + (sheenGeom.originX - cx) * 0.25f,
                        cy = cy - radius * 0.68f + (sheenGeom.originY - cy) * 0.25f,
                        radius = 12f + flare * 12f,
                        color = adjustAlpha(Color.WHITE, 0.88f * rim * flare)
                    )
                }
            }
            ClockTextureType.BLUR -> {
                val frostStops = colorStops.map { blendIntColors(Color.WHITE, it, tintMix) }.toIntArray()
                dialPaint.shader = ClockColorEngine.buildShader(
                    centerX = cx,
                    centerY = cy,
                    spanW = radius * 2f,
                    spanH = radius * 2f,
                    config = config,
                    stops = frostStops,
                    alphaMultiplier = (0.18f + tintMix * 0.22f) * alpha
                )
                dialPaint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                canvas.drawCircle(cx, cy, radius, dialPaint)
                bezelPaint.color = adjustAlpha(Color.WHITE, 0.34f * rim)
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
            ClockTextureType.MICA -> {
                dialPaint.shader = ClockColorEngine.buildShader(
                    centerX = cx,
                    centerY = cy,
                    spanW = radius * 2f,
                    spanH = radius * 2f,
                    config = config,
                    stops = colorStops,
                    alphaMultiplier = 0.28f * alpha,
                    darkness = config.micaDarkVeil.coerceIn(0f, 1f) * 0.35f
                )
                canvas.drawCircle(cx, cy, radius, dialPaint)
                bezelPaint.color = adjustAlpha(resolvedSecondary, 0.45f * rim)
                canvas.drawCircle(cx, cy, radius, bezelPaint)
            }
        }

        // 12 precision dial hour markers
        if (ticksAlpha > 0.02f) {
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
            for (i in 0 until 12) {
                val angle = (i * 30.0 - 90.0) * (PI / 180.0)
                val isQuarter = i % 3 == 0
                val outerR = radius * 0.88f
                val innerR = radius * (if (isQuarter) 0.72f else 0.79f)
                tickPaint.color = adjustAlpha(resolvedPrimary, (if (isQuarter) ticksAlpha else ticksAlpha * 0.50f) * alpha)
                tickPaint.strokeWidth = if (isQuarter) 6f else 3.2f
                canvas.drawLine(
                    cx + (cos(angle) * innerR).toFloat(),
                    cy + (sin(angle) * innerR).toFloat(),
                    cx + (cos(angle) * outerR).toFloat(),
                    cy + (sin(angle) * outerR).toFloat(),
                    tickPaint
                )
            }
        }

        val handAlpha = when (texture) {
            ClockTextureType.GLASS -> 0.88f * alpha
            ClockTextureType.LIQUID_BEVEL -> 0.92f * alpha
            ClockTextureType.BLUR -> 0.62f * alpha
            ClockTextureType.MICA -> 0.86f * alpha
            ClockTextureType.SOLID -> alpha
        }
        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            shader = ClockColorEngine.buildShader(
                centerX = cx,
                centerY = cy,
                spanW = radius * 1.6f,
                spanH = radius * 1.6f,
                config = config,
                stops = colorStops,
                alphaMultiplier = handAlpha,
                darkness = if (texture == ClockTextureType.GLASS || texture == ClockTextureType.LIQUID_BEVEL) darkness * 0.6f else 0f
            )
            if (texture == ClockTextureType.BLUR) {
                maskFilter = BlurMaskFilter(blurPx * 0.45f, BlurMaskFilter.Blur.NORMAL)
            }
        }

        val hourAngleRad = (((hour12 % 12) + minuteInt / 60f) * 30f - 90f) * (PI / 180.0)
        handPaint.strokeWidth = 12f * handScale
        canvas.drawLine(
            cx,
            cy,
            cx + (cos(hourAngleRad) * radius * 0.50f).toFloat(),
            cy + (sin(hourAngleRad) * radius * 0.50f).toFloat(),
            handPaint
        )

        val minAngleRad = ((minuteInt + secondInt / 60f) * 6f - 90f) * (PI / 180.0)
        handPaint.strokeWidth = 8f * handScale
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
                strokeWidth = 3.5f * handScale
                color = resolvedSecondary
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
            color = if (showSeconds) resolvedSecondary else resolvedPrimary
        }
        canvas.drawCircle(cx, cy, 9f, capPaint)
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
        colorStops: IntArray,
        resolvedPrimary: Int,
        resolvedSecondary: Int,
        pxScale: Float = 1f
    ) {
        if (text.isEmpty()) return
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

        val texture = config.textureType
        val alpha = config.translucency.coerceIn(0.2f, 1f)
        val blurPx = config.blurRadiusDp.coerceIn(2f, 28f) * 0.85f
        val prism = config.chromaticDispersion.coerceIn(0f, 1f)
        val darkness = config.glassDarkness.coerceIn(0f, 1f)
        val shadedPrimary = shadeIntColor(resolvedPrimary, darkness)
        val shadedSecondary = shadeIntColor(resolvedSecondary, darkness)

        val topY = baselineY + bounds.top
        val botY = baselineY + bounds.bottom
        val midY = (topY + botY) / 2f
        val spanW = (bounds.width().toFloat() * 1.04f).coerceAtLeast(64f)
        val spanH = (botY - topY).coerceAtLeast(48f)
        val sheenGeom = ClockColorEngine.computeSheenGeometry(centerX, midY, spanW, spanH, config)

        val rimScale = (config.rimStrokeWidthDp / 2f).coerceIn(0.25f, 4f)
        val bevelScale = (config.bevelDepthDp / 10f).coerceIn(0.2f, 2.8f)
        val coreContrast = config.glassCoreContrast.coerceIn(0f, 1f)
        val tintMix = config.frostTintStrength.coerceIn(0f, 1f)
        val shadowBaseColor = config.shadowColorHex.toInt()
        val flare = config.cornerFlareIntensity.coerceIn(0f, 1f)

        when (texture) {
            ClockTextureType.SOLID -> {
                if (config.solidOutlineWidthDp >= 0.25f) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = config.solidOutlineWidthDp * pxScale
                } else {
                    paint.style = Paint.Style.FILL
                }
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        (14f * config.shadowDepth).coerceAtLeast(0.5f),
                        config.shadowOffsetXDp * pxScale * config.shadowDepth,
                        config.shadowOffsetYDp * pxScale * config.shadowDepth,
                        adjustAlpha(shadowBaseColor, 0.42f * config.shadowDepth)
                    )
                }
                paint.shader = ClockColorEngine.buildShader(
                    centerX = centerX,
                    centerY = midY,
                    spanW = spanW,
                    spanH = spanH,
                    config = config,
                    stops = colorStops,
                    alphaMultiplier = alpha
                )
                canvas.drawText(text, centerX, baselineY, paint)
            }

            ClockTextureType.GLASS -> {
                // 1. Watery translucent iOS 26 Liquid Glass core tinted with ColorEngine
                paint.style = Paint.Style.FILL
                paint.shader = ClockColorEngine.buildShader(
                    centerX = centerX,
                    centerY = midY,
                    spanW = spanW,
                    spanH = spanH,
                    config = config,
                    stops = colorStops,
                    alphaMultiplier = (alpha * (0.18f + darkness * 0.44f)).coerceIn(0.08f, 0.88f),
                    darkness = darkness * 0.85f
                )
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        (18f * config.shadowDepth).coerceAtLeast(0.5f),
                        config.shadowOffsetXDp * pxScale * config.shadowDepth,
                        config.shadowOffsetYDp * pxScale * config.shadowDepth,
                        adjustAlpha(shadowBaseColor, 0.46f * config.shadowDepth)
                    )
                }
                canvas.drawText(text, centerX, baselineY, paint)

                // 2. Internal curved meniscus catchlight
                if (config.sheenEnabled) {
                    val meniscusColors = intArrayOf(
                        adjustAlpha(Color.WHITE, (0.36f * alpha * (1f - coreContrast * 0.50f)).coerceIn(0.05f, 0.48f)),
                        Color.TRANSPARENT,
                        adjustAlpha(shadedSecondary, 0.24f * alpha)
                    )
                    val meniscus = Paint(paint).apply {
                        clearShadowLayer()
                        shader = if (sheenGeom.isOffCenter) {
                            ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = meniscusColors,
                                positions = floatArrayOf(0f, 0.52f, 1f)
                            )
                        } else {
                            LinearGradient(
                                centerX, topY,
                                centerX, botY,
                                meniscusColors,
                                floatArrayOf(0f, 0.50f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                    }
                    canvas.drawText(text, centerX, baselineY, meniscus)
                }

                // 3. Chromatic caustic edge dispersion
                if (prism > 0.03f && rim > 0.05f) {
                    val prismCyan = shadeIntColor(0xFF5CE1FF.toInt(), darkness * 0.75f)
                    val prismViolet = shadeIntColor(0xFFC084FC.toInt(), darkness * 0.75f)
                    val caustic = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (1.7f + rim * 1.4f) * rimScale
                        clearShadowLayer()
                        shader = ClockColorEngine.buildSheenRimShader(
                            geom = sheenGeom,
                            colors = intArrayOf(
                                Color.TRANSPARENT,
                                adjustAlpha(prismCyan, prism * 0.85f * rim),
                                adjustAlpha(shadedSecondary, 0.62f * rim),
                                adjustAlpha(prismViolet, prism * 0.76f * rim)
                            ),
                            positions = floatArrayOf(0f, 0.42f, 0.75f, 1f)
                        )
                    }
                    val shift = 1.1f + prism * 1.4f
                    canvas.drawText(text, centerX + shift, baselineY + shift, caustic)
                }

                // 4. Inner glossy droplet highlight + outer crisp specular rim
                if (rim > 0.03f) {
                    if (config.sheenEnabled) {
                        val innerDroplet = Paint(paint).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = (1.4f + rim * 1.2f) * rimScale
                            clearShadowLayer()
                            shader = null
                            color = adjustAlpha(Color.WHITE, 0.26f * rim)
                        }
                        canvas.drawText(text, centerX - 1.3f, baselineY - 1.5f, innerDroplet)
                    }
                    val specular = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (2.1f + rim * 2.1f) * rimScale
                        clearShadowLayer()
                        if (config.sheenEnabled) {
                            shader = ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = intArrayOf(
                                    adjustAlpha(Color.WHITE, 0.96f * rim),
                                    adjustAlpha(shadedPrimary, 0.20f * rim),
                                    Color.TRANSPARENT,
                                    adjustAlpha(shadedSecondary, 0.84f * rim)
                                ),
                                positions = floatArrayOf(0f, 0.34f, 0.62f, 1f)
                            )
                        } else {
                            shader = null
                            color = adjustAlpha(shadedPrimary, 0.85f * rim)
                        }
                    }
                    val off = if (config.sheenEnabled) 0.9f else 0f
                    canvas.drawText(text, centerX - off, baselineY - off, specular)
                }
            }

            ClockTextureType.LIQUID_BEVEL -> {
                // 1. Deep smoked obsidian crystal base
                paint.style = Paint.Style.FILL
                paint.shader = ClockColorEngine.buildShader(
                    centerX = centerX,
                    centerY = midY,
                    spanW = spanW,
                    spanH = spanH,
                    config = config,
                    stops = colorStops,
                    alphaMultiplier = (0.48f + darkness * 0.44f) * alpha,
                    darkness = (0.45f + coreContrast * 0.45f).coerceIn(0f, 1f)
                )
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        (16f * config.shadowDepth).coerceAtLeast(0.5f),
                        config.shadowOffsetXDp * pxScale * config.shadowDepth,
                        config.shadowOffsetYDp * pxScale * config.shadowDepth,
                        adjustAlpha(shadowBaseColor, 0.42f * config.shadowDepth)
                    )
                }
                canvas.drawText(text, centerX, baselineY, paint)

                // 2. Mirrored diagonal diamond facet slice
                if (config.sheenEnabled) {
                    val facetHalf = (spanH * 0.28f * config.sheenSpread.coerceIn(0.35f, 2.5f)).coerceAtLeast(18f)
                    val fx = centerX + (sheenGeom.originX - centerX) * 0.35f
                    val fy = midY + (sheenGeom.originY - midY) * 0.35f
                    val facet = Paint(paint).apply {
                        clearShadowLayer()
                        shader = if (sheenGeom.isOutsideClock) {
                            ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = intArrayOf(
                                    adjustAlpha(Color.WHITE, 0.32f * rim * alpha),
                                    adjustAlpha(shadedPrimary, 0.28f * alpha),
                                    Color.TRANSPARENT
                                ),
                                positions = floatArrayOf(0f, 0.46f, 1f)
                            )
                        } else {
                            LinearGradient(
                                fx - facetHalf, fy - facetHalf * 0.6f,
                                fx + facetHalf, fy + facetHalf * 0.6f,
                                intArrayOf(
                                    Color.TRANSPARENT,
                                    adjustAlpha(shadedPrimary, 0.34f * alpha),
                                    adjustAlpha(Color.WHITE, 0.28f * rim * alpha),
                                    Color.TRANSPARENT
                                ),
                                floatArrayOf(0f, 0.42f, 0.52f, 1f),
                                Shader.TileMode.MIRROR
                            )
                        }
                    }
                    canvas.drawText(text, centerX, baselineY, facet)
                }

                // 3. Sculpted chamfer bevel + razor crystal edge + 4-point starburst glints
                if (rim > 0.05f) {
                    val bevel = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (4.6f + rim * 3.6f) * bevelScale
                        clearShadowLayer()
                        shader = ClockColorEngine.buildSheenRimShader(
                            geom = sheenGeom,
                            colors = intArrayOf(
                                adjustAlpha(shadedPrimary, 0.34f * rim),
                                Color.TRANSPARENT,
                                adjustAlpha(shadedSecondary, 0.30f * rim)
                            ),
                            positions = floatArrayOf(0f, 0.5f, 1f)
                        )
                    }
                    canvas.drawText(text, centerX, baselineY, bevel)

                    val edge = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (1.9f + rim * 1.5f) * rimScale
                        clearShadowLayer()
                        if (config.sheenEnabled) {
                            shader = ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = intArrayOf(
                                    adjustAlpha(Color.WHITE, 0.98f * rim),
                                    adjustAlpha(shadedPrimary, 0.24f * rim),
                                    adjustAlpha(shadedSecondary, 0.58f * rim),
                                    adjustAlpha(Color.WHITE, 0.90f * rim)
                                ),
                                positions = floatArrayOf(0f, 0.38f, 0.70f, 1f)
                            )
                        } else {
                            shader = null
                            color = adjustAlpha(shadedPrimary, 0.86f * rim)
                        }
                    }
                    canvas.drawText(text, centerX, baselineY, edge)

                    if (config.sheenEnabled && flare > 0.08f) {
                        val flareShiftX = config.sheenOffsetX.coerceIn(-2f, 2f) * spanW * 0.14f
                        val flareShiftY = config.sheenOffsetY.coerceIn(-2f, 2f) * spanH * 0.16f
                        drawDiamondStarFlareBitmap(
                            canvas = canvas,
                            cx = centerX - (spanW * 0.22f) + flareShiftX,
                            cy = topY + spanH * 0.14f + flareShiftY,
                            radius = 9f + flare * 11f,
                            color = adjustAlpha(Color.WHITE, 0.88f * rim * flare)
                        )
                        drawDiamondStarFlareBitmap(
                            canvas = canvas,
                            cx = centerX + (spanW * 0.22f) + flareShiftX * 0.5f,
                            cy = botY - spanH * 0.14f + flareShiftY * 0.5f,
                            radius = 7f + flare * 9f,
                            color = adjustAlpha(resolvedSecondary, 0.78f * rim * flare)
                        )
                    }
                }
            }

            ClockTextureType.BLUR -> {
                val frostStops = colorStops.map { blendIntColors(Color.WHITE, it, tintMix) }.toIntArray()
                val frostPaint = Paint(paint).apply {
                    style = Paint.Style.FILL
                    shader = ClockColorEngine.buildShader(
                        centerX = centerX,
                        centerY = midY,
                        spanW = spanW,
                        spanH = spanH,
                        config = config,
                        stops = frostStops,
                        alphaMultiplier = 0.72f * alpha
                    )
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, centerX, baselineY, frostPaint)

                if (rim > 0.1f) {
                    val edge = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.2f * rimScale
                        color = adjustAlpha(Color.WHITE, 0.24f * rim)
                    }
                    canvas.drawText(text, centerX, baselineY, edge)
                }
            }

            ClockTextureType.MICA -> {
                paint.style = Paint.Style.FILL
                paint.shader = ClockColorEngine.buildShader(
                    centerX = centerX,
                    centerY = midY,
                    spanW = spanW,
                    spanH = spanH,
                    config = config,
                    stops = colorStops,
                    alphaMultiplier = (alpha * 0.84f).coerceIn(0.25f, 0.95f),
                    darkness = config.micaDarkVeil * 0.25f
                )
                if (config.shadowDepth > 0.05f) {
                    val micaShadow = if (config.shadowColorHex == 0xFF000000L) resolvedSecondary else shadowBaseColor
                    paint.setShadowLayer(
                        (14f * config.shadowDepth).coerceAtLeast(0.5f),
                        config.shadowOffsetXDp * pxScale * config.shadowDepth,
                        config.shadowOffsetYDp * pxScale * config.shadowDepth,
                        adjustAlpha(micaShadow, 0.42f * config.shadowDepth)
                    )
                }
                canvas.drawText(text, centerX, baselineY, paint)

                if (rim > 0.08f) {
                    val edge = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (1.5f + config.mineralGrain * 1.2f) * rimScale
                        clearShadowLayer()
                        shader = null
                        color = adjustAlpha(Color.WHITE, 0.34f * rim)
                        maskFilter = BlurMaskFilter(2f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawText(text, centerX, baselineY, edge)
                }
            }
        }
    }

    private fun drawExternalSheenBloomBitmap(
        canvas: Canvas,
        clockRect: RectF,
        config: ClockConfig,
        resolvedPrimary: Int,
        resolvedSecondary: Int
    ) {
        val cx = clockRect.centerX()
        val cy = clockRect.centerY()
        val ox = cx + config.sheenOffsetX.coerceIn(-2f, 2f) * clockRect.width() * 0.42f
        val oy = cy + config.sheenOffsetY.coerceIn(-2f, 2f) * clockRect.height() * 0.42f
        val spread = config.sheenSpread.coerceIn(0.35f, 2.5f)
        val rimStrength = config.specularRim.coerceIn(0.15f, 1f)
        val bloomR = (max(clockRect.width(), clockRect.height()) * 0.55f * spread).coerceAtLeast(64f)
        val coreAlpha = (0.30f * rimStrength * config.translucency.coerceIn(0.25f, 1f)).coerceIn(0.05f, 0.42f)

        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                ox, oy, bloomR,
                intArrayOf(
                    adjustAlpha(Color.WHITE, coreAlpha),
                    adjustAlpha(resolvedPrimary, coreAlpha * 0.58f),
                    adjustAlpha(resolvedSecondary, coreAlpha * 0.22f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.28f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(ox, oy, bloomR, bloomPaint)
    }

    private fun drawDiamondStarFlareBitmap(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        color: Int
    ) {
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(color, adjustAlpha(color, 0.22f), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, glowPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx - radius * 0.9f, cy, cx + radius * 0.9f, cy, linePaint)
        canvas.drawLine(cx, cy - radius * 0.9f, cx, cy + radius * 0.9f, linePaint)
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

    private fun blendIntColors(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (Color.red(a) * (1f - t) + Color.red(b) * t).toInt().coerceIn(0, 255)
        val g = (Color.green(a) * (1f - t) + Color.green(b) * t).toInt().coerceIn(0, 255)
        val bl = (Color.blue(a) * (1f - t) + Color.blue(b) * t).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(a), r, g, bl)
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
