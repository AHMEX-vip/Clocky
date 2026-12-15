package com.example.ui

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.ClockColorMode
import com.example.model.ClockConfig
import com.example.model.ColorFlowShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

data class SheenGeometry(
    val originX: Float,
    val originY: Float,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val radialRadius: Float,
    val isOffCenter: Boolean,
    val isOutsideClock: Boolean
)

object ClockColorEngine {

    private val RAINBOW_STOPS = intArrayOf(
        0xFFFF3B30.toInt(), // Red
        0xFFFF9500.toInt(), // Orange
        0xFFFFCC00.toInt(), // Yellow
        0xFF34C759.toInt(), // Green
        0xFF00C7BE.toInt(), // Teal/Cyan
        0xFF007AFF.toInt(), // Blue
        0xFFAF52DE.toInt(), // Violet
        0xFFFF2D55.toInt()  // Magenta
    )

    fun resolveAdaptiveColors(context: Context): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val p = runCatching { ContextCompat.getColor(context, android.R.color.system_accent1_200) }
                .getOrNull()
            val s = runCatching { ContextCompat.getColor(context, android.R.color.system_accent3_200) }
                .getOrNull()
            if (p != null && s != null) return p to s
        }
        return 0xFF8AB4F8.toInt() to 0xFFC58AF9.toInt()
    }

    fun resolveColorStops(
        config: ClockConfig,
        adaptivePrimary: Int,
        adaptiveSecondary: Int
    ): IntArray {
        val strength = config.colorStrength.coerceIn(0.1f, 1f)
        val contrast = config.colorContrast.coerceIn(0.3f, 2.0f)
        val rawStops = when (config.colorMode) {
            ClockColorMode.SINGLE -> {
                val p = config.primaryColorHex.toInt()
                val base = adjustAlpha(AndroidColor.WHITE, AndroidColor.alpha(p) / 255f)
                val c = applyContrast(blendColors(base, p, strength), contrast)
                intArrayOf(c, c)
            }
            ClockColorMode.ADAPTIVE -> {
                val a = applyContrast(blendColors(AndroidColor.WHITE, adaptivePrimary, strength), contrast)
                val b = applyContrast(blendColors(AndroidColor.WHITE, adaptiveSecondary, strength), contrast)
                intArrayOf(a, b)
            }
            ClockColorMode.TWO_TONE -> {
                val p = applyContrast(config.primaryColorHex.toInt(), contrast)
                val s = applyContrast(config.secondaryColorHex.toInt(), contrast)
                val mixedS = blendColors(p, s, strength)
                if (config.useGradient || s != p) intArrayOf(p, mixedS) else intArrayOf(p, p)
            }
            ClockColorMode.RAINBOW -> {
                RAINBOW_STOPS.map { stop ->
                    applyContrast(blendColors(AndroidColor.WHITE, stop, strength), contrast)
                }.toIntArray()
            }
        }
        return if (config.invertColorFlow && rawStops.size > 1) {
            rawStops.reversedArray()
        } else {
            rawStops
        }
    }

    fun buildShader(
        centerX: Float,
        centerY: Float,
        spanW: Float,
        spanH: Float,
        config: ClockConfig,
        stops: IntArray,
        alphaMultiplier: Float = 1f,
        darkness: Float = 0f
    ): Shader {
        val shadedStops = stops.map { c ->
            val shaded = if (darkness > 0.005f) shadeIntColor(c, darkness) else c
            adjustAlpha(shaded, alphaMultiplier)
        }.toIntArray()

        val safeStops = if (shadedStops.size >= 2) shadedStops else intArrayOf(shadedStops[0], shadedStops[0])
        val safeW = spanW.coerceAtLeast(32f)
        val safeH = spanH.coerceAtLeast(32f)

        return when (config.colorFlowShape) {
            ColorFlowShape.LINEAR -> {
                // Angle: 0=Left->Right, 90=Top->Down, 180=Right->Left, 270=Bottom->Up
                val rad = config.colorDirectionAngleDeg * (PI / 180.0)
                val dx = cos(rad).toFloat() * safeW * 0.52f
                val dy = sin(rad).toFloat() * safeH * 0.52f
                LinearGradient(
                    centerX - dx,
                    centerY - dy,
                    centerX + dx,
                    centerY + dy,
                    safeStops,
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            ColorFlowShape.RADIAL -> {
                val radiusScale = (1.35f - config.colorStrength.coerceIn(0.1f, 1f) * 0.65f).coerceIn(0.45f, 1.3f)
                val radius = (max(safeW, safeH) * 0.55f * radiusScale).coerceAtLeast(24f)
                RadialGradient(
                    centerX,
                    centerY,
                    radius,
                    safeStops,
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            ColorFlowShape.SWEEP -> {
                val sweepStops = if (safeStops.first() != safeStops.last()) {
                    safeStops + safeStops.first()
                } else safeStops
                val shader = SweepGradient(centerX, centerY, sweepStops, null)
                val matrix = Matrix()
                matrix.setRotate(config.colorDirectionAngleDeg, centerX, centerY)
                shader.setLocalMatrix(matrix)
                shader
            }
        }
    }

    fun computeSheenGeometry(
        centerX: Float,
        centerY: Float,
        spanW: Float,
        spanH: Float,
        config: ClockConfig
    ): SheenGeometry {
        val safeW = spanW.coerceAtLeast(32f)
        val safeH = spanH.coerceAtLeast(32f)
        val offX = config.sheenOffsetX.coerceIn(-2f, 2f)
        val offY = config.sheenOffsetY.coerceIn(-2f, 2f)
        val spread = config.sheenSpread.coerceIn(0.35f, 2.5f)
        val originX = centerX + offX * safeW * 0.5f
        val originY = centerY + offY * safeH * 0.5f
        val dist = hypot(originX - centerX, originY - centerY)
        val isOffCenter = kotlin.math.abs(offX) > 0.04f || kotlin.math.abs(offY) > 0.04f
        val isOutside = kotlin.math.abs(offX) > 0.92f || kotlin.math.abs(offY) > 0.92f

        val angleRad = config.sheenAngleDeg * (PI / 180.0)
        val halfW = safeW * 0.5f * spread
        val halfH = safeH * 0.54f * spread

        // When placed outside the clock, orient the sheen sweep from the external light toward the opposite clock edge
        val (sx, sy, ex, ey) = if (isOutside && dist > 1f) {
            val ux = (centerX - originX) / dist
            val uy = (centerY - originY) / dist
            val clockReach = max(safeW, safeH) * 0.62f * spread
            listOf(
                originX,
                originY,
                centerX + ux * clockReach,
                centerY + uy * clockReach
            )
        } else {
            val dx = (cos(angleRad) * halfW).toFloat()
            val dy = (sin(angleRad) * halfH).toFloat()
            listOf(
                originX - dx,
                originY - dy,
                originX + dx,
                originY + dy
            )
        }

        val radialRadius = (dist + max(safeW, safeH) * 0.72f * spread).coerceAtLeast(48f)
        return SheenGeometry(
            originX = originX,
            originY = originY,
            startX = sx,
            startY = sy,
            endX = ex,
            endY = ey,
            radialRadius = radialRadius,
            isOffCenter = isOffCenter,
            isOutsideClock = isOutside
        )
    }

    fun buildSheenRimShader(
        geom: SheenGeometry,
        colors: IntArray,
        positions: FloatArray?
    ): Shader {
        return if (geom.isOutsideClock) {
            RadialGradient(
                geom.originX,
                geom.originY,
                geom.radialRadius,
                colors,
                positions,
                Shader.TileMode.CLAMP
            )
        } else {
            LinearGradient(
                geom.startX,
                geom.startY,
                geom.endX,
                geom.endY,
                colors,
                positions,
                Shader.TileMode.CLAMP
            )
        }
    }

    fun resolvePrimaryTint(
        config: ClockConfig,
        adaptivePrimary: Int
    ): Int {
        val strength = config.colorStrength.coerceIn(0.1f, 1f)
        val contrast = config.colorContrast.coerceIn(0.3f, 2.0f)
        val raw = when (config.colorMode) {
            ClockColorMode.SINGLE -> {
                val p = config.primaryColorHex.toInt()
                val base = adjustAlpha(AndroidColor.WHITE, AndroidColor.alpha(p) / 255f)
                blendColors(base, p, strength)
            }
            ClockColorMode.ADAPTIVE -> blendColors(AndroidColor.WHITE, adaptivePrimary, strength)
            ClockColorMode.TWO_TONE -> config.primaryColorHex.toInt()
            ClockColorMode.RAINBOW -> blendColors(AndroidColor.WHITE, 0xFF5CE1FF.toInt(), strength)
        }
        return applyContrast(raw, contrast)
    }

    fun resolveSecondaryTint(
        config: ClockConfig,
        adaptiveSecondary: Int
    ): Int {
        val strength = config.colorStrength.coerceIn(0.1f, 1f)
        val contrast = config.colorContrast.coerceIn(0.3f, 2.0f)
        val raw = when (config.colorMode) {
            ClockColorMode.SINGLE -> {
                val p = config.primaryColorHex.toInt()
                val base = adjustAlpha(AndroidColor.WHITE, AndroidColor.alpha(p) / 255f)
                blendColors(base, p, strength)
            }
            ClockColorMode.ADAPTIVE -> blendColors(AndroidColor.WHITE, adaptiveSecondary, strength)
            ClockColorMode.TWO_TONE -> blendColors(config.primaryColorHex.toInt(), config.secondaryColorHex.toInt(), strength)
            ClockColorMode.RAINBOW -> blendColors(AndroidColor.WHITE, 0xFFAF52DE.toInt(), strength)
        }
        return applyContrast(raw, contrast)
    }

    fun applyContrast(color: Int, contrast: Float): Int {
        val c = contrast.coerceIn(0.25f, 2.2f)
        if (kotlin.math.abs(c - 1.0f) < 0.005f) return color
        val r = (((AndroidColor.red(color) / 255f - 0.5f) * c + 0.5f) * 255f).toInt().coerceIn(0, 255)
        val g = (((AndroidColor.green(color) / 255f - 0.5f) * c + 0.5f) * 255f).toInt().coerceIn(0, 255)
        val b = (((AndroidColor.blue(color) / 255f - 0.5f) * c + 0.5f) * 255f).toInt().coerceIn(0, 255)
        return AndroidColor.argb(AndroidColor.alpha(color), r, g, b)
    }

    fun blendColors(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val al = (AndroidColor.alpha(a) * (1f - t) + AndroidColor.alpha(b) * t).toInt().coerceIn(0, 255)
        val r = (AndroidColor.red(a) * (1f - t) + AndroidColor.red(b) * t).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(a) * (1f - t) + AndroidColor.green(b) * t).toInt().coerceIn(0, 255)
        val bl = (AndroidColor.blue(a) * (1f - t) + AndroidColor.blue(b) * t).toInt().coerceIn(0, 255)
        return AndroidColor.argb(al, r, g, bl)
    }

    fun shadeIntColor(color: Int, darkness: Float): Int {
        val d = darkness.coerceIn(0f, 1f) * 0.90f
        val r = (AndroidColor.red(color) * (1f - d) + 5f * d).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(color) * (1f - d) + 8f * d).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(color) * (1f - d) + 14f * d).toInt().coerceIn(0, 255)
        return AndroidColor.argb(AndroidColor.alpha(color), r, g, b)
    }

    fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (AndroidColor.alpha(color) * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return AndroidColor.argb(alpha, AndroidColor.red(color), AndroidColor.green(color), AndroidColor.blue(color))
    }
}
