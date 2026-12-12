package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.ClockSimulatorStage
import com.example.ui.components.CustomizationPanelBody
import com.example.ui.components.OneUiTabBar
import com.example.ui.components.PresetsBottomSheet
import com.example.ui.components.SavePresetDialog

@Composable
fun OneClockScreen(
    viewModel: ClockStudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // SAF Document Picker for TTF / OTF / TTC / Font Apps exposing fonts
    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFontUri(uri)
        }
    }

    // Zero-permission Android Photo Picker for custom clock backdrop wallpaper
    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaperUri(uri)
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.dismissBanner()
    }

    if (uiState.isFullscreenPreview) {
        BackHandler {
            viewModel.setFullscreenPreview(false)
        }
    }

    AnimatedContent(
        targetState = uiState.isFullscreenPreview,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "fullscreen_transition"
    ) { fullscreen ->
        if (fullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ClockSimulatorStage(
                    config = uiState.config,
                    activeFont = uiState.activeFont,
                    fontManager = viewModel.fontManager,
                    isFullscreen = true,
                    onToggleFullscreen = { viewModel.setFullscreenPreview(false) },
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                ) {
                    val isWideLayout = maxWidth >= 700.dp
                    val containerHeight = maxHeight

                    if (isWideLayout) {
                        // Expanded / Tablet / Unfolded Galaxy Fold Two-Pane One UI Layout
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OneUiTopHeader(
                                    onOpenPresets = { viewModel.setShowPresetsSheet(true) },
                                    onReset = { viewModel.resetToDefault() }
                                )
                                ClockSimulatorStage(
                                    config = uiState.config,
                                    activeFont = uiState.activeFont,
                                    fontManager = viewModel.fontManager,
                                    isFullscreen = false,
                                    onToggleFullscreen = { viewModel.setFullscreenPreview(true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(0.52f)
                                    .fillMaxHeight()
                            ) {
                                OneUiTabBar(
                                    selectedTab = uiState.selectedTab,
                                    onSelectTab = viewModel::selectTab
                                )
                                CustomizationPanelBody(
                                    uiState = uiState,
                                    fontManager = viewModel.fontManager,
                                    onUpdateConfig = viewModel::updateConfig,
                                    onSelectFont = viewModel::selectFont,
                                    onDeleteImportedFont = viewModel::deleteImportedFont,
                                    onRequestImportFont = {
                                        fontPickerLauncher.launch(
                                            arrayOf(
                                                "font/ttf",
                                                "font/otf",
                                                "application/x-font-ttf",
                                                "application/x-font-opentype",
                                                "application/octet-stream",
                                                "*/*"
                                            )
                                        )
                                    },
                                    onScanSystemFonts = { viewModel.scanSystemFonts(silent = false) },
                                    onRequestPickWallpaper = {
                                        wallpaperPickerLauncher.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        }
                    } else {
                        // Portrait Handheld One UI Layout:
                        // Top Viewing Area (Clock Stage) + Bottom Reachable Interaction Area (Controls)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                        ) {
                            OneUiTopHeader(
                                onOpenPresets = { viewModel.setShowPresetsSheet(true) },
                                onReset = { viewModel.resetToDefault() },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )

                            val stageHeight = (containerHeight * 0.36f).coerceIn(220.dp, 340.dp)
                            ClockSimulatorStage(
                                config = uiState.config,
                                activeFont = uiState.activeFont,
                                fontManager = viewModel.fontManager,
                                isFullscreen = false,
                                onToggleFullscreen = { viewModel.setFullscreenPreview(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(stageHeight)
                                    .padding(horizontal = 16.dp)
                            )

                            Spacer(Modifier.height(8.dp))

                            OneUiTabBar(
                                selectedTab = uiState.selectedTab,
                                onSelectTab = viewModel::selectTab
                            )

                            CustomizationPanelBody(
                                uiState = uiState,
                                fontManager = viewModel.fontManager,
                                onUpdateConfig = viewModel::updateConfig,
                                onSelectFont = viewModel::selectFont,
                                onDeleteImportedFont = viewModel::deleteImportedFont,
                                onRequestImportFont = {
                                    fontPickerLauncher.launch(
                                        arrayOf(
                                            "font/ttf",
                                            "font/otf",
                                            "application/x-font-ttf",
                                            "application/x-font-opentype",
                                            "application/octet-stream",
                                            "*/*"
                                        )
                                    )
                                },
                                onScanSystemFonts = { viewModel.scanSystemFonts(silent = false) },
                                onRequestPickWallpaper = {
                                    wallpaperPickerLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showPresetsSheet) {
        PresetsBottomSheet(
            presets = uiState.presets,
            onApplyPreset = viewModel::applyPreset,
            onDeletePreset = viewModel::deletePreset,
            onSaveCurrentClick = {
                viewModel.setShowPresetsSheet(false)
                viewModel.setShowSavePresetDialog(true)
            },
            onDismiss = { viewModel.setShowPresetsSheet(false) }
        )
    }

    if (uiState.showSavePresetDialog) {
        SavePresetDialog(
            onDismiss = { viewModel.setShowSavePresetDialog(false) },
            onConfirm = viewModel::saveCurrentAsPreset
        )
    }
}

@Composable
private fun OneUiTopHeader(
    onOpenPresets: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.studio_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.studio_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenPresets,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("presets_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bookmarks,
                    contentDescription = stringResource(R.string.cd_presets_menu),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("reset_all_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = stringResource(R.string.action_reset),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
