package com.example.model

enum class ClockLayoutStyle(val label: String, val subtitle: String) {
    STACKED("Stacked", "One UI Lockscreen"),
    INLINE("Inline", "Classic Horizontal"),
    EDITORIAL("Editorial", "Split Accent"),
    ORBITAL("Orbital", "Seconds Ring")
}

enum class ClockTextureType(val label: String, val description: String) {
    SOLID("Solid", "Crisp opaque pigment & sharp contrast"),
    GLASS("Glass", "Frosted blur with specular rim light"),
    MICA("Mica", "Satin ambient tint & crystalline grain")
}

enum class TextureTarget(val label: String) {
    DIGITS("Digits"),
    CARD("Card"),
    BOTH("Both")
}

enum class BackdropScene(val label: String) {
    AURORA("Galaxy Aurora"),
    PRISM("Warm Prism"),
    OLED_AOD("OLED Always-On"),
    GALAXY_SLATE("Midnight Slate"),
    CUSTOM_PHOTO("My Photo")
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
    val fontId: String = "bundled_roboto_flex",
    val fontWidthPercent: Float = 100f,
    val fontWeight: Int = 650,
    val fontSizeSp: Float = 86f,
    val letterSpacingSp: Float = 0f,
    val isItalic: Boolean = false,
    val textureType: ClockTextureType = ClockTextureType.GLASS,
    val textureTarget: TextureTarget = TextureTarget.BOTH,
    val blurRadiusDp: Float = 18f,
    val translucency: Float = 0.78f,
    val specularRim: Float = 0.70f,
    val mineralGrain: Float = 0.35f,
    val shadowDepth: Float = 0.45f,
    val cardCornerRadiusDp: Float = 32f,
    val primaryColorHex: Long = 0xFFFFFFFF,
    val secondaryColorHex: Long = 0xFF7BB8FF,
    val useGradient: Boolean = true,
    val backdropScene: BackdropScene = BackdropScene.AURORA,
    val customPhotoUri: String? = null,
    val layoutStyle: ClockLayoutStyle = ClockLayoutStyle.STACKED,
    val is24Hour: Boolean = false,
    val showSeconds: Boolean = true,
    val pulseSeparator: Boolean = true,
    val leadingZero: Boolean = true,
    val showDate: Boolean = true,
    val aodPixelShift: Boolean = false,
    val statusPillText: String = "One UI • Galaxy"
)

data class ClockPreset(
    val id: String,
    val name: String,
    val config: ClockConfig
)

enum class EditorTab(val titleResName: String) {
    TYPOGRAPHY("Font & Width"),
    TEXTURE("Texture"),
    COLOR("Color & Scene"),
    LAYOUT("Layout")
}
