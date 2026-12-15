package com.example

import com.example.model.ClockConfig
import com.example.model.ClockFontItem
import com.example.model.FontSourceType
import com.example.ui.ClockColorEngine
import com.example.ui.ClockStudioUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockSheenAndColorUnitTest {

    @Test
    fun sheenGeometrySwitchesToOutsideModeBeyondClockBounds() {
        val centered = ClockColorEngine.computeSheenGeometry(
            centerX = 200f,
            centerY = 150f,
            spanW = 300f,
            spanH = 200f,
            config = ClockConfig()
        )
        assertFalse(centered.isOffCenter)
        assertFalse(centered.isOutsideClock)
        assertEquals(200f, centered.originX, 0.01f)
        assertEquals(150f, centered.originY, 0.01f)

        val insideOffset = ClockColorEngine.computeSheenGeometry(
            centerX = 200f,
            centerY = 150f,
            spanW = 300f,
            spanH = 200f,
            config = ClockConfig(sheenOffsetX = -0.55f, sheenOffsetY = -0.40f, sheenSpread = 1.25f)
        )
        assertTrue(insideOffset.isOffCenter)
        assertFalse(insideOffset.isOutsideClock)

        val outside = ClockColorEngine.computeSheenGeometry(
            centerX = 200f,
            centerY = 150f,
            spanW = 300f,
            spanH = 200f,
            config = ClockConfig(sheenOffsetX = 1.65f, sheenOffsetY = -1.35f, sheenSpread = 1.85f)
        )
        assertTrue(outside.isOffCenter)
        assertTrue(outside.isOutsideClock)
        assertTrue(outside.originX > 350f)
        assertTrue(outside.originY < 50f)
        assertTrue(outside.radialRadius > 300f)
    }

    @Test
    fun clockConfigDefaultsAreWithinValidRanges() {
        val cfg = ClockConfig()
        assertEquals(0f, cfg.sheenOffsetX, 0.001f)
        assertEquals(0f, cfg.sheenOffsetY, 0.001f)
        assertEquals(1.0f, cfg.sheenSpread, 0.001f)
        assertEquals(1.0f, cfg.colorContrast, 0.001f)
    }

    @Test
    fun visibleFontsRespectsHamburgerFilters() {
        val state = ClockStudioUiState(
            bundledFonts = listOf(ClockFontItem("b", "Bundled", FontSourceType.BUNDLED)),
            importedFonts = listOf(ClockFontItem("i", "Imported", FontSourceType.IMPORTED_FILE)),
            packageFonts = listOf(ClockFontItem("p", "Package", FontSourceType.FONT_PACKAGE)),
            systemFonts = listOf(ClockFontItem("s", "System", FontSourceType.SYSTEM_OR_APP)),
            config = ClockConfig(hideSystemFonts = true, hideFontPackages = true)
        )
        assertEquals(listOf("i", "b"), state.visibleFonts.map { it.id })
    }
}
