package com.example.ui.components

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FontManager
import com.example.model.AppUiStyle
import com.example.model.ClockColorMode
import com.example.model.ClockConfig
import com.example.model.ClockFontItem
import com.example.model.ClockLayoutStyle
import com.example.model.ClockTextureType
import com.example.model.ColorFlowShape
import com.example.model.DateFormatStyle
import com.example.model.EditorTab
import com.example.model.FontSourceType
import com.example.model.WidgetClickAction
import com.example.ui.ClockStudioUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun OneUiTabBar(
    selectedTab: EditorTab,
    uiStyle: AppUiStyle,
    onSelectTab: (EditorTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlassUi = uiStyle == AppUiStyle.LIQUID_GLASS
    val barModifier = if (isGlassUi) {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.60f),
                        Color.White.copy(alpha = 0.12f),
                        Color(0xFF7BB8FF).copy(alpha = 0.45f)
                    )
                ),
                shape = CircleShape
            )
            .padding(4.dp)
    } else {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    }

    Row(
        modifier = barModifier,
        horizontalArrangement = Arrangement.spacedBy(if (isGlassUi) 4.dp else 8.dp)
    ) {
        EditorTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                EditorTab.TYPOGRAPHY -> Icons.Outlined.TextFields
                EditorTab.STYLE -> Icons.Outlined.Layers
                EditorTab.LAYOUT -> Icons.Outlined.GridView
            }
            val label = when (tab) {
                EditorTab.TYPOGRAPHY -> stringResource(R.string.tab_typography)
                EditorTab.STYLE -> stringResource(R.string.tab_texture)
                EditorTab.LAYOUT -> stringResource(R.string.tab_layout)
            }

            if (isGlassUi) {
                val pillBg = if (selected) {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.32f),
                            Color(0xFF7BB8FF).copy(alpha = 0.24f)
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
                val pillBorder = if (selected) {
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.72f))
                } else null

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .then(if (pillBorder != null) Modifier.border(pillBorder, CircleShape) else Modifier)
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.70f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomizationPanelBody(
    uiState: ClockStudioUiState,
    fontManager: FontManager,
    onUpdateConfig: ((ClockConfig) -> ClockConfig) -> Unit,
    onSelectFont: (ClockFontItem) -> Unit,
    onDeleteImportedFont: (ClockFontItem) -> Unit,
    onRequestImportFont: () -> Unit,
    onScanSystemFonts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlassUi = uiState.config.appUiStyle == AppUiStyle.LIQUID_GLASS
    val isProMode = uiState.config.proModeEnabled
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (uiState.selectedTab) {
            EditorTab.TYPOGRAPHY -> TypographyTabContent(
                uiState = uiState,
                fontManager = fontManager,
                isGlassUi = isGlassUi,
                isProMode = isProMode,
                onUpdateConfig = onUpdateConfig,
                onSelectFont = onSelectFont,
                onDeleteImportedFont = onDeleteImportedFont,
                onRequestImportFont = onRequestImportFont,
                onScanSystemFonts = onScanSystemFonts
            )
            EditorTab.STYLE -> StyleAndColorTabContent(
                config = uiState.config,
                isGlassUi = isGlassUi,
                isProMode = isProMode,
                onUpdateConfig = onUpdateConfig
            )
            EditorTab.LAYOUT -> LayoutTabContent(
                config = uiState.config,
                isGlassUi = isGlassUi,
                isProMode = isProMode,
                onUpdateConfig = onUpdateConfig
            )
        }

        if (!isProMode) {
            ProModeUnlockBannerCard(
                isGlassUi = isGlassUi,
                onEnableProMode = { onUpdateConfig { it.copy(proModeEnabled = true) } }
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ProModeUnlockBannerCard(
    isGlassUi: Boolean,
    onEnableProMode: () -> Unit
) {
    OneUiSectionCard(
        title = "Unlock Pro Optics & Geometry",
        subtitle = stringResource(R.string.label_pro_mode_subtitle),
        isGlassUi = isGlassUi
    ) {
        Button(
            onClick = onEnableProMode,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("unlock_pro_mode_button")
        ) {
            Icon(
                imageVector = Icons.Default.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Enable Pro Mode", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun OneUiSectionCard(
    title: String,
    subtitle: String? = null,
    isGlassUi: Boolean,
    isProBadge: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.large
    val titleColor = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isGlassUi) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant

    if (isGlassUi) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.05f),
                            Color(0xFF7BB8FF).copy(alpha = 0.10f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.52f),
                            Color.White.copy(alpha = 0.10f),
                            Color(0xFF7BB8FF).copy(alpha = 0.38f)
                        )
                    ),
                    shape = shape
                )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeaderRow(title, subtitle, titleColor, subColor, isProBadge, isGlassUi = true, trailing)
                content()
            }
        }
    } else {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.5.dp,
            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeaderRow(title, subtitle, titleColor, subColor, isProBadge, isGlassUi = false, trailing)
                content()
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String?,
    titleColor: Color,
    subColor: Color,
    isProBadge: Boolean,
    isGlassUi: Boolean,
    trailing: (@Composable () -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = titleColor)
                if (isProBadge) {
                    Surface(
                        shape = CircleShape,
                        color = if (isGlassUi) Color(0xFF34C759).copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "PRO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isGlassUi) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = subColor)
            }
        }
        trailing?.invoke()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypographyTabContent(
    uiState: ClockStudioUiState,
    fontManager: FontManager,
    isGlassUi: Boolean,
    isProMode: Boolean,
    onUpdateConfig: ((ClockConfig) -> ClockConfig) -> Unit,
    onSelectFont: (ClockFontItem) -> Unit,
    onDeleteImportedFont: (ClockFontItem) -> Unit,
    onRequestImportFont: () -> Unit,
    onScanSystemFonts: () -> Unit
) {
    val config = uiState.config

    OneUiSectionCard(
        title = "Clock Font Library",
        subtitle = "Bundled Studio, Extracted TTF/OTF, Installed Font APKs & System fonts",
        isGlassUi = isGlassUi
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onRequestImportFont,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("import_font_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FontDownload,
                    contentDescription = stringResource(R.string.cd_import_font),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_import_font),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onScanSystemFonts,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("scan_system_fonts_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (uiState.isScanningSystemFonts) "Scanning..." else stringResource(R.string.action_scan_fonts),
                    maxLines = 1
                )
            }
        }

        if (config.hideSystemFonts || config.hideExtractedFonts || config.hideFontPackages) {
            val hiddenLabels = buildList {
                if (config.hideSystemFonts) add("System")
                if (config.hideExtractedFonts) add("Extracted")
                if (config.hideFontPackages) add("Font APKs")
            }.joinToString(", ")
            Text(
                text = "Hidden in menu: $hiddenLabels",
                style = MaterialTheme.typography.labelSmall,
                color = if (isGlassUi) Color(0xFF8CC5FF) else MaterialTheme.colorScheme.primary
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(uiState.visibleFonts, key = { it.id }) { font ->
                FontPreviewChipCard(
                    font = font,
                    selected = font.id == config.fontId,
                    isGlassUi = isGlassUi,
                    fontManager = fontManager,
                    onSelect = { onSelectFont(font) },
                    onDelete = if (font.sourceType == FontSourceType.IMPORTED_FILE) {
                        { onDeleteImportedFont(font) }
                    } else null
                )
            }
        }
    }

    OneUiSectionCard(
        title = stringResource(R.string.label_font_width),
        subtitle = "Stretches or condenses glyph outlines inside a fixed clock frame",
        isGlassUi = isGlassUi,
        trailing = {
            IconButton(
                onClick = { onUpdateConfig { it.copy(fontWidthPercent = 100f) } },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("reset_font_width_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = stringResource(R.string.cd_reset_width),
                    tint = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeSupportsVar = uiState.activeFont?.supportsVariableWidth == true
            Surface(
                shape = CircleShape,
                color = if (isGlassUi) Color.White.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Text(
                    text = if (activeSupportsVar) "Variable wdth + Glyph Axis" else "Vector Glyph Scale",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = "${config.fontWidthPercent.roundToInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = config.fontWidthPercent,
            onValueChange = { value ->
                onUpdateConfig { it.copy(fontWidthPercent = value) }
            },
            valueRange = 50f..180f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("font_width_slider")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                70f to "Condensed",
                100f to "Normal",
                135f to "Wide",
                165f to "Extended"
            ).forEach { (presetWidth, label) ->
                val isMatch = abs(config.fontWidthPercent - presetWidth) < 4f
                FilterChip(
                    selected = isMatch,
                    onClick = { onUpdateConfig { it.copy(fontWidthPercent = presetWidth) } },
                    label = { Text("$label (${presetWidth.toInt()}%)") },
                    shape = CircleShape
                )
            }
        }
    }

    OneUiSectionCard(
        title = if (isProMode) "Typography Fine-Tuning" else "Clock Size",
        subtitle = if (isProMode) "Weight, uncapped size, tracking, and italic slant" else "Custom size with no maximum limit",
        isGlassUi = isGlassUi
    ) {
        CustomFontSizeControl(
            fontSizeSp = config.fontSizeSp,
            isGlassUi = isGlassUi,
            onChangeSize = { newSize -> onUpdateConfig { it.copy(fontSizeSp = newSize) } }
        )

        if (isProMode) {
            LabeledSliderRow(
                label = stringResource(R.string.label_font_weight),
                valueText = "${config.fontWeight}",
                value = config.fontWeight.toFloat(),
                range = 100f..900f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(fontWeight = (v / 50f).roundToInt() * 50) } },
                testTag = "font_weight_slider"
            )

            LabeledSliderRow(
                label = stringResource(R.string.label_letter_spacing),
                valueText = "${config.letterSpacingSp.roundToInt()}",
                value = config.letterSpacingSp,
                range = -8f..24f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(letterSpacingSp = v) } },
                testTag = "letter_spacing_slider"
            )

            OneUiSwitchRow(
                title = stringResource(R.string.label_italic_slant),
                checked = config.isItalic,
                isGlassUi = isGlassUi,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(isItalic = checked) } },
                testTag = "italic_switch"
            )
        }
    }

    if (isProMode) {
        OneUiSectionCard(
            title = "Clock Framing & Geometry",
            subtitle = "Angle tilt, widget edge padding, and seconds ratio",
            isGlassUi = isGlassUi,
            isProBadge = true
        ) {
            LabeledSliderRow(
                label = stringResource(R.string.label_clock_tilt),
                valueText = "${config.clockTiltDeg.roundToInt()}°",
                value = config.clockTiltDeg,
                range = -15f..15f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(clockTiltDeg = v) } },
                testTag = "clock_tilt_slider"
            )
            LabeledSliderRow(
                label = stringResource(R.string.label_widget_padding),
                valueText = "${config.widgetInnerPaddingDp.roundToInt()} dp",
                value = config.widgetInnerPaddingDp,
                range = 0f..28f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(widgetInnerPaddingDp = v) } },
                testTag = "widget_padding_slider"
            )
            AnimatedVisibility(visible = config.layoutStyle == ClockLayoutStyle.STACKED && config.showSeconds && !config.clearClockMode) {
                LabeledSliderRow(
                    label = stringResource(R.string.label_seconds_scale),
                    valueText = "${(config.secondsScale * 100).roundToInt()}%",
                    value = config.secondsScale,
                    range = 0.22f..0.68f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(secondsScale = v) } },
                    testTag = "seconds_scale_slider"
                )
            }
        }
    }
}

