package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppUiStyle
import com.example.ui.components.ClockSimulatorStage
import com.example.ui.components.CustomizationPanelBody
import com.example.ui.components.OneUiTabBar
import com.example.ui.components.PresetsBottomSheet
import com.example.ui.components.SavePresetDialog
import com.example.ui.components.StudioSettingsSheet

@Composable
fun OneClockScreen(
    viewModel: ClockStudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isGlassUi = uiState.config.appUiStyle == AppUiStyle.LIQUID_GLASS
    val isProMode = uiState.config.proModeEnabled

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFontUri(uri)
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
                    .background(Color(0xFF090C12))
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
            val containerBgModifier = if (isGlassUi) {
                Modifier.background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF13223A),
                            Color(0xFF0A111F),
                            Color(0xFF060910)
                        )
                    )
                )
            } else {
                Modifier.background(MaterialTheme.colorScheme.background)
            }

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier
                    .fillMaxSize()
                    .then(containerBgModifier)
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
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OneUiTopHeader(
                                    uiStyle = uiState.config.appUiStyle,
                                    isProMode = isProMode,
                                    onOpenMenu = { viewModel.setShowSettingsMenu(true) }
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
                                    uiStyle = uiState.config.appUiStyle,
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                        ) {
                            OneUiTopHeader(
                                uiStyle = uiState.config.appUiStyle,
                                isProMode = isProMode,
                                onOpenMenu = { viewModel.setShowSettingsMenu(true) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )

                            val stageHeight = (containerHeight * 0.36f).coerceIn(216.dp, 360.dp)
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

                            Spacer(Modifier.height(4.dp))

                            OneUiTabBar(
                                selectedTab = uiState.selectedTab,
                                uiStyle = uiState.config.appUiStyle,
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

    if (uiState.showSettingsMenu) {
        StudioSettingsSheet(
            config = uiState.config,
            onToggleProMode = { enabled ->
                viewModel.updateConfig { it.copy(proModeEnabled = enabled) }
            },
            onSelectUiStyle = { style ->
                viewModel.updateConfig { it.copy(appUiStyle = style) }
            },
            onToggleHideSystemFonts = { hide ->
                viewModel.updateConfig { it.copy(hideSystemFonts = hide) }
            },
            onToggleHideExtractedFonts = { hide ->
                viewModel.updateConfig { it.copy(hideExtractedFonts = hide) }
            },
            onToggleHideFontPackages = { hide ->
                viewModel.updateConfig { it.copy(hideFontPackages = hide) }
            },
            onOpenPresets = { viewModel.setShowPresetsSheet(true) },
            onSaveCurrentPreset = { viewModel.setShowSavePresetDialog(true) },
            onResetDefault = { viewModel.resetToDefault() },
            onDismiss = { viewModel.setShowSettingsMenu(false) }
        )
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
    uiStyle: AppUiStyle,
    isProMode: Boolean,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlassUi = uiStyle == AppUiStyle.LIQUID_GLASS
    val headerModifier = if (isGlassUi) {
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.06f),
                        Color(0xFF7BB8FF).copy(alpha = 0.14f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.14f),
                        Color(0xFF7BB8FF).copy(alpha = 0.50f)
                    )
                ),
                shape = CircleShape
            )
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
    } else {
        modifier.fillMaxWidth()
    }

    Row(
        modifier = headerModifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("app_header_logo")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_app_logo),
                        contentDescription = stringResource(R.string.app_name),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.studio_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("v2.0 • ")
                        append(if (isProMode) "Pro" else "Simple")
                        append(" • ")
                        append(if (isGlassUi) "Liquid Glass" else "Material 3")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isGlassUi) Color(0xFF8CC5FF) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    if (isGlassUi) Color.White.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                )
                .testTag("menu_settings_button")
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = stringResource(R.string.cd_settings_menu),
                tint = if (isGlassUi) Color.White else MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
