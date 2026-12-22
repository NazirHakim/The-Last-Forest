package com.example.game.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.BackgroundMusicPlayer
import com.example.game.audio.ProceduralAudioEngine
import com.example.game.data.GameRepository
import com.example.game.data.LastForestDatabase
import com.example.game.data.PlayerProfileEntity
import com.example.game.data.RunHistoryEntity
import com.example.game.data.ShopPurchaseResult
import com.example.game.engine.DifficultyProgression
import com.example.game.engine.GameEngine
import com.example.game.engine.GameEngineListener
import com.example.game.model.AudioMode
import com.example.game.model.CharacterCosmetic
import com.example.game.model.ControlMode
import com.example.game.model.DifficultyStage
import com.example.game.model.GamePhase
import com.example.game.model.GameTheme
import com.example.game.model.GraphicsQuality
import com.example.game.model.RunEndSummary
import com.example.game.model.RunnerEffect
import com.example.game.model.TimeOfDayMode
import com.example.game.model.WeatherMode
import com.example.game.renderer.ForestGLRenderer
import com.example.game.review.PlayReviewHelper
import com.example.game.sensor.GyroscopeController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MenuOverlay {
    NONE,
    THEMES,
    SHOWROOM,
    SETTINGS,
    HISTORY_STATS
}

data class GameUiState(
    val isProfileLoaded: Boolean = false,
    val phase: GamePhase = GamePhase.LOADING,
    val loadingProgress: Float = 0f,
    val activeOverlay: MenuOverlay = MenuOverlay.NONE,
    val shopInitialTab: Int = 0,
    val showroomCosmetic: CharacterCosmetic = CharacterCosmetic.FOREST_EXPLORER,
    val showroomYawDeg: Float = 180f,
    val liveScore: Int = 0,
    val liveCoins: Int = 0,
    val liveDistanceMeters: Int = 0,
    val liveSurvivalMs: Long = 0L,
    val currentStage: DifficultyStage = DifficultyStage.STAGE_1_ENTRANCE,
    val speedBannerText: String? = null,
    val lastRunSummary: RunEndSummary? = null,
    val isGyroAvailable: Boolean = false,
    val liveGyroTilt: Float = 0f,
    val isGyroTestingOpen: Boolean = false,
    val calibrationBannerMessage: String? = null,
    val shopMessage: String? = null,
    val previewingMusicMode: AudioMode? = null
)

class LastForestViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LastForestDatabase.getInstance(application)
    private val repository = GameRepository(database.lastForestDao())

    val gameEngine = GameEngine()
    val audioEngine = ProceduralAudioEngine()
    val musicPlayer = BackgroundMusicPlayer(application)
    val gyroController = GyroscopeController(application)
    val glRenderer = ForestGLRenderer(gameEngine, application)

    val profileState: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfileEntity())

    val historyState: StateFlow<List<RunHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _uiState = MutableStateFlow(
        GameUiState(isGyroAvailable = gyroController.isSensorAvailable)
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var activeRunTheme: GameTheme = GameTheme.DARK_SPOOKY
    private var activeRunControlMode: ControlMode = ControlMode.BUTTONS

    init {
        gameEngine.seedAmbientBackground()
        audioEngine.externalMusicActive = true
        audioEngine.start()

        glRenderer.onFrameTick = {
            gameEngine.gyroTilt = gyroController.normalizedInput
            val state = _uiState.value
            val needsTiltPreview = state.activeOverlay == MenuOverlay.SETTINGS ||
                state.phase == GamePhase.ONBOARDING ||
                state.isGyroTestingOpen ||
                (state.phase == GamePhase.PLAYING && activeRunControlMode == ControlMode.GYROSCOPE)
            if (needsTiltPreview) {
                _uiState.value = _uiState.value.copy(liveGyroTilt = gyroController.normalizedInput)
            }
            if (state.phase == GamePhase.PLAYING) {
                val elapsed = gameEngine.elapsedSeconds
                val sc = gameEngine.score
                val ms = (elapsed * 1000f).toLong()
                val stage = DifficultyProgression.stageFor(elapsed, sc)
                val dist = gameEngine.distanceMeters
                val coins = gameEngine.coinsCollected
                audioEngine.intensityLevel = DifficultyProgression.difficultyNormalized(elapsed, sc)
                if (ms - _uiState.value.liveSurvivalMs >= 140L ||
                    stage != _uiState.value.currentStage ||
                    dist != _uiState.value.liveDistanceMeters ||
                    coins != _uiState.value.liveCoins
                ) {
                    _uiState.value = _uiState.value.copy(
                        liveSurvivalMs = ms,
                        currentStage = stage,
                        liveDistanceMeters = dist,
                        liveCoins = coins
                    )
                }
            }
        }

        gameEngine.setListener(object : GameEngineListener {
            override fun onTreePassed(newScore: Int) {
                val stage = DifficultyProgression.stageFor(gameEngine.elapsedSeconds, newScore)
                _uiState.value = _uiState.value.copy(
                    liveScore = newScore,
                    currentStage = stage,
                    liveDistanceMeters = gameEngine.distanceMeters
                )
            }

            override fun onCoinCollected(newCoinCount: Int) {
                audioEngine.playCoin()
                _uiState.value = _uiState.value.copy(liveCoins = newCoinCount)
            }

            override fun onSpeedTierChanged(newStage: DifficultyStage) {
                if (newStage.stageNumber <= 1) return
                audioEngine.playSpeedUp()
                val banner = "${newStage.speedLabel} • ${newStage.subtitle}"
                _uiState.value = _uiState.value.copy(
                    currentStage = newStage,
                    speedBannerText = banner
                )
                viewModelScope.launch {
                    delay(2000L)
                    if (_uiState.value.speedBannerText == banner) {
                        _uiState.value = _uiState.value.copy(speedBannerText = null)
                    }
                }
            }

            override fun onFootstep() {
                audioEngine.playFootstep()
            }

            override fun onPlayerCollided(finalScore: Int, survivalMs: Long) {
                audioEngine.playCollision()
                audioEngine.intensityLevel = 0.12f
                _uiState.value = _uiState.value.copy(
                    phase = GamePhase.DYING,
                    liveScore = finalScore,
                    liveSurvivalMs = survivalMs,
                    liveCoins = gameEngine.coinsCollected,
                    liveDistanceMeters = gameEngine.distanceMeters,
                    speedBannerText = null
                )
            }

            override fun onDeathAnimationFinished(finalScore: Int, survivalMs: Long) {
                glRenderer.isGameplayActive = false
                audioEngine.playGameOver()
                audioEngine.intensityLevel = 0.10f
                val runCoins = gameEngine.coinsCollected
                val runDistance = gameEngine.distanceMeters
                viewModelScope.launch {
                    val summary = repository.recordCompletedRun(
                        score = finalScore,
                        survivalDurationMs = survivalMs,
                        themeUsed = activeRunTheme,
                        controlModeUsed = activeRunControlMode,
                        coinsEarned = runCoins,
                        distanceMeters = runDistance
                    )
                    if (summary.newlyUnlockedAchievements.isNotEmpty()) {
                        audioEngine.playAchievement()
                    }
                    _uiState.value = _uiState.value.copy(
                        phase = GamePhase.GAME_OVER,
                        lastRunSummary = summary
                    )
                }
            }
        })

        viewModelScope.launch {
            val initial = repository.ensureProfileExists()
            syncProfileToSystems(initial)

            val startPhase = if (initial.hasCompletedOnboarding) GamePhase.HOME else GamePhase.ONBOARDING
            if (startPhase == GamePhase.ONBOARDING &&
                ControlMode.fromId(initial.controlModeId) == ControlMode.GYROSCOPE &&
                gyroController.isSensorAvailable
            ) {
                gyroController.startListening()
            }
            _uiState.value = _uiState.value.copy(
                isProfileLoaded = true,
                phase = startPhase,
                loadingProgress = 1f
            )

            repository.profileFlow.collectLatest { profile ->
                syncProfileToSystems(profile)
            }
        }
    }

    private fun syncProfileToSystems(profile: PlayerProfileEntity) {
        val theme = GameTheme.fromId(profile.selectedThemeId)
        val cosmetic = CharacterCosmetic.fromId(profile.selectedCosmeticId)
        val effect = RunnerEffect.fromId(profile.selectedEffectId)
        val quality = GraphicsQuality.fromId(profile.graphicsQualityId)
        val weather = WeatherMode.fromId(profile.weatherModeId)
        val timeOfDay = TimeOfDayMode.fromId(profile.timeOfDayModeId)
        val audioMode = AudioMode.fromId(profile.audioModeId)
        val requestedMode = ControlMode.fromId(profile.controlModeId)
        val effectiveMode = if (requestedMode == ControlMode.GYROSCOPE && !gyroController.isSensorAvailable) {
            ControlMode.BUTTONS
        } else {
            requestedMode
        }

        glRenderer.activeTheme = theme
        glRenderer.activeCosmetic = cosmetic
        glRenderer.activeEffect = effect
        glRenderer.graphicsQuality = quality
        glRenderer.weatherMode = weather
        glRenderer.timeOfDayMode = timeOfDay

        gameEngine.activeCosmetic = cosmetic
        gameEngine.controlMode = effectiveMode
        gameEngine.weatherMode = weather
        gameEngine.particleDensity = quality.particleScale

        gyroController.sensitivity = profile.gyroSensitivity
        gyroController.calibrationOffset = profile.gyroCalibrationOffset

        audioEngine.activeTheme = theme
        audioEngine.weatherMode = weather
        audioEngine.audioMode = audioMode
        audioEngine.musicEnabled = profile.musicEnabled
        audioEngine.sfxEnabled = profile.sfxEnabled
        audioEngine.musicVolume = profile.musicVolume
        audioEngine.sfxVolume = profile.sfxVolume
        musicPlayer.applySettings(
            style = audioMode,
            enabled = profile.musicEnabled,
            volume = profile.musicVolume
        )
    }

    fun submitOnboardingName(name: String, controlMode: ControlMode? = null) {
        audioEngine.playUiClick()
        viewModelScope.launch {
            repository.completeOnboarding(name, controlMode)
            _uiState.value = _uiState.value.copy(phase = GamePhase.HOME)
        }
    }

    fun startRun(overrideTheme: GameTheme? = null) {
        audioEngine.playUiClick()
        val profile = profileState.value
        activeRunTheme = overrideTheme ?: GameTheme.fromId(profile.selectedThemeId)
        // Lock character, effect, and theme at run start cleanly
        val selectedCosmetic = CharacterCosmetic.fromId(profile.selectedCosmeticId)
        glRenderer.activeTheme = activeRunTheme
        glRenderer.activeCosmetic = selectedCosmetic
        glRenderer.activeEffect = RunnerEffect.fromId(profile.selectedEffectId)

        val requestedMode = ControlMode.fromId(profile.controlModeId)
        activeRunControlMode = if (requestedMode == ControlMode.GYROSCOPE && !gyroController.isSensorAvailable) {
            ControlMode.BUTTONS
        } else {
            requestedMode
        }

        gameEngine.activeCosmetic = selectedCosmetic
        gameEngine.controlMode = activeRunControlMode
        gameEngine.startNewRun()
        audioEngine.activeTheme = activeRunTheme
        audioEngine.setGameplayPaused(false)
        audioEngine.intensityLevel = 0.08f
        musicPlayer.setGameplayPaused(false)
        glRenderer.isShowroomMode = false
        glRenderer.previewCosmetic = null
        glRenderer.isSimulationPaused = false
        glRenderer.isGameplayActive = true
        if (activeRunControlMode == ControlMode.GYROSCOPE) {
            gyroController.startListening()
        }
        _uiState.value = _uiState.value.copy(
            phase = GamePhase.PLAYING,
            activeOverlay = MenuOverlay.NONE,
            isGyroTestingOpen = false,
            liveScore = 0,
            liveCoins = 0,
            liveDistanceMeters = 0,
            liveSurvivalMs = 0L,
            currentStage = DifficultyStage.STAGE_1_ENTRANCE,
            speedBannerText = null,
            lastRunSummary = null
        )
    }

    fun pauseGame() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        audioEngine.playUiClick()
        glRenderer.isSimulationPaused = true
        glRenderer.isGameplayActive = false
        audioEngine.setGameplayPaused(true)
        musicPlayer.setGameplayPaused(true)
        gameEngine.leftPressed = false
        gameEngine.rightPressed = false
        _uiState.value = _uiState.value.copy(phase = GamePhase.PAUSED)
    }

    fun resumeGame() {
        if (_uiState.value.phase != GamePhase.PAUSED) return
        audioEngine.playUiClick()
        glRenderer.isSimulationPaused = false
        glRenderer.isGameplayActive = true
        audioEngine.setGameplayPaused(false)
        musicPlayer.setGameplayPaused(false)
        audioEngine.intensityLevel = DifficultyProgression.difficultyNormalized(gameEngine.elapsedSeconds, gameEngine.score)
        _uiState.value = _uiState.value.copy(
            phase = GamePhase.PLAYING,
            activeOverlay = MenuOverlay.NONE
        )
    }

    fun returnHome(activity: Activity? = null) {
        audioEngine.playUiClick()
        glRenderer.isShowroomMode = false
        glRenderer.previewCosmetic = null
        glRenderer.isSimulationPaused = false
        glRenderer.isGameplayActive = false
        audioEngine.activeTheme = GameTheme.fromId(profileState.value.selectedThemeId)
        audioEngine.setGameplayPaused(false)
        musicPlayer.onEnterMainMenu()
        gameEngine.leftPressed = false
        gameEngine.rightPressed = false
        gameEngine.seedAmbientBackground()
        audioEngine.intensityLevel = 0.10f
        _uiState.value = _uiState.value.copy(
            phase = GamePhase.HOME,
            activeOverlay = MenuOverlay.NONE,
            lastRunSummary = null,
            previewingMusicMode = null
        )
        maybeTriggerInAppReview(activity)
    }

    fun maybeTriggerInAppReview(activity: Activity?) {
        val profile = profileState.value
        val phase = _uiState.value.phase
        if (phase == GamePhase.HOME || phase == GamePhase.GAME_OVER) {
            PlayReviewHelper.maybeRequestInAppReview(
                activity = activity,
                totalTimePlayedMs = profile.totalTimePlayedMs,
                alreadyRequested = profile.reviewRequested,
                onReviewFlowAttempted = {
                    viewModelScope.launch { repository.markReviewRequested() }
                }
            )
        }
    }

    fun openShowroom(initialCosmetic: CharacterCosmetic? = null) {
        audioEngine.playUiClick()
        val chosen = initialCosmetic ?: CharacterCosmetic.fromId(profileState.value.selectedCosmeticId)
        glRenderer.isSimulationPaused = false
        glRenderer.isGameplayActive = false
        glRenderer.previewCosmetic = chosen
        glRenderer.showroomYawDeg = 180f
        glRenderer.isShowroomMode = true
        _uiState.value = _uiState.value.copy(
            activeOverlay = MenuOverlay.SHOWROOM,
            showroomCosmetic = chosen,
            showroomYawDeg = 180f,
            shopMessage = null
        )
    }

    fun previewShowroomCharacter(cosmetic: CharacterCosmetic) {
        audioEngine.playUiClick()
        glRenderer.previewCosmetic = cosmetic
        _uiState.value = _uiState.value.copy(
            showroomCosmetic = cosmetic,
            shopMessage = null
        )
    }

    fun rotateShowroom(deltaDeg: Float) {
        val next = ((_uiState.value.showroomYawDeg + deltaDeg) % 360f + 360f) % 360f
        glRenderer.showroomYawDeg = next
        _uiState.value = _uiState.value.copy(showroomYawDeg = next)
    }

    fun resetShowroomRotation() {
        glRenderer.showroomYawDeg = 180f
        _uiState.value = _uiState.value.copy(showroomYawDeg = 180f)
    }

    fun openOverlay(overlay: MenuOverlay, shopTab: Int = 0) {
        if (overlay == MenuOverlay.SHOWROOM) {
            openShowroom()
            return
        }
        audioEngine.playUiClick()
        if (_uiState.value.activeOverlay == MenuOverlay.SHOWROOM) {
            glRenderer.isShowroomMode = false
            glRenderer.previewCosmetic = null
        }
        if (overlay == MenuOverlay.SETTINGS && gyroController.isSensorAvailable) {
            gyroController.startListening()
        }
        _uiState.value = _uiState.value.copy(
            activeOverlay = overlay,
            shopInitialTab = shopTab,
            calibrationBannerMessage = null,
            shopMessage = null
        )
    }

    fun closeOverlay() {
        audioEngine.playUiClick()
        if (_uiState.value.activeOverlay == MenuOverlay.SHOWROOM) {
            glRenderer.isShowroomMode = false
            glRenderer.previewCosmetic = null
        }
        if (_uiState.value.activeOverlay == MenuOverlay.SETTINGS) {
            musicPlayer.stopPreview()
        }
        if (_uiState.value.phase != GamePhase.PLAYING &&
            !_uiState.value.isGyroTestingOpen &&
            ControlMode.fromId(profileState.value.controlModeId) != ControlMode.GYROSCOPE
        ) {
            gyroController.stopListening()
        }
        _uiState.value = _uiState.value.copy(
            activeOverlay = MenuOverlay.NONE,
            calibrationBannerMessage = null,
            shopMessage = null,
            previewingMusicMode = null
        )
    }

    fun setGyroTestingOpen(open: Boolean) {
        if (open && gyroController.isSensorAvailable) {
            gyroController.startListening()
        } else if (!open && _uiState.value.phase != GamePhase.PLAYING && _uiState.value.activeOverlay != MenuOverlay.SETTINGS) {
            gyroController.stopListening()
        }
        _uiState.value = _uiState.value.copy(
            isGyroTestingOpen = open,
            calibrationBannerMessage = null
        )
    }

    fun setLeftPressed(pressed: Boolean) {
        gameEngine.leftPressed = pressed
    }

    fun setRightPressed(pressed: Boolean) {
        gameEngine.rightPressed = pressed
    }

    fun stepLaneLeft() {
        gameEngine.stepLaneLeft()
    }

    fun stepLaneRight() {
        gameEngine.stepLaneRight()
    }

    fun triggerJump() {
        if (gameEngine.triggerJump()) {
            audioEngine.playJump()
        }
    }

    fun triggerSlide() {
        if (gameEngine.triggerSlide()) {
            audioEngine.playSlide()
        }
    }

    fun setWeatherMode(mode: WeatherMode) {
        audioEngine.playUiClick()
        glRenderer.weatherMode = mode
        gameEngine.weatherMode = mode
        audioEngine.weatherMode = mode
        viewModelScope.launch { repository.updateWeatherMode(mode) }
    }

    fun cycleWeatherMode() {
        val current = WeatherMode.fromId(profileState.value.weatherModeId)
        val entries = WeatherMode.entries
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        setWeatherMode(next)
    }

    fun setTimeOfDayMode(mode: TimeOfDayMode) {
        audioEngine.playUiClick()
        glRenderer.timeOfDayMode = mode
        viewModelScope.launch { repository.updateTimeOfDayMode(mode) }
    }

    fun cycleTimeOfDayMode() {
        val current = TimeOfDayMode.fromId(profileState.value.timeOfDayModeId)
        val entries = TimeOfDayMode.entries
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        setTimeOfDayMode(next)
    }

    fun setAudioMode(mode: AudioMode) {
        audioEngine.playUiClick()
        audioEngine.audioMode = mode
        musicPlayer.selectStyle(mode)
        _uiState.value = _uiState.value.copy(previewingMusicMode = null)
        viewModelScope.launch { repository.updateAudioMode(mode) }
    }

    fun togglePreviewAudioMode(mode: AudioMode) {
        val activePreview = musicPlayer.togglePreview(mode)
        _uiState.value = _uiState.value.copy(previewingMusicMode = activePreview)
    }

    fun toggleAudioMode() {
        val current = AudioMode.fromId(profileState.value.audioModeId)
        val entries = AudioMode.entries
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        setAudioMode(next)
    }

    fun toggleQuickSound() {
        val profile = profileState.value
        val next = !(profile.musicEnabled || profile.sfxEnabled)
        audioEngine.musicEnabled = next
        audioEngine.sfxEnabled = next
        musicPlayer.setMusicEnabled(next)
        viewModelScope.launch {
            repository.updateAudioSettings(musicEnabled = next, sfxEnabled = next)
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        audioEngine.musicEnabled = enabled
        musicPlayer.setMusicEnabled(enabled)
        viewModelScope.launch { repository.updateAudioSettings(musicEnabled = enabled) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        audioEngine.sfxEnabled = enabled
        viewModelScope.launch { repository.updateAudioSettings(sfxEnabled = enabled) }
    }

    fun setMusicVolume(volume: Float) {
        audioEngine.musicVolume = volume
        musicPlayer.setMusicVolume(volume)
        viewModelScope.launch { repository.updateAudioSettings(musicVolume = volume) }
    }

    fun setSfxVolume(volume: Float) {
        audioEngine.sfxVolume = volume
        viewModelScope.launch { repository.updateAudioSettings(sfxVolume = volume) }
    }

    fun setControlMode(mode: ControlMode) {
        audioEngine.playUiClick()
        if (mode == ControlMode.GYROSCOPE && gyroController.isSensorAvailable) {
            gyroController.startListening()
        } else if (mode == ControlMode.BUTTONS && _uiState.value.phase != GamePhase.PLAYING && _uiState.value.activeOverlay != MenuOverlay.SETTINGS) {
            gyroController.stopListening()
        }
        viewModelScope.launch { repository.updateControlMode(mode) }
    }

    fun setGyroSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            repository.updateGyroSettings(
                sensitivity = sensitivity,
                calibrationOffset = profileState.value.gyroCalibrationOffset
            )
        }
    }

    fun recalibrateGyroscope() {
        audioEngine.playUiClick()
        val offset = gyroController.calibrateToCurrentPose()
        viewModelScope.launch {
            repository.updateGyroSettings(
                sensitivity = profileState.value.gyroSensitivity,
                calibrationOffset = offset
            )
            _uiState.value = _uiState.value.copy(
                calibrationBannerMessage = "Neutral tilt calibrated!"
            )
        }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        audioEngine.playUiClick()
        viewModelScope.launch { repository.updateGraphicsQuality(quality) }
    }

    fun selectOrBuyTheme(theme: GameTheme) {
        viewModelScope.launch {
            val result = repository.purchaseOrSelectTheme(theme)
            handleShopResult(theme.displayName, result, isWorld = true)
            if (result !is ShopPurchaseResult.InsufficientCoins) {
                glRenderer.activeTheme = theme
                audioEngine.activeTheme = theme
            }
        }
    }

    fun playWorld(theme: GameTheme) {
        val profile = profileState.value
        val unlockedSet = profile.unlockedThemesCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet() + setOf(GameTheme.DARK_SPOOKY.id, profile.selectedThemeId)
        if (theme.unlockPointsCost > 0 && !unlockedSet.contains(theme.id)) {
            audioEngine.playUiClick()
            _uiState.value = _uiState.value.copy(shopMessage = "Unlock ${theme.displayName} before playing.")
            return
        }
        viewModelScope.launch {
            if (profile.selectedThemeId != theme.id) {
                repository.purchaseOrSelectTheme(theme)
            }
            startRun(overrideTheme = theme)
        }
    }

    fun selectOrBuyCosmetic(cosmetic: CharacterCosmetic) {
        viewModelScope.launch {
            val result = repository.purchaseOrSelectCosmetic(cosmetic)
            handleShopResult(cosmetic.rankTitle, result, isWorld = false)
        }
    }

    fun selectOrBuyEffect(effect: RunnerEffect) {
        viewModelScope.launch {
            val result = repository.purchaseOrSelectEffect(effect)
            handleShopResult(effect.displayName, result, isWorld = false)
        }
    }

    private fun handleShopResult(itemName: String, result: ShopPurchaseResult, isWorld: Boolean = false) {
        when (result) {
            is ShopPurchaseResult.EquippedExisting -> {
                audioEngine.playUiClick()
                val verb = if (isWorld) "Selected" else "Equipped"
                _uiState.value = _uiState.value.copy(shopMessage = "$verb $itemName")
            }
            is ShopPurchaseResult.PurchasedAndEquipped -> {
                audioEngine.playAchievement()
                val verb = if (isWorld) "Unlocked & selected" else "Unlocked & equipped"
                _uiState.value = _uiState.value.copy(
                    shopMessage = "$verb $itemName for ${result.cost} Coins! (${result.remainingCoins} left)"
                )
            }
            is ShopPurchaseResult.InsufficientCoins -> {
                audioEngine.playUiClick()
                _uiState.value = _uiState.value.copy(
                    shopMessage = "Need ${result.neededMore} more Coins to unlock $itemName."
                )
            }
        }
    }

    fun updatePlayerName(newName: String) {
        audioEngine.playUiClick()
        viewModelScope.launch { repository.updatePlayerName(newName) }
    }

    fun resetProgress() {
        audioEngine.playUiClick()
        viewModelScope.launch { repository.resetAllProgress() }
    }

    fun onActivityPaused() {
        audioEngine.setLifecyclePaused(true)
        musicPlayer.setLifecyclePaused(true)
        gyroController.stopListening()
        if (_uiState.value.phase == GamePhase.PLAYING) {
            pauseGame()
        }
    }

    fun onActivityResumed() {
        audioEngine.setLifecyclePaused(false)
        musicPlayer.setLifecyclePaused(false)
        val profile = profileState.value
        val mode = ControlMode.fromId(profile.controlModeId)
        val state = _uiState.value
        if (state.phase != GamePhase.PAUSED) {
            audioEngine.setGameplayPaused(false)
            musicPlayer.setGameplayPaused(false)
        }
        if ((state.phase == GamePhase.PLAYING || state.activeOverlay == MenuOverlay.SETTINGS || state.isGyroTestingOpen) &&
            mode == ControlMode.GYROSCOPE && gyroController.isSensorAvailable
        ) {
            gyroController.startListening()
        }
    }

    override fun onCleared() {
        super.onCleared()
        gyroController.stopListening()
        musicPlayer.release()
        audioEngine.stop()
    }
}
