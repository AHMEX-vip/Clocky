package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ClockColorEngine
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ColorSelectorMode(val label: String) {
    WHEEL_BOX("Wheel + Box"),
    RECTANGLE("Rectangle")
}

private enum class RectanglePickerSubMode(val label: String) {
    ALL_COLORS("All Colors"),
    GRADIENT_SLIDER("Gradient Slider")
}

@Composable
fun AdvancedColorWheelDialog(
    initialHex: Long,
    initialContrast: Float = 1.0f,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (pickedHex: Long, contrast: Float) -> Unit
) {
    val initInt = initialHex.toInt()
    val initHsv = remember(initialHex) {
        FloatArray(3).also { AndroidColor.colorToHSV(initInt, it) }
    }

    var selectorMode by remember { mutableStateOf(ColorSelectorMode.WHEEL_BOX) }
    var rectSubMode by remember { mutableStateOf(RectanglePickerSubMode.ALL_COLORS) }
    var hue by remember { mutableFloatStateOf(initHsv[0]) }
    var sat by remember { mutableFloatStateOf(initHsv[1]) }
    var value by remember { mutableFloatStateOf(initHsv[2]) }
    var alpha by remember { mutableFloatStateOf((AndroidColor.alpha(initInt) / 255f).coerceIn(0f, 1f)) }
    var contrast by remember { mutableFloatStateOf(initialContrast.coerceIn(0.3f, 2.0f)) }

    val baseRgbInt = remember(hue, sat, value) {
        AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))
    }
    val previewRgbWithContrast = remember(baseRgbInt, contrast) {
        ClockColorEngine.applyContrast(baseRgbInt, contrast)
    }
    val finalArgbInt = remember(previewRgbWithContrast, alpha) {
        AndroidColor.argb(
            (alpha * 255f).roundToInt().coerceIn(0, 255),
            AndroidColor.red(previewRgbWithContrast),
            AndroidColor.green(previewRgbWithContrast),
            AndroidColor.blue(previewRgbWithContrast)
        )
    }
    val finalHexLong = finalArgbInt.toLong() and 0xFFFFFFFFL
    val hexDisplay = String.format("#%08X", finalArgbInt)
    var hexInput by remember(hexDisplay) { mutableStateOf(hexDisplay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Swatch (over alpha checkerboard) + Editable Hex + Contrast/Alpha readout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCheckerboard(cellPx = 8.dp.toPx())
                            drawCircle(color = Color(finalArgbInt))
                        }
                    }

                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(9)
                            hexInput = clean
                            val digits = clean.removePrefix("#")
                            if (digits.length == 6 || digits.length == 8) {
                                runCatching {
                                    val parsed = AndroidColor.parseColor("#$digits")
                                    val hsv = FloatArray(3)
                                    AndroidColor.colorToHSV(parsed, hsv)
                                    hue = hsv[0]
                                    sat = hsv[1]
                                    value = hsv[2]
                                    alpha = AndroidColor.alpha(parsed) / 255f
                                }
                            }
                        },
                        label = { Text("ARGB Hex") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_wheel_hex_input")
                    )
                }

                // Selector Style Switcher: Wheel+Box (Coolorus 2) vs Rectangle
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ColorSelectorMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = selectorMode == mode,
                            onClick = { selectorMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(idx, ColorSelectorMode.entries.size),
                            modifier = Modifier.testTag("color_picker_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label, maxLines = 1)
                        }
                    }
                }

                if (selectorMode == ColorSelectorMode.WHEEL_BOX) {
                    CoolorusWheelAndBox(
                        hue = hue,
                        sat = sat,
                        value = value,
                        contrast = contrast,
                        onHueChange = { hue = it },
                        onSatValChange = { s, v ->
                            sat = s
                            value = v
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .align(Alignment.CenterHorizontally)
                            .aspectRatio(1f)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RectanglePickerSubMode.entries.forEach { sub ->
                            FilterChip(
                                selected = rectSubMode == sub,
                                onClick = { rectSubMode = sub },
                                label = { Text(sub.label) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rect_submode_${sub.name.lowercase()}")
                            )
                        }
                    }

                    if (rectSubMode == RectanglePickerSubMode.ALL_COLORS) {
                        AllColorsSpectrumRectangle(
                            hue = hue,
                            sat = sat,
                            value = value,
                            contrast = contrast,
                            onPickAll = { h, s, v ->
                                hue = h
                                sat = s
                                value = v
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )
                    } else {
                        SaturationValueRectangle(
                            hue = hue,
                            sat = sat,
                            value = value,
                            contrast = contrast,
                            onSatValChange = { s, v ->
                                sat = s
                                value = v
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(142.dp)
                        )
                        RainbowGradientHueBar(
                            hue = hue,
                            onHueChange = { hue = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                        )
                    }
                }

                // Transparency (Alpha) Bar + Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.label_color_transparency),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${(alpha * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(CircleShape)
                            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCheckerboard(cellPx = 6.dp.toPx())
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color(previewRgbWithContrast).copy(alpha = 0f),
                                        Color(previewRgbWithContrast).copy(alpha = 1f)
                                    )
                                )
                            )
                        }
                    }
                    Slider(
                        value = alpha,
                        onValueChange = { alpha = it },
                        valueRange = 0.05f..1.0f,
                        modifier = Modifier.testTag("color_wheel_alpha_slider")
                    )
                }

                // Color Contrast Bar + Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.label_color_contrast),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${(contrast * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = contrast,
                        onValueChange = { contrast = it },
                        valueRange = 0.30f..2.00f,
                        modifier = Modifier.testTag("color_wheel_contrast_slider")
                    )
                }

                // Saturation & Brightness quick fine-tune bars (Coolorus style)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CompactWheelSlider("Hue", "${hue.roundToInt()}°", hue, 0f..360f) { hue = it }
                        CompactWheelSlider("Saturation", "${(sat * 100).roundToInt()}%", sat, 0f..1f) { sat = it }
                        CompactWheelSlider("Brightness", "${(value * 100).roundToInt()}%", value, 0f..1f) { value = it }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(finalHexLong, contrast) },
                modifier = Modifier.testTag("color_wheel_apply_button")
            ) {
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
private fun CoolorusWheelAndBox(
    hue: Float,
    sat: Float,
    value: Float,
    contrast: Float,
    onHueChange: (Float) -> Unit,
    onSatValChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val hueColor = remember(hue, contrast) {
        val raw = AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))
        Color(ClockColorEngine.applyContrast(raw, contrast))
    }
    var dragTarget by remember { mutableStateOf<Int?>(null) } // 1 = ring, 2 = box

    fun handlePoint(pos: Offset, size: Size, isStart: Boolean) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = min(cx, cy) - 4f
        val ringWidth = outerR * 0.19f
        val innerR = outerR - ringWidth
        val boxHalf = (innerR - 10f) * 0.7071f

        val dx = pos.x - cx
        val dy = pos.y - cy
        val dist = hypot(dx, dy)

        if (isStart) {
            dragTarget = if (dist >= innerR - 6f) 1 else 2
        }

        if (dragTarget == 1) {
            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            if (deg < 0f) deg += 360f
            onHueChange(deg)
        } else {
            val left = cx - boxHalf
            val top = cy - boxHalf
            val boxSize = (boxHalf * 2f).coerceAtLeast(1f)
            val s = ((pos.x - left) / boxSize).coerceIn(0f, 1f)
            val v = (1f - (pos.y - top) / boxSize).coerceIn(0f, 1f)
            onSatValChange(s, v)
        }
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    handlePoint(pos, Size(size.width.toFloat(), size.height.toFloat()), isStart = true)
                    dragTarget = null
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos ->
                        handlePoint(pos, Size(size.width.toFloat(), size.height.toFloat()), isStart = true)
                    },
                    onDragEnd = { dragTarget = null },
                    onDragCancel = { dragTarget = null }
                ) { change, _ ->
                    change.consume()
                    handlePoint(change.position, Size(size.width.toFloat(), size.height.toFloat()), isStart = false)
                }
            }
            .testTag("coolorus_color_wheel")
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = min(cx, cy) - 4f
        val ringWidth = outerR * 0.19f
        val midR = outerR - ringWidth * 0.5f
        val innerR = outerR - ringWidth
        val boxHalf = (innerR - 10f) * 0.7071f
        val boxLeft = cx - boxHalf
        val boxTop = cy - boxHalf
        val boxSide = boxHalf * 2f

        // 1. Outer 360° Rainbow Hue Ring
        val ringColors = listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red
        )
        drawCircle(
            brush = Brush.sweepGradient(ringColors, Offset(cx, cy)),
            radius = midR,
            center = Offset(cx, cy),
            style = Stroke(width = ringWidth)
        )

        // Ring handle
        val hueRad = hue * (PI / 180.0)
        val hx = cx + (cos(hueRad) * midR).toFloat()
        val hy = cy + (sin(hueRad) * midR).toFloat()
        drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = ringWidth * 0.42f, center = Offset(hx, hy))
        drawCircle(color = Color.White, radius = ringWidth * 0.34f, center = Offset(hx, hy), style = Stroke(width = 3f))

        // 2. Inner 2D Saturation / Value Square
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White, hueColor),
                startX = boxLeft,
                endX = boxLeft + boxSide
            ),
            topLeft = Offset(boxLeft, boxTop),
            size = Size(boxSide, boxSide),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black),
                startY = boxTop,
                endY = boxTop + boxSide
            ),
            topLeft = Offset(boxLeft, boxTop),
            size = Size(boxSide, boxSide),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(boxLeft, boxTop),
            size = Size(boxSide, boxSide),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.5f)
        )

        // Square cursor
        val sx = boxLeft + sat.coerceIn(0f, 1f) * boxSide
        val sy = boxTop + (1f - value.coerceIn(0f, 1f)) * boxSide
        drawCircle(color = Color.Black.copy(alpha = 0.65f), radius = 9.dp.toPx(), center = Offset(sx, sy), style = Stroke(width = 2.5f))
        drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(sx, sy), style = Stroke(width = 2f))
    }
}