@Composable
private fun FontPreviewChipCard(
    font: ClockFontItem,
    selected: Boolean,
    isGlassUi: Boolean,
    fontManager: FontManager,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val typeface = remember(font.id) { fontManager.resolveBaseTypeface(font) }
    val textColor = when {
        isGlassUi -> Color.White
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val samplePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

    val cardBg = when {
        isGlassUi && selected -> Color.White.copy(alpha = 0.24f)
        isGlassUi -> Color.White.copy(alpha = 0.08f)
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val cardBorder = when {
        isGlassUi && selected -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f))
        isGlassUi -> BorderStroke(0.9.dp, Color.White.copy(alpha = 0.25f))
        selected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = cardBg,
        border = cardBorder,
        modifier = Modifier
            .width(142.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable { onSelect() }
            .testTag("font_card_${font.id}")
    ) {
        Box(modifier = Modifier.padding(12.dp)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isGlassUi) Color.White.copy(alpha = 0.16f)
                        else if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = if (font.supportsVariableWidth) "VAR" else font.sourceType.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGlassUi) Color.White else if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (onDelete != null) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_delete_font),
                            tint = textColor.copy(alpha = 0.75f),
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { onDelete() }
                        )
                    }
                }

                val density = LocalDensity.current
                val samplePx = with(density) { 26.sp.toPx() }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    samplePaint.typeface = typeface
                    samplePaint.textSize = samplePx
                    samplePaint.color = textColor.toArgb()
                    samplePaint.textAlign = Paint.Align.CENTER
                    val fm = samplePaint.fontMetrics
                    val y = size.height / 2f - (fm.ascent + fm.descent) / 2f
                    drawContext.canvas.nativeCanvas.drawText("12:08", size.width / 2f, y, samplePaint)
                }

                Text(
                    text = font.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleAndColorTabContent(
    config: ClockConfig,
    isGlassUi: Boolean,
    isProMode: Boolean,
    onUpdateConfig: ((ClockConfig) -> ClockConfig) -> Unit
) {
    // 0 = primary, 1 = secondary, 2 = shadow
    var editingColorTarget by remember { mutableStateOf<Int?>(null) }

    val colorSwatches = remember {
        listOf(
            0xFFFFFFFFL,
            0xFF000000L,
            0xFF0F172AL,
            0xFFD6E7FFL,
            0xFF7BB8FFL,
            0xFF38BDF8L,
            0xFFA78BFAL,
            0xFFF472B6L,
            0xFFFB923CL,
            0xFFFACC15L,
            0xFF34D399L,
            0xFF1E293BL
        )
    }

    OneUiSectionCard(
        title = stringResource(R.string.label_texture_material),
        subtitle = "Digits-only optical clock finish: Solid, Liquid Glass, Crystal Bevel, Frosted Blur, or Mica",
        isGlassUi = isGlassUi
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ClockTextureType.entries, key = { it.name }) { texture ->
                val selected = config.textureType == texture
                val cardBg = when {
                    isGlassUi && selected -> Color.White.copy(alpha = 0.24f)
                    isGlassUi -> Color.White.copy(alpha = 0.08f)
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
                val border = when {
                    isGlassUi && selected -> BorderStroke(1.6.dp, Color.White.copy(alpha = 0.85f))
                    isGlassUi -> BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f))
                    selected -> BorderStroke(1.75.dp, MaterialTheme.colorScheme.primary)
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBg,
                    border = border,
                    modifier = Modifier
                        .width(124.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onUpdateConfig { it.copy(textureType = texture) } }
                        .testTag("texture_${texture.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TexturePreviewSwatch(texture = texture)
                        Text(
                            text = texture.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isGlassUi) Color.White else if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Text(
            text = config.textureType.description,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isGlassUi) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    OneUiSectionCard(
        title = "Clock Color & Flow",
        subtitle = "Single, Adaptive Wallpaper, Gradient, or Rainbow with direction, circle & strength",
        isGlassUi = isGlassUi
    ) {
        Text(
            text = stringResource(R.string.label_color_mode),
            style = MaterialTheme.typography.labelLarge,
            color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ClockColorMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = config.colorMode == mode,
                    onClick = {
                        onUpdateConfig {
                            it.copy(
                                colorMode = mode,
                                useGradient = mode != ClockColorMode.SINGLE
                            )
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = idx,
                        count = ClockColorMode.entries.size
                    ),
                    modifier = Modifier.testTag("color_mode_${mode.name.lowercase()}")
                ) {
                    Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        AnimatedVisibility(visible = config.colorMode == ClockColorMode.SINGLE || config.colorMode == ClockColorMode.TWO_TONE) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.label_digit_color),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
                )
                SwatchSelectorRow(
                    swatches = colorSwatches,
                    selectedHex = config.primaryColorHex,
                    onSelectHex = { hex -> onUpdateConfig { it.copy(primaryColorHex = hex) } },
                    onOpenCustomPicker = { editingColorTarget = 0 }
                )
            }
        }

        AnimatedVisibility(visible = config.colorMode == ClockColorMode.TWO_TONE) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.label_secondary_color),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
                )
                SwatchSelectorRow(
                    swatches = colorSwatches,
                    selectedHex = config.secondaryColorHex,
                    onSelectHex = { hex -> onUpdateConfig { it.copy(secondaryColorHex = hex) } },
                    onOpenCustomPicker = { editingColorTarget = 1 }
                )
            }
        }

        AnimatedVisibility(visible = config.colorMode == ClockColorMode.ADAPTIVE) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isGlassUi) Color.White.copy(alpha = 0.09f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            )
                    )
                    Text(
                        text = "Syncs live with your device Material You wallpaper palette",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isGlassUi) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(visible = config.colorMode != ClockColorMode.SINGLE) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.label_color_flow_shape),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ColorFlowShape.entries.forEachIndexed { idx, shape ->
                        SegmentedButton(
                            selected = config.colorFlowShape == shape,
                            onClick = { onUpdateConfig { it.copy(colorFlowShape = shape) } },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = ColorFlowShape.entries.size
                            ),
                            modifier = Modifier.testTag("color_flow_${shape.name.lowercase()}")
                        ) {
                            Text(shape.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                AnimatedVisibility(visible = config.colorFlowShape == ColorFlowShape.LINEAR) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.label_color_direction),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                90f to "Up ↓",
                                270f to "Down ↑",
                                0f to "Left →",
                                180f to "Right ←",
                                45f to "Corner ↘"
                            ).forEach { (deg, label) ->
                                val isMatch = abs(config.colorDirectionAngleDeg - deg) < 3f
                                FilterChip(
                                    selected = isMatch,
                                    onClick = { onUpdateConfig { it.copy(colorDirectionAngleDeg = deg) } },
                                    label = { Text(label) },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("color_dir_${deg.toInt()}")
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = config.colorFlowShape != ColorFlowShape.RADIAL) {
                    LabeledSliderRow(
                        label = stringResource(R.string.label_color_angle),
                        valueText = "${config.colorDirectionAngleDeg.roundToInt()}°",
                        value = config.colorDirectionAngleDeg,
                        range = 0f..360f,
                        isGlassUi = isGlassUi,
                        onValueChange = { v -> onUpdateConfig { it.copy(colorDirectionAngleDeg = v) } },
                        testTag = "color_angle_slider"
                    )
                }

                OneUiSwitchRow(
                    title = stringResource(R.string.label_invert_color_flow),
                    checked = config.invertColorFlow,
                    isGlassUi = isGlassUi,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(invertColorFlow = v) } },
                    testTag = "switch_invert_color_flow"
                )
            }
        }

        LabeledSliderRow(
            label = stringResource(R.string.label_color_strength),
            valueText = "${(config.colorStrength * 100).roundToInt()}%",
            value = config.colorStrength,
            range = 0.10f..1.0f,
            isGlassUi = isGlassUi,
            onValueChange = { v -> onUpdateConfig { it.copy(colorStrength = v) } },
            testTag = "color_strength_slider"
        )

        LabeledSliderRow(
            label = stringResource(R.string.label_color_contrast),
            valueText = "${(config.colorContrast * 100).roundToInt()}%",
            value = config.colorContrast,
            range = 0.30f..2.00f,
            isGlassUi = isGlassUi,
            onValueChange = { v -> onUpdateConfig { it.copy(colorContrast = v) } },
            testTag = "color_contrast_slider"
        )

        FilledTonalButton(
            onClick = { editingColorTarget = 0 },
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_color_wheel_button")
        ) {
            Icon(
                imageVector = Icons.Default.ColorLens,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Advanced Color Wheel (Alpha & Contrast)", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    OneUiSectionCard(
        title = if (isProMode) "Surface & Material Optics" else "Essential Surface Controls",
        subtitle = if (isProMode) {
            "Translucency, sheen placement, prism refraction, specular rim, frost, and shadow"
        } else {
            "Finish, sheen placement & out-of-clock glow for ${config.textureType.label}"
        },
        isGlassUi = isGlassUi
    ) {
        OneUiSwitchRow(
            title = stringResource(R.string.label_sheen_enabled),
            checked = config.sheenEnabled,
            isGlassUi = isGlassUi,
            onCheckedChange = { checked -> onUpdateConfig { it.copy(sheenEnabled = checked) } },
            testTag = "switch_sheen_enabled"
        )

        AnimatedVisibility(visible = config.sheenEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SheenPlacementControl(
                    offsetX = config.sheenOffsetX,
                    offsetY = config.sheenOffsetY,
                    isGlassUi = isGlassUi,
                    onChangeOffset = { nx, ny ->
                        onUpdateConfig {
                            it.copy(
                                sheenOffsetX = nx.coerceIn(-2f, 2f),
                                sheenOffsetY = ny.coerceIn(-2f, 2f)
                            )
                        }
                    }
                )

                LabeledSliderRow(
                    label = stringResource(R.string.label_sheen_offset_x),
                    valueText = "${(config.sheenOffsetX * 100).roundToInt()}%",
                    value = config.sheenOffsetX,
                    range = -2.0f..2.0f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(sheenOffsetX = v) } },
                    testTag = "sheen_offset_x_slider"
                )

                LabeledSliderRow(
                    label = stringResource(R.string.label_sheen_offset_y),
                    valueText = "${(config.sheenOffsetY * 100).roundToInt()}%",
                    value = config.sheenOffsetY,
                    range = -2.0f..2.0f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(sheenOffsetY = v) } },
                    testTag = "sheen_offset_y_slider"
                )

                LabeledSliderRow(
                    label = stringResource(R.string.label_sheen_spread),
                    valueText = "${(config.sheenSpread * 100).roundToInt()}%",
                    value = config.sheenSpread,
                    range = 0.35f..2.50f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(sheenSpread = v) } },
                    testTag = "sheen_spread_slider"
                )

                LabeledSliderRow(
                    label = stringResource(R.string.label_sheen_angle),
                    valueText = "${config.sheenAngleDeg.roundToInt()}°",
                    value = config.sheenAngleDeg,
                    range = 0f..180f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(sheenAngleDeg = v) } },
                    testTag = "sheen_angle_slider"
                )
            }
        }

        AnimatedVisibility(visible = config.textureType == ClockTextureType.GLASS || config.textureType == ClockTextureType.LIQUID_BEVEL) {
            LabeledSliderRow(
                label = stringResource(R.string.label_glass_darkness),
                valueText = "${(config.glassDarkness * 100).roundToInt()}%",
                value = config.glassDarkness,
                range = 0f..1f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(glassDarkness = v) } },
                testTag = "glass_darkness_slider"
            )
        }

        AnimatedVisibility(visible = config.textureType == ClockTextureType.BLUR) {
            LabeledSliderRow(
                label = stringResource(R.string.label_blur_intensity),
                valueText = "${config.blurRadiusDp.roundToInt()} dp",
                value = config.blurRadiusDp,
                range = 2f..28f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(blurRadiusDp = v) } },
                testTag = "blur_slider"
            )
        }

        AnimatedVisibility(visible = config.textureType == ClockTextureType.MICA) {
            LabeledSliderRow(
                label = stringResource(R.string.label_mineral_grain),
                valueText = "${(config.mineralGrain * 100).roundToInt()}%",
                value = config.mineralGrain,
                range = 0f..1f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(mineralGrain = v) } },
                testTag = "grain_slider"
            )
        }

        if (isProMode || config.textureType == ClockTextureType.SOLID) {
            LabeledSliderRow(
                label = stringResource(R.string.label_translucency),
                valueText = "${(config.translucency * 100).roundToInt()}%",
                value = config.translucency,
                range = 0.15f..1.0f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(translucency = v) } },
                testTag = "translucency_slider"
            )
        }

        if (isProMode) {

            AnimatedVisibility(visible = config.textureType == ClockTextureType.GLASS) {
                LabeledSliderRow(
                    label = stringResource(R.string.label_chromatic_prism),
                    valueText = "${(config.chromaticDispersion * 100).roundToInt()}%",
                    value = config.chromaticDispersion,
                    range = 0f..1f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(chromaticDispersion = v) } },
                    testTag = "prism_slider"
                )
            }

            LabeledSliderRow(
                label = stringResource(R.string.label_specular_rim),
                valueText = "${(config.specularRim * 100).roundToInt()}%",
                value = config.specularRim,
                range = 0f..1f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(specularRim = v) } },
                testTag = "specular_slider"
            )

            LabeledSliderRow(
                label = stringResource(R.string.label_shadow_depth),
                valueText = "${(config.shadowDepth * 100).roundToInt()}%",
                value = config.shadowDepth,
                range = 0f..1f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(shadowDepth = v) } },
                testTag = "shadow_slider"
            )
        }
    }

    if (isProMode) {
        OneUiSectionCard(
            title = "Pro Optics: ${config.textureType.label} Deep Tuning",
            subtitle = "Adjust previously locked contours, bevels, veils, flares & drop shadows",
            isGlassUi = isGlassUi,
            isProBadge = true
        ) {
            LabeledSliderRow(
                label = stringResource(R.string.label_rim_stroke_width),
                valueText = "${String.format(java.util.Locale.US, "%.1f", config.rimStrokeWidthDp)} dp",
                value = config.rimStrokeWidthDp,
                range = 0.5f..8.0f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(rimStrokeWidthDp = v) } },
                testTag = "rim_stroke_width_slider"
            )

            AnimatedVisibility(visible = config.textureType == ClockTextureType.SOLID) {
                LabeledSliderRow(
                    label = stringResource(R.string.label_solid_outline_width),
                    valueText = if (config.solidOutlineWidthDp < 0.25f) "Filled" else "${String.format(java.util.Locale.US, "%.1f", config.solidOutlineWidthDp)} dp",
                    value = config.solidOutlineWidthDp,
                    range = 0f..6f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(solidOutlineWidthDp = v) } },
                    testTag = "solid_outline_width_slider"
                )
            }

            AnimatedVisibility(visible = config.textureType == ClockTextureType.GLASS || config.textureType == ClockTextureType.LIQUID_BEVEL) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledSliderRow(
                        label = stringResource(R.string.label_glass_core_contrast),
                        valueText = "${(config.glassCoreContrast * 100).roundToInt()}%",
                        value = config.glassCoreContrast,
                        range = 0f..1f,
                        isGlassUi = isGlassUi,
                        onValueChange = { v -> onUpdateConfig { it.copy(glassCoreContrast = v) } },
                        testTag = "glass_core_contrast_slider"
                    )
                    LabeledSliderRow(
                        label = stringResource(R.string.label_bevel_depth),
                        valueText = "${config.bevelDepthDp.roundToInt()} dp",
                        value = config.bevelDepthDp,
                        range = 2f..28f,
                        isGlassUi = isGlassUi,
                        onValueChange = { v -> onUpdateConfig { it.copy(bevelDepthDp = v) } },
                        testTag = "bevel_depth_slider"
                    )
                    if (config.textureType == ClockTextureType.LIQUID_BEVEL) {
                        LabeledSliderRow(
                            label = stringResource(R.string.label_corner_flare),
                            valueText = "${(config.cornerFlareIntensity * 100).roundToInt()}%",
                            value = config.cornerFlareIntensity,
                            range = 0f..1f,
                            isGlassUi = isGlassUi,
                            onValueChange = { v -> onUpdateConfig { it.copy(cornerFlareIntensity = v) } },
                            testTag = "corner_flare_slider"
                        )
                    }
                }
            }

            AnimatedVisibility(visible = config.textureType == ClockTextureType.BLUR) {
                LabeledSliderRow(
                    label = stringResource(R.string.label_frost_tint_strength),
                    valueText = "${(config.frostTintStrength * 100).roundToInt()}%",
                    value = config.frostTintStrength,
                    range = 0f..1f,
                    isGlassUi = isGlassUi,
                    onValueChange = { v -> onUpdateConfig { it.copy(frostTintStrength = v) } },
                    testTag = "frost_tint_slider"
                )
            }

            AnimatedVisibility(visible = config.textureType == ClockTextureType.MICA) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledSliderRow(
                        label = stringResource(R.string.label_mica_dark_veil),
                        valueText = "${(config.micaDarkVeil * 100).roundToInt()}%",
                        value = config.micaDarkVeil,
                        range = 0f..1f,
                        isGlassUi = isGlassUi,
                        onValueChange = { v -> onUpdateConfig { it.copy(micaDarkVeil = v) } },
                        testTag = "mica_dark_veil_slider"
                    )
                    LabeledSliderRow(
                        label = stringResource(R.string.label_mica_grain_scale),
                        valueText = "${String.format(java.util.Locale.US, "%.1f", config.micaGrainScale)}x",
                        value = config.micaGrainScale,
                        range = 0.6f..4.0f,
                        isGlassUi = isGlassUi,
                        onValueChange = { v -> onUpdateConfig { it.copy(micaGrainScale = v) } },
                        testTag = "mica_grain_scale_slider"
                    )
                }
            }

            LabeledSliderRow(
                label = stringResource(R.string.label_shadow_offset_x),
                valueText = "${config.shadowOffsetXDp.roundToInt()} dp",
                value = config.shadowOffsetXDp,
                range = -16f..16f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(shadowOffsetXDp = v) } },
                testTag = "shadow_offset_x_slider"
            )
            LabeledSliderRow(
                label = stringResource(R.string.label_shadow_offset_y),
                valueText = "${config.shadowOffsetYDp.roundToInt()} dp",
                value = config.shadowOffsetYDp,
                range = -16f..16f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(shadowOffsetYDp = v) } },
                testTag = "shadow_offset_y_slider"
            )
            Text(
                text = stringResource(R.string.label_shadow_color),
                style = MaterialTheme.typography.labelLarge,
                color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
            )
            SwatchSelectorRow(
                swatches = colorSwatches,
                selectedHex = config.shadowColorHex,
                onSelectHex = { hex -> onUpdateConfig { it.copy(shadowColorHex = hex) } },
                onOpenCustomPicker = { editingColorTarget = 2 }
            )
        }
    }

    editingColorTarget?.let { targetIdx ->
        val initialHex = when (targetIdx) {
            0 -> config.primaryColorHex
            1 -> config.secondaryColorHex
            else -> config.shadowColorHex
        }
        val title = when (targetIdx) {
            0 -> "Primary Clock Color"
            1 -> "Accent / Gradient Color"
            else -> "Drop Shadow / Glow Color"
        }
        CustomColorPickerDialog(
            initialHex = initialHex,
            initialContrast = config.colorContrast,
            title = title,
            onDismiss = { editingColorTarget = null },
            onConfirm = { pickedHex, newContrast ->
                onUpdateConfig {
                    when (targetIdx) {
                        0 -> it.copy(
                            primaryColorHex = pickedHex,
                            colorContrast = newContrast,
                            colorMode = if (it.colorMode == ClockColorMode.ADAPTIVE || it.colorMode == ClockColorMode.RAINBOW) {
                                ClockColorMode.SINGLE
                            } else it.colorMode
                        )
                        1 -> it.copy(
                            secondaryColorHex = pickedHex,
                            colorContrast = newContrast
                        )
                        else -> it.copy(
                            shadowColorHex = pickedHex,
                            colorContrast = newContrast
                        )
                    }
                }
                editingColorTarget = null
            }
        )
    }
}

