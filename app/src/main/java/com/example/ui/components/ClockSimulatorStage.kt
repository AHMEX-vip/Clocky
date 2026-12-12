package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FontManager
import com.example.model.BackdropScene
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
    var tickCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            tickCount++
            delay(500L)
        }
    }

    val calendar = remember(tickCount) { Calendar.getInstance() }
    val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
    val hour12 = calendar.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    val displayHour = if (config.is24Hour) hour24 else hour12
    val hourText = if (config.leadingZero) String.format(Locale.US, "%02d", displayHour) else displayHour.toString()
    val minuteText = String.format(Locale.US, "%02d", calendar.get(Calendar.MINUTE))
    val secondInt = calendar.get(Calendar.SECOND)
    val secondText = String.format(Locale.US, "%02d", secondInt)
    val amPmText = if (config.is24Hour) "" else if (hour24 < 12) "AM" else "PM"

    val dateFormatted = remember(tickCount / 20) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(calendar.time)
    }

    val colonVisible = !config.pulseSeparator || (tickCount % 2 == 0)

    // Subtle OLED Always-On Display pixel shift simulation
    val aodShiftX = if (config.aodPixelShift) ((tickCount / 8) % 5 - 2) * 3 else 0
    val aodShiftY = if (config.aodPixelShift) (((tickCount / 16) % 3) - 1) * 3 else 0

    var cardBoundsInStage by remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current

    val styledTypeface = remember(
        activeFont?.id,
        config.fontWeight,
        config.fontWidthPercent,
        config.isItalic
    ) {
        fontManager.resolveStyledTypeface(
            fontItem = activeFont,
            weight = config.fontWeight,
            widthPercent = config.fontWidthPercent,
            isItalic = config.isItalic
        )
    }

    // Determine glyph horizontal scale independently from widget/card width.
    // Variable fonts with 'wdth' use native axis up to 150%, with gentle extra scale above 150% or below 50%.
    val glyphScaleX = remember(activeFont?.supportsVariableWidth, config.fontWidthPercent) {
        if (activeFont?.supportsVariableWidth == true) {
            when {
                config.fontWidthPercent > 150f -> config.fontWidthPercent / 150f
                else -> 1.0f
            }
        } else {
            config.fontWidthPercent / 100f
        }
    }

    val animatedGlyphScaleX by animateFloatAsState(
        targetValue = glyphScaleX,
        animationSpec = spring(stiffness = 420f),
        label = "glyphScaleX"
    )

    val cardHasTexture = config.textureTarget != TextureTarget.DIGITS
    val digitsHaveTexture = config.textureTarget != TextureTarget.CARD
    val showFrostedCard = cardHasTexture && config.textureType != ClockTextureType.SOLID
    val cornerRadiusPx = with(density) { config.cardCornerRadiusDp.dp.toPx() }
    val stageDesc = stringResource(R.string.cd_clock_preview)

    Box(
        modifier = modifier
            .clip(if (isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(28.dp))
            .semantics { contentDescription = stageDesc }
            .testTag("clock_simulator_stage")
    ) {
        // 1. Crisp Scene Wallpaper Layer
        StageBackdropLayer(
            scene = config.backdropScene,
            customPhotoUri = config.customPhotoUri,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Real-time Clipped Blurred Backdrop Layer (for Glass & Mica card refraction on API 31+)
        if (showFrostedCard && cardBoundsInStage != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val bounds = cardBoundsInStage!!
            val blurDp = config.blurRadiusDp.coerceAtLeast(1f).dp
            StageBackdropLayer(
                scene = config.backdropScene,
                customPhotoUri = config.customPhotoUri,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val path = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    left = bounds.left,
                                    top = bounds.top,
                                    right = bounds.right,
                                    bottom = bounds.bottom,
                                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                                )
                            )
                        }
                        clipPath(path) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .blur(blurDp)
            )
        }

        // 3. Subtle One UI Lockscreen Status Bar Header in Fullscreen mode
        AnimatedVisibility(
            visible = isFullscreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp, start = 20.dp, end = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.32f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockClock,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "One UI Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .testTag("exit_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = stringResource(R.string.cd_fullscreen_preview),
                        tint = Color.White
                    )
                }
            }
        }

        // 4. Fixed-Width Clock Container (Widget width stays fixed while font glyph width changes!)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val fixedWidgetWidth = minOf(maxWidth, 380.dp)

            Box(
                modifier = Modifier
                    .width(fixedWidgetWidth)
                    .offset { IntOffset(aodShiftX, aodShiftY) }
                    .onGloballyPositioned { coords ->
                        cardBoundsInStage = coords.boundsInParent()
                    }
                    .then(
                        if (cardHasTexture) {
                            Modifier.clockCardMaterial(config = config)
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 20.dp, vertical = if (isFullscreen) 28.dp else 18.dp),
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
                    glyphScaleX = animatedGlyphScaleX,
                    applyDigitTexture = digitsHaveTexture,
                    isCompactStage = !isFullscreen
                )
            }
        }

        // 5. Compact Overlay Badges (Font Width telemetry + Expand button) in Studio Mode
        if (!isFullscreen) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "${activeFont?.displayName ?: "Font"} • Width ${config.fontWidthPercent.roundToInt()}% • ${config.textureType.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .testTag("fullscreen_preview_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = stringResource(R.string.cd_fullscreen_preview),
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun StageBackdropLayer(
    scene: BackdropScene,
    customPhotoUri: String?,
    modifier: Modifier = Modifier
) {
    when (scene) {
        BackdropScene.AURORA -> {
            Image(
                painter = painterResource(id = R.drawable.img_wallpaper_aurora_1797102434414),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        BackdropScene.PRISM -> {
            Image(
                painter = painterResource(id = R.drawable.img_wallpaper_prism_1797102449043),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        BackdropScene.OLED_AOD -> {
            Box(modifier = modifier.background(Color.Black))
        }
        BackdropScene.GALAXY_SLATE -> {
            Box(
                modifier = modifier.background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A1324),
                            Color(0xFF152847),
                            Color(0xFF0E1A2F)
                        )
                    )
                )
            )
        }
        BackdropScene.CUSTOM_PHOTO -> {
            if (!customPhotoUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(customPhotoUri),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_aurora_1797102434414),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier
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
            val baseColor = if (config.backdropScene == BackdropScene.OLED_AOD) {
                Color(0xFF121620).copy(alpha = alpha)
            } else {
                Color(0xFF161D2C).copy(alpha = alpha.coerceAtLeast(0.82f))
            }
            this
                .clip(shape)
                .background(
                    brush = if (config.useGradient) {
                        Brush.linearGradient(
                            colors = listOf(
                                baseColor,
                                secondary.copy(alpha = 0.22f * alpha)
                            )
                        )
                    } else {
                        Brush.linearGradient(listOf(baseColor, baseColor))
                    }
                )
                .border(
                    width = (0.5f + config.specularRim * 1.2f).dp,
                    color = primary.copy(alpha = 0.22f + config.specularRim * 0.25f),
                    shape = shape
                )
        }

        ClockTextureType.GLASS -> {
            val glassTintTop = Color.White.copy(alpha = 0.22f * alpha)
            val glassTintBottom = secondary.copy(alpha = 0.14f * alpha)
            val rimAlpha = (0.25f + config.specularRim * 0.60f).coerceIn(0f, 0.95f)
            this
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(glassTintTop, Color.White.copy(alpha = 0.06f * alpha), glassTintBottom)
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
            val micaTintA = primary.copy(alpha = 0.16f * alpha)
            val micaTintB = secondary.copy(alpha = 0.24f * alpha)
            val darkVeil = Color(0xFF0E1420).copy(alpha = 0.42f * alpha)
            this
                .clip(shape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(micaTintB, micaTintA, darkVeil)
                    )
                )
                .drawWithContent {
                    drawContent()
                    // Procedural crystalline Mica mineral micro-grain
                    val grainAlpha = (config.mineralGrain * 0.16f).coerceIn(0f, 0.22f)
                    if (grainAlpha > 0.01f) {
                        val rng = Random(42)
                        val count = ((size.width * size.height) / 140f).toInt().coerceIn(80, 900)
                        for (i in 0 until count) {
                            val gx = rng.nextFloat() * size.width
                            val gy = rng.nextFloat() * size.height
                            val lightSpeck = i % 2 == 0
                            drawCircle(
                                color = if (lightSpeck) Color.White.copy(alpha = grainAlpha)
                                else Color.Black.copy(alpha = grainAlpha * 0.8f),
                                radius = if (i % 3 == 0) 1.5f else 1.0f,
                                center = Offset(gx, gy)
                            )
                        }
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

    when (config.layoutStyle) {
        ClockLayoutStyle.STACKED -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (config.showDate) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dateFormatted.uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                            color = primaryColor.copy(alpha = 0.85f)
                        )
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

                if (config.showSeconds || config.statusPillText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (config.showSeconds) {
                            Surface(
                                shape = CircleShape,
                                color = primaryColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.75.dp, primaryColor.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = ":${secondText}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = primaryColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (config.statusPillText.isNotBlank()) {
                            Text(
                                text = config.statusPillText,
                                style = MaterialTheme.typography.labelMedium,
                                color = primaryColor.copy(alpha = 0.72f)
                            )
                        }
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
                if (config.showSeconds) {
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
                if (config.showDate || amPmText.isNotEmpty() || config.statusPillText.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (config.showDate) {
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
                        if (config.statusPillText.isNotBlank()) {
                            Text(
                                text = "• ${config.statusPillText}",
                                style = MaterialTheme.typography.labelMedium,
                                color = primaryColor.copy(alpha = 0.7f)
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
                        modifier = Modifier.weight(1.2f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accentColor.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (config.showSeconds) {
                                Text(
                                    text = "${secondText}s",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = primaryColor
                                )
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
                }
                if (config.showDate) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "$dateFormatted  •  ${config.statusPillText}",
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
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    val sep = if (colonVisible) ":" else " "
                    ClockGlyphCanvasText(
                        text = "$hourText$sep$minuteText",
                        fontSizeSp = effectiveSizeSp * 0.56f,
                        typeface = typeface,
                        glyphScaleX = glyphScaleX,
                        letterSpacingSp = config.letterSpacingSp,
                        fontWeight = config.fontWeight,
                        config = config,
                        applyTexture = applyDigitTexture,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (config.showDate) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = dateFormatted,
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor.copy(alpha = 0.80f)
                        )
                    }
                    if (config.showSeconds) {
                        Text(
                            text = "${secondText}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders clock typography via native android.graphics.Paint so that:
 * 1) Imported TTF/OTF/System fonts + Variable Axes work identically.
 * 2) Glyph horizontal scaling (Font Width) modifies the character outlines without resizing the widget container.
 * 3) Solid, Glass, and Mica textures apply directly to the digits themselves.
 */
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

    Canvas(
        modifier = modifier
            .height(lineHeightDp)
    ) {
        if (text.isEmpty()) return@Canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = basePx
            textScaleX = glyphScaleX
            letterSpacing = letterSpacingSp / 100f
            textAlign = Paint.Align.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                fontVariationSettings = "'wght' $fontWeight, 'wdth' ${config.fontWidthPercent.coerceIn(50f, 150f)}"
            }
            // Synthetic weight emphasis for static fonts when weight >= 750
            if (fontWeight >= 750) {
                isFakeBoldText = true
            }
        }

        // Prevent overflow outside the fixed widget card by fitting textSize smoothly if needed
        val measuredW = paint.measureText(text)
        val maxAllowedW = size.width * 0.96f
        if (measuredW > maxAllowedW && measuredW > 0f) {
            val fitRatio = maxAllowedW / measuredW
            paint.textSize = basePx * fitRatio
        }

        val fm = paint.fontMetrics
        val centerY = size.height / 2f - (fm.ascent + fm.descent) / 2f
        val centerX = size.width / 2f

        val effectiveTexture = if (applyTexture) config.textureType else ClockTextureType.SOLID
        val alphaFactor = config.translucency.coerceIn(0.15f, 1f)

        when (effectiveTexture) {
            ClockTextureType.SOLID -> {
                paint.style = Paint.Style.FILL
                if (config.useGradient) {
                    paint.shader = LinearGradient(
                        0f, centerY + fm.ascent,
                        size.width, centerY + fm.descent,
                        primaryColor.copy(alpha = alphaFactor).toArgb(),
                        secondaryColor.copy(alpha = alphaFactor).toArgb(),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    paint.shader = null
                    paint.color = primaryColor.copy(alpha = alphaFactor).toArgb()
                }
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        18f * config.shadowDepth,
                        0f,
                        8f * config.shadowDepth,
                        Color.Black.copy(alpha = 0.55f * config.shadowDepth).toArgb()
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, paint)
            }

            ClockTextureType.GLASS -> {
                // Translucent frosted glass interior
                paint.style = Paint.Style.FILL
                val topAlpha = (alphaFactor * 0.58f).coerceIn(0.14f, 0.72f)
                val botAlpha = (alphaFactor * 0.24f).coerceIn(0.06f, 0.42f)
                paint.shader = LinearGradient(
                    centerX, centerY + fm.ascent,
                    centerX, centerY + fm.descent,
                    primaryColor.copy(alpha = topAlpha).toArgb(),
                    secondaryColor.copy(alpha = botAlpha).toArgb(),
                    Shader.TileMode.CLAMP
                )
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        20f * config.shadowDepth,
                        0f,
                        6f * config.shadowDepth,
                        Color.Black.copy(alpha = 0.45f * config.shadowDepth).toArgb()
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, paint)

                // Crisp specular glass rim stroke
                val rimPaint = Paint(paint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (2.2f + config.specularRim * 2.4f)
                    clearShadowLayer()
                    shader = LinearGradient(
                        0f, centerY + fm.ascent,
                        size.width, centerY + fm.descent,
                        Color.White.copy(alpha = 0.85f * config.specularRim).toArgb(),
                        secondaryColor.copy(alpha = 0.55f * config.specularRim).toArgb(),
                        Shader.TileMode.CLAMP
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, rimPaint)
            }

            ClockTextureType.MICA -> {
                // Satin ambient mineral fill with warm/cool sheen + soft crystalline contour
                paint.style = Paint.Style.FILL
                val micaTop = primaryColor.copy(alpha = (alphaFactor * 0.78f).coerceIn(0.25f, 0.92f))
                val micaMid = secondaryColor.copy(alpha = (alphaFactor * 0.56f).coerceIn(0.18f, 0.78f))
                paint.shader = LinearGradient(
                    0f, centerY + fm.ascent,
                    size.width, centerY + fm.descent,
                    intArrayOf(micaTop.toArgb(), micaMid.toArgb(), micaTop.copy(alpha = micaTop.alpha * 0.85f).toArgb()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
                if (config.shadowDepth > 0.05f) {
                    paint.setShadowLayer(
                        24f * config.shadowDepth,
                        0f,
                        10f * config.shadowDepth,
                        secondaryColor.copy(alpha = 0.35f * config.shadowDepth).toArgb()
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, paint)

                // Soft frosted mineral edge
                if (config.specularRim > 0.08f) {
                    val edgePaint = Paint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f + config.mineralGrain * 1.4f
                        clearShadowLayer()
                        shader = null
                        color = Color.White.copy(alpha = 0.34f * config.specularRim).toArgb()
                        if (config.mineralGrain > 0.2f) {
                            maskFilter = BlurMaskFilter(2f, BlurMaskFilter.Blur.NORMAL)
                        }
                    }
                    drawContext.canvas.nativeCanvas.drawText(text, centerX, centerY, edgePaint)
                }
            }
        }
    }
}
