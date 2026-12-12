package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt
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
    // Only tick at 500ms if pulsing colon is visible; otherwise 1000ms (or 15s if seconds hidden)
    val tickIntervalMs = when {
        config.pulseSeparator && (config.layoutStyle == ClockLayoutStyle.INLINE || config.layoutStyle == ClockLayoutStyle.ORBITAL) -> 500L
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
    val minuteText = String.format(Locale.US, "%02d", calendar.get(Calendar.MINUTE))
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
        // Fixed-Width Clock Container (Widget width stays fixed while font glyph width changes!)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val fixedWidgetWidth = minOf(maxWidth, 380.dp)

            Box(
                modifier = Modifier
                    .width(fixedWidgetWidth)
                    .offset { IntOffset(aodShiftX, aodShiftY) }
                    .then(
                        if (cardHasTexture) {
                            Modifier.clockCardMaterial(config = config)
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 18.dp, vertical = if (isFullscreen) 26.dp else 16.dp),
                contentAlignment = Alignment.Center
            ) {
                ClockLayoutContent(
                    config = config,
                    hourText = hourText,
                    minuteText = minuteText,
                    secondText = secondText,
                    secondInt = secondInt,
                    amPmText = amPmText,
                    dateFormatted = dateFormatted,
                    colonVisible = colonVisible,
                    typeface = styledTypeface,
                    glyphScaleX = glyphScaleX,
                    applyDigitTexture = digitsHaveTexture,
                    isCompactStage = !isFullscreen
                )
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
private fun Modifier.clockCardMaterial(config: ClockConfig): Modifier {
    val shape = RoundedCornerShape(config.cardCornerRadiusDp.dp)
    val primary = Color(config.primaryColorHex)
    val secondary = Color(config.secondaryColorHex)
    val alpha = config.translucency.coerceIn(0.15f, 1f)

    return when (config.textureType) {
        ClockTextureType.SOLID -> {
            val baseColor = Color(0xFF161D2C).copy(alpha = alpha.coerceAtLeast(0.84f))
            this
                .clip(shape)
                .background(
                    brush = if (config.useGradient) {
                        Brush.linearGradient(
                            colors = listOf(baseColor, secondary.copy(alpha = 0.22f * alpha))
                        )
                    } else {
                        Brush.linearGradient(listOf(baseColor, baseColor))
                    }
                )
                .border(
                    width = (0.6f + config.specularRim * 1.1f).dp,
                    color = primary.copy(alpha = 0.20f + config.specularRim * 0.25f),
                    shape = shape
                )
        }

        ClockTextureType.GLASS -> {
            val glassTintTop = Color.White.copy(alpha = 0.18f * alpha)
            val glassTintBottom = secondary.copy(alpha = 0.14f * alpha)
            val rimAlpha = (0.25f + config.specularRim * 0.60f).coerceIn(0f, 0.95f)
            this
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(glassTintTop, Color.White.copy(alpha = 0.05f * alpha), glassTintBottom)
                    )
                )
                .border(
                    width = (0.8f + config.specularRim * 1.1f).dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = rimAlpha),
                            Color.White.copy(alpha = rimAlpha * 0.15f),
                            secondary.copy(alpha = rimAlpha * 0.65f)
                        )
                    ),
                    shape = shape
                )
        }

        ClockTextureType.MICA -> {
            val micaTintA = primary.copy(alpha = 0.15f * alpha)
            val micaTintB = secondary.copy(alpha = 0.24f * alpha)
            val darkVeil = Color(0xFF101622).copy(alpha = 0.56f * alpha)
            val grainAlphaInt = ((config.mineralGrain * 0.18f).coerceIn(0f, 0.22f) * 255).toInt()

            // Pre-bake a tiny tileable 48x48 noise pattern once per grain level (zero per-frame loop!)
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

            this
                .clip(shape)
                .background(
                    Brush.radialGradient(colors = listOf(micaTintB, micaTintA, darkVeil))
                )
                .drawBehind {
                    if (grainPaint != null) {
                        drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, grainPaint)
                    }
                }
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.25f * config.specularRim),
                            secondary.copy(alpha = 0.30f * config.specularRim)
                        )
                    ),
                    shape = shape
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
    secondInt: Int,
    amPmText: String,
    dateFormatted: String,
    colonVisible: Boolean,
    typeface: android.graphics.Typeface,
    glyphScaleX: Float,
    applyDigitTexture: Boolean,
    isCompactStage: Boolean
) {
    val scaleFactor = if (isCompactStage) 0.78f else 1.0f
    val effectiveSizeSp = (config.fontSizeSp * scaleFactor).coerceIn(34f, 136f)
    val accentColor = Color(config.secondaryColorHex)
    val primaryColor = Color(config.primaryColorHex)
    val showDateEffective = config.showDate && !config.clearClockMode
    val showSecondsEffective = config.showSeconds && !config.clearClockMode

    when (config.layoutStyle) {
        ClockLayoutStyle.STACKED -> {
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
                            typeface = typeface,
                            glyphScaleX = glyphScaleX,
                            letterSpacingSp = config.letterSpacingSp,
                            fontWeight = config.fontWeight,
                            config = config,
                            applyTexture = applyDigitTexture,
                            modifier = Modifier.fillMaxWidth()
                        )

                        ClockGlyphCanvasText(
                            text = minuteText,
                            fontSizeSp = effectiveSizeSp,
                            typeface = typeface,
                            glyphScaleX = glyphScaleX,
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
                            typeface = typeface,
                            glyphScaleX = glyphScaleX,
                            letterSpacingSp = config.letterSpacingSp,
                            fontWeight = config.fontWeight,
                            config = config,
                            applyTexture = applyDigitTexture,
                            modifier = Modifier
                                .weight(0.36f)
                                .padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }

        ClockLayoutStyle.INLINE -> {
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
                    fontSizeSp = effectiveSizeSp * 0.76f,
                    typeface = typeface,
                    glyphScaleX = glyphScaleX,
                    letterSpacingSp = config.letterSpacingSp,
                    fontWeight = config.fontWeight,
                    config = config,
                    applyTexture = applyDigitTexture,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showDateEffective || amPmText.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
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

        ClockLayoutStyle.EDITORIAL -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    ClockGlyphCanvasText(
                        text = hourText,
                        fontSizeSp = effectiveSizeSp * 0.98f,
                        typeface = typeface,
                        glyphScaleX = glyphScaleX,
                        letterSpacingSp = config.letterSpacingSp,
                        fontWeight = config.fontWeight,
                        config = config,
                        applyTexture = applyDigitTexture,
                        modifier = Modifier.weight(1.1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1.1f),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accentColor.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ClockGlyphCanvasText(
                                        text = minuteText,
                                        fontSizeSp = effectiveSizeSp * 0.54f,
                                        typeface = typeface,
                                        glyphScaleX = glyphScaleX,
                                        letterSpacingSp = config.letterSpacingSp,
                                        fontWeight = config.fontWeight,
                                        config = config,
                                        applyTexture = applyDigitTexture,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (showSecondsEffective) {
                                ClockGlyphCanvasText(
                                    text = ":$secondText",
                                    fontSizeSp = (effectiveSizeSp * 0.30f).coerceAtLeast(18f),
                                    typeface = typeface,
                                    glyphScaleX = glyphScaleX,
                                    letterSpacingSp = config.letterSpacingSp,
                                    fontWeight = config.fontWeight,
                                    config = config,
                                    applyTexture = applyDigitTexture,
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .padding(bottom = 6.dp)
                                )
                            }
                        }
                        if (amPmText.isNotEmpty()) {
                            Text(
                                text = amPmText,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                        }
                    }
                }
                if (showDateEffective) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = dateFormatted,
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor.copy(alpha = 0.80f)
                    )
                }
            }
        }

        ClockLayoutStyle.ORBITAL -> {
            val ringSize = if (isCompactStage) 184.dp else 248.dp
            Box(
                modifier = Modifier.size(ringSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 6.dp.toPx()
                    val inset = strokePx / 2f + 4.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    drawArc(
                        color = primaryColor.copy(alpha = 0.16f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )
                    val sweep = (secondInt / 60f) * 360f
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(accentColor, primaryColor, accentColor)
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep.coerceAtLeast(4f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    val sep = if (colonVisible) ":" else " "
                    val orbitalTime = if (showSecondsEffective) {
                        "$hourText$sep$minuteText$sep$secondText"
                    } else {
                        "$hourText$sep$minuteText"
                    }
                    ClockGlyphCanvasText(
                        text = orbitalTime,
                        fontSizeSp = effectiveSizeSp * (if (showSecondsEffective) 0.44f else 0.56f),
                        typeface = typeface,
                        glyphScaleX = glyphScaleX,
                        letterSpacingSp = config.letterSpacingSp,
                        fontWeight = config.fontWeight,
                        config = config,
                        applyTexture = applyDigitTexture,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (showDateEffective) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = dateFormatted,
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor.copy(alpha = 0.80f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockGlyphCanvasText(
    text: String,
    fontSizeSp: Float,
    typeface: android.graphics.Typeface,
    glyphScaleX: Float,
    letterSpacingSp: Float,
    fontWeight: Int,
    config: ClockConfig,
    applyTexture: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val basePx = with(density) { fontSizeSp.sp.toPx() }
    val lineHeightDp = with(density) { (basePx * 1.04f).toDp() }
    val primaryColor = Color(config.primaryColorHex)
    val secondaryColor = Color(config.secondaryColorHex)

    // Reuse Paint objects across frames instead of allocating in DrawScope
    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val rimPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

    Canvas(modifier = modifier.height(lineHeightDp)) {
        if (text.isEmpty()) return@Canvas

        fillPaint.reset()
        fillPaint.isAntiAlias = true
        fillPaint.typeface = typeface
        fillPaint.textSize = basePx
        fillPaint.textScaleX = glyphScaleX
        fillPaint.letterSpacing = letterSpacingSp / 100f
        fillPaint.textAlign = Paint.Align.CENTER
        fillPaint.isFakeBoldText = fontWeight >= 750
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            fillPaint.fontVariationSettings = "'wght' $fontWeight, 'wdth' ${config.fontWidthPercent.coerceIn(50f, 150f)}"
        }

        val measuredW = fillPaint.measureText(text)
        val maxAllowedW = size.width * 0.96f
        if (measuredW > maxAllowedW && measuredW > 0f) {
            fillPaint.textSize = basePx * (maxAllowedW / measuredW)
        }

        val fm = fillPaint.fontMetrics
        val centerY = size.height / 2f - (fm.ascent + fm.descent) / 2f
        val centerX = size.width / 2f

        val effectiveTexture = if (applyTexture) config.textureType else ClockTextureType.SOLID
        val alphaFactor = config.translucency.coerceIn(0.15f, 1f)

        when (effectiveTexture) {
            ClockTextureType.SOLID -> {
                fillPaint.style = Paint.Style.FILL
                if (config.useGradient) {
                    fillPaint.shader = LinearGradient(
                        0f, centerY + fm.ascent,
                        size.width, centerY + fm.descent,
                        primaryColor.copy(alpha = alphaFactor).toArgb(),
                        secondaryColor.copy(alpha = alphaFactor).toArgb(),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    fillPaint.shader = null
                    fillPaint.color = primaryColor.copy(alpha = alphaFactor).toArgb()
                }
                if (config.shadowDepth > 0.05f) {
                    fillPaint.setShadowLayer(
                        16f * config.shadowDepth,
                        0f,
                        6f * config.shadowDepth,
                        Color.Black.copy(alpha = 0.55f * config.shadowDepth).toArgb()
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)
            }

            ClockTextureType.GLASS -> {
                fillPaint.style = Paint.Style.FILL
                val topAlpha = (alphaFactor * 0.58f).coerceIn(0.14f, 0.72f)
                val botAlpha = (alphaFactor * 0.24f).coerceIn(0.06f, 0.42f)
                fillPaint.shader = LinearGradient(
                    centerX, centerY + fm.ascent,
                    centerX, centerY + fm.descent,
                    primaryColor.copy(alpha = topAlpha).toArgb(),
                    secondaryColor.copy(alpha = botAlpha).toArgb(),
                    Shader.TileMode.CLAMP
                )
                if (config.shadowDepth > 0.05f) {
                    fillPaint.setShadowLayer(
                        18f * config.shadowDepth,
                        0f,
                        5f * config.shadowDepth,
                        Color.Black.copy(alpha = 0.45f * config.shadowDepth).toArgb()
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)

                rimPaint.set(fillPaint)
                rimPaint.style = Paint.Style.STROKE
                rimPaint.strokeWidth = 2.2f + config.specularRim * 2.4f
                rimPaint.clearShadowLayer()
                rimPaint.shader = LinearGradient(
                    0f, centerY + fm.ascent,
                    size.width, centerY + fm.descent,
                    Color.White.copy(alpha = 0.85f * config.specularRim).toArgb(),
                    secondaryColor.copy(alpha = 0.55f * config.specularRim).toArgb(),
                    Shader.TileMode.CLAMP
                )
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)
            }

            ClockTextureType.MICA -> {
                fillPaint.style = Paint.Style.FILL
                val micaTop = primaryColor.copy(alpha = (alphaFactor * 0.78f).coerceIn(0.25f, 0.92f))
                val micaMid = secondaryColor.copy(alpha = (alphaFactor * 0.56f).coerceIn(0.18f, 0.78f))
                fillPaint.shader = LinearGradient(
                    0f, centerY + fm.ascent,
                    size.width, centerY + fm.descent,
                    intArrayOf(micaTop.toArgb(), micaMid.toArgb(), micaTop.copy(alpha = micaTop.alpha * 0.85f).toArgb()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
                if (config.shadowDepth > 0.05f) {
                    fillPaint.setShadowLayer(
                        20f * config.shadowDepth,
                        0f,
                        8f * config.shadowDepth,
                        secondaryColor.copy(alpha = 0.35f * config.shadowDepth).toArgb()
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, fillPaint)

                if (config.specularRim > 0.08f) {
                    rimPaint.set(fillPaint)
                    rimPaint.style = Paint.Style.STROKE
                    rimPaint.strokeWidth = 1.6f + config.mineralGrain * 1.4f
                    rimPaint.clearShadowLayer()
                    rimPaint.shader = null
                    rimPaint.color = Color.White.copy(alpha = 0.34f * config.specularRim).toArgb()
                    rimPaint.maskFilter = if (config.mineralGrain > 0.2f) {
                        BlurMaskFilter(2f, BlurMaskFilter.Blur.NORMAL)
                    } else null
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)
                }
            }
        }
    }
}