@Composable
private fun TexturePreviewSwatch(texture: ClockTextureType) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(shape)
            .then(
                when (texture) {
                    ClockTextureType.SOLID -> Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0F172A))))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
                    ClockTextureType.GLASS -> Modifier
                        .background(
                            Brush.linearGradient(
                                0.0f to Color.White.copy(alpha = 0.42f),
                                0.48f to Color.White.copy(alpha = 0.08f),
                                1.0f to Color(0xFF60A5FA).copy(alpha = 0.34f)
                            )
                        )
                        .border(
                            1.5.dp,
                            Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.95f), Color(0xFF7BB8FF).copy(alpha = 0.6f))
                            ),
                            shape
                        )
                    ClockTextureType.LIQUID_BEVEL -> Modifier
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF0A0F18), Color(0xFF1E293B), Color(0xFF475569))
                            )
                        )
                        .border(
                            1.6.dp,
                            Brush.linearGradient(
                                0.0f to Color.White,
                                0.45f to Color.White.copy(alpha = 0.22f),
                                1.0f to Color.White.copy(alpha = 0.92f)
                            ),
                            shape
                        )
                    ClockTextureType.BLUR -> Modifier
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.42f), Color(0xFF60A5FA).copy(alpha = 0.28f), Color(0xFF0F172A))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.32f), shape)
                    ClockTextureType.MICA -> Modifier
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFA78BFA).copy(alpha = 0.5f), Color(0xFF1E293B))
                            )
                        )
                        .border(1.dp, Color(0xFFC4B5FD).copy(alpha = 0.55f), shape)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = when (texture) {
                ClockTextureType.SOLID -> Icons.Default.ColorLens
                ClockTextureType.GLASS -> Icons.Default.AutoAwesome
                ClockTextureType.LIQUID_BEVEL -> Icons.Default.Diamond
                ClockTextureType.BLUR -> Icons.Default.BlurOn
                ClockTextureType.MICA -> Icons.Default.Tune
            },
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CustomFontSizeControl(
    fontSizeSp: Float,
    isGlassUi: Boolean,
    onChangeSize: (Float) -> Unit
) {
    var textValue by remember { mutableStateOf(fontSizeSp.roundToInt().toString()) }
    LaunchedEffect(fontSizeSp) {
        val currentParsed = textValue.toFloatOrNull()
        if (currentParsed == null || abs(currentParsed - fontSizeSp) >= 1f) {
            textValue = fontSizeSp.roundToInt().toString()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_font_size),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${fontSizeSp.roundToInt()} sp",
                style = MaterialTheme.typography.labelLarge,
                color = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { onChangeSize((fontSizeSp - 12f).coerceAtLeast(12f)) },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isGlassUi) Color.White.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .testTag("font_size_decrease_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Decrease font size",
                    tint = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = textValue,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }.take(6)
                    textValue = filtered
                    val parsed = filtered.toFloatOrNull()
                    if (parsed != null && parsed >= 12f) {
                        onChangeSize(parsed)
                    }
                },
                label = { Text(stringResource(R.string.label_custom_font_size)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = if (isGlassUi) {
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF7BB8FF),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                        focusedLabelColor = Color(0xFF7BB8FF),
                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f)
                    )
                } else OutlinedTextFieldDefaults.colors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("font_size_input")
            )

            IconButton(
                onClick = { onChangeSize(fontSizeSp + 12f) },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isGlassUi) Color.White.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .testTag("font_size_increase_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Increase font size",
                    tint = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Slider(
            value = fontSizeSp.coerceIn(20f, 320f),
            onValueChange = onChangeSize,
            valueRange = 20f..320f,
            colors = SliderDefaults.colors(
                thumbColor = if (isGlassUi) Color.White else MaterialTheme.colorScheme.primary,
                activeTrackColor = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary,
                inactiveTrackColor = if (isGlassUi) Color.White.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("font_size_slider")
        )
    }
}

