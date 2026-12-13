package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.model.TextureTarget
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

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
    val dateFormatted = remember(minuteBucket) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(calendar.time)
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

    val cardHasTexture = config.textureTarget != TextureTarget.DIGITS
    val digitsHaveTexture = config.textureTarget != TextureTarget.CARD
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
                    if (cardHasTexture) {
                        ClockCardBackdropLayer(
                            config = config,
                            modifier = Modifier.matchParentSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (cardHasTexture) 14.dp else 4.dp,
                                vertical = if (isFullscreen) 18.dp else if (cardHasTexture) 10.dp else 4.dp
                            ),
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
                            applyDigitTexture = digitsHaveTexture,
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
private fun ClockCardBackdropLayer(
    config: ClockConfig,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(config.cardCornerRadiusDp.dp)
    val primary = Color(config.primaryColorHex)
    val secondary = Color(config.secondaryColorHex)
    val alpha = config.translucency.coerceIn(0.15f, 1f)
    val blurDp = config.blurRadiusDp.coerceIn(2f, 28f)

    when (config.textureType) {
        ClockTextureType.SOLID -> {
            val baseColor = Color(0xFF161D2C).copy(alpha = alpha.coerceAtLeast(0.84f))
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(
                        brush = if (config.useGradient) {
                            Brush.linearGradient(
                                colors = listOf(baseColor, secondary.copy(alpha = 0.24f * alpha))
                            )
                        } else {
                            Brush.linearGradient(listOf(baseColor, baseColor))
                        }
                    )
                    .border(
                        width = (0.6f + config.specularRim * 1.1f).dp,
                        color = primary.copy(alpha = 0.22f + config.specularRim * 0.25f),
                        shape = shape
                    )
            )
        }

        ClockTextureType.GLASS -> {
            val darkness = config.glassDarkness.coerceIn(0f, 1f)
            val rimAlpha = (0.34f + config.specularRim * 0.64f).coerceIn(0f, 0.98f)
            val prism = config.chromaticDispersion.coerceIn(0f, 1f)
            val shadedPrimary = shadeComposeColor(primary, darkness)
            val shadedSecondary = shadeComposeColor(secondary, darkness)
            val edgeEnd = if (config.useGradient) shadedSecondary else shadedPrimary
            val fillBrush = if (config.sheenEnabled) {
                Brush.linearGradient(
                    0.0f to shadedPrimary.copy(alpha = (0.20f + darkness * 0.42f) * alpha),
                    0.45f to shadeComposeColor(Color(0xFF101622), darkness * 0.6f).copy(alpha = (0.06f + darkness * 0.58f) * alpha),
                    1.0f to edgeEnd.copy(alpha = (0.18f + darkness * 0.36f) * alpha)
                )
            } else {
                val flatGlass = shadeComposeColor(primary, (darkness + 0.25f).coerceIn(0f, 1f))
                    .copy(alpha = (0.18f + darkness * 0.48f) * alpha)
                Brush.linearGradient(listOf(flatGlass, flatGlass))
            }
            val borderBrush = if (config.sheenEnabled) {
                Brush.linearGradient(
                    0.0f to shadedPrimary.copy(alpha = rimAlpha),
                    0.42f to shadedPrimary.copy(alpha = rimAlpha * (0.22f + prism * 0.30f)),
                    1.0f to edgeEnd.copy(alpha = rimAlpha * 0.78f)
                )
            } else {
                val flatBorder = shadedPrimary.copy(alpha = rimAlpha * 0.85f)
                Brush.linearGradient(listOf(flatBorder, flatBorder))
            }

            Box(
                modifier = modifier
                    .clip(shape)
                    .background(fillBrush)
                    .border(
                        width = (1.1f + config.specularRim * 1.25f).dp,
                        brush = borderBrush,
                        shape = shape
                    )
            )
        }

        ClockTextureType.LIQUID_BEVEL -> {
            val darkness = config.glassDarkness.coerceIn(0f, 1f)
            val rimAlpha = (0.45f + config.specularRim * 0.55f).coerceIn(0f, 1f)
            val shadedPrimary = shadeComposeColor(primary, darkness)
            val shadedSecondary = if (config.useGradient) shadeComposeColor(secondary, darkness) else shadedPrimary
            val borderBrush = if (config.sheenEnabled) {
                Brush.linearGradient(
                    0.0f to shadedPrimary.copy(alpha = 0.95f * rimAlpha),
                    0.42f to shadedPrimary.copy(alpha = (if (config.useGradient) 0.18f else 0.72f) * rimAlpha),
                    0.72f to shadedSecondary.copy(alpha = 0.34f * rimAlpha),
                    1.0f to shadedPrimary.copy(alpha = 0.82f * rimAlpha)
                )
            } else {
                val flatBorder = shadedPrimary.copy(alpha = 0.86f * rimAlpha)
                Brush.linearGradient(listOf(flatBorder, flatBorder))
            }
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF06090F).copy(alpha = (0.42f + darkness * 0.46f) * alpha),
                                shadeComposeColor(Color(0xFF1A2538), darkness).copy(alpha = (0.58f + darkness * 0.34f) * alpha),
                                shadedPrimary.copy(alpha = 0.22f * alpha)
                            )
                        )
                    )
                    .drawBehind {
                        // Inward soft bevel ring
                        val bevelWidth = (10f + config.specularRim * 8f).dp.toPx()
                        val bevelBrush = if (config.sheenEnabled) {
                            Brush.linearGradient(
                                0.0f to shadedPrimary.copy(alpha = 0.24f * rimAlpha),
                                0.5f to Color.Transparent,
                                1.0f to shadedSecondary.copy(alpha = 0.22f * rimAlpha)
                            )
                        } else {
                            val flatBevel = shadedPrimary.copy(alpha = 0.16f * rimAlpha)
                            Brush.linearGradient(listOf(flatBevel, flatBevel))
                        }
                        drawRoundRect(
                            brush = bevelBrush,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                config.cardCornerRadiusDp.dp.toPx(),
                                config.cardCornerRadiusDp.dp.toPx()
                            ),
                            style = Stroke(width = bevelWidth)
                        )

                        if (config.sheenEnabled) {
                            // Pinpoint corner specular flares (tinted & darkened cleanly with glassDarkness)
                            val flareRadius = min(size.width, size.height) * 0.26f
                            val tlCenter = Offset(size.width * 0.12f, size.height * 0.08f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        shadedPrimary.copy(alpha = 0.72f * rimAlpha),
                                        shadedPrimary.copy(alpha = 0.18f * rimAlpha),
                                        Color.Transparent
                                    ),
                                    center = tlCenter,
                                    radius = flareRadius
                                ),
                                radius = flareRadius,
                                center = tlCenter
                            )
                            val brCenter = Offset(size.width * 0.88f, size.height * 0.92f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        shadedSecondary.copy(alpha = 0.58f * rimAlpha),
                                        shadedSecondary.copy(alpha = 0.22f * rimAlpha),
                                        Color.Transparent
                                    ),
                                    center = brCenter,
                                    radius = flareRadius * 0.9f
                                ),
                                radius = flareRadius * 0.9f,
                                center = brCenter
                            )
                        }
                    }
                    .border(
                        width = (1.0f + config.specularRim * 1.1f).dp,
                        brush = borderBrush,
                        shape = shape
                    )
            )
        }

        ClockTextureType.BLUR -> {
            // Frosted Blur texture: true diffused Gaussian frost texture across the card body
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur((blurDp * 0.75f).dp)
            } else Modifier

            Box(modifier = modifier.clip(shape)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(4.dp)
                        .clip(shape)
                        .then(blurModifier)
                        .background(
                            Brush.linearGradient(
                                0.0f to primary.copy(alpha = 0.26f * alpha),
                                0.5f to Color.White.copy(alpha = 0.14f * alpha),
                                1.0f to secondary.copy(alpha = 0.28f * alpha)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.26f * config.specularRim),
                            shape = shape
                        )
                )
            }
        }

        ClockTextureType.MICA -> {
            val micaTintA = primary.copy(alpha = 0.16f * alpha)
            val micaTintB = secondary.copy(alpha = 0.25f * alpha)
            val darkVeil = Color(0xFF101622).copy(alpha = 0.56f * alpha)
            val grainAlphaInt = ((config.mineralGrain * 0.18f).coerceIn(0f, 0.22f) * 255).toInt()

            val grainBitmap = remember(grainAlphaInt) {
                if (grainAlphaInt <= 2) null
                else {
                    val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
                    val rng = Random(42)
                    for (y in 0 until 48 step 2) {
                        for (x in 0 until 48 step 2) {
                            if (rng.nextFloat() < 0.38f) {
                                val c = if ((x + y) % 4 == 0) {
                                    android.graphics.Color.argb(grainAlphaInt, 255, 255, 255)
                                } else {
                                    android.graphics.Color.argb((grainAlphaInt * 0.8f).toInt(), 0, 0, 0)
                                }
                                bmp.setPixel(x, y, c)
                            }
                        }
                    }
                    bmp
                }
            }

            val grainPaint = remember(grainBitmap) {
                grainBitmap?.let { bmp ->
                    Paint().apply {
                        shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                    }
                }
            }

            Box(
                modifier = modifier
                    .clip(shape)
                    .background(Brush.radialGradient(colors = listOf(micaTintB, micaTintA, darkVeil)))
                    .drawBehind {
                        if (grainPaint != null) {
                            drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, grainPaint)
                        }
                    }
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f * config.specularRim),
                                secondary.copy(alpha = 0.34f * config.specularRim)
                            )
                        ),
                        shape = shape
                    )
            )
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
    applyDigitTexture: Boolean,
    isCompactStage: Boolean,
    maxAvailableHeightDp: Float
) {
    val scaleFactor = if (isCompactStage) 0.90f else 1.0f
    // No maximum cap — honors any user-entered font size!
    val effectiveSizeSp = (config.fontSizeSp * scaleFactor).coerceAtLeast(16f)
    val accentColor = Color(config.secondaryColorHex)
    val primaryColor = Color(config.primaryColorHex)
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
                            applyTexture = applyDigitTexture,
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
                            applyTexture = applyDigitTexture,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (showSecondsEffective) {
                        ClockGlyphCanvasText(
                            text = ":$secondText",
                            fontSizeSp = (effectiveSizeSp * 0.34f).coerceAtLeast(20f),
                            maxBoxHeightDp = perRowMaxDp * 0.56f,
                            typeface = typeface,
                            glyphScaleX = glyphScaleX,
                            supportsVariableAxes = supportsVariableAxes,
                            letterSpacingSp = config.letterSpacingSp,
                            fontWeight = config.fontWeight,
                            config = config,
                            applyTexture = applyDigitTexture,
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
                    applyTexture = applyDigitTexture,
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
                    applyTexture = applyDigitTexture,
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
    applyTexture: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = Color(config.primaryColorHex)
    val secondary = Color(config.secondaryColorHex)
    val effectiveTexture = if (applyTexture) config.textureType else ClockTextureType.SOLID
    val alpha = config.translucency.coerceIn(0.2f, 1f)
    val rim = config.specularRim.coerceIn(0f, 1f)
    val prism = config.chromaticDispersion.coerceIn(0f, 1f)
    val darkness = config.glassDarkness.coerceIn(0f, 1f)
    val blurDp = config.blurRadiusDp.coerceIn(2f, 28f)

    val hourAngleDeg = ((hour12 % 12) + minuteInt / 60f) * 30f - 90f
    val minAngleDeg = (minuteInt + secondInt / 60f) * 6f - 90f
    val secAngleDeg = secondInt * 6f - 90f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Frosted Blur texture applies Gaussian blur exclusively when BLUR texture is active
        if (effectiveTexture == ClockTextureType.BLUR && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .blur((blurDp * 0.45f).dp)
            ) {
                drawAnalogClockPrimitives(
                    primary = primary,
                    secondary = secondary,
                    effectiveTexture = effectiveTexture,
                    alpha = alpha * 0.75f,
                    rim = rim,
                    prism = prism,
                    darkness = darkness,
                    useGradient = config.useGradient,
                    sheenEnabled = config.sheenEnabled,
                    sheenAngleDeg = config.sheenAngleDeg,
                    shadowDepth = 0f,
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
                effectiveTexture = effectiveTexture,
                alpha = alpha,
                rim = rim,
                prism = prism,
                darkness = darkness,
                useGradient = config.useGradient,
                sheenEnabled = config.sheenEnabled,
                sheenAngleDeg = config.sheenAngleDeg,
                shadowDepth = config.shadowDepth,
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
    effectiveTexture: ClockTextureType,
    alpha: Float,
    rim: Float,
    prism: Float,
    darkness: Float,
    useGradient: Boolean,
    sheenEnabled: Boolean,
    sheenAngleDeg: Float,
    shadowDepth: Float,
    hourAngleDeg: Float,
    minAngleDeg: Float,
    secAngleDeg: Float,
    showSeconds: Boolean,
    frostUnderlayOnly: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = min(size.width, size.height) * 0.46f
    val shadedPrimary = shadeComposeColor(primary, darkness)
    val shadedSecondary = if (useGradient) shadeComposeColor(secondary, darkness) else shadedPrimary
    val sheenRad = sheenAngleDeg * (PI / 180.0)
    val gStart = Offset(cx - (cos(sheenRad) * radius).toFloat(), cy - (sin(sheenRad) * radius).toFloat())
    val gEnd = Offset(cx + (cos(sheenRad) * radius).toFloat(), cy + (sin(sheenRad) * radius).toFloat())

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
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            ClockTextureType.GLASS -> {
                if (sheenEnabled) {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                shadedPrimary.copy(alpha = (0.18f + darkness * 0.44f) * alpha),
                                shadeComposeColor(Color(0xFF101622), darkness).copy(alpha = (0.06f + darkness * 0.56f) * alpha),
                                shadedSecondary.copy(alpha = (0.18f + darkness * 0.36f) * alpha)
                            ),
                            start = gStart,
                            end = gEnd
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                    val midAlpha = if (useGradient) 0.20f * rim else 0.72f * rim
                    val bezelBrush = if (prism > 0.03f) {
                        Brush.linearGradient(
                            0.0f to shadedPrimary.copy(alpha = 0.92f * rim),
                            0.45f to shadeComposeColor(Color(0xFF5CE1FF), darkness * 0.85f).copy(alpha = prism * 0.68f * rim),
                            0.75f to shadeComposeColor(Color(0xFFC084FC), darkness * 0.85f).copy(alpha = prism * 0.56f * rim),
                            1.0f to shadedSecondary.copy(alpha = 0.78f * rim),
                            start = gStart,
                            end = gEnd
                        )
                    } else {
                        Brush.linearGradient(
                            0.0f to shadedPrimary.copy(alpha = 0.92f * rim),
                            0.50f to shadedPrimary.copy(alpha = midAlpha),
                            1.0f to shadedSecondary.copy(alpha = 0.78f * rim),
                            start = gStart,
                            end = gEnd
                        )
                    }
                    drawCircle(
                        brush = bezelBrush,
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (1.6f + rim * 1.4f).dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = shadeComposeColor(primary, (darkness + 0.25f).coerceIn(0f, 1f))
                            .copy(alpha = (0.18f + darkness * 0.48f) * alpha),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = shadedPrimary.copy(alpha = 0.86f * rim),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (1.6f + rim * 1.4f).dp.toPx())
                    )
                }
            }
            ClockTextureType.LIQUID_BEVEL -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0xFF06090F).copy(alpha = (0.45f + darkness * 0.45f) * alpha),
                            shadeComposeColor(Color(0xFF1E293B), darkness).copy(alpha = (0.60f + darkness * 0.32f) * alpha),
                            shadedPrimary.copy(alpha = 0.22f * alpha)
                        )
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                if (sheenEnabled) {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                shadedPrimary.copy(alpha = 0.24f * rim),
                                Color.Transparent,
                                shadedSecondary.copy(alpha = 0.22f * rim)
                            ),
                            start = gStart,
                            end = gEnd
                        ),
                        radius = radius - 4.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 8.dp.toPx())
                    )
                    val tl = Offset(cx - radius * 0.68f, cy - radius * 0.68f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(shadedPrimary.copy(alpha = 0.78f * rim), Color.Transparent),
                            center = tl,
                            radius = radius * 0.32f
                        ),
                        radius = radius * 0.32f,
                        center = tl
                    )
                    val bevelMid = if (useGradient) 0.16f * rim else 0.72f * rim
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                shadedPrimary.copy(alpha = 0.95f * rim),
                                shadedPrimary.copy(alpha = bevelMid),
                                shadedSecondary.copy(alpha = 0.80f * rim)
                            ),
                            start = gStart,
                            end = gEnd
                        ),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = shadedPrimary.copy(alpha = 0.16f * rim),
                        radius = radius - 4.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 8.dp.toPx())
                    )
                    drawCircle(
                        color = shadedPrimary.copy(alpha = 0.86f * rim),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }
            ClockTextureType.BLUR -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.16f * alpha), secondary.copy(alpha = 0.18f * alpha))
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.32f * rim),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            ClockTextureType.MICA -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(secondary.copy(alpha = 0.28f * alpha), primary.copy(alpha = 0.12f * alpha), Color(0xFF0E1420).copy(alpha = 0.55f * alpha))
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.45f * rim),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // 12 precision dial hour markers (no font glyphs!)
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
                color = if (isQuarter) primary.copy(alpha = 0.90f * alpha) else primary.copy(alpha = 0.45f * alpha),
                start = start,
                end = end,
                strokeWidth = (if (isQuarter) 3.2f else 1.8f).dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    val handPrimaryBrush = when (effectiveTexture) {
        ClockTextureType.GLASS -> Brush.linearGradient(
            colors = listOf(shadedPrimary.copy(alpha = 0.95f * alpha), shadedSecondary.copy(alpha = 0.65f * alpha)),
            start = gStart,
            end = gEnd
        )
        ClockTextureType.LIQUID_BEVEL -> Brush.linearGradient(
            colors = listOf(shadedPrimary.copy(alpha = 0.95f * alpha), shadedPrimary.copy(alpha = 0.55f * alpha), shadedSecondary.copy(alpha = 0.85f * alpha)),
            start = gStart,
            end = gEnd
        )
        ClockTextureType.BLUR -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.62f * alpha), secondary.copy(alpha = 0.48f * alpha))
        )
        ClockTextureType.MICA -> Brush.linearGradient(
            listOf(primary.copy(alpha = 0.9f * alpha), secondary.copy(alpha = 0.75f * alpha))
        )
        ClockTextureType.SOLID -> Brush.linearGradient(
            listOf(primary.copy(alpha = alpha), primary.copy(alpha = alpha))
        )
    }

    // Hour hand
    val hourRad = hourAngleDeg * (PI / 180.0)
    val hourEnd = Offset(
        cx + (cos(hourRad) * radius * 0.50f).toFloat(),
        cy + (sin(hourRad) * radius * 0.50f).toFloat()
    )
    if (shadowDepth > 0.05f && !frostUnderlayOnly) {
        drawLine(
            color = Color.Black.copy(alpha = 0.30f * shadowDepth),
            start = Offset(cx + 2f, cy + 4f),
            end = Offset(hourEnd.x + 2f, hourEnd.y + 4f),
            strokeWidth = 7.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawLine(
        brush = handPrimaryBrush,
        start = Offset(cx, cy),
        end = hourEnd,
        strokeWidth = 6.5.dp.toPx(),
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
            color = Color.Black.copy(alpha = 0.28f * shadowDepth),
            start = Offset(cx + 2f, cy + 4f),
            end = Offset(minEnd.x + 2f, minEnd.y + 4f),
            strokeWidth = 4.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawLine(
        brush = handPrimaryBrush,
        start = Offset(cx, cy),
        end = minEnd,
        strokeWidth = 4.4.dp.toPx(),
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
            strokeWidth = 2.0.dp.toPx(),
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
    applyTexture: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val basePx = with(density) { fontSizeSp.sp.toPx() }
    val requestedHeightDp = with(density) { (basePx * 0.90f).toDp() }
    val boxHeightDp = minOf(requestedHeightDp.value, maxBoxHeightDp).dp
    val primaryColor = Color(config.primaryColorHex)
    val secondaryColor = Color(config.secondaryColorHex)
    val effectiveTexture = if (applyTexture) config.textureType else ClockTextureType.SOLID
    val blurDp = config.blurRadiusDp.coerceIn(2f, 28f)

    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val rimPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val blurUnderPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val shadowPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val shaderCache = remember { GlyphShaderCache() }

    Box(modifier = modifier.height(boxHeightDp)) {
        // Blur is a dedicated Frosted Blur texture (only renders blurred glyphs when BLUR texture is active!)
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
                blurUnderPaint.style = Paint.Style.FILL
                blurUnderPaint.shader = LinearGradient(
                    0f, cy + fm.ascent,
                    size.width, cy + fm.descent,
                    primaryColor.copy(alpha = 0.72f * alphaFactor).toArgb(),
                    secondaryColor.copy(alpha = 0.65f * alphaFactor).toArgb(),
                    Shader.TileMode.CLAMP
                )
                drawContext.canvas.nativeCanvas.drawText(text, cx, cy, blurUnderPaint)
            }
        }

        // Sharp GPU-accelerated glyph rendering (only skips fill when BLUR texture uses RenderEffect above, keeping delicate frosted outline)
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

            val newStyleKey = (
                effectiveTexture.ordinal.toLong() * 131L +
                    config.primaryColorHex * 31L +
                    config.secondaryColorHex * 17L +
                    (alphaFactor * 100f).roundToInt().toLong() * 13L +
                    (darkness * 100f).roundToInt().toLong() * 11L +
                    config.sheenAngleDeg.roundToInt().toLong() * 9L +
                    (prism * 100f).roundToInt().toLong() * 7L +
                    (rim * 100f).roundToInt().toLong() * 5L +
                    (if (config.useGradient) 1L else 0L) +
                    (if (config.sheenEnabled) 2L else 0L)
                )

            if (shaderCache.styleKey != newStyleKey) {
                shaderCache.styleKey = newStyleKey
                val shadedPrimary = shadeComposeColor(primaryColor, darkness)
                val shadedSecondary = if (config.useGradient) {
                    shadeComposeColor(secondaryColor, darkness)
                } else {
                    shadedPrimary
                }
                val angleRad = config.sheenAngleDeg * (PI / 180.0)
                val halfW = (size.width * 0.44f).coerceAtLeast(32f)
                val halfH = ((botY - topY) * 0.54f).coerceAtLeast(24f)
                val midY = (topY + botY) / 2f
                val gx1 = centerX - (cos(angleRad) * halfW).toFloat()
                val gy1 = midY - (sin(angleRad) * halfH).toFloat()
                val gx2 = centerX + (cos(angleRad) * halfW).toFloat()
                val gy2 = midY + (sin(angleRad) * halfH).toFloat()

                when (effectiveTexture) {
                    ClockTextureType.SOLID -> {
                        shaderCache.fillShader = if (config.useGradient) {
                            LinearGradient(
                                gx1, gy1, gx2, gy2,
                                primaryColor.copy(alpha = alphaFactor).toArgb(),
                                secondaryColor.copy(alpha = alphaFactor).toArgb(),
                                Shader.TileMode.CLAMP
                            )
                        } else null
                        shaderCache.causticShader = null
                        shaderCache.specularShader = null
                    }
                    ClockTextureType.GLASS -> {
                        if (config.sheenEnabled) {
                            val topAlpha = (alphaFactor * (0.34f + darkness * 0.50f)).coerceIn(0.10f, 0.92f)
                            val midAlpha = (alphaFactor * (0.08f + darkness * 0.62f)).coerceIn(0.03f, 0.88f)
                            val botAlpha = (alphaFactor * (0.28f + darkness * 0.52f)).coerceIn(0.08f, 0.90f)
                            val coreMid = shadeComposeColor(primaryColor, (darkness + 0.45f).coerceIn(0f, 1f))
                            shaderCache.fillShader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    shadedPrimary.copy(alpha = topAlpha).toArgb(),
                                    coreMid.copy(alpha = midAlpha).toArgb(),
                                    shadedSecondary.copy(alpha = botAlpha).toArgb()
                                ),
                                floatArrayOf(0f, 0.48f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        } else {
                            shaderCache.fillShader = null
                        }

                        // Chromatic prism edge dispersion ONLY appears when prism > 0; otherwise stays pure edge color
                        if (prism > 0.03f) {
                            val prismCyan = shadeComposeColor(Color(0xFF5CE1FF), darkness * 0.85f)
                                .copy(alpha = prism * 0.82f * rim)
                            val prismViolet = shadeComposeColor(Color(0xFFC084FC), darkness * 0.85f)
                                .copy(alpha = prism * 0.72f * rim)
                            shaderCache.causticShader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    Color.Transparent.toArgb(),
                                    prismCyan.toArgb(),
                                    shadedSecondary.copy(alpha = 0.65f * rim).toArgb(),
                                    prismViolet.toArgb()
                                ),
                                floatArrayOf(0f, 0.45f, 0.78f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        } else {
                            shaderCache.causticShader = null
                        }

                        if (config.sheenEnabled) {
                            val sliceMidAlpha = if (config.useGradient) 0.18f * rim else 0.75f * rim
                            shaderCache.specularShader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    shadedPrimary.copy(alpha = 0.95f * rim).toArgb(),
                                    shadedPrimary.copy(alpha = sliceMidAlpha).toArgb(),
                                    shadedSecondary.copy(alpha = 0.78f * rim).toArgb()
                                ),
                                floatArrayOf(0f, 0.48f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        } else {
                            shaderCache.specularShader = null
                        }
                    }
                    ClockTextureType.LIQUID_BEVEL -> {
                        if (config.sheenEnabled) {
                            val centerDark = Color(0xFF06090F).copy(alpha = (0.36f + darkness * 0.56f) * alphaFactor)
                            val edgeTintA = shadeComposeColor(primaryColor, (0.35f + darkness * 0.60f).coerceIn(0f, 1f))
                                .copy(alpha = (0.42f + darkness * 0.45f) * alphaFactor)
                            val edgeTintB = if (config.useGradient) {
                                shadeComposeColor(secondaryColor, (0.25f + darkness * 0.65f).coerceIn(0f, 1f))
                                    .copy(alpha = (0.34f + darkness * 0.48f) * alphaFactor)
                            } else edgeTintA

                            shaderCache.fillShader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(edgeTintA.toArgb(), centerDark.toArgb(), edgeTintB.toArgb()),
                                floatArrayOf(0f, 0.5f, 1f),
                                Shader.TileMode.CLAMP
                            )
                            shaderCache.causticShader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    shadedPrimary.copy(alpha = 0.28f * rim).toArgb(),
                                    Color.Transparent.toArgb(),
                                    shadedSecondary.copy(alpha = 0.24f * rim).toArgb()
                                ),
                                floatArrayOf(0f, 0.5f, 1f),
                                Shader.TileMode.CLAMP
                            )
                            val midAlpha = if (config.useGradient) 0.18f * rim else 0.72f * rim
                            shaderCache.specularShader = LinearGradient(
                                gx1, gy1, gx2, gy2,
                                intArrayOf(
                                    shadedPrimary.copy(alpha = 0.96f * rim).toArgb(),
                                    shadedPrimary.copy(alpha = midAlpha).toArgb(),
                                    shadedSecondary.copy(alpha = 0.42f * rim).toArgb(),
                                    shadedPrimary.copy(alpha = 0.88f * rim).toArgb()
                                ),
                                floatArrayOf(0f, 0.42f, 0.72f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        } else {
                            shaderCache.fillShader = null
                            shaderCache.causticShader = null
                            shaderCache.specularShader = null
                        }
                    }
                    ClockTextureType.BLUR -> {
                        shaderCache.fillShader = LinearGradient(
                            gx1, gy1, gx2, gy2,
                            primaryColor.copy(alpha = 0.30f * alphaFactor).toArgb(),
                            (if (config.useGradient) secondaryColor else primaryColor).copy(alpha = 0.24f * alphaFactor).toArgb(),
                            Shader.TileMode.CLAMP
                        )
                        shaderCache.causticShader = null
                        shaderCache.specularShader = null
                    }
                    ClockTextureType.MICA -> {
                        val micaTop = primaryColor.copy(alpha = (alphaFactor * 0.78f).coerceIn(0.25f, 0.92f))
                        val micaMid = (if (config.useGradient) secondaryColor else primaryColor)
                            .copy(alpha = (alphaFactor * 0.56f).coerceIn(0.18f, 0.78f))
                        shaderCache.fillShader = LinearGradient(
                            gx1, gy1, gx2, gy2,
                            intArrayOf(
                                micaTop.toArgb(),
                                micaMid.toArgb(),
                                micaTop.copy(alpha = micaTop.alpha * 0.85f).toArgb()
                            ),
                            floatArrayOf(0f, 0.52f, 1f),
                            Shader.TileMode.CLAMP
                        )
                        shaderCache.causticShader = null
                        shaderCache.specularShader = null
                    }
                }
            }

            if (config.shadowDepth > 0.05f && effectiveTexture != ClockTextureType.BLUR) {
                shadowPaint.set(fillPaint)
                shadowPaint.shader = null
                shadowPaint.style = Paint.Style.FILL
                val shadowColor = if (effectiveTexture == ClockTextureType.MICA) secondaryColor else Color.Black
                shadowPaint.color = shadowColor.copy(alpha = 0.28f * config.shadowDepth).toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    text,
                    centerX + 1.5f * config.shadowDepth,
                    centerY + 6f * config.shadowDepth,
                    shadowPaint
                )
            }

            when (effectiveTexture) {
                ClockTextureType.SOLID -> {
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = shaderCache.fillShader
                    if (shaderCache.fillShader == null) {
                        fillPaint.color = primaryColor.copy(alpha = alphaFactor).toArgb()
                    }
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)
                }

                ClockTextureType.GLASS -> {
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = shaderCache.fillShader
                    if (shaderCache.fillShader == null) {
                        val flatCore = shadeComposeColor(primaryColor, (darkness + 0.25f).coerceIn(0f, 1f))
                        fillPaint.color = flatCore.copy(alpha = (alphaFactor * (0.22f + darkness * 0.56f)).coerceIn(0.08f, 0.92f)).toArgb()
                    }
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)

                    if (shaderCache.causticShader != null && rim > 0.05f) {
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = 1.8f + rim * 1.5f
                        rimPaint.shader = shaderCache.causticShader
                        val shift = 1.0f + prism * 1.4f
                        drawContext.canvas.nativeCanvas.drawText(text, centerX + shift, centerY + shift, rimPaint)
                    }

                    if (rim > 0.03f) {
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = 2.0f + rim * 2.0f
                        rimPaint.shader = shaderCache.specularShader
                        if (shaderCache.specularShader == null) {
                            rimPaint.color = shadeComposeColor(primaryColor, darkness).copy(alpha = 0.85f * rim).toArgb()
                        }
                        val off = if (config.sheenEnabled) 1.0f else 0f
                        drawContext.canvas.nativeCanvas.drawText(text, centerX - off, centerY - off, rimPaint)
                    }
                }

                ClockTextureType.LIQUID_BEVEL -> {
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = shaderCache.fillShader
                    if (shaderCache.fillShader == null) {
                        fillPaint.color = shadeComposeColor(Color(0xFF0A0F18), darkness)
                            .copy(alpha = (0.45f + darkness * 0.42f) * alphaFactor).toArgb()
                    }
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)

                    // Thick inward bevel halo + outer contour
                    if (rim > 0.05f) {
                        val shadedPrimary = shadeComposeColor(primaryColor, darkness)
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = 4.2f + rim * 3.4f
                        rimPaint.shader = shaderCache.causticShader
                        if (shaderCache.causticShader == null) {
                            rimPaint.color = shadedPrimary.copy(alpha = 0.20f * rim).toArgb()
                        }
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)

                        rimPaint.strokeWidth = 1.8f + rim * 1.4f
                        rimPaint.shader = shaderCache.specularShader
                        if (shaderCache.specularShader == null) {
                            rimPaint.color = shadedPrimary.copy(alpha = 0.86f * rim).toArgb()
                        }
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)
                    }
                }

                ClockTextureType.BLUR -> {
                    // On API < 31 fallback, draw soft translucent frost fill; on API 31+, blurred layer above handles fill
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        fillPaint.style = Paint.Style.FILL
                        fillPaint.shader = shaderCache.fillShader
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)
                    }
                    // Subtle frosted inner contour so digits remain crisp enough to read while softly blurred
                    if (rim > 0.1f) {
                        rimPaint.set(fillPaint)
                        rimPaint.style = Paint.Style.STROKE
                        rimPaint.strokeWidth = 1.1f
                        rimPaint.shader = null
                        rimPaint.color = Color.White.copy(alpha = 0.22f * rim).toArgb()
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
                        rimPaint.strokeWidth = 1.5f + config.mineralGrain * 1.2f
                        rimPaint.shader = null
                        rimPaint.color = Color.White.copy(alpha = 0.34f * rim).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)
                    }
                }
            }
        }
    }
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

