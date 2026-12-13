package com.example.model

enum class AppUiStyle(val label: String) {
    MATERIAL_3("Material 3"),
    LIQUID_GLASS("Liquid Glass")
}

enum class ClockLayoutStyle(val label: String, val subtitle: String) {
    STACKED("Stacked", "One UI Lockscreen"),
    INLINE("Inline", "Classic Horizontal"),
    HANDS("Hands", "Analog Dial (No Font)")
}

enum class ClockTextureType(val label: String, val description: String) {
    SOLID("Solid", "Crisp opaque pigment & sharp contrast"),
    GLASS("Liquid Glass", "iPhone crystal refraction, prism & specular rim"),
    LIQUID_BEVEL("Crystal Bevel", "Smoky iOS glass capsule with bright corner glints"),
    BLUR("Frosted Blur", "Diffused Gaussian frosted glass texture"),
    MICA("Mica", "Satin ambient tint & crystalline grain")
}

enum class TextureTarget(val label: String) {
    DIGITS("Digits"),
    CARD("Card"),
    BOTH("Both")
}

enum class WidgetClickAction(val label: String, val subtitle: String) {
    OPEN_APP("OneClock", "Open clock customization"),
    SAMSUNG_CLOCK("Samsung Clock", "Open Clock / Alarms app"),
    NOTHING("Nothing", "Disable tap on widget")
}

enum class FontSourceType(val badge: String) {
    BUNDLED("Studio"),
    IMPORTED_FILE("Imported"),
    SYSTEM_OR_APP("System")
}

data class ClockFontItem(
    val id: String,
    val displayName: String,
    val sourceType: FontSourceType,
    val resId: Int? = null,
    val filePath: String? = null,
    val supportsVariableWidth: Boolean = false,
    val supportsVariableWeight: Boolean = false,
    val category: String = "Display"
)

data class ClockConfig(
    val appUiStyle: AppUiStyle = AppUiStyle.MATERIAL_3,
    val fontId: String = "bundled_roboto_flex",
    val fontWidthPercent: Float = 100f,
    val fontWeight: Int = 650,
    val fontSizeSp: Float = 96f,
    val letterSpacingSp: Float = 0f,
    val isItalic: Boolean = false,
    val textureType: ClockTextureType = ClockTextureType.GLASS,
    val textureTarget: TextureTarget = TextureTarget.DIGITS,
    val blurRadiusDp: Float = 10f,
    val translucency: Float = 0.85f,
    val glassDarkness: Float = 0.15f,
    val specularRim: Float = 0.85f,
    val sheenEnabled: Boolean = true,
    val sheenAngleDeg: Float = 38f,
    val chromaticDispersion: Float = 0.35f,
    val mineralGrain: Float = 0.35f,
    val shadowDepth: Float = 0.45f,
    val cardCornerRadiusDp: Float = 32f,
    val primaryColorHex: Long = 0xFFFFFFFF,
    val secondaryColorHex: Long = 0xFF7BB8FF,
    val useGradient: Boolean = true,
    val layoutStyle: ClockLayoutStyle = ClockLayoutStyle.STACKED,
    val widgetClickAction: WidgetClickAction = WidgetClickAction.OPEN_APP,
    val is24Hour: Boolean = false,
    val showAmPm: Boolean = true,
    val showSeconds: Boolean = true,
    val pulseSeparator: Boolean = true,
    val leadingZero: Boolean = true,
    val showDate: Boolean = true,
    val clearClockMode: Boolean = false,
    val aodPixelShift: Boolean = false,
    val statusPillText: String = ""
)

data class ClockPreset(
    val id: String,
    val name: String,
    val config: ClockConfig
)

enum class EditorTab {
    TYPOGRAPHY,
    STYLE,
    LAYOUT
}
