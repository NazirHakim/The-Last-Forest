package com.example.game.ui

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GamePhase
import com.example.game.model.GameTheme
import com.example.game.renderer.ForestGLSurfaceView
import com.example.game.ui.screens.CharacterShowroomScreen
import com.example.game.ui.screens.GameplayScreen
import com.example.game.ui.screens.HistoryStatsScreen
import com.example.game.ui.screens.HomeScreen
import com.example.game.ui.screens.LoadingScreen
import com.example.game.ui.screens.OnboardingScreen
import com.example.game.ui.screens.SettingsScreen
import com.example.game.ui.screens.ThemesScreen

@Composable
fun LastForestApp(
    viewModel: LastForestViewModel,
    usePreviewFallbackSurface: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val history by viewModel.historyState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val activeTheme = GameTheme.fromId(profile.selectedThemeId)

    LaunchedEffect(uiState.phase) {
        if (uiState.phase == GamePhase.GAME_OVER) {
            viewModel.maybeTriggerInAppReview(activity)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Keep the real OpenGL ES 2.0 3D scene alive behind Loading, Onboarding, Home & Gameplay
        if (usePreviewFallbackSurface) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (uiState.activeOverlay == MenuOverlay.SHOWROOM) {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF0A1426),
                                    Color(0xFF14242C),
                                    Color(0xFF1D332B)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    Color(activeTheme.skyTopColor),
                                    Color(activeTheme.fogColor),
                                    Color(activeTheme.groundPrimaryColor)
                                )
                            )
                        }
                    )
            )
        } else {
            val lifecycleOwner = LocalLifecycleOwner.current
            var glViewRef by remember { mutableStateOf<ForestGLSurfaceView?>(null) }

            DisposableEffect(lifecycleOwner, glViewRef) {
                val view = glViewRef
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> view?.onResume()
                        Lifecycle.Event.ON_PAUSE -> view?.onPause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    view?.onPause()
                }
            }

            AndroidView(
                factory = { ctx ->
                    ForestGLSurfaceView(ctx, viewModel.glRenderer).also { glViewRef = it }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Only compose base phase UI when no full-screen overlay is open so Home/Gameplay buttons
        // and text NEVER show through behind Characters, Worlds, Settings, or History overlays.
        if (uiState.activeOverlay == MenuOverlay.NONE) {
            when (uiState.phase) {
                GamePhase.LOADING -> Unit

                GamePhase.ONBOARDING -> {
                    OnboardingScreen(
                        isGyroAvailable = uiState.isGyroAvailable,
                        liveGyroTilt = uiState.liveGyroTilt,
                        calibrationBanner = uiState.calibrationBannerMessage,
                        onRecalibrateGyro = { viewModel.recalibrateGyroscope() },
                        onControlPreviewSelected = { viewModel.setControlMode(it) },
                        onStart = { name, mode -> viewModel.submitOnboardingName(name, mode) }
                    )
                }

                GamePhase.HOME -> {
                    HomeScreen(
                        profile = profile,
                        isGyroAvailable = uiState.isGyroAvailable,
                        liveGyroTilt = uiState.liveGyroTilt,
                        isGyroTestingOpen = uiState.isGyroTestingOpen,
                        calibrationBanner = uiState.calibrationBannerMessage,
                        onSelectControlMode = { viewModel.setControlMode(it) },
                        onToggleGyroTest = { viewModel.setGyroTestingOpen(it) },
                        onRecalibrateGyro = { viewModel.recalibrateGyroscope() },
                        onGyroSensitivityChange = { viewModel.setGyroSensitivity(it) },
                        onCycleWeather = { viewModel.cycleWeatherMode() },
                        onCycleTimeOfDay = { viewModel.cycleTimeOfDayMode() },
                        onToggleAudioMode = { viewModel.toggleAudioMode() },
                        onPlayClick = { viewModel.startRun() },
                        onCharactersClick = { viewModel.openShowroom() },
                        onThemesClick = { viewModel.openOverlay(MenuOverlay.THEMES, shopTab = 0) },
                        onHistoryClick = { viewModel.openOverlay(MenuOverlay.HISTORY_STATS) },
                        onSettingsClick = { viewModel.openOverlay(MenuOverlay.SETTINGS) }
                    )
                }

                GamePhase.PLAYING,
                GamePhase.PAUSED,
                GamePhase.DYING,
                GamePhase.GAME_OVER -> {
                    GameplayScreen(
                        phase = uiState.phase,
                        liveScore = uiState.liveScore,
                        liveCoins = uiState.liveCoins,
                        liveDistanceMeters = uiState.liveDistanceMeters,
                        currentStage = uiState.currentStage,
                        speedBannerText = uiState.speedBannerText,
                        profile = profile,
                        isGyroAvailable = uiState.isGyroAvailable,
                        liveGyroTilt = uiState.liveGyroTilt,
                        lastRunSummary = uiState.lastRunSummary,
                        glRenderer = viewModel.glRenderer,
                        onLeftHoldChanged = { viewModel.setLeftPressed(it) },
                        onRightHoldChanged = { viewModel.setRightPressed(it) },
                        onSwipeLeft = { viewModel.stepLaneLeft() },
                        onSwipeRight = { viewModel.stepLaneRight() },
                        onJumpClick = { viewModel.triggerJump() },
                        onSlideClick = { viewModel.triggerSlide() },
                        onPauseClick = { viewModel.pauseGame() },
                        onResumeClick = { viewModel.resumeGame() },
                        onRestartClick = { viewModel.startRun() },
                        onCloseGameOver = { viewModel.returnHome(activity) },
                        onSettingsClick = { viewModel.openOverlay(MenuOverlay.SETTINGS) },
                        onHistoryClick = { viewModel.openOverlay(MenuOverlay.HISTORY_STATS) },
                        onHomeClick = { viewModel.returnHome(activity) },
                        onToggleSound = { viewModel.toggleQuickSound() },
                        onToggleAudioMode = { viewModel.toggleAudioMode() },
                        onCycleWeather = { viewModel.cycleWeatherMode() }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.phase == GamePhase.LOADING && uiState.activeOverlay == MenuOverlay.NONE,
            enter = EnterTransition.None,
            exit = fadeOut(animationSpec = tween(durationMillis = 260))
        ) {
            LoadingScreen(
                isLoading = !uiState.isProfileLoaded,
                theme = activeTheme
            )
        }

        when (uiState.activeOverlay) {
            MenuOverlay.SHOWROOM -> {
                CharacterShowroomScreen(
                    profile = profile,
                    previewedCosmetic = uiState.showroomCosmetic,
                    showroomYawDeg = uiState.showroomYawDeg,
                    shopMessage = uiState.shopMessage,
                    onPreviewCharacter = { viewModel.previewShowroomCharacter(it) },
                    onRotateBy = { viewModel.rotateShowroom(it) },
                    onResetRotation = { viewModel.resetShowroomRotation() },
                    onSelectOrBuyCharacter = { viewModel.selectOrBuyCosmetic(it) },
                    onOpenShop = { viewModel.openOverlay(MenuOverlay.THEMES, shopTab = 0) },
                    onBack = { viewModel.closeOverlay() }
                )
            }

            MenuOverlay.THEMES -> {
                ThemesScreen(
                    profile = profile,
                    initialTab = uiState.shopInitialTab,
                    shopMessage = uiState.shopMessage,
                    onSelectOrBuyTheme = { viewModel.selectOrBuyTheme(it) },
                    onPlayWorld = { viewModel.playWorld(it) },
                    onSelectOrBuyCosmetic = { viewModel.selectOrBuyCosmetic(it) },
                    onSelectOrBuyEffect = { viewModel.selectOrBuyEffect(it) },
                    onOpenShowroom = { cosmetic -> viewModel.openShowroom(cosmetic) },
                    onBack = { viewModel.closeOverlay() }
                )
            }

            MenuOverlay.SETTINGS -> {
                SettingsScreen(
                    profile = profile,
                    isGyroAvailable = uiState.isGyroAvailable,
                    liveGyroTilt = uiState.liveGyroTilt,
                    calibrationBanner = uiState.calibrationBannerMessage,
                    onWeatherModeChange = { viewModel.setWeatherMode(it) },
                    onTimeOfDayModeChange = { viewModel.setTimeOfDayMode(it) },
                    previewingAudioMode = uiState.previewingMusicMode,
                    onAudioModeChange = { viewModel.setAudioMode(it) },
                    onPreviewAudioMode = { viewModel.togglePreviewAudioMode(it) },
                    onMusicEnabledChange = { viewModel.setMusicEnabled(it) },
                    onSfxEnabledChange = { viewModel.setSfxEnabled(it) },
                    onMusicVolumeChange = { viewModel.setMusicVolume(it) },
                    onSfxVolumeChange = { viewModel.setSfxVolume(it) },
                    onControlModeChange = { viewModel.setControlMode(it) },
                    onGyroSensitivityChange = { viewModel.setGyroSensitivity(it) },
                    onRecalibrateGyro = { viewModel.recalibrateGyroscope() },
                    onGraphicsQualityChange = { viewModel.setGraphicsQuality(it) },
                    onOpenThemes = { viewModel.openOverlay(MenuOverlay.THEMES, shopTab = 0) },
                    onOpenHistory = { viewModel.openOverlay(MenuOverlay.HISTORY_STATS) },
                    onUpdatePlayerName = { viewModel.updatePlayerName(it) },
                    onResetProgress = { viewModel.resetProgress() },
                    onBack = { viewModel.closeOverlay() }
                )
            }

            MenuOverlay.HISTORY_STATS -> {
                HistoryStatsScreen(
                    profile = profile,
                    history = history,
                    onBack = { viewModel.closeOverlay() }
                )
            }

            MenuOverlay.NONE -> Unit
        }
    }
}