@Composable
private fun AllColorsSpectrumRectangle(
    hue: Float,
    sat: Float,
    value: Float,
    contrast: Float,
    onPickAll: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    fun pickAt(pos: Offset, size: Size) {
        val xNorm = (pos.x / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val yNorm = (pos.y / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val newHue = xNorm * 360f
        val (newSat, newVal) = if (yNorm <= 0.5f) {
            (yNorm * 2f).coerceIn(0f, 1f) to 1f
        } else {
            1f to (1f - (yNorm - 0.5f) * 2f).coerceIn(0f, 1f)
        }
        onPickAll(newHue, newSat, newVal)
    }

    val spectrumColors = remember(contrast) {
        listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { h ->
            val raw = AndroidColor.HSVToColor(floatArrayOf(h % 360f, 1f, 1f))
            Color(ClockColorEngine.applyContrast(raw, contrast))
        }
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { pos -> pickAt(pos, Size(size.width.toFloat(), size.height.toFloat())) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    pickAt(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
            .testTag("all_colors_spectrum_rect")
    ) {
        drawRect(brush = Brush.horizontalGradient(spectrumColors))
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.White,
                0.5f to Color.Transparent,
                1.0f to Color.Black
            )
        )
        val cx = (hue / 360f).coerceIn(0f, 1f) * size.width
        val yNorm = if (value >= 0.99f) sat * 0.5f else 0.5f + (1f - value) * 0.5f
        val cy = yNorm.coerceIn(0f, 1f) * size.height
        drawCircle(color = Color.Black.copy(alpha = 0.65f), radius = 9.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.5f))
        drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2f))
    }
}

