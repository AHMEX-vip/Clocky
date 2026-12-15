package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppUiStyle
import com.example.model.ClockConfig
import com.example.model.ClockColorMode
import com.example.model.ClockFontItem
import com.example.model.ClockLayoutStyle
import com.example.model.ClockPreset
import com.example.model.ClockTextureType
import com.example.model.ColorFlowShape
import com.example.model.DateFormatStyle
import com.example.model.FontSourceType
import com.example.model.TextureTarget
import com.example.model.WidgetClickAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.clockDataStore: DataStore<Preferences> by preferencesDataStore(name = "oneclock_prefs")

class ClockPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_CONFIG = stringPreferencesKey("active_config_json")
        val IMPORTED_FONTS = stringPreferencesKey("imported_fonts_json")
        val SAVED_PRESETS = stringPreferencesKey("saved_presets_json")
    }

    val activeConfigFlow: Flow<ClockConfig> = context.clockDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_CONFIG]?.let { parseConfig(it) } ?: ClockConfig()
    }

    val importedFontsFlow: Flow<List<ClockFontItem>> = context.clockDataStore.data.map { prefs ->
        prefs[Keys.IMPORTED_FONTS]?.let { parseFonts(it) } ?: emptyList()
    }

    val presetsFlow: Flow<List<ClockPreset>> = context.clockDataStore.data.map { prefs ->
        prefs[Keys.SAVED_PRESETS]?.let { parsePresets(it) } ?: defaultPresets()
    }

    suspend fun saveActiveConfig(config: ClockConfig) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CONFIG] = serializeConfig(config).toString()
        }
    }

    suspend fun saveImportedFonts(fonts: List<ClockFontItem>) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.IMPORTED_FONTS] = serializeFonts(fonts).toString()
        }
    }

    suspend fun savePresets(presets: List<ClockPreset>) {
        context.clockDataStore.edit { prefs ->
            prefs[Keys.SAVED_PRESETS] = serializePresets(presets).toString()
        }
    }

    fun defaultPresets(): List<ClockPreset> = listOf(
        ClockPreset(
            id = "preset_oneui_glass",
            name = "One UI Glass",
            config = ClockConfig(
                fontId = "bundled_roboto_flex",
                fontWidthPercent = 108f,
                fontWeight = 650,
                fontSizeSp = 96f,
                textureType = ClockTextureType.GLASS,
                textureTarget = TextureTarget.DIGITS,
                translucency = 0.85f,
                specularRim = 0.78f,
                primaryColorHex = 0xFFFFFFFF,
                secondaryColorHex = 0xFF7BB8FF,
                useGradient = true,
                colorMode = ClockColorMode.TWO_TONE,
                layoutStyle = ClockLayoutStyle.STACKED
            )
        ),
        ClockPreset(
            id = "preset_crystal_bevel",
            name = "Crystal Bevel Dial",
            config = ClockConfig(
                fontId = "bundled_roboto_flex",
                fontWidthPercent = 100f,
                fontWeight = 600,
                fontSizeSp = 96f,
                textureType = ClockTextureType.LIQUID_BEVEL,
                textureTarget = TextureTarget.DIGITS,
                translucency = 0.88f,
                specularRim = 0.92f,
                primaryColorHex = 0xFFE8F1FF,
                secondaryColorHex = 0xFF8EC5FF,
                useGradient = true,
                colorMode = ClockColorMode.TWO_TONE,
                layoutStyle = ClockLayoutStyle.HANDS
            )
        ),
        ClockPreset(
            id = "preset_rainbow_glass",
            name = "Rainbow Liquid Glass",
            config = ClockConfig(
                fontId = "bundled_outfit",
                fontWidthPercent = 104f,
                fontWeight = 700,
                fontSizeSp = 96f,
                textureType = ClockTextureType.GLASS,
                textureTarget = TextureTarget.DIGITS,
                translucency = 0.90f,
                specularRim = 0.92f,
                chromaticDispersion = 0.60f,
                colorMode = ClockColorMode.RAINBOW,
                colorFlowShape = ColorFlowShape.LINEAR,
                colorDirectionAngleDeg = 45f,
                colorStrength = 0.88f,
                layoutStyle = ClockLayoutStyle.STACKED
            )
        ),
        ClockPreset(
            id = "preset_wide_solid",
            name = "Ultra Wide Solid",
            config = ClockConfig(
                fontId = "bundled_roboto_flex",
                fontWidthPercent = 155f,
                fontWeight = 800,
                fontSizeSp = 78f,
                letterSpacingSp = -2f,
                textureType = ClockTextureType.SOLID,
                textureTarget = TextureTarget.DIGITS,
                shadowDepth = 0.55f,
                primaryColorHex = 0xFFE2F1FF,
                secondaryColorHex = 0xFF38BDF8,
                useGradient = true,
                colorMode = ClockColorMode.TWO_TONE,
                layoutStyle = ClockLayoutStyle.INLINE
            )
        ),
        ClockPreset(
            id = "preset_pure_clock",
            name = "Pure Clock Only",
            config = ClockConfig(
                fontId = "bundled_oswald",
                fontWidthPercent = 96f,
                fontWeight = 550,
                fontSizeSp = 104f,
                textureType = ClockTextureType.SOLID,
                textureTarget = TextureTarget.DIGITS,
                primaryColorHex = 0xFFFFFFFF,
                secondaryColorHex = 0xFF7BB8FF,
                useGradient = false,
                colorMode = ClockColorMode.SINGLE,
                layoutStyle = ClockLayoutStyle.STACKED,
                clearClockMode = true,
                showAmPm = false
            )
        )
    )

    private fun serializeConfig(c: ClockConfig): JSONObject = JSONObject().apply {
        put("proModeEnabled", c.proModeEnabled)
        put("appUiStyle", c.appUiStyle.name)
        put("fontId", c.fontId)
        put("fontWidthPercent", c.fontWidthPercent.toDouble())
        put("fontWeight", c.fontWeight)
        put("fontSizeSp", c.fontSizeSp.toDouble())
        put("letterSpacingSp", c.letterSpacingSp.toDouble())
        put("isItalic", c.isItalic)
        put("hideSystemFonts", c.hideSystemFonts)
        put("hideExtractedFonts", c.hideExtractedFonts)
        put("hideFontPackages", c.hideFontPackages)
        put("textureType", c.textureType.name)
        put("textureTarget", c.textureTarget.name)
        put("blurRadiusDp", c.blurRadiusDp.toDouble())
        put("translucency", c.translucency.toDouble())
        put("glassDarkness", c.glassDarkness.toDouble())
        put("specularRim", c.specularRim.toDouble())
        put("sheenEnabled", c.sheenEnabled)
        put("sheenAngleDeg", c.sheenAngleDeg.toDouble())
        put("sheenOffsetX", c.sheenOffsetX.toDouble())
        put("sheenOffsetY", c.sheenOffsetY.toDouble())
        put("sheenSpread", c.sheenSpread.toDouble())
        put("chromaticDispersion", c.chromaticDispersion.toDouble())
        put("mineralGrain", c.mineralGrain.toDouble())
        put("shadowDepth", c.shadowDepth.toDouble())
        put("cardCornerRadiusDp", c.cardCornerRadiusDp.toDouble())
        put("primaryColorHex", c.primaryColorHex)
        put("secondaryColorHex", c.secondaryColorHex)
        put("useGradient", c.useGradient)
        put("colorMode", c.colorMode.name)
        put("colorFlowShape", c.colorFlowShape.name)
        put("colorDirectionAngleDeg", c.colorDirectionAngleDeg.toDouble())
        put("colorStrength", c.colorStrength.toDouble())
        put("colorContrast", c.colorContrast.toDouble())
        put("invertColorFlow", c.invertColorFlow)
        put("layoutStyle", c.layoutStyle.name)
        put("widgetClickAction", c.widgetClickAction.name)
        put("is24Hour", c.is24Hour)
        put("showAmPm", c.showAmPm)
        put("showSeconds", c.showSeconds)
        put("pulseSeparator", c.pulseSeparator)
        put("leadingZero", c.leadingZero)
        put("showDate", c.showDate)
        put("clearClockMode", c.clearClockMode)
        put("aodPixelShift", c.aodPixelShift)
        put("statusPillText", c.statusPillText)
        put("rimStrokeWidthDp", c.rimStrokeWidthDp.toDouble())
        put("bevelDepthDp", c.bevelDepthDp.toDouble())
        put("cornerFlareIntensity", c.cornerFlareIntensity.toDouble())
        put("glassCoreContrast", c.glassCoreContrast.toDouble())
        put("solidOutlineWidthDp", c.solidOutlineWidthDp.toDouble())
        put("micaDarkVeil", c.micaDarkVeil.toDouble())
        put("micaGrainScale", c.micaGrainScale.toDouble())
        put("frostTintStrength", c.frostTintStrength.toDouble())
        put("shadowOffsetXDp", c.shadowOffsetXDp.toDouble())
        put("shadowOffsetYDp", c.shadowOffsetYDp.toDouble())
        put("shadowColorHex", c.shadowColorHex)
        put("clockTiltDeg", c.clockTiltDeg.toDouble())
        put("secondsScale", c.secondsScale.toDouble())
        put("widgetInnerPaddingDp", c.widgetInnerPaddingDp.toDouble())
        put("handThicknessScale", c.handThicknessScale.toDouble())
        put("dialTicksAlpha", c.dialTicksAlpha.toDouble())
        put("dateFormatStyle", c.dateFormatStyle.name)
    }

    private fun parseConfig(raw: String): ClockConfig? = runCatching {
        val o = JSONObject(raw)
        val def = ClockConfig()
            val legacyUseGrad = o.optBoolean("useGradient", def.useGradient)
            val parsedColorMode = if (o.has("colorMode")) {
                enumOrDefault(o.optString("colorMode"), def.colorMode)
            } else {
                if (legacyUseGrad) ClockColorMode.TWO_TONE else ClockColorMode.SINGLE
            }
            ClockConfig(
                proModeEnabled = o.optBoolean("proModeEnabled", def.proModeEnabled),
                appUiStyle = enumOrDefault(o.optString("appUiStyle"), def.appUiStyle),
                fontId = o.optString("fontId", def.fontId),
                fontWidthPercent = o.optDouble("fontWidthPercent", def.fontWidthPercent.toDouble()).toFloat(),
                fontWeight = o.optInt("fontWeight", def.fontWeight),
                fontSizeSp = o.optDouble("fontSizeSp", def.fontSizeSp.toDouble()).toFloat(),
                letterSpacingSp = o.optDouble("letterSpacingSp", def.letterSpacingSp.toDouble()).toFloat(),
                isItalic = o.optBoolean("isItalic", def.isItalic),
                hideSystemFonts = o.optBoolean("hideSystemFonts", def.hideSystemFonts),
                hideExtractedFonts = o.optBoolean("hideExtractedFonts", def.hideExtractedFonts),
                hideFontPackages = o.optBoolean("hideFontPackages", def.hideFontPackages),
                textureType = enumOrDefault(o.optString("textureType"), def.textureType),
                textureTarget = TextureTarget.DIGITS,
                blurRadiusDp = o.optDouble("blurRadiusDp", def.blurRadiusDp.toDouble()).toFloat(),
                translucency = o.optDouble("translucency", def.translucency.toDouble()).toFloat(),
                glassDarkness = o.optDouble("glassDarkness", def.glassDarkness.toDouble()).toFloat(),
                specularRim = o.optDouble("specularRim", def.specularRim.toDouble()).toFloat(),
                sheenEnabled = o.optBoolean("sheenEnabled", def.sheenEnabled),
                sheenAngleDeg = o.optDouble("sheenAngleDeg", def.sheenAngleDeg.toDouble()).toFloat(),
                sheenOffsetX = o.optDouble("sheenOffsetX", def.sheenOffsetX.toDouble()).toFloat(),
                sheenOffsetY = o.optDouble("sheenOffsetY", def.sheenOffsetY.toDouble()).toFloat(),
                sheenSpread = o.optDouble("sheenSpread", def.sheenSpread.toDouble()).toFloat(),
                chromaticDispersion = o.optDouble("chromaticDispersion", def.chromaticDispersion.toDouble()).toFloat(),
                mineralGrain = o.optDouble("mineralGrain", def.mineralGrain.toDouble()).toFloat(),
                shadowDepth = o.optDouble("shadowDepth", def.shadowDepth.toDouble()).toFloat(),
                cardCornerRadiusDp = o.optDouble("cardCornerRadiusDp", def.cardCornerRadiusDp.toDouble()).toFloat(),
                primaryColorHex = o.optLong("primaryColorHex", def.primaryColorHex),
                secondaryColorHex = o.optLong("secondaryColorHex", def.secondaryColorHex),
                useGradient = legacyUseGrad,
                colorMode = parsedColorMode,
                colorFlowShape = enumOrDefault(o.optString("colorFlowShape"), def.colorFlowShape),
                colorDirectionAngleDeg = o.optDouble("colorDirectionAngleDeg", def.colorDirectionAngleDeg.toDouble()).toFloat(),
                colorStrength = o.optDouble("colorStrength", def.colorStrength.toDouble()).toFloat(),
                colorContrast = o.optDouble("colorContrast", def.colorContrast.toDouble()).toFloat(),
                invertColorFlow = o.optBoolean("invertColorFlow", def.invertColorFlow),
                layoutStyle = enumOrDefault(o.optString("layoutStyle"), def.layoutStyle),
            widgetClickAction = enumOrDefault(o.optString("widgetClickAction"), def.widgetClickAction),
            is24Hour = o.optBoolean("is24Hour", def.is24Hour),
            showAmPm = o.optBoolean("showAmPm", def.showAmPm),
            showSeconds = o.optBoolean("showSeconds", def.showSeconds),
            pulseSeparator = o.optBoolean("pulseSeparator", def.pulseSeparator),
            leadingZero = o.optBoolean("leadingZero", def.leadingZero),
            showDate = o.optBoolean("showDate", def.showDate),
            clearClockMode = o.optBoolean("clearClockMode", def.clearClockMode),
            aodPixelShift = o.optBoolean("aodPixelShift", def.aodPixelShift),
            statusPillText = o.optString("statusPillText", def.statusPillText),
            rimStrokeWidthDp = o.optDouble("rimStrokeWidthDp", def.rimStrokeWidthDp.toDouble()).toFloat(),
            bevelDepthDp = o.optDouble("bevelDepthDp", def.bevelDepthDp.toDouble()).toFloat(),
            cornerFlareIntensity = o.optDouble("cornerFlareIntensity", def.cornerFlareIntensity.toDouble()).toFloat(),
            glassCoreContrast = o.optDouble("glassCoreContrast", def.glassCoreContrast.toDouble()).toFloat(),
            solidOutlineWidthDp = o.optDouble("solidOutlineWidthDp", def.solidOutlineWidthDp.toDouble()).toFloat(),
            micaDarkVeil = o.optDouble("micaDarkVeil", def.micaDarkVeil.toDouble()).toFloat(),
            micaGrainScale = o.optDouble("micaGrainScale", def.micaGrainScale.toDouble()).toFloat(),
            frostTintStrength = o.optDouble("frostTintStrength", def.frostTintStrength.toDouble()).toFloat(),
            shadowOffsetXDp = o.optDouble("shadowOffsetXDp", def.shadowOffsetXDp.toDouble()).toFloat(),
            shadowOffsetYDp = o.optDouble("shadowOffsetYDp", def.shadowOffsetYDp.toDouble()).toFloat(),
            shadowColorHex = o.optLong("shadowColorHex", def.shadowColorHex),
            clockTiltDeg = o.optDouble("clockTiltDeg", def.clockTiltDeg.toDouble()).toFloat(),
            secondsScale = o.optDouble("secondsScale", def.secondsScale.toDouble()).toFloat(),
            widgetInnerPaddingDp = o.optDouble("widgetInnerPaddingDp", def.widgetInnerPaddingDp.toDouble()).toFloat(),
            handThicknessScale = o.optDouble("handThicknessScale", def.handThicknessScale.toDouble()).toFloat(),
            dialTicksAlpha = o.optDouble("dialTicksAlpha", def.dialTicksAlpha.toDouble()).toFloat(),
            dateFormatStyle = enumOrDefault(o.optString("dateFormatStyle"), def.dateFormatStyle)
        )
    }.getOrNull()

    private fun serializeFonts(fonts: List<ClockFontItem>): JSONArray = JSONArray().apply {
        fonts.forEach { f ->
            put(JSONObject().apply {
                put("id", f.id)
                put("displayName", f.displayName)
                put("sourceType", f.sourceType.name)
                put("filePath", f.filePath ?: "")
                put("supportsVariableWidth", f.supportsVariableWidth)
                put("supportsVariableWeight", f.supportsVariableWeight)
                put("category", f.category)
            })
        }
    }

    private fun parseFonts(raw: String): List<ClockFontItem> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val path = o.optString("filePath", "")
                if (path.isNotBlank() && java.io.File(path).exists()) {
                    add(
                        ClockFontItem(
                            id = o.optString("id"),
                            displayName = o.optString("displayName"),
                            sourceType = enumOrDefault(o.optString("sourceType"), FontSourceType.IMPORTED_FILE),
                            filePath = path,
                            supportsVariableWidth = o.optBoolean("supportsVariableWidth", false),
                            supportsVariableWeight = o.optBoolean("supportsVariableWeight", false),
                            category = o.optString("category", "TTF")
                        )
                    )
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun serializePresets(presets: List<ClockPreset>): JSONArray = JSONArray().apply {
        presets.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("config", serializeConfig(p.config))
            })
        }
    }

    private fun parsePresets(raw: String): List<ClockPreset>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cfg = parseConfig(o.getJSONObject("config").toString()) ?: continue
                add(
                    ClockPreset(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        config = cfg
                    )
                )
            }
        }.ifEmpty { null }
    }.getOrNull()

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
        if (value.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
    }
}