@Composable
private fun SwatchSelectorRow(
    swatches: List<Long>,
    selectedHex: Long,
    onSelectHex: (Long) -> Unit,
    onOpenCustomPicker: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        swatches.forEach { hex ->
            val selected = hex == selectedHex
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (hex == 0xFFFFFFFFL || hex == 0xFFD6E7FFL || hex == 0xFFFACC15L) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenCustomPicker,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            modifier = Modifier.height(44.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Custom")
        }
    }
}

@Composable
private fun LayoutTabContent(
    config: ClockConfig,
    isGlassUi: Boolean,
    isProMode: Boolean,
    onUpdateConfig: ((ClockConfig) -> ClockConfig) -> Unit
) {
    OneUiSectionCard(
        title = stringResource(R.string.label_clock_layout),
        subtitle = "Switch between One UI Lockscreen, Classic Inline, and Analog Dial",
        isGlassUi = isGlassUi
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ClockLayoutStyle.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { layout ->
                        val selected = config.layoutStyle == layout
                        val cardBg = when {
                            isGlassUi && selected -> Color.White.copy(alpha = 0.24f)
                            isGlassUi -> Color.White.copy(alpha = 0.08f)
                            selected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                        val border = when {
                            isGlassUi && selected -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f))
                            isGlassUi -> BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f))
                            selected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = cardBg,
                            border = border,
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onUpdateConfig { it.copy(layoutStyle = layout) } }
                                .testTag("layout_${layout.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = if (isGlassUi) Color.White else if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column {
                                    Text(
                                        text = layout.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isGlassUi) Color.White else if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = layout.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isGlassUi) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isProMode && config.layoutStyle == ClockLayoutStyle.HANDS) {
        OneUiSectionCard(
            title = "Pro Analog Dial Studio",
            subtitle = "Adjust dial ticks visibility and hour/minute hand weight",
            isGlassUi = isGlassUi,
            isProBadge = true
        ) {
            LabeledSliderRow(
                label = stringResource(R.string.label_hand_thickness),
                valueText = "${String.format(java.util.Locale.US, "%.1f", config.handThicknessScale)}x",
                value = config.handThicknessScale,
                range = 0.4f..2.2f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(handThicknessScale = v) } },
                testTag = "hand_thickness_slider"
            )
            LabeledSliderRow(
                label = stringResource(R.string.label_dial_ticks_alpha),
                valueText = "${(config.dialTicksAlpha * 100).roundToInt()}%",
                value = config.dialTicksAlpha,
                range = 0f..1f,
                isGlassUi = isGlassUi,
                onValueChange = { v -> onUpdateConfig { it.copy(dialTicksAlpha = v) } },
                testTag = "dial_ticks_alpha_slider"
            )
        }
    }

    OneUiSectionCard(
        title = "Clock Format & Details",
        subtitle = if (isProMode) "Clock behavior, date format, AM/PM, clear mode, and AOD shift" else "Essential clock display toggles",
        isGlassUi = isGlassUi
    ) {
        OneUiSwitchRow(
            title = stringResource(R.string.label_clear_clock_mode),
            checked = config.clearClockMode,
            isGlassUi = isGlassUi,
            onCheckedChange = { v -> onUpdateConfig { it.copy(clearClockMode = v) } },
            testTag = "switch_clear_clock_mode"
        )
        OneUiSwitchRow(
            title = stringResource(R.string.label_time_format),
            checked = config.is24Hour,
            isGlassUi = isGlassUi,
            onCheckedChange = { v -> onUpdateConfig { it.copy(is24Hour = v) } },
            testTag = "switch_24h"
        )
        AnimatedVisibility(visible = !config.is24Hour && !config.clearClockMode) {
            OneUiSwitchRow(
                title = stringResource(R.string.label_show_am_pm),
                checked = config.showAmPm,
                isGlassUi = isGlassUi,
                onCheckedChange = { v -> onUpdateConfig { it.copy(showAmPm = v) } },
                testTag = "switch_am_pm"
            )
        }
        AnimatedVisibility(visible = !config.clearClockMode) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OneUiSwitchRow(
                    title = stringResource(R.string.label_show_seconds),
                    checked = config.showSeconds,
                    isGlassUi = isGlassUi,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(showSeconds = v) } },
                    testTag = "switch_seconds"
                )
                OneUiSwitchRow(
                    title = stringResource(R.string.label_show_date),
                    checked = config.showDate,
                    isGlassUi = isGlassUi,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(showDate = v) } },
                    testTag = "switch_date"
                )
                if (isProMode && config.showDate) {
                    Text(
                        text = stringResource(R.string.label_date_format),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        DateFormatStyle.entries.forEachIndexed { idx, fmt ->
                            SegmentedButton(
                                selected = config.dateFormatStyle == fmt,
                                onClick = { onUpdateConfig { it.copy(dateFormatStyle = fmt) } },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = DateFormatStyle.entries.size
                                ),
                                modifier = Modifier.testTag("date_format_${fmt.name.lowercase()}")
                            ) {
                                Text(fmt.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        if (isProMode) {
            OneUiSwitchRow(
                title = stringResource(R.string.label_blink_colon),
                checked = config.pulseSeparator,
                isGlassUi = isGlassUi,
                onCheckedChange = { v -> onUpdateConfig { it.copy(pulseSeparator = v) } },
                testTag = "switch_pulse"
            )
            OneUiSwitchRow(
                title = stringResource(R.string.label_leading_zero),
                checked = config.leadingZero,
                isGlassUi = isGlassUi,
                onCheckedChange = { v -> onUpdateConfig { it.copy(leadingZero = v) } },
                testTag = "switch_leading_zero"
            )
            OneUiSwitchRow(
                title = stringResource(R.string.label_aod_burn_in_shift),
                checked = config.aodPixelShift,
                isGlassUi = isGlassUi,
                onCheckedChange = { v -> onUpdateConfig { it.copy(aodPixelShift = v) } },
                testTag = "switch_aod_shift"
            )
        }
    }

    OneUiSectionCard(
        title = stringResource(R.string.label_widget_click_action),
        subtitle = "Choose what happens when you tap the home or lockscreen widget",
        isGlassUi = isGlassUi
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WidgetClickAction.entries.forEach { action ->
                val selected = config.widgetClickAction == action
                val cardBg = when {
                    isGlassUi && selected -> Color.White.copy(alpha = 0.24f)
                    isGlassUi -> Color.White.copy(alpha = 0.08f)
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
                val border = when {
                    isGlassUi && selected -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f))
                    isGlassUi -> BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f))
                    selected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBg,
                    border = border,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onUpdateConfig { it.copy(widgetClickAction = action) } }
                        .testTag("widget_click_${action.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = if (isGlassUi) Color.White else if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isGlassUi) Color.White else if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = action.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isGlassUi) Color.White.copy(alpha = 0.70f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    isGlassUi: Boolean,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = if (isGlassUi) Color.White else MaterialTheme.colorScheme.primary,
                activeTrackColor = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary,
                inactiveTrackColor = if (isGlassUi) Color.White.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun OneUiSwitchRow(
    title: String,
    checked: Boolean,
    isGlassUi: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = if (isGlassUi) {
                SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF34C759),
                    uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.4f)
                )
            } else SwitchDefaults.colors(),
            modifier = Modifier.testTag(testTag)
        )
    }
}
