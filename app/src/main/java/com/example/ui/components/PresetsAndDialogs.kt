package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppUiStyle
import com.example.model.ClockConfig
import com.example.model.ClockPreset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsBottomSheet(
    presets: List<ClockPreset>,
    onApplyPreset: (ClockPreset) -> Unit,
    onDeletePreset: (ClockPreset) -> Unit,
    onSaveCurrentClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Bookmarks,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "One UI Clock Presets",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                Button(
                    onClick = onSaveCurrentClick,
                    shape = CircleShape,
                    modifier = Modifier.testTag("open_save_preset_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save")
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets, key = { it.id }) { preset ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onApplyPreset(preset) }
                            .testTag("preset_item_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.config.primaryColorHex))
                                        .border(
                                            2.dp,
                                            Color(preset.config.secondaryColorHex),
                                            CircleShape
                                        )
                                )
                                Column {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${preset.config.layoutStyle.label} • ${preset.config.textureType.label} • Width ${preset.config.fontWidthPercent.roundToInt()}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeletePreset(preset) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete preset",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun SavePresetDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Clock Preset") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(28) },
                label = { Text("Preset name") },
                placeholder = { Text("e.g. Wide Frosted Galaxy") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_preset_name_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                modifier = Modifier.testTag("confirm_save_preset_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CustomColorPickerDialog(
    initialHex: Long,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initColor = Color(initialHex)
    var red by remember { mutableIntStateOf((initColor.red * 255).roundToInt()) }
    var green by remember { mutableIntStateOf((initColor.green * 255).roundToInt()) }
    var blue by remember { mutableIntStateOf((initColor.blue * 255).roundToInt()) }

    val previewHex = (0xFFL shl 24) or
        ((red.toLong() and 0xFF) shl 16) or
        ((green.toLong() and 0xFF) shl 8) or
        (blue.toLong() and 0xFF)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(previewHex))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Text(
                        text = "#%02X%02X%02X".format(red, green, blue),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                RgbChannelSlider("Red", red) { red = it }
                RgbChannelSlider("Green", green) { green = it }
                RgbChannelSlider("Blue", blue) { blue = it }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(previewHex) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    onChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("$value", style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioSettingsSheet(
    config: ClockConfig,
    onToggleProMode: (Boolean) -> Unit,
    onSelectUiStyle: (AppUiStyle) -> Unit,
    onToggleHideSystemFonts: (Boolean) -> Unit,
    onToggleHideExtractedFonts: (Boolean) -> Unit,
    onToggleHideFontPackages: (Boolean) -> Unit,
    onOpenPresets: () -> Unit,
    onSaveCurrentPreset: () -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val isGlassUi = config.appUiStyle == AppUiStyle.LIQUID_GLASS
    val sheetBg = if (isGlassUi) Color(0xFF0E1729) else MaterialTheme.colorScheme.surface
    val cardBg = if (isGlassUi) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val textPrimary = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
    val textSecondary = if (isGlassUi) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.title_studio_menu),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = textPrimary
                    )
                    Text(
                        text = "${config.textureType.label} • ${config.layoutStyle.label} • ${config.colorMode.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isGlassUi) Color(0xFF8CC5FF) else MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (config.proModeEnabled) Color(0xFF34C759).copy(alpha = 0.22f) else cardBg,
                    border = BorderStroke(
                        1.dp,
                        if (config.proModeEnabled) Color(0xFF34C759).copy(alpha = 0.75f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        text = if (config.proModeEnabled) "PRO v2.0" else "SIMPLE v2.0",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (config.proModeEnabled) Color(0xFF34C759) else textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // 1. Pro Mode / Simple Mode Toggle Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cardBg,
                border = BorderStroke(
                    1.dp,
                    if (config.proModeEnabled) Color(0xFF34C759).copy(alpha = 0.55f)
                    else if (isGlassUi) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onToggleProMode(!config.proModeEnabled) }
                    .testTag("pro_mode_toggle_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = if (config.proModeEnabled) Color(0xFF34C759)
                        else if (isGlassUi) Color(0xFF7BB8FF)
                        else MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_pro_mode),
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary
                        )
                        Text(
                            text = stringResource(R.string.label_pro_mode_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )
                    }
                    Switch(
                        checked = config.proModeEnabled,
                        onCheckedChange = onToggleProMode,
                        colors = if (isGlassUi) {
                            SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF34C759),
                                uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                                uncheckedTrackColor = Color.White.copy(alpha = 0.18f)
                            )
                        } else SwitchDefaults.colors()
                    )
                }
            }

            // 2. App UI Theme Switcher (Material 3 vs iOS Liquid Glass)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cardBg,
                border = BorderStroke(
                    1.dp,
                    if (isGlassUi) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.label_app_ui_style),
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary
                        )
                    }
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_ui_style_pill")
                    ) {
                        AppUiStyle.entries.forEachIndexed { idx, style ->
                            SegmentedButton(
                                selected = config.appUiStyle == style,
                                onClick = { onSelectUiStyle(style) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = AppUiStyle.entries.size
                                ),
                                modifier = Modifier.testTag("menu_ui_style_${style.name.lowercase()}")
                            ) {
                                Text(style.label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 3. Advanced Font Visibility Controls
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cardBg,
                border = BorderStroke(
                    1.dp,
                    if (isGlassUi) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FontDownload,
                            contentDescription = null,
                            tint = if (isGlassUi) Color(0xFF7BB8FF) else MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.label_advanced_fonts),
                                style = MaterialTheme.typography.titleMedium,
                                color = textPrimary
                            )
                            Text(
                                text = stringResource(R.string.label_advanced_fonts_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                        }
                    }

                    MenuToggleRow(
                        label = stringResource(R.string.label_hide_system_fonts),
                        checked = config.hideSystemFonts,
                        isGlassUi = isGlassUi,
                        textPrimary = textPrimary,
                        onCheckedChange = onToggleHideSystemFonts,
                        testTag = "switch_hide_system_fonts"
                    )
                    MenuToggleRow(
                        label = stringResource(R.string.label_hide_extracted_fonts),
                        checked = config.hideExtractedFonts,
                        isGlassUi = isGlassUi,
                        textPrimary = textPrimary,
                        onCheckedChange = onToggleHideExtractedFonts,
                        testTag = "switch_hide_extracted_fonts"
                    )
                    MenuToggleRow(
                        label = stringResource(R.string.label_hide_font_packages),
                        checked = config.hideFontPackages,
                        isGlassUi = isGlassUi,
                        textPrimary = textPrimary,
                        onCheckedChange = onToggleHideFontPackages,
                        testTag = "switch_hide_font_packages"
                    )
                }
            }

            // 3. Presets, Save & Reset Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenPresets()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("presets_button")
                ) {
                    Icon(Icons.Outlined.Bookmarks, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Presets")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSaveCurrentPreset()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("menu_save_preset_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Look", color = textPrimary)
                }
            }

            OutlinedButton(
                onClick = {
                    onResetDefault()
                    onDismiss()
                },
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reset_all_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = stringResource(R.string.action_reset),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Reset All to Default", color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun MenuToggleRow(
    label: String,
    checked: Boolean,
    isGlassUi: Boolean,
    textPrimary: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = if (isGlassUi) {
                SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF7BB8FF),
                    uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.18f)
                )
            } else SwitchDefaults.colors(),
            modifier = Modifier.testTag(testTag)
        )
    }
}
