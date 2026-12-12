package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = GalaxyBluePrimaryDark,
    onPrimary = GalaxyBlueOnPrimaryDark,
    primaryContainer = GalaxyBlueContainerDark,
    onPrimaryContainer = GalaxyOnBlueContainerDark,
    secondary = GalaxyIndigoSecondaryDark,
    secondaryContainer = GalaxyIndigoContainerDark,
    tertiary = GalaxyCyanTertiaryDark,
    tertiaryContainer = GalaxyCyanContainerDark,
    background = OneUiBgDark,
    onBackground = Color(0xFFEDF1F7),
    surface = OneUiSurfaceDark,
    onSurface = Color(0xFFEDF1F7),
    surfaceVariant = OneUiSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFB3BDCE),
    outline = OneUiOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = GalaxyBluePrimaryLight,
    onPrimary = GalaxyBlueOnPrimaryLight,
    primaryContainer = GalaxyBlueContainerLight,
    onPrimaryContainer = GalaxyOnBlueContainerLight,
    secondary = GalaxyIndigoSecondaryLight,
    secondaryContainer = GalaxyIndigoContainerLight,
    tertiary = GalaxyCyanTertiaryLight,
    tertiaryContainer = GalaxyCyanContainerLight,
    background = OneUiBgLight,
    onBackground = Color(0xFF10141D),
    surface = OneUiSurfaceLight,
    onSurface = Color(0xFF10141D),
    surfaceVariant = OneUiSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF475266),
    outline = OneUiOutlineLight
)

// One UI signature generous rounded squircle geometry
val OneUiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun OneClockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = OneUiShapes,
        content = content
    )
}
