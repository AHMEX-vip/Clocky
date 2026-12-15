package com.example.ui.components

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FontManager
import com.example.model.ClockConfig
import com.example.model.ClockFontItem
import com.example.model.ClockLayoutStyle
import com.example.model.ClockTextureType
import com.example.model.ColorFlowShape
import com.example.ui.ClockColorEngine
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ClockSimulatorStage(
    config: ClockConfig,
    activeFont: ClockFontItem?,
    fontManager: FontManager,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tickIntervalMs = when {
        config.pulseSeparator && config.layoutStyle == ClockLayoutStyle.INLINE -> 500L
        config.showSeconds && !config.clearClockMode -> 1000L
        else -> 5000L
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tickIntervalMs) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(tickIntervalMs)
        }
    }

    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
    val hour12 = calendar.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    val displayHour = if (config.is24Hour) hour24 else hour12
    val hourText = if (config.leadingZero) String.format(Locale.US, "%02d", displayHour) else displayHour.toString()
    val minuteInt = calendar.get(Calendar.MINUTE)
    val minuteText = String.format(Locale.US, "%02d", minuteInt)
    val secondInt = calendar.get(Calendar.SECOND)
    val secondText = String.format(Locale.US, "%02d", secondInt)
    val amPmText = if (config.is24Hour || !config.showAmPm || config.clearClockMode) {
        ""
    } else if (hour24 < 12) "AM" else "PM"

    val minuteBucket = nowMillis / 60_000L
    val dateFormatted = remember(minuteBucket, config.dateFormatStyle) {
        SimpleDateFormat(config.dateFormatStyle.pattern, Locale.getDefault()).format(calendar.time)
    }

    val colonVisible = !config.pulseSeparator || ((nowMillis / 500L) % 2L == 0L)

    // Subtle OLED Always-On Display pixel shift simulation
    val shiftBucket = nowMillis / 8_000L
    val aodShiftX = if (config.aodPixelShift) ((shiftBucket % 5L).toInt() - 2) * 3 else 0
    val aodShiftY = if (config.aodPixelShift) (((shiftBucket / 2L) % 3L).toInt() - 1) * 3 else 0

    // Round weight to nearest 50 & width to integer for typeface caching without per-frame rebuilds
    val steppedWeight = (config.fontWeight / 50) * 50
    val roundedWidth = config.fontWidthPercent.roundToInt().toFloat()
    val styledTypeface = remember(
        activeFont?.id,
        steppedWeight,
        roundedWidth,
        config.isItalic
    ) {
        fontManager.resolveStyledTypeface(
            fontItem = activeFont,
            weight = steppedWeight,
            widthPercent = roundedWidth,
            isItalic = config.isItalic
        )
    }

    val supportsVariableAxes = (activeFont?.supportsVariableWidth == true) ||
        (activeFont?.supportsVariableWeight == true)

    val glyphScaleX = remember(activeFont?.supportsVariableWidth, config.fontWidthPercent) {
        if (activeFont?.supportsVariableWidth == true) {
            if (config.fontWidthPercent > 150f) config.fontWidthPercent / 150f else 1.0f
        } else {
            config.fontWidthPercent / 100f
        }
    }

    val adaptivePrimaryInt = MaterialTheme.colorScheme.primary.toArgb()
    val adaptiveSecondaryInt = MaterialTheme.colorScheme.tertiary.toArgb()
    val stageDesc = stringResource(R.string.cd_clock_preview)
    val stageBgColor = Color(0xFF090C12)

    Box(
        modifier = modifier
            .clip(if (isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(28.dp))
            .background(stageBgColor)
            .then(
                if (isFullscreen && config.clearClockMode) {
                    Modifier.clickable { onToggleFullscreen() }
                } else Modifier
            )
            .semantics { contentDescription = stageDesc }
            .testTag("clock_simulator_stage")
    ) {
        if (config.sheenEnabled && (abs(config.sheenOffsetX) > 0.04f || abs(config.sheenOffsetY) > 0.04f || config.sheenSpread > 1.05f)) {
            val sheenTintPrimary = Color(ClockColorEngine.resolvePrimaryTint(config, adaptivePrimaryInt))
            val sheenTintSecondary = Color(ClockColorEngine.resolveSecondaryTint(config, adaptiveSecondaryInt))
            val rimStrength = config.specularRim.coerceIn(0.15f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val clockSpanW = min(size.width, 440.dp.toPx()) * 0.62f
                val clockSpanH = size.height * 0.56f
                val rawOx = cx + config.sheenOffsetX.coerceIn(-2f, 2f) * clockSpanW * 0.5f
                val rawOy = cy + config.sheenOffsetY.coerceIn(-2f, 2f) * clockSpanH * 0.5f
                val ox = rawOx.coerceIn(-size.width * 0.08f, size.width * 1.08f)
                val oy = rawOy.coerceIn(-size.height * 0.08f, size.height * 1.08f)
                val spread = config.sheenSpread.coerceIn(0.35f, 2.5f)
                val bloomR = (max(size.width, size.height) * 0.56f * spread).coerceAtLeast(80f)
                val coreAlpha = (0.34f * rimStrength * config.translucency.coerceIn(0.25f, 1f)).coerceIn(0.06f, 0.45f)

                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = coreAlpha),
                        0.28f to sheenTintPrimary.copy(alpha = coreAlpha * 0.62f),
                        0.62f to sheenTintSecondary.copy(alpha = coreAlpha * 0.24f),
                        1.0f to Color.Transparent,
                        center = Offset(ox, oy),
                        radius = bloomR
                    ),
                    radius = bloomR,
                    center = Offset(ox, oy)
                )

                val isOutside = abs(config.sheenOffsetX) > 0.92f || abs(config.sheenOffsetY) > 0.92f
                if (isOutside) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = coreAlpha * 0.55f),
                                sheenTintPrimary.copy(alpha = coreAlpha * 0.18f),
                                Color.Transparent
                            ),
                            start = Offset(ox, oy),
                            end = Offset(cx, cy)
                        ),
                        start = Offset(ox, oy),
                        end = Offset(cx, cy),
                        strokeWidth = (28f * spread).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Force-RTL protection: clock digits, hands dial, and seconds placement remain strictly LTR
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val fixedWidgetWidth = minOf(maxWidth, 440.dp)
                val availStageHeight = maxHeight

                Box(
                    modifier = Modifier
                        .width(fixedWidgetWidth)
                        .offset { IntOffset(aodShiftX, aodShiftY) },
                    contentAlignment = Alignment.Center
                ) {
                    val innerPadDp = (config.widgetInnerPaddingDp * 0.4f).coerceAtLeast(2f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = innerPadDp.dp,
                                vertical = if (isFullscreen) 18.dp else innerPadDp.dp
                            )
                            .graphicsLayer { rotationZ = config.clockTiltDeg },
                        contentAlignment = Alignment.Center
                    ) {
                        ClockLayoutContent(
                            config = config,
                            hourText = hourText,
                            minuteText = minuteText,
                            secondText = secondText,
                            hour12 = hour12,
                            minuteInt = minuteInt,
                            secondInt = secondInt,
                            amPmText = amPmText,
                            dateFormatted = dateFormatted,
                            colonVisible = colonVisible,
                            typeface = styledTypeface,
                            glyphScaleX = glyphScaleX,
                            supportsVariableAxes = supportsVariableAxes,
                            adaptivePrimaryInt = adaptivePrimaryInt,
                            adaptiveSecondaryInt = adaptiveSecondaryInt,
                            isCompactStage = !isFullscreen,
                            maxAvailableHeightDp = availStageHeight.value
                        )
                    }
                }
            }
        }

        // Fullscreen toggle button (hidden in Clear Clock Only fullscreen until tapped)
        if (!isFullscreen || !config.clearClockMode) {
            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .testTag(if (isFullscreen) "exit_fullscreen_button" else "fullscreen_preview_button")
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = stringResource(R.string.cd_fullscreen_preview),
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ClockLayoutContent(
    config: ClockConfig,
    hourText: String,
    minuteText: String,
    secondText: String,
    hour12: Int,
    minuteInt: Int,
    secondInt: Int,
    amPmText: String,
    dateFormatted: String,
    colonVisible: Boolean,
    typeface: android.graphics.Typeface,
    glyphScaleX: Float,
    supportsVariableAxes: Boolean,
    adaptivePrimaryInt: Int,
    adaptiveSecondaryInt: Int,
    isCompactStage: Boolean,
    maxAvailableHeightDp: Float
) {
    val scaleFactor = if (isCompactStage) 0.90f else 1.0f
    // No maximum cap — honors any user-entered font size!
    val effectiveSizeSp = (config.fontSizeSp * scaleFactor).coerceAtLeast(16f)
    val primaryColor = Color(ClockColorEngine.resolvePrimaryTint(config, adaptivePrimaryInt))
    val accentColor = Color(ClockColorEngine.resolveSecondaryTint(config, adaptiveSecondaryInt))
    val showDateEffective = config.showDate && !config.clearClockMode
    val showSecondsEffective = config.showSeconds && !config.clearClockMode

    when (config.layoutStyle) {
        ClockLayoutStyle.STACKED -> {
            // Keep stacked clock comfortably inside stage height without arbitrarily shrinking smaller font sizes
            val perRowMaxDp = ((maxAvailableHeightDp - (if (showDateEffective || amPmText.isNotEmpty()) 48f else 24f)) * 0.48f)
                .coerceAtLeast(56f)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (showDateEffective || amPmText.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showDateEffective) {
                            Text(
                                text = dateFormatted.uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                                color = primaryColor.copy(alpha = 0.85f)
                            )
                        }
                        if (amPmText.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.22f),
                                border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = amPmText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        ClockGlyphCanvasText(
                            text = hourText,
                            fontSizeSp = effectiveSizeSp,
                            maxBoxHeightDp = perRowMaxDp,
                            typeface = typeface,
                            glyphScaleX = glyphScaleX,
                            supportsVariableAxes = supportsVariableAxes,
                            letterSpacingSp = config.letterSpacingSp,
                            fontWeight = config.fontWeight,
                            config = config,
                            adaptivePrimaryInt = adaptivePrimaryInt,
                            adaptiveSecondaryInt = adaptiveSecondaryInt,
                            modifier = Modifier.fillMaxWidth()
                        )

                        ClockGlyphCanvasText(
                            text = minuteText,
                            fontSizeSp = effectiveSizeSp,
                            maxBoxHeightDp = perRowMaxDp,
                            typeface = typeface,
                            glyphScaleX = glyphScaleX,
                            supportsVariableAxes = supportsVariableAxes,
                            letterSpacingSp = config.letterSpacingSp,
                            fontWeight = config.fontWeight,
                            config = config,
                            adaptivePrimaryInt = adaptivePrimaryInt,
                            adaptiveSecondaryInt = adaptiveSecondaryInt,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (showSecondsEffective) {
                        ClockGlyphCanvasText(
                            text = ":$secondText",
                            fontSizeSp = (effectiveSizeSp * config.secondsScale).coerceAtLeast(18f),
                            maxBoxHeightDp = perRowMaxDp * (config.secondsScale + 0.22f).coerceAtMost(0.92f),
                            typeface = typeface,
                            glyphScaleX = glyphScaleX,
                            supportsVariableAxes = supportsVariableAxes,
                            letterSpacingSp = config.letterSpacingSp,
                            fontWeight = config.fontWeight,
                            config = config,
                            adaptivePrimaryInt = adaptivePrimaryInt,
                            adaptiveSecondaryInt = adaptiveSecondaryInt,
                            modifier = Modifier
                                .weight(0.34f)
                                .padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }

        ClockLayoutStyle.INLINE -> {
            val inlineMaxDp = (maxAvailableHeightDp - (if (showDateEffective || amPmText.isNotEmpty()) 52f else 24f))
                .coerceAtLeast(64f)
            val sep = if (colonVisible) ":" else " "
            val inlineText = buildString {
                append(hourText)
                append(sep)
                append(minuteText)
                if (showSecondsEffective) {
                    append(sep)
                    append(secondText)
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                ClockGlyphCanvasText(
                    text = inlineText,
                    fontSizeSp = effectiveSizeSp * 0.82f,
                    maxBoxHeightDp = inlineMaxDp,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    letterSpacingSp = config.letterSpacingSp,
                    fontWeight = config.fontWeight,
                    config = config,
                    adaptivePrimaryInt = adaptivePrimaryInt,
                    adaptiveSecondaryInt = adaptiveSecondaryInt,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showDateEffective || amPmText.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showDateEffective) {
                            Text(
                                text = dateFormatted,
                                style = MaterialTheme.typography.titleSmall,
                                color = primaryColor.copy(alpha = 0.88f)
                            )
                        }
                        if (amPmText.isNotEmpty()) {
                            Text(
                                text = "• $amPmText",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                        }
                    }
                }
            }
        }

        ClockLayoutStyle.HANDS -> {
            // Pure Hands Analog Clock — does NOT use any font!
            val dialCap = if (isCompactStage) 196f else 300f
            val dialSizeDp = (maxAvailableHeightDp - (if (showDateEffective || amPmText.isNotEmpty()) 44f else 18f))
                .coerceIn(128f, dialCap)
                .dp

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnalogHandsClock(
                    config = config,
                    hour12 = hour12,
                    minuteInt = minuteInt,
                    secondInt = secondInt,
                    showSeconds = showSecondsEffective,
                    adaptivePrimaryInt = adaptivePrimaryInt,
                    adaptiveSecondaryInt = adaptiveSecondaryInt,
                    modifier = Modifier.size(dialSizeDp)
                )

                if (showDateEffective || amPmText.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showDateEffective) {
                            Text(
                                text = dateFormatted.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                                color = primaryColor.copy(alpha = 0.84f)
                            )
                        }
                        if (amPmText.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.22f),
                                border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = amPmText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalogHandsClock(
    config: ClockConfig,
    hour12: Int,
    minuteInt: Int,
    secondInt: Int,
    showSeconds: Boolean,
    adaptivePrimaryInt: Int,
    adaptiveSecondaryInt: Int,
    modifier: Modifier = Modifier
) {
    val primary = Color(ClockColorEngine.resolvePrimaryTint(config, adaptivePrimaryInt))
    val secondary = Color(ClockColorEngine.resolveSecondaryTint(config, adaptiveSecondaryInt))
    val colorStops = remember(
        config.colorMode,
        config.primaryColorHex,
        config.secondaryColorHex,
        config.colorStrength,
        config.colorContrast,
        config.invertColorFlow,
        config.useGradient,
        adaptivePrimaryInt,
        adaptiveSecondaryInt
    ) {
        ClockColorEngine.resolveColorStops(config, adaptivePrimaryInt, adaptiveSecondaryInt)
            .map { Color(it) }
    }
    val effectiveTexture = config.textureType
    val alpha = config.translucency.coerceIn(0.2f, 1f)
    val rim = config.specularRim.coerceIn(0f, 1f)
    val prism = config.chromaticDispersion.coerceIn(0f, 1f)
    val darkness = config.glassDarkness.coerceIn(0f, 1f)
    val blurDp = config.blurRadiusDp.coerceIn(2f, 28f)

    val hourAngleDeg = ((hour12 % 12) + minuteInt / 60f) * 30f - 90f
    val minAngleDeg = (minuteInt + secondInt / 60f) * 6f - 90f
    val secAngleDeg = secondInt * 6f - 90f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (effectiveTexture == ClockTextureType.BLUR && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .blur((blurDp * 0.45f).dp)
            ) {
                drawAnalogClockPrimitives(
                    primary = primary,
                    secondary = secondary,
                    colorStops = colorStops,
                    effectiveTexture = effectiveTexture,
                    alpha = alpha * 0.75f,
                    rim = rim,
                    prism = prism,
                    darkness = darkness,
                    config = config,
                    hourAngleDeg = hourAngleDeg,
                    minAngleDeg = minAngleDeg,
                    secAngleDeg = secAngleDeg,
                    showSeconds = showSeconds,
                    frostUnderlayOnly = true
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawAnalogClockPrimitives(
                primary = primary,
                secondary = secondary,
                colorStops = colorStops,
                effectiveTexture = effectiveTexture,
                alpha = alpha,
                rim = rim,
                prism = prism,
                darkness = darkness,
                config = config,
                hourAngleDeg = hourAngleDeg,
                minAngleDeg = minAngleDeg,
                secAngleDeg = secAngleDeg,
                showSeconds = showSeconds,
                frostUnderlayOnly = false
            )
        }
    }
}

private fun DrawScope.drawAnalogClockPrimitives(
    primary: Color,
    secondary: Color,
    colorStops: List<Color>,
    effectiveTexture: ClockTextureType,
    alpha: Float,
    rim: Float,
    prism: Float,
    darkness: Float,
    config: ClockConfig,
    hourAngleDeg: Float,
    minAngleDeg: Float,
    secAngleDeg: Float,
    showSeconds: Boolean,
    frostUnderlayOnly: Boolean
) {
    val useGradient = colorStops.size > 1 && config.colorMode != com.example.model.ClockColorMode.SINGLE
    val sheenEnabled = config.sheenEnabled
    val sheenAngleDeg = config.sheenAngleDeg
    val shadowDepth = config.shadowDepth
    val rimScale = (config.rimStrokeWidthDp / 2f).coerceIn(0.25f, 4f)
    val bevelScale = (config.bevelDepthDp / 10f).coerceIn(0.2f, 2.8f)
    val flareStrength = config.cornerFlareIntensity.coerceIn(0f, 1f)
    val coreContrast = config.glassCoreContrast.coerceIn(0f, 1f)
    val handScale = config.handThicknessScale.coerceIn(0.4f, 2.2f)
    val ticksAlpha = config.dialTicksAlpha.coerceIn(0f, 1f)
    val shadowColor = Color(config.shadowColorHex)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = min(size.width, size.height) * 0.46f
    val shadedPrimary = shadeComposeColor(colorStops.first(), darkness)
    val shadedSecondary = shadeComposeColor(colorStops.last(), darkness)
    val sheenGeom = ClockColorEngine.computeSheenGeometry(cx, cy, radius * 2f, radius * 2f, config)
    val gStart = Offset(sheenGeom.startX, sheenGeom.startY)
    val gEnd = Offset(sheenGeom.endX, sheenGeom.endY)
    val sheenCenter = Offset(sheenGeom.originX, sheenGeom.originY)

    fun sheenBrush(stops: List<Pair<Float, Color>>): Brush {
        return if (sheenGeom.isOutsideClock) {
            Brush.radialGradient(
                colorStops = stops.toTypedArray(),
                center = sheenCenter,
                radius = sheenGeom.radialRadius
            )
        } else {
            Brush.linearGradient(
                colorStops = stops.toTypedArray(),
                start = gStart,
                end = gEnd
            )
        }
    }

    val dirRad = config.colorDirectionAngleDeg * (PI / 180.0)
    val cStart = Offset(cx - (cos(dirRad) * radius).toFloat(), cy - (sin(dirRad) * radius).toFloat())
    val cEnd = Offset(cx + (cos(dirRad) * radius).toFloat(), cy + (sin(dirRad) * radius).toFloat())

    fun flowBrush(alphaScale: Float, shadeAmount: Float = 0f): Brush {
        val stops = colorStops.map { c ->
            val shaded = if (shadeAmount > 0.005f) shadeComposeColor(c, shadeAmount) else c
            shaded.copy(alpha = (shaded.alpha * alphaScale).coerceIn(0f, 1f))
        }
        return when (config.colorFlowShape) {
            ColorFlowShape.LINEAR -> Brush.linearGradient(colors = stops, start = cStart, end = cEnd)
            ColorFlowShape.RADIAL -> Brush.radialGradient(
                colors = stops,
                center = Offset(cx, cy),
                radius = radius * (1.30f - config.colorStrength.coerceIn(0.1f, 1f) * 0.55f)
            )
            ColorFlowShape.SWEEP -> Brush.sweepGradient(
                colors = if (stops.first() != stops.last()) stops + stops.first() else stops,
                center = Offset(cx, cy)
            )
        }
    }

    if (frostUnderlayOnly) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(secondary.copy(alpha = 0.25f), Color.White.copy(alpha = 0.08f), Color.Transparent)
            ),
            radius = radius,
            center = Offset(cx, cy)
        )
    } else {
        // Dial background & bezel per texture
        when (effectiveTexture) {
            ClockTextureType.SOLID -> {
                drawCircle(
                    color = primary.copy(alpha = 0.07f * alpha),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = primary.copy(alpha = 0.35f + rim * 0.45f),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = (2f * rimScale).dp.toPx())
                )
            }
            ClockTextureType.GLASS -> {
                if (sheenEnabled) {
                    drawCircle(
                        brush = sheenBrush(
                            listOf(
                                0.0f to shadedPrimary.copy(alpha = (0.20f + darkness * 0.44f) * alpha),
                                0.52f to shadeComposeColor(Color(0xFF101622), (darkness * 0.6f + coreContrast * 0.4f).coerceIn(0f, 1f))
                                    .copy(alpha = (0.06f + darkness * 0.56f) * alpha),
                                1.0f to shadedSecondary.copy(alpha = (0.18f + darkness * 0.36f) * alpha)
                            )
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                    val midAlpha = if (useGradient) 0.20f * rim else 0.72f * rim
                    val bezelBrush = if (prism > 0.03f) {
                        sheenBrush(
                            listOf(
                                0.0f to shadedPrimary.copy(alpha = 0.92f * rim),
                                0.45f to shadeComposeColor(Color(0xFF5CE1FF), darkness * 0.85f).copy(alpha = prism * 0.68f * rim),
                                0.75f to shadeComposeColor(Color(0xFFC084FC), darkness * 0.85f).copy(alpha = prism * 0.56f * rim),
                                1.0f to shadedSecondary.copy(alpha = 0.78f * rim)
                            )
                        )
                    } else {
                        sheenBrush(
                            listOf(
                                0.0f to shadedPrimary.copy(alpha = 0.92f * rim),
                                0.50f to shadedPrimary.copy(alpha = midAlpha),
                                1.0f to shadedSecondary.copy(alpha = 0.78f * rim)
                            )
                        )
                    }
                    drawCircle(
                        brush = bezelBrush,
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = ((1.6f + rim * 1.4f) * rimScale).dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = shadeComposeColor(primary, (darkness + coreContrast * 0.55f).coerceIn(0f, 1f))
                            .copy(alpha = (0.18f + darkness * 0.48f) * alpha),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = shadedPrimary.copy(alpha = 0.86f * rim),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = ((1.6f + rim * 1.4f) * rimScale).dp.toPx())
                    )
                }
            }
            ClockTextureType.LIQUID_BEVEL -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0xFF06090F).copy(alpha = (0.36f + (darkness + coreContrast * 0.35f).coerceIn(0f, 1f) * 0.52f) * alpha),
                            shadeComposeColor(Color(0xFF1E293B), darkness).copy(alpha = (0.60f + darkness * 0.32f) * alpha),
                            shadedPrimary.copy(alpha = 0.22f * alpha)
                        )
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                if (sheenEnabled) {
                    drawCircle(
                        brush = sheenBrush(
                            listOf(
                                0.0f to shadedPrimary.copy(alpha = 0.26f * rim),
                                0.50f to Color.Transparent,
                                1.0f to shadedSecondary.copy(alpha = 0.22f * rim)
                            )
                        ),
                        radius = radius - 4.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = (8f * bevelScale).dp.toPx())
                    )
                    if (flareStrength > 0.02f) {
                        val tl = Offset(
                            cx - radius * 0.68f + (sheenGeom.originX - cx) * 0.25f,
                            cy - radius * 0.68f + (sheenGeom.originY - cy) * 0.25f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(shadedPrimary.copy(alpha = 0.78f * rim * flareStrength), Color.Transparent),
                                center = tl,
                                radius = radius * 0.32f
                            ),
                            radius = radius * 0.32f,
                            center = tl
                        )
                    }
                    val bevelMid = if (useGradient) 0.16f * rim else 0.72f * rim
                    drawCircle(
                        brush = sheenBrush(
                            listOf(
                                0.0f to shadedPrimary.copy(alpha = 0.95f * rim),
                                0.50f to shadedPrimary.copy(alpha = bevelMid),
                                1.0f to shadedSecondary.copy(alpha = 0.80f * rim)
                            )
                        ),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (1.8f * rimScale).dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = shadedPrimary.copy(alpha = 0.16f * rim),
                        radius = radius - 4.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = (8f * bevelScale).dp.toPx())
                    )
                    drawCircle(
                        color = shadedPrimary.copy(alpha = 0.86f * rim),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (1.8f * rimScale).dp.toPx())
                    )
                }
            }
            ClockTextureType.BLUR -> {
                val tintMix = config.frostTintStrength.coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = (0.20f - tintMix * 0.08f) * alpha),
                            secondary.copy(alpha = (0.08f + tintMix * 0.24f) * alpha)
                        )
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.32f * rim),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = (1.4f * rimScale).dp.toPx())
                )
            }
            ClockTextureType.MICA -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            secondary.copy(alpha = 0.28f * alpha),
                            primary.copy(alpha = 0.12f * alpha),
                            Color(0xFF0E1420).copy(alpha = config.micaDarkVeil.coerceIn(0f, 1f) * alpha)
                        )
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.45f * rim),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = (1.6f * rimScale).dp.toPx())
                )
            }
        }

        // 12 precision dial hour markers (no font glyphs!)
        if (ticksAlpha > 0.02f) {
            for (i in 0 until 12) {
                val angleRad = (i * 30.0 - 90.0) * (PI / 180.0)
                val isQuarter = i % 3 == 0
                val outerR = radius * 0.88f
                val innerR = radius * (if (isQuarter) 0.72f else 0.79f)
                val start = Offset(
                    cx + (cos(angleRad) * innerR).toFloat(),
                    cy + (sin(angleRad) * innerR).toFloat()
                )
                val end = Offset(
                    cx + (cos(angleRad) * outerR).toFloat(),
                    cy + (sin(angleRad) * outerR).toFloat()
                )
                drawLine(
                    color = if (isQuarter) primary.copy(alpha = ticksAlpha * alpha)
                    else primary.copy(alpha = ticksAlpha * 0.50f * alpha),
                    start = start,
                    end = end,
                    strokeWidth = (if (isQuarter) 3.2f else 1.8f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }

    val handPrimaryBrush = when (effectiveTexture) {
        ClockTextureType.GLASS -> flowBrush(0.88f * alpha, darkness * 0.7f)
        ClockTextureType.LIQUID_BEVEL -> flowBrush(0.92f * alpha, darkness * 0.5f)
        ClockTextureType.BLUR -> flowBrush(0.62f * alpha)
        ClockTextureType.MICA -> flowBrush(0.86f * alpha)
        ClockTextureType.SOLID -> flowBrush(alpha)
    }

    val shX = (config.shadowOffsetXDp * shadowDepth).dp.toPx()
    val shY = (config.shadowOffsetYDp * shadowDepth).dp.toPx()

    // Hour hand
    val hourRad = hourAngleDeg * (PI / 180.0)
    val hourEnd = Offset(
        cx + (cos(hourRad) * radius * 0.50f).toFloat(),
        cy + (sin(hourRad) * radius * 0.50f).toFloat()
    )
    if (shadowDepth > 0.05f && !frostUnderlayOnly) {
        drawLine(
            color = shadowColor.copy(alpha = 0.34f * shadowDepth),
            start = Offset(cx + shX, cy + shY),
            end = Offset(hourEnd.x + shX, hourEnd.y + shY),
            strokeWidth = (7f * handScale).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawLine(
        brush = handPrimaryBrush,
        start = Offset(cx, cy),
        end = hourEnd,
        strokeWidth = (6.5f * handScale).dp.toPx(),
        cap = StrokeCap.Round
    )

    // Minute hand
    val minRad = minAngleDeg * (PI / 180.0)
    val minEnd = Offset(
        cx + (cos(minRad) * radius * 0.74f).toFloat(),
        cy + (sin(minRad) * radius * 0.74f).toFloat()
    )
    if (shadowDepth > 0.05f && !frostUnderlayOnly) {
        drawLine(
            color = shadowColor.copy(alpha = 0.30f * shadowDepth),
            start = Offset(cx + shX, cy + shY),
            end = Offset(minEnd.x + shX, minEnd.y + shY),
            strokeWidth = (4.6f * handScale).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawLine(
        brush = handPrimaryBrush,
        start = Offset(cx, cy),
        end = minEnd,
        strokeWidth = (4.4f * handScale).dp.toPx(),
        cap = StrokeCap.Round
    )

    // Second hand (with counterweight tail)
    if (showSeconds && !frostUnderlayOnly) {
        val secRad = secAngleDeg * (PI / 180.0)
        val secTip = Offset(
            cx + (cos(secRad) * radius * 0.82f).toFloat(),
            cy + (sin(secRad) * radius * 0.82f).toFloat()
        )
        val secTail = Offset(
            cx - (cos(secRad) * radius * 0.18f).toFloat(),
            cy - (sin(secRad) * radius * 0.18f).toFloat()
        )
        drawLine(
            color = secondary,
            start = secTail,
            end = secTip,
            strokeWidth = (2.0f * handScale).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    if (!frostUnderlayOnly) {
        // Center pivot cap
        drawCircle(
            color = if (showSeconds) secondary else primary,
            radius = 5.5.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = 2.2.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

private class GlyphShaderCache {
    var key: Long = Long.MIN_VALUE
    var styleKey: Long = Long.MIN_VALUE
    var width: Float = -1f
    var height: Float = -1f
    var text: String = ""
    var fittedTextSize: Float = 0f
    var centerX: Float = 0f
    var centerY: Float = 0f
    var ascent: Float = 0f
    var descent: Float = 0f
    var fillShader: Shader? = null
    var meniscusShader: Shader? = null
    var causticShader: Shader? = null
    var specularShader: Shader? = null
}

@Composable
private fun ClockGlyphCanvasText(
    text: String,
    fontSizeSp: Float,
    maxBoxHeightDp: Float,
    typeface: android.graphics.Typeface,
    glyphScaleX: Float,
    supportsVariableAxes: Boolean,
    letterSpacingSp: Float,
    fontWeight: Int,
    config: ClockConfig,
    adaptivePrimaryInt: Int,
    adaptiveSecondaryInt: Int,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val basePx = with(density) { fontSizeSp.sp.toPx() }
    val requestedHeightDp = with(density) { (basePx * 0.90f).toDp() }
    val boxHeightDp = minOf(requestedHeightDp.value, maxBoxHeightDp).dp
    val effectiveTexture = config.textureType
    val blurDp = config.blurRadiusDp.coerceIn(2f, 28f)

    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val rimPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val blurUnderPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val shadowPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val shaderCache = remember { GlyphShaderCache() }

    Box(modifier = modifier.height(boxHeightDp)) {
        if (effectiveTexture == ClockTextureType.BLUR) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur((blurDp * 0.42f).dp)
            } else Modifier

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            ) {
                if (text.isEmpty()) return@Canvas
                configureGlyphGeometry(
                    paint = blurUnderPaint,
                    text = text,
                    basePx = basePx,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    letterSpacingSp = letterSpacingSp,
                    fontWeight = fontWeight,
                    fontWidthPercent = config.fontWidthPercent,
                    maxWidth = size.width * 0.96f,
                    maxHeight = size.height * 0.98f
                )
                val fm = blurUnderPaint.fontMetrics
                val cy = size.height / 2f - (fm.ascent + fm.descent) / 2f
                val cx = size.width / 2f
                val alphaFactor = config.translucency.coerceIn(0.20f, 1f)
                val tintMix = config.frostTintStrength.coerceIn(0f, 1f)
                val stops = ClockColorEngine.resolveColorStops(config, adaptivePrimaryInt, adaptiveSecondaryInt)
                    .map { ClockColorEngine.blendColors(android.graphics.Color.WHITE, it, tintMix) }
                    .toIntArray()
                blurUnderPaint.style = Paint.Style.FILL
                blurUnderPaint.shader = ClockColorEngine.buildShader(
                    centerX = cx,
                    centerY = cy + (fm.ascent + fm.descent) / 2f,
                    spanW = size.width,
                    spanH = (fm.descent - fm.ascent).coerceAtLeast(32f),
                    config = config,
                    stops = stops,
                    alphaMultiplier = 0.74f * alphaFactor
                )
                drawContext.canvas.nativeCanvas.drawText(text, cx, cy, blurUnderPaint)
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (text.isEmpty()) return@Canvas

            val alphaFactor = config.translucency.coerceIn(0.15f, 1f)
            val darkness = config.glassDarkness.coerceIn(0f, 1f)
            val prism = config.chromaticDispersion.coerceIn(0f, 1f)
            val rim = config.specularRim.coerceIn(0f, 1f)

            val geomKey = (
                text.hashCode().toLong() * 31L +
                    basePx.toBits().toLong() * 17L +
                    glyphScaleX.toBits().toLong() * 13L +
                    fontWeight.toLong() * 7L +
                    config.fontWidthPercent.roundToInt().toLong() +
                    letterSpacingSp.roundToInt().toLong() * 3L +
                    typeface.hashCode().toLong()
                )

            val needsResize = shaderCache.width != size.width ||
                shaderCache.height != size.height ||
                shaderCache.text != text ||
                shaderCache.key != geomKey

            if (needsResize) {
                configureGlyphGeometry(
                    paint = fillPaint,
                    text = text,
                    basePx = basePx,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    supportsVariableAxes = supportsVariableAxes,
                    letterSpacingSp = letterSpacingSp,
                    fontWeight = fontWeight,
                    fontWidthPercent = config.fontWidthPercent,
                    maxWidth = size.width * 0.96f,
                    maxHeight = size.height * 0.98f
                )
                val fm = fillPaint.fontMetrics
                shaderCache.fittedTextSize = fillPaint.textSize
                shaderCache.ascent = fm.ascent
                shaderCache.descent = fm.descent
                shaderCache.centerX = size.width / 2f
                shaderCache.centerY = size.height / 2f - (fm.ascent + fm.descent) / 2f
                shaderCache.width = size.width
                shaderCache.height = size.height
                shaderCache.text = text
                shaderCache.key = geomKey
                shaderCache.styleKey = Long.MIN_VALUE
                shaderCache.fillShader = null
                shaderCache.meniscusShader = null
                shaderCache.causticShader = null
                shaderCache.specularShader = null
            } else {
                fillPaint.typeface = typeface
                fillPaint.textSize = shaderCache.fittedTextSize
                fillPaint.textScaleX = glyphScaleX
                fillPaint.letterSpacing = letterSpacingSp / 100f
                fillPaint.textAlign = Paint.Align.CENTER
                fillPaint.isFakeBoldText = fontWeight >= 750
            }

            val centerX = shaderCache.centerX
            val centerY = shaderCache.centerY
            val topY = centerY + shaderCache.ascent
            val botY = centerY + shaderCache.descent
            val midY = (topY + botY) / 2f

            val newStyleKey = (
                effectiveTexture.ordinal.toLong() * 131L +
                    config.primaryColorHex * 31L +
                    config.secondaryColorHex * 17L +
                    adaptivePrimaryInt.toLong() * 53L +
                    adaptiveSecondaryInt.toLong() * 59L +
                    config.colorMode.ordinal.toLong() * 61L +
                    config.colorFlowShape.ordinal.toLong() * 67L +
                    config.colorDirectionAngleDeg.roundToInt().toLong() * 71L +
                    (config.colorStrength * 100f).roundToInt().toLong() * 73L +
                    (config.colorContrast * 100f).roundToInt().toLong() * 83L +
                    (if (config.invertColorFlow) 79L else 0L) +
                    (alphaFactor * 100f).roundToInt().toLong() * 13L +
                    (darkness * 100f).roundToInt().toLong() * 11L +
                    config.sheenAngleDeg.roundToInt().toLong() * 9L +
                    (config.sheenOffsetX * 100f).roundToInt().toLong() * 89L +
                    (config.sheenOffsetY * 100f).roundToInt().toLong() * 97L +
                    (config.sheenSpread * 100f).roundToInt().toLong() * 101L +
                    (prism * 100f).roundToInt().toLong() * 7L +
                    (rim * 100f).roundToInt().toLong() * 5L +
                    (config.glassCoreContrast * 100f).roundToInt().toLong() * 19L +
                    (config.frostTintStrength * 100f).roundToInt().toLong() * 23L +
                    (config.rimStrokeWidthDp * 10f).roundToInt().toLong() * 29L +
                    (config.bevelDepthDp * 10f).roundToInt().toLong() * 37L +
                    (config.solidOutlineWidthDp * 10f).roundToInt().toLong() * 41L +
                    (config.cornerFlareIntensity * 100f).roundToInt().toLong() * 43L +
                    (if (config.useGradient) 1L else 0L) +
                    (if (config.sheenEnabled) 2L else 0L)
                )

            val stops = ClockColorEngine.resolveColorStops(config, adaptivePrimaryInt, adaptiveSecondaryInt)
            val resolvedPrimary = Color(ClockColorEngine.resolvePrimaryTint(config, adaptivePrimaryInt))
            val resolvedSecondary = Color(ClockColorEngine.resolveSecondaryTint(config, adaptiveSecondaryInt))

            if (shaderCache.styleKey != newStyleKey) {
                shaderCache.styleKey = newStyleKey
                val coreContrast = config.glassCoreContrast.coerceIn(0f, 1f)
                val tintMix = config.frostTintStrength.coerceIn(0f, 1f)
                val shadedPrimary = shadeComposeColor(resolvedPrimary, darkness)
                val shadedSecondary = shadeComposeColor(resolvedSecondary, darkness)
                val spanW = (size.width * 0.88f).coerceAtLeast(64f)
                val spanH = (botY - topY).coerceAtLeast(48f)
                val sheenGeom = ClockColorEngine.computeSheenGeometry(centerX, midY, spanW, spanH, config)

                when (effectiveTexture) {
                    ClockTextureType.SOLID -> {
                        shaderCache.fillShader = ClockColorEngine.buildShader(
                            centerX = centerX,
                            centerY = midY,
                            spanW = spanW,
                            spanH = spanH,
                            config = config,
                            stops = stops,
                            alphaMultiplier = alphaFactor
                        )
                        shaderCache.meniscusShader = null
                        shaderCache.causticShader = null
                        shaderCache.specularShader = null
                    }
                    ClockTextureType.GLASS -> {
                        // True iOS 26 Liquid Glass: watery translucent core tinted with ColorEngine + curved meniscus catchlights
                        shaderCache.fillShader = ClockColorEngine.buildShader(
                            centerX = centerX,
                            centerY = midY,
                            spanW = spanW,
                            spanH = spanH,
                            config = config,
                            stops = stops,
                            alphaMultiplier = (alphaFactor * (0.18f + darkness * 0.44f)).coerceIn(0.08f, 0.88f),
                            darkness = darkness * 0.85f
                        )
                        shaderCache.meniscusShader = if (config.sheenEnabled) {
                            val meniscusColors = intArrayOf(
                                Color.White.copy(alpha = (0.36f * alphaFactor * (1f - coreContrast * 0.50f)).coerceIn(0.05f, 0.48f)).toArgb(),
                                Color.Transparent.toArgb(),
                                shadedSecondary.copy(alpha = 0.24f * alphaFactor).toArgb()
                            )
                            if (sheenGeom.isOffCenter) {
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
                        } else null

                        if (prism > 0.03f) {
                            val prismCyan = shadeComposeColor(Color(0xFF5CE1FF), darkness * 0.75f)
                                .copy(alpha = prism * 0.85f * rim)
                            val prismViolet = shadeComposeColor(Color(0xFFC084FC), darkness * 0.75f)
                                .copy(alpha = prism * 0.76f * rim)
                            shaderCache.causticShader = ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = intArrayOf(
                                    Color.Transparent.toArgb(),
                                    prismCyan.toArgb(),
                                    shadedSecondary.copy(alpha = 0.62f * rim).toArgb(),
                                    prismViolet.toArgb()
                                ),
                                positions = floatArrayOf(0f, 0.42f, 0.75f, 1f)
                            )
                        } else {
                            shaderCache.causticShader = null
                        }

                        if (config.sheenEnabled) {
                            shaderCache.specularShader = ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = intArrayOf(
                                    Color.White.copy(alpha = 0.96f * rim).toArgb(),
                                    shadedPrimary.copy(alpha = 0.22f * rim).toArgb(),
                                    Color.Transparent.toArgb(),
                                    shadedSecondary.copy(alpha = 0.84f * rim).toArgb()
                                ),
                                positions = floatArrayOf(0f, 0.34f, 0.62f, 1f)
                            )
                        } else {
                            shaderCache.specularShader = null
                        }
                    }
                    ClockTextureType.LIQUID_BEVEL -> {
                        // Unique Faceted Smoked Crystal Bevel: deep obsidian base + mirrored diagonal crystal facet slice
                        shaderCache.fillShader = ClockColorEngine.buildShader(
                            centerX = centerX,
                            centerY = midY,
                            spanW = spanW,
                            spanH = spanH,
                            config = config,
                            stops = stops,
                            alphaMultiplier = (0.48f + darkness * 0.44f) * alphaFactor,
                            darkness = (0.45f + coreContrast * 0.45f).coerceIn(0f, 1f)
                        )
                        shaderCache.meniscusShader = if (config.sheenEnabled) {
                            val facetHalf = (spanH * 0.28f * config.sheenSpread.coerceIn(0.35f, 2.5f)).coerceAtLeast(18f)
                            val fx = centerX + (sheenGeom.originX - centerX) * 0.35f
                            val fy = midY + (sheenGeom.originY - midY) * 0.35f
                            if (sheenGeom.isOutsideClock) {
                                ClockColorEngine.buildSheenRimShader(
                                    geom = sheenGeom,
                                    colors = intArrayOf(
                                        Color.White.copy(alpha = 0.32f * rim * alphaFactor).toArgb(),
                                        shadedPrimary.copy(alpha = 0.28f * alphaFactor).toArgb(),
                                        Color.Transparent.toArgb()
                                    ),
                                    positions = floatArrayOf(0f, 0.46f, 1f)
                                )
                            } else {
                                LinearGradient(
                                    fx - facetHalf, fy - facetHalf * 0.6f,
                                    fx + facetHalf, fy + facetHalf * 0.6f,
                                    intArrayOf(
                                        Color.Transparent.toArgb(),
                                        shadedPrimary.copy(alpha = 0.34f * alphaFactor).toArgb(),
                                        Color.White.copy(alpha = 0.28f * rim * alphaFactor).toArgb(),
                                        Color.Transparent.toArgb()
                                    ),
                                    floatArrayOf(0f, 0.42f, 0.52f, 1f),
                                    Shader.TileMode.MIRROR
                                )
                            }
                        } else null
                        shaderCache.causticShader = ClockColorEngine.buildSheenRimShader(
                            geom = sheenGeom,
                            colors = intArrayOf(
                                shadedPrimary.copy(alpha = 0.34f * rim).toArgb(),
                                Color.Transparent.toArgb(),
                                shadedSecondary.copy(alpha = 0.30f * rim).toArgb()
                            ),
                            positions = floatArrayOf(0f, 0.5f, 1f)
                        )
                        shaderCache.specularShader = if (config.sheenEnabled) {
                            ClockColorEngine.buildSheenRimShader(
                                geom = sheenGeom,
                                colors = intArrayOf(
                                    Color.White.copy(alpha = 0.98f * rim).toArgb(),
                                    shadedPrimary.copy(alpha = 0.24f * rim).toArgb(),
                                    shadedSecondary.copy(alpha = 0.58f * rim).toArgb(),
                                    Color.White.copy(alpha = 0.90f * rim).toArgb()
                                ),
                                positions = floatArrayOf(0f, 0.38f, 0.70f, 1f)
                            )
                        } else null
                    }
                    ClockTextureType.BLUR -> {
                        val frostStops = stops.map {
                            ClockColorEngine.blendColors(android.graphics.Color.WHITE, it, tintMix)
                        }.toIntArray()
                        shaderCache.fillShader = ClockColorEngine.buildShader(
                            centerX = centerX,
                            centerY = midY,
                            spanW = spanW,
                            spanH = spanH,
                            config = config,
                            stops = frostStops,
                            alphaMultiplier = 0.32f * alphaFactor
                        )
                        shaderCache.meniscusShader = null
                        shaderCache.causticShader = null
                        shaderCache.specularShader = null
                    }
                    ClockTextureType.MICA -> {
                        shaderCache.fillShader = ClockColorEngine.buildShader(
                            centerX = centerX,
                            centerY = midY,
                            spanW = spanW,
                            spanH = spanH,
                            config = config,
                            stops = stops,
                            alphaMultiplier = (alphaFactor * 0.84f).coerceIn(0.25f, 0.95f),
                            darkness = config.micaDarkVeil * 0.25f
                        )
                        shaderCache.meniscusShader = null
                        shaderCache.causticShader = null
                        shaderCache.specularShader = null
                    }
                }
            }

            val rimScale = (config.rimStrokeWidthDp / 2f).coerceIn(0.25f, 4f)
            val bevelScale = (config.bevelDepthDp / 10f).coerceIn(0.2f, 2.8f)

            if (config.shadowDepth > 0.05f && effectiveTexture != ClockTextureType.BLUR) {
                shadowPaint.set(fillPaint)
                shadowPaint.shader = null
                shadowPaint.style = if (effectiveTexture == ClockTextureType.SOLID && config.solidOutlineWidthDp >= 0.25f) {
                    shadowPaint.strokeWidth = config.solidOutlineWidthDp * density.density
                    Paint.Style.STROKE
                } else Paint.Style.FILL
                val customShadow = Color(config.shadowColorHex)
                val shadowColor = if (effectiveTexture == ClockTextureType.MICA && config.shadowColorHex == 0xFF000000L) {
                    resolvedSecondary
                } else {
                    customShadow
                }
                shadowPaint.color = shadowColor.copy(alpha = 0.34f * config.shadowDepth).toArgb()
                val sx = (config.shadowOffsetXDp * config.shadowDepth).dp.toPx()
                val sy = (config.shadowOffsetYDp * config.shadowDepth).dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(
                    text,
                    centerX + sx,
                    centerY + sy,
                    shadowPaint
                )
            }

            when (effectiveTexture) {
                ClockTextureType.SOLID -> {
                    if (config.solidOutlineWidthDp >= 0.25f) {
                        fillPaint.style = Paint.Style.STROKE
                        fillPaint.strokeWidth = config.solidOutlineWidthDp.dp.toPx()
                    } else {
                        fillPaint.style = Paint.Style.FILL
                    }
                    fillPaint.shader = shaderCache.fillShader
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)
                }

                ClockTextureType.GLASS -> {
                    // 1. Watery translucent iOS Liquid Glass core
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = shaderCache.fillShader
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)

                    // 2. Internal curved meniscus catchlight
                    if (shaderCache.meniscusShader != null) {
                        fillPaint.shader = shaderCache.meniscusShader
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)
                    }

                    // 3. Chromatic caustic edge dispersion
                    if (shaderCache.causticShader != null && rim > 0.05f) {
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = (1.7f + rim * 1.4f) * rimScale
                        rimPaint.shader = shaderCache.causticShader
                        val shift = 1.1f + prism * 1.4f
                        drawContext.canvas.nativeCanvas.drawText(text, centerX + shift, centerY + shift, rimPaint)
                    }

                    // 4. Inner glossy droplet edge + outer crisp specular rim
                    if (rim > 0.03f) {
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        if (config.sheenEnabled) {
                            rimPaint.strokeWidth = (1.4f + rim * 1.2f) * rimScale
                            rimPaint.shader = null
                            rimPaint.color = Color.White.copy(alpha = 0.26f * rim).toArgb()
                            drawContext.canvas.nativeCanvas.drawText(text, centerX - 1.3f, centerY - 1.5f, rimPaint)
                        }
                        rimPaint.strokeWidth = (2.1f + rim * 2.1f) * rimScale
                        rimPaint.shader = shaderCache.specularShader
                        if (shaderCache.specularShader == null) {
                            rimPaint.color = shadeComposeColor(resolvedPrimary, darkness).copy(alpha = 0.85f * rim).toArgb()
                        }
                        val off = if (config.sheenEnabled) 0.9f else 0f
                        drawContext.canvas.nativeCanvas.drawText(text, centerX - off, centerY - off, rimPaint)
                    }
                }

                ClockTextureType.LIQUID_BEVEL -> {
                    // 1. Deep obsidian crystal fill
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = shaderCache.fillShader
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)

                    // 2. Mirrored diagonal diamond facet slice
                    if (shaderCache.meniscusShader != null) {
                        fillPaint.shader = shaderCache.meniscusShader
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)
                    }

                    // 3. Wide sculpted chamfer bevel + razor crystal edge + starburst glints
                    if (rim > 0.05f) {
                        val shadedPrimary = shadeComposeColor(resolvedPrimary, darkness)
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = (4.6f + rim * 3.6f) * bevelScale
                        rimPaint.shader = shaderCache.causticShader
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)

                        rimPaint.strokeWidth = (1.9f + rim * 1.5f) * rimScale
                        rimPaint.shader = shaderCache.specularShader
                        if (shaderCache.specularShader == null) {
                            rimPaint.color = shadedPrimary.copy(alpha = 0.86f * rim).toArgb()
                        }
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)

                        val flare = config.cornerFlareIntensity.coerceIn(0f, 1f)
                        if (config.sheenEnabled && flare > 0.08f) {
                            val flareShiftX = (config.sheenOffsetX.coerceIn(-2f, 2f) * size.width * 0.14f)
                            val flareShiftY = (config.sheenOffsetY.coerceIn(-2f, 2f) * (botY - topY) * 0.16f)
                            drawDiamondStarFlare(
                                cx = (centerX - (size.width * 0.16f) + flareShiftX).coerceIn(12f, size.width - 12f),
                                cy = (topY + (botY - topY) * 0.14f + flareShiftY).coerceIn(12f, size.height - 12f),
                                radius = (10f + flare * 12f),
                                color = Color.White.copy(alpha = 0.88f * rim * flare)
                            )
                            drawDiamondStarFlare(
                                cx = (centerX + (size.width * 0.16f) + flareShiftX * 0.5f).coerceIn(12f, size.width - 12f),
                                cy = (botY - (botY - topY) * 0.14f + flareShiftY * 0.5f).coerceIn(12f, size.height - 12f),
                                radius = (8f + flare * 9f),
                                color = resolvedSecondary.copy(alpha = 0.78f * rim * flare)
                            )
                        }
                    }
                }

                ClockTextureType.BLUR -> {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        fillPaint.style = Paint.Style.FILL
                        fillPaint.shader = shaderCache.fillShader
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)
                    }
                    if (rim > 0.1f) {
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = 1.1f * rimScale
                        rimPaint.shader = null
                        rimPaint.color = Color.White.copy(alpha = 0.24f * rim).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)
                    }
                }

                ClockTextureType.MICA -> {
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = shaderCache.fillShader
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)

                    if (rim > 0.08f) {
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = (1.5f + config.mineralGrain * 1.2f) * rimScale
                        rimPaint.shader = null
                        rimPaint.color = Color.White.copy(alpha = 0.34f * rim).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDiamondStarFlare(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = color.alpha * 0.22f), Color.Transparent),
            center = Offset(cx, cy),
            radius = radius
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
    drawLine(
        color = color,
        start = Offset(cx - radius * 0.9f, cy),
        end = Offset(cx + radius * 0.9f, cy),
        strokeWidth = 1.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(cx, cy - radius * 0.9f),
        end = Offset(cx, cy + radius * 0.9f),
        strokeWidth = 1.8f,
        cap = StrokeCap.Round
    )
}

private fun configureGlyphGeometry(
    paint: Paint,
    text: String,
    basePx: Float,
    typeface: android.graphics.Typeface,
    glyphScaleX: Float,
    supportsVariableAxes: Boolean,
    letterSpacingSp: Float,
    fontWeight: Int,
    fontWidthPercent: Float,
    maxWidth: Float,
    maxHeight: Float
) {
    paint.isAntiAlias = true
    paint.typeface = typeface
    paint.textSize = basePx
    paint.textScaleX = glyphScaleX
    paint.letterSpacing = letterSpacingSp / 100f
    paint.textAlign = Paint.Align.CENTER
    paint.isFakeBoldText = fontWeight >= 750
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && supportsVariableAxes) {
        paint.fontVariationSettings = "'wght' $fontWeight, 'wdth' ${fontWidthPercent.coerceIn(50f, 150f)}"
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && paint.fontVariationSettings != null) {
        paint.fontVariationSettings = null
    }

    val measuredW = paint.measureText(text)
    if (measuredW > maxWidth && measuredW > 0f) {
        paint.textSize *= (maxWidth / measuredW)
    }
    val fmCheck = paint.fontMetrics
    val measuredH = (fmCheck.descent - fmCheck.ascent) * 0.86f
    if (measuredH > maxHeight && measuredH > 0f) {
        paint.textSize *= (maxHeight / measuredH)
    }
}

private fun shadeComposeColor(base: Color, darkness: Float): Color {
    val d = darkness.coerceIn(0f, 1f) * 0.90f
    return Color(
        red = base.red * (1f - d) + 0.02f * d,
        green = base.green * (1f - d) + 0.03f * d,
        blue = base.blue * (1f - d) + 0.05f * d,
        alpha = base.alpha
    )
}

