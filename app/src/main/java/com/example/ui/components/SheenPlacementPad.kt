package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SheenPlacementControl(
    offsetX: Float,
    offsetY: Float,
    isGlassUi: Boolean,
    onChangeOffset: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isOutside = abs(offsetX) > 0.92f || abs(offsetY) > 0.92f
    val statusText = if (isOutside) "Outside Clock Halo" else "Inside Clock"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_sheen_placement),
                style = MaterialTheme.typography.labelLarge,
                color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = CircleShape,
                color = if (isOutside) Color(0xFF38BDF8).copy(alpha = 0.24f)
                else if (isGlassUi) Color.White.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isOutside) Color(0xFF7DD3FC)
                    else if (isGlassUi) Color.White
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0A0F1A))
                .border(
                    width = 1.dp,
                    color = if (isGlassUi) Color.White.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp)
                )
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val nx = ((pos.x / size.width.coerceAtLeast(1)) * 4f - 2f).coerceIn(-2f, 2f)
                        val ny = ((pos.y / size.height.coerceAtLeast(1)) * 4f - 2f).coerceIn(-2f, 2f)
                        onChangeOffset(nx, ny)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nx = ((change.position.x / size.width.coerceAtLeast(1)) * 4f - 2f).coerceIn(-2f, 2f)
                        val ny = ((change.position.y / size.height.coerceAtLeast(1)) * 4f - 2f).coerceIn(-2f, 2f)
                        onChangeOffset(nx, ny)
                    }
                }
                .testTag("sheen_placement_pad")
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Dashed inner "Clock Area" rectangle (-1..+1 inside -2..+2 outer field)
                val innerLeft = size.width * 0.25f
                val innerTop = size.height * 0.25f
                val innerW = size.width * 0.50f
                val innerH = size.height * 0.50f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.10f),
                    topLeft = Offset(innerLeft, innerTop),
                    size = Size(innerW, innerH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.32f),
                    topLeft = Offset(innerLeft, innerTop),
                    size = Size(innerW, innerH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )

                // Sheen orb coordinate mapped from (-2..+2) -> (0..size)
                val ox = ((offsetX.coerceIn(-2f, 2f) + 2f) / 4f) * size.width
                val oy = ((offsetY.coerceIn(-2f, 2f) + 2f) / 4f) * size.height

                // Beam connecting sheen orb to clock center
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF7BB8FF).copy(alpha = 0.85f), Color.White.copy(alpha = 0.15f)),
                        start = Offset(ox, oy),
                        end = Offset(cx, cy)
                    ),
                    start = Offset(ox, oy),
                    end = Offset(cx, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Glowing sheen light orb
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.85f), Color(0xFF7BB8FF).copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(ox, oy),
                        radius = 22.dp.toPx()
                    ),
                    radius = 22.dp.toPx(),
                    center = Offset(ox, oy)
                )
                drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(ox, oy))
            }

            Text(
                text = "CLOCK",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.24f),
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Quick placement chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("Center", 0f, 0f),
                Triple("Top-Left", -0.55f, -0.55f),
                Triple("Out Top ↗", 0.95f, -1.35f),
                Triple("Out Left ↙", -1.45f, 0.25f),
                Triple("Out Right ↘", 1.45f, -0.25f),
                Triple("Out Bottom", 0f, 1.45f)
            ).forEach { (label, px, py) ->
                val active = abs(offsetX - px) < 0.08f && abs(offsetY - py) < 0.08f
                FilterChip(
                    selected = active,
                    onClick = { onChangeOffset(px, py) },
                    label = { Text("$label (${(px * 100).roundToInt()}%)".takeIf { px == 0f && py == 0f }?.let { "Center" } ?: label) },
                    shape = CircleShape,
                    modifier = Modifier.testTag("sheen_preset_${label.lowercase().replace(Regex("[^a-z0-9]"), "_")}")
                )
            }
        }
    }
}