@Composable
private fun SaturationValueRectangle(
    hue: Float,
    sat: Float,
    value: Float,
    contrast: Float,
    onSatValChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val hueColor = remember(hue, contrast) {
        val raw = AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))
        Color(ClockColorEngine.applyContrast(raw, contrast))
    }

    fun pickAt(pos: Offset, size: Size) {
        val s = (pos.x / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val v = (1f - pos.y / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
        onSatValChange(s, v)
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { pos -> pickAt(pos, Size(size.width.toFloat(), size.height.toFloat())) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    pickAt(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
            .testTag("sv_gradient_rect")
    ) {
        drawRect(brush = Brush.horizontalGradient(listOf(Color.White, hueColor)))
        drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val sx = sat.coerceIn(0f, 1f) * size.width
        val sy = (1f - value.coerceIn(0f, 1f)) * size.height
        drawCircle(color = Color.Black.copy(alpha = 0.65f), radius = 9.dp.toPx(), center = Offset(sx, sy), style = Stroke(width = 2.5f))
        drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(sx, sy), style = Stroke(width = 2f))
    }
}

@Composable
private fun RainbowGradientHueBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    fun pickAt(pos: Offset, size: Size) {
        val h = ((pos.x / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)) * 360f
        onHueChange(h)
    }

    Canvas(
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { pos -> pickAt(pos, Size(size.width.toFloat(), size.height.toFloat())) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    pickAt(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
            .testTag("gradient_hue_bar")
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
            )
        )
        val x = (hue / 360f).coerceIn(0f, 1f) * size.width
        drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = size.height * 0.44f, center = Offset(x, size.height / 2f), style = Stroke(width = 3f))
        drawCircle(color = Color.White, radius = size.height * 0.36f, center = Offset(x, size.height / 2f), style = Stroke(width = 2.5f))
    }
}

@Composable
private fun CompactWheelSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(valueText, style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

private fun DrawScope.drawCheckerboard(cellPx: Float) {
    val cols = (size.width / cellPx).toInt() + 1
    val rows = (size.height / cellPx).toInt() + 1
    for (r in 0..rows) {
        for (c in 0..cols) {
            val isLight = (r + c) % 2 == 0
            drawRect(
                color = if (isLight) Color(0xFFD9DCE3) else Color(0xFF9CA3AF),
                topLeft = Offset(c * cellPx, r * cellPx),
                size = Size(cellPx, cellPx)
            )
        }
    }
}
