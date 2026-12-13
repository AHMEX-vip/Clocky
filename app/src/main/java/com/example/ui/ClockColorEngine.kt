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
import kotlin.math.max
import kotlin.math.sin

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
        val rawStops = when (config.colorMode) {
            ClockColorMode.SINGLE -> {
                val c = blendColors(AndroidColor.WHITE, config.primaryColorHex.toInt(), strength)
                intArrayOf(c, c)
            }
            ClockColorMode.ADAPTIVE -> {
                val a = blendColors(AndroidColor.WHITE, adaptivePrimary, strength)
                val b = blendColors(AndroidColor.WHITE, adaptiveSecondary, strength)
                intArrayOf(a, b)
            }
            ClockColorMode.TWO_TONE -> {
                val p = config.primaryColorHex.toInt()
                val s = config.secondaryColorHex.toInt()
                val mixedS = blendColors(p, s, strength)
                if (config.useGradient || s != p) intArrayOf(p, mixedS) else intArrayOf(p, p)
            }
            ClockColorMode.RAINBOW -> {
                RAINBOW_STOPS.map { stop ->
                    blendColors(AndroidColor.WHITE, stop, strength)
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

    fun resolvePrimaryTint(
        config: ClockConfig,
        adaptivePrimary: Int
    ): Int {
        val strength = config.colorStrength.coerceIn(0.1f, 1f)
        return when (config.colorMode) {
            ClockColorMode.SINGLE -> blendColors(AndroidColor.WHITE, config.primaryColorHex.toInt(), strength)
            ClockColorMode.ADAPTIVE -> blendColors(AndroidColor.WHITE, adaptivePrimary, strength)
            ClockColorMode.TWO_TONE -> config.primaryColorHex.toInt()
            ClockColorMode.RAINBOW -> blendColors(AndroidColor.WHITE, 0xFF5CE1FF.toInt(), strength)
        }
    }

    fun resolveSecondaryTint(
        config: ClockConfig,
        adaptiveSecondary: Int
    ): Int {
        val strength = config.colorStrength.coerceIn(0.1f, 1f)
        return when (config.colorMode) {
            ClockColorMode.SINGLE -> blendColors(AndroidColor.WHITE, config.primaryColorHex.toInt(), strength)
            ClockColorMode.ADAPTIVE -> blendColors(AndroidColor.WHITE, adaptiveSecondary, strength)
            ClockColorMode.TWO_TONE -> blendColors(config.primaryColorHex.toInt(), config.secondaryColorHex.toInt(), strength)
            ClockColorMode.RAINBOW -> blendColors(AndroidColor.WHITE, 0xFFAF52DE.toInt(), strength)
        }
    }

    fun blendColors(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (AndroidColor.red(a) * (1f - t) + AndroidColor.red(b) * t).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(a) * (1f - t) + AndroidColor.green(b) * t).toInt().coerceIn(0, 255)
        val bl = (AndroidColor.blue(a) * (1f - t) + AndroidColor.blue(b) * t).toInt().coerceIn(0, 255)
        return AndroidColor.argb(255, r, g, bl)
    }

    fun shadeIntColor(color: Int, darkness: Float): Int {
        val d = darkness.coerceIn(0f, 1f) * 0.90f
        val r = (AndroidColor.red(color) * (1f - d) + 5f * d).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(color) * (1f - d) + 8f * d).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(color) * (1f - d) + 14f * d).toInt().coerceIn(0, 255)
        return AndroidColor.argb(AndroidColor.alpha(color), r, g, b)
    }

    fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (255 * factor.coerceIn(0f, 1f)).toInt()
        return AndroidColor.argb(alpha, AndroidColor.red(color), AndroidColor.green(color), AndroidColor.blue(color))
    }
}
