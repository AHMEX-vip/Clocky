package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClockPreferencesRepository
import com.example.data.FontManager
import com.example.model.ClockColorMode
import com.example.model.ClockConfig
import com.example.model.ClockFontItem
import com.example.model.ClockLayoutStyle
import com.example.model.ClockTextureType
import com.example.model.ColorFlowShape
import com.example.model.DateFormatStyle
import com.example.model.FontSourceType
import com.example.model.TextureTarget
import com.example.model.WidgetClickAction
import android.graphics.Color as AndroidColor
import android.graphics.RadialGradient
import com.example.ui.ClockColorEngine
import com.example.ui.ClockStudioUiState
import com.example.widget.ClockBitmapRenderer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("OneClock", appName)
  }

  @Test
  fun `default config starts in simple mode with digits only`() {
    val defaults = ClockConfig()
    assertFalse(defaults.proModeEnabled)
    assertEquals(DateFormatStyle.SHORT, defaults.dateFormatStyle)
    assertEquals(TextureTarget.DIGITS, defaults.textureTarget)
    assertFalse(defaults.hideSystemFonts)
    assertFalse(defaults.hideExtractedFonts)
    assertFalse(defaults.hideFontPackages)
    assertEquals(0f, defaults.sheenOffsetX, 0.001f)
    assertEquals(0f, defaults.sheenOffsetY, 0.001f)
    assertEquals(1.0f, defaults.sheenSpread, 0.001f)
    assertEquals(1.0f, defaults.colorContrast, 0.001f)
  }

  @Test
  fun `preferences persist color flow modes font visibility toggles sheen offsets and contrast`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = ClockPreferencesRepository(context)
    val expected = ClockConfig(
      proModeEnabled = true,
      textureType = ClockTextureType.LIQUID_BEVEL,
      textureTarget = TextureTarget.BOTH, // Must always load back as DIGITS only
      glassDarkness = 0.78f,
      sheenEnabled = true,
      sheenAngleDeg = 125f,
      sheenOffsetX = 1.65f,
      sheenOffsetY = -1.35f,
      sheenSpread = 1.85f,
      chromaticDispersion = 0f,
      primaryColorHex = 0x8038BDF8L,
      useGradient = true,
      colorMode = ClockColorMode.RAINBOW,
      colorFlowShape = ColorFlowShape.RADIAL,
      colorDirectionAngleDeg = 225f,
      colorStrength = 0.64f,
      colorContrast = 1.55f,
      invertColorFlow = true,
      hideSystemFonts = true,
      hideExtractedFonts = true,
      hideFontPackages = true,
      widgetClickAction = WidgetClickAction.SAMSUNG_CLOCK,
      rimStrokeWidthDp = 4.2f,
      bevelDepthDp = 16.5f,
      cornerFlareIntensity = 0.92f,
      glassCoreContrast = 0.68f,
      solidOutlineWidthDp = 3.5f,
      micaDarkVeil = 0.55f,
      micaGrainScale = 2.4f,
      frostTintStrength = 0.62f,
      shadowOffsetXDp = -4.5f,
      shadowOffsetYDp = 8.0f,
      shadowColorHex = 0xFF38BDF8L,
      clockTiltDeg = -6.0f,
      secondsScale = 0.52f,
      widgetInnerPaddingDp = 14f,
      handThicknessScale = 1.65f,
      dialTicksAlpha = 0.25f,
      dateFormatStyle = DateFormatStyle.ISO
    )

    repo.saveActiveConfig(expected)
    val loaded = repo.activeConfigFlow.first()

    assertTrue(loaded.proModeEnabled)
    assertEquals(TextureTarget.DIGITS, loaded.textureTarget)
    assertEquals(ClockColorMode.RAINBOW, loaded.colorMode)
    assertEquals(ColorFlowShape.RADIAL, loaded.colorFlowShape)
    assertEquals(225f, loaded.colorDirectionAngleDeg, 0.001f)
    assertEquals(0.64f, loaded.colorStrength, 0.001f)
    assertEquals(1.55f, loaded.colorContrast, 0.001f)
    assertEquals(1.65f, loaded.sheenOffsetX, 0.001f)
    assertEquals(-1.35f, loaded.sheenOffsetY, 0.001f)
    assertEquals(1.85f, loaded.sheenSpread, 0.001f)
    assertEquals(0x8038BDF8L, loaded.primaryColorHex)
    assertTrue(loaded.invertColorFlow)
    assertTrue(loaded.hideSystemFonts)
    assertTrue(loaded.hideExtractedFonts)
    assertTrue(loaded.hideFontPackages)
    assertEquals(WidgetClickAction.SAMSUNG_CLOCK, loaded.widgetClickAction)
    assertEquals(DateFormatStyle.ISO, loaded.dateFormatStyle)
  }

  @Test
  fun `color engine preserves argb alpha applies contrast and projects outside-clock sheen`() {
    val translucentBlue = 0x8038BDF8.toInt()
    val blended = ClockColorEngine.blendColors(0x80FFFFFF.toInt(), translucentBlue, 0.5f)
    assertEquals(128, AndroidColor.alpha(blended))

    val contrasted = ClockColorEngine.applyContrast(0x80909090.toInt(), 1.6f)
    assertEquals(128, AndroidColor.alpha(contrasted))
    assertTrue(AndroidColor.red(contrasted) > 0x90)

    val outsideCfg = ClockConfig(sheenOffsetX = 1.6f, sheenOffsetY = -1.1f, sheenSpread = 1.7f)
    val outsideGeom = ClockColorEngine.computeSheenGeometry(200f, 150f, 300f, 200f, outsideCfg)
    assertTrue(outsideGeom.isOffCenter)
    assertTrue(outsideGeom.isOutsideClock)
    val shader = ClockColorEngine.buildSheenRimShader(
      geom = outsideGeom,
      colors = intArrayOf(AndroidColor.WHITE, AndroidColor.TRANSPARENT),
      positions = floatArrayOf(0f, 1f)
    )
    assertTrue(shader is RadialGradient)

    val centeredGeom = ClockColorEngine.computeSheenGeometry(200f, 150f, 300f, 200f, ClockConfig())
    assertFalse(centeredGeom.isOffCenter)
    assertFalse(centeredGeom.isOutsideClock)
  }

  @Test
  fun `ui state visibleFonts respects hamburger font visibility toggles`() {
    val bundled = listOf(ClockFontItem("b1", "Roboto Flex", FontSourceType.BUNDLED))
    val extracted = listOf(ClockFontItem("e1", "Custom TTF", FontSourceType.IMPORTED_FILE))
    val pkgFonts = listOf(ClockFontItem("p1", "Lockscreen Comfortaa", FontSourceType.FONT_PACKAGE))
    val system = listOf(ClockFontItem("s1", "SamsungOne", FontSourceType.SYSTEM_OR_APP))

    val base = ClockStudioUiState(
      bundledFonts = bundled,
      importedFonts = extracted,
      packageFonts = pkgFonts,
      systemFonts = system
    )
    assertEquals(4, base.visibleFonts.size)

    val hiddenAll = base.copy(
      config = ClockConfig(
        hideSystemFonts = true,
        hideExtractedFonts = true,
        hideFontPackages = true
      )
    )
    assertEquals(listOf("b1"), hiddenAll.visibleFonts.map { it.id })
    assertEquals(4, hiddenAll.allFonts.size)
  }

  @Test
  fun `font manager extracts valid font from lockscreen font apk package`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fontManager = FontManager(context)
    val fakeApk = File(context.cacheDir, "Lockscreen_Comfortaa_test.apk")
    val sampleTtf = context.resources.openRawResource(R.font.outfit).use { it.readBytes() }

    ZipOutputStream(FileOutputStream(fakeApk)).use { zos ->
      zos.putNextEntry(ZipEntry("assets/fonts/ComfortaaRegular.ttf"))
      zos.write(sampleTtf)
      zos.closeEntry()
    }

    val extracted = fontManager.extractFontsFromApk(
      apkFile = fakeApk,
      packageName = "com.monotype.android.font.lockscreencomfortaa",
      appLabel = "Lockscreen ComfortaaRegular"
    )
    fakeApk.delete()

    assertEquals(1, extracted.size)
    assertEquals(FontSourceType.FONT_PACKAGE, extracted.first().sourceType)
    assertEquals("Lockscreen ComfortaaRegular", extracted.first().displayName)
    assertTrue(File(extracted.first().filePath!!).exists())
  }

  @Test
  fun `bitmap renderer supports out-of-clock sheen translucent colors rainbow and crystal bevel`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fontManager = FontManager(context)
    val font = fontManager.getBundledFonts().firstOrNull()

    val liquidGlassBmp = ClockBitmapRenderer.renderClockBitmap(
      context = context,
      config = ClockConfig(
        proModeEnabled = true,
        textureType = ClockTextureType.GLASS,
        colorMode = ClockColorMode.RAINBOW,
        colorFlowShape = ColorFlowShape.RADIAL,
        colorStrength = 0.90f,
        colorContrast = 1.40f,
        invertColorFlow = true,
        sheenEnabled = true,
        sheenOffsetX = 1.65f,
        sheenOffsetY = -1.40f,
        sheenSpread = 1.85f,
        glassDarkness = 0.35f,
        chromaticDispersion = 0.65f,
        layoutStyle = ClockLayoutStyle.STACKED
      ),
      activeFont = font,
      fontManager = fontManager,
      widthDp = 300,
      heightDp = 420
    )
    assertTrue(liquidGlassBmp.height > liquidGlassBmp.width)

    val crystalBevelHandsBmp = ClockBitmapRenderer.renderClockBitmap(
      context = context,
      config = ClockConfig(
        proModeEnabled = true,
        textureType = ClockTextureType.LIQUID_BEVEL,
        colorMode = ClockColorMode.TWO_TONE,
        primaryColorHex = 0x9938BDF8L,
        secondaryColorHex = 0xCCA78BFAL,
        colorFlowShape = ColorFlowShape.SWEEP,
        colorDirectionAngleDeg = 45f,
        colorContrast = 1.25f,
        sheenEnabled = true,
        sheenOffsetX = -1.45f,
        sheenOffsetY = 0.95f,
        sheenSpread = 1.50f,
        cornerFlareIntensity = 1.0f,
        handThicknessScale = 1.6f,
        layoutStyle = ClockLayoutStyle.HANDS
      ),
      activeFont = font,
      fontManager = fontManager,
      widthDp = 260,
      heightDp = 200
    )
    assertTrue(crystalBevelHandsBmp.width >= 240 && crystalBevelHandsBmp.height >= 160)
  }
}
