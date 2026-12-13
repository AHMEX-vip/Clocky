package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClockPreferencesRepository
import com.example.data.FontManager
import com.example.model.ClockConfig
import com.example.model.ClockFontItem
import com.example.model.ClockPreset
import com.example.model.EditorTab
import com.example.model.FontSourceType
import com.example.widget.OneClockWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ClockStudioUiState(
    val config: ClockConfig = ClockConfig(),
    val bundledFonts: List<ClockFontItem> = emptyList(),
    val importedFonts: List<ClockFontItem> = emptyList(),
    val packageFonts: List<ClockFontItem> = emptyList(),
    val systemFonts: List<ClockFontItem> = emptyList(),
    val presets: List<ClockPreset> = emptyList(),
    val selectedTab: EditorTab = EditorTab.TYPOGRAPHY,
    val isFullscreenPreview: Boolean = false,
    val isScanningSystemFonts: Boolean = false,
    val showPresetsSheet: Boolean = false,
    val showSavePresetDialog: Boolean = false,
    val showSettingsMenu: Boolean = false,
    val statusBannerMessage: String? = null
) {
    val allFonts: List<ClockFontItem>
        get() = importedFonts + packageFonts + bundledFonts + systemFonts

    val visibleFonts: List<ClockFontItem>
        get() = buildList {
            if (!config.hideExtractedFonts) addAll(importedFonts)
            if (!config.hideFontPackages) addAll(packageFonts)
            addAll(bundledFonts)
            if (!config.hideSystemFonts) addAll(systemFonts)
        }

    val activeFont: ClockFontItem?
        get() = allFonts.firstOrNull { it.id == config.fontId } ?: bundledFonts.firstOrNull()
}

class ClockStudioViewModel(application: Application) : AndroidViewModel(application) {

    val fontManager = FontManager(application.applicationContext)
    private val repository = ClockPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        ClockStudioUiState(
            bundledFonts = fontManager.getBundledFonts(),
            presets = repository.defaultPresets()
        )
    )
    val uiState: StateFlow<ClockStudioUiState> = _uiState.asStateFlow()

    private var persistJob: Job? = null

    init {
        viewModelScope.launch {
            val savedConfig = repository.activeConfigFlow.first()
            val savedImported = repository.importedFontsFlow.first()
            val savedPresets = repository.presetsFlow.first()
            _uiState.update {
                it.copy(
                    config = savedConfig,
                    importedFonts = savedImported,
                    presets = savedPresets
                )
            }
            scanSystemFonts(silent = true)
        }
    }

    fun selectTab(tab: EditorTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setFullscreenPreview(enabled: Boolean) {
        _uiState.update { it.copy(isFullscreenPreview = enabled) }
    }

    fun setShowPresetsSheet(show: Boolean) {
        _uiState.update { it.copy(showPresetsSheet = show) }
    }

    fun setShowSavePresetDialog(show: Boolean) {
        _uiState.update { it.copy(showSavePresetDialog = show) }
    }

    fun setShowSettingsMenu(show: Boolean) {
        _uiState.update { it.copy(showSettingsMenu = show) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun updateConfig(transform: (ClockConfig) -> ClockConfig) {
        var latestConfig: ClockConfig? = null
        _uiState.update { state ->
            val updated = transform(state.config)
            latestConfig = updated
            state.copy(config = updated)
        }
        val toSave = latestConfig ?: return
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            // Debounce disk writes & widget bitmap renders so slider dragging stays 60fps
            delay(300L)
            repository.saveActiveConfig(toSave)
            OneClockWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun selectFont(font: ClockFontItem) {
        updateConfig { it.copy(fontId = font.id) }
    }

    fun importFontUri(uri: Uri) {
        viewModelScope.launch {
            val result = fontManager.importFontFromUri(uri)
            result.onSuccess { newFont ->
                val updatedList = listOf(newFont) + _uiState.value.importedFonts
                repository.saveImportedFonts(updatedList)
                _uiState.update { state ->
                    val updatedCfg = state.config.copy(fontId = newFont.id)
                    state.copy(
                        importedFonts = updatedList,
                        config = updatedCfg,
                        statusBannerMessage = "Imported \"${newFont.displayName}\" (${newFont.category})"
                    )
                }
                repository.saveActiveConfig(_uiState.value.config)
                OneClockWidgetProvider.requestUpdate(getApplication())
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusBannerMessage = err.message ?: "Failed to import font")
                }
            }
        }
    }

    fun deleteImportedFont(font: ClockFontItem) {
        if (font.sourceType != FontSourceType.IMPORTED_FILE) return
        viewModelScope.launch {
            fontManager.deleteImportedFont(font)
            val remaining = _uiState.value.importedFonts.filterNot { it.id == font.id }
            repository.saveImportedFonts(remaining)
            _uiState.update { state ->
                val fallbackId = if (state.config.fontId == font.id) {
                    state.bundledFonts.firstOrNull()?.id ?: "bundled_roboto_flex"
                } else state.config.fontId
                val updatedCfg = state.config.copy(fontId = fallbackId)
                state.copy(
                    importedFonts = remaining,
                    config = updatedCfg,
                    statusBannerMessage = "Removed ${font.displayName}"
                )
            }
            repository.saveActiveConfig(_uiState.value.config)
            OneClockWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun scanSystemFonts(silent: Boolean = false) {
        if (_uiState.value.isScanningSystemFonts) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningSystemFonts = true) }
            val system = fontManager.scanSystemAndDeviceFonts()
            val packages = fontManager.scanInstalledFontPackages()
            _uiState.update { state ->
                val msg = if (!silent) {
                    val total = system.size + packages.size
                    if (total == 0) "No extra font APKs or system TTF fonts exposed on this device"
                    else "Found ${packages.size} font APK(s) & ${system.size} system font(s)"
                } else state.statusBannerMessage
                state.copy(
                    packageFonts = packages,
                    systemFonts = system,
                    isScanningSystemFonts = false,
                    statusBannerMessage = msg
                )
            }
        }
    }

    fun applyPreset(preset: ClockPreset) {
        updateConfig { preset.config }
        _uiState.update {
            it.copy(
                showPresetsSheet = false,
                statusBannerMessage = "Applied \"${preset.name}\""
            )
        }
    }

    fun saveCurrentAsPreset(name: String) {
        val cleanName = name.trim().ifEmpty { "Custom Look" }
        viewModelScope.launch {
            val newPreset = ClockPreset(
                id = "preset_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                config = _uiState.value.config
            )
            val updated = listOf(newPreset) + _uiState.value.presets
            repository.savePresets(updated)
            _uiState.update {
                it.copy(
                    presets = updated,
                    showSavePresetDialog = false,
                    statusBannerMessage = "Saved preset \"$cleanName\""
                )
            }
        }
    }

    fun deletePreset(preset: ClockPreset) {
        viewModelScope.launch {
            val updated = _uiState.value.presets.filterNot { it.id == preset.id }
            repository.savePresets(updated)
            _uiState.update { it.copy(presets = updated) }
        }
    }

    fun resetToDefault() {
        updateConfig { ClockConfig() }
        _uiState.update { it.copy(statusBannerMessage = "Reset to One UI Glass default") }
    }
}
