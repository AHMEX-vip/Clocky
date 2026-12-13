package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClockPreferencesRepository
import com.example.data.FontManager
import com.example.model.ClockConfig
import com.example.model.ClockLayoutStyle
import com.example.model.ClockTextureType
import com.example.model.TextureTarget
import com.example.model.WidgetClickAction
import com.example.widget.ClockBitmapRenderer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
  fun `preferences persist glass darkness sheen toggle and widget click action`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = ClockPreferencesRepository(context)
    val expected = ClockConfig(
      textureType = ClockTextureType.GLASS,
      textureTarget = TextureTarget.BOTH,
      glassDarkness = 0.78f,
      sheenEnabled = false,
      sheenAngleDeg = 125f,
      chromaticDispersion = 0f,
      useGradient = false,
      widgetClickAction = WidgetClickAction.SAMSUNG_CLOCK
    )

    repo.saveActiveConfig(expected)
    val loaded = repo.activeConfigFlow.first()

    assertEquals(0.78f, loaded.glassDarkness, 0.001f)
    assertEquals(false, loaded.sheenEnabled)
    assertEquals(125f, loaded.sheenAngleDeg, 0.001f)
    assertEquals(0f, loaded.chromaticDispersion, 0.001f)
    assertEquals(false, loaded.useGradient)
    assertEquals(WidgetClickAction.SAMSUNG_CLOCK, loaded.widgetClickAction)
  }

  @Test
  fun `bitmap renderer preserves portrait lockstar aspect ratio and supports sheen disabled`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fontManager = FontManager(context)
    val font = fontManager.getBundledFonts().firstOrNull()

    val portraitBmp = ClockBitmapRenderer.renderClockBitmap(
      context = context,
      config = ClockConfig(
        textureType = ClockTextureType.GLASS,
        textureTarget = TextureTarget.DIGITS,
        glassDarkness = 0.85f,
        sheenEnabled = false,
        chromaticDispersion = 0f,
        sheenAngleDeg = 90f,
        useGradient = false,
        layoutStyle = ClockLayoutStyle.INLINE
      ),
      activeFont = font,
      fontManager = fontManager,
      widthDp = 300,
      heightDp = 420
    )
    assertTrue(portraitBmp.height > portraitBmp.width)

    val handsBmp = ClockBitmapRenderer.renderClockBitmap(
      context = context,
      config = ClockConfig(
        textureType = ClockTextureType.LIQUID_BEVEL,
        textureTarget = TextureTarget.BOTH,
        glassDarkness = 0.65f,
        sheenEnabled = false,
        layoutStyle = ClockLayoutStyle.HANDS
      ),
      activeFont = font,
      fontManager = fontManager,
      widthDp = 260,
      heightDp = 200
    )
    assertTrue(handsBmp.width >= 240 && handsBmp.height >= 160)
  }
}
