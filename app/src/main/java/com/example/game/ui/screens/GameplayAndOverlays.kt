package com.example.game.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.game.data.PlayerProfileEntity
import com.example.game.model.AudioMode
import com.example.game.model.ControlMode
import com.example.game.model.DifficultyStage
import com.example.game.model.GamePhase
import com.example.game.model.GameTheme
import com.example.game.model.RunEndSummary
import com.example.game.model.WeatherMode
import com.example.game.renderer.ForestGLRenderer
import com.example.game.ui.components.MetallicGoldCoinIcon
import com.example.game.ui.components.formatDurationMs
import com.example.ui.theme.ForestNight
import com.example.ui.theme.ForestVoid
import kotlin.math.abs

@Composable
fun GameplayScreen(
    phase: GamePhase,
    liveScore: Int,
    liveCoins: Int = 0,
    liveDistanceMeters: Int = 0,
    currentStage: DifficultyStage = DifficultyStage.STAGE_1_ENTRANCE,
    speedBannerText: String? = null,
    profile: PlayerProfileEntity,
    isGyroAvailable: Boolean,
    liveGyroTilt: Float,
    lastRunSummary: RunEndSummary?,
    glRenderer: ForestGLRenderer,
    onLeftHoldChanged: (Boolean) -> Unit,
    onRightHoldChanged: (Boolean) -> Unit,
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    onJumpClick: () -> Unit = {},
    onSlideClick: () -> Unit = {},
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onCloseGameOver: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onHomeClick: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleAudioMode: () -> Unit = {},
    onCycleWeather: () -> Unit = {}
) {
    val activeTheme = GameTheme.fromId(profile.selectedThemeId)
    val activeWeather = WeatherMode.fromId(profile.weatherModeId)
    val activeAudioMode = AudioMode.fromId(profile.audioModeId)
    val accent = activeTheme.composeAccent()
    val coinGold = Color(0xFFF2C94C)
    val effectiveMode = if (ControlMode.fromId(profile.controlModeId) == ControlMode.GYROSCOPE && isGyroAvailable) {
        ControlMode.GYROSCOPE
    } else {
        ControlMode.BUTTONS
    }
    val isSoundOn = profile.musicEnabled || profile.sfxEnabled

    BackHandler(enabled = phase == GamePhase.PLAYING || phase == GamePhase.PAUSED || phase == GamePhase.GAME_OVER) {
        when (phase) {
            GamePhase.PLAYING -> onPauseClick()
            GamePhase.PAUSED -> onResumeClick()
            GamePhase.GAME_OVER -> onCloseGameOver()
            else -> Unit
        }
    }

    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    var gestureFired by remember { mutableStateOf(false) }
    var lastSwipeTimeMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (phase == GamePhase.PLAYING) {
                    Modifier.pointerInput(phase) {
                        detectDragGestures(
                            onDragStart = {
                                dragAccumX = 0f
                                dragAccumY = 0f
                                gestureFired = false
                            },
                            onDragEnd = {
                                dragAccumX = 0f
                                dragAccumY = 0f
                                gestureFired = false
                            },
                            onDragCancel = {
                                dragAccumX = 0f
                                dragAccumY = 0f
                                gestureFired = false
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (gestureFired) return@detectDragGestures
                                dragAccumX += dragAmount.x
                                dragAccumY += dragAmount.y
                                val threshold = 38f
                                if (abs(dragAccumX) > threshold || abs(dragAccumY) > threshold) {
                                    gestureFired = true
                                    val nowMs = SystemClock.uptimeMillis()
                                    if (nowMs - lastSwipeTimeMs < 110L) return@detectDragGestures
                                    lastSwipeTimeMs = nowMs
                                    if (abs(dragAccumX) >= abs(dragAccumY)) {
                                        if (dragAccumX < 0f) onSwipeLeft() else onSwipeRight()
                                    } else {
                                        if (dragAccumY < 0f) onJumpClick() else onSlideClick()
                                    }
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {

        val devDiag = glRenderer.diagnosticMessage
        if (BuildConfig.DEBUG && devDiag != null && (phase == GamePhase.PLAYING || phase == GamePhase.PAUSED)) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 8.dp)
                    .testTag("dev_render_diagnostic"),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC451212),
                border = BorderStroke(1.dp, Color(0xFFFF8A80))
            ) {
                Text(
                    text = devDiag,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Active Gameplay HUD
        if (phase == GamePhase.PLAYING || phase == GamePhase.DYING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Top-left: Stationary Score/Dist card + Coins + Speed pill (fixed icon containers & tabular numerals prevent shifting)
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ForestVoid.copy(alpha = 0.64f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .testTag("hud_score_icon_container"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EmojiEvents,
                                    contentDescription = "Score",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.widthIn(min = 38.dp)
                            ) {
                                Text(
                                    text = "SCORE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = liveScore.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .widthIn(min = 38.dp)
                                        .testTag("hud_score")
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(Color.White.copy(alpha = 0.16f))
                            )
                            Column(
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.widthIn(min = 42.dp)
                            ) {
                                Text(
                                    text = "DIST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "${liveDistanceMeters}m",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .widthIn(min = 42.dp)
                                        .testTag("hud_distance")
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ForestVoid.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, coinGold.copy(alpha = 0.48f))
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                MetallicGoldCoinIcon(size = 16.dp)
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = liveCoins.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = coinGold,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .widthIn(min = 20.dp)
                                    .testTag("hud_coins")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ForestVoid.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Speed,
                                    contentDescription = "Speed",
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = currentStage.speedLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("hud_speed_badge")
                            )
                        }
                    }
                }

                // Speed tier celebration toast
                AnimatedVisibility(
                    visible = speedBannerText != null,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 54.dp)
                ) {
                    if (speedBannerText != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestNight.copy(alpha = 0.90f),
                            border = BorderStroke(1.5.dp, accent)
                        ) {
                            Text(
                                text = speedBannerText,
                                style = MaterialTheme.typography.titleSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Top-right: Weather chip, Audio mode toggle, Mute & Pause buttons (48dp+ targets)
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ForestVoid.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCycleWeather)
                            .testTag("hud_weather_chip")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                weatherIcon(activeWeather),
                                contentDescription = "Weather ${activeWeather.displayName}",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = activeWeather.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ForestVoid.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleAudioMode)
                            .testTag("hud_audio_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (activeAudioMode == AudioMode.RELAX) Icons.Filled.Spa else Icons.Filled.MusicNote,
                                contentDescription = "Audio mode ${activeAudioMode.displayName}",
                                tint = if (activeAudioMode == AudioMode.RELAX) Color(0xFF9EEAF9) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = activeAudioMode.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeAudioMode == AudioMode.RELAX) Color(0xFF9EEAF9) else Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .background(ForestVoid.copy(alpha = 0.62f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .testTag("hud_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (isSoundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle audio",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onPauseClick,
                        modifier = Modifier
                            .background(ForestVoid.copy(alpha = 0.62f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .testTag("hud_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Pause game",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Bottom Controls
                if (phase == GamePhase.PLAYING) {
                    if (effectiveMode == ControlMode.BUTTONS) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 2.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HoldControlButton(
                                isLeft = true,
                                accent = accent,
                                onHoldChanged = onLeftHoldChanged,
                                modifier = Modifier.testTag("control_left_button")
                            )
                            HoldControlButton(
                                isLeft = false,
                                accent = accent,
                                onHoldChanged = onRightHoldChanged,
                                modifier = Modifier.testTag("control_right_button")
                            )
                        }
                    } else {
                        GyroTiltIndicator(
                            tilt = liveGyroTilt,
                            accent = accent,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, bottom = 14.dp)
                        )
                    }

                    // Ergonomic Jump & Slide buttons on bottom-right
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 2.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ActionCircleButton(
                            isJump = true,
                            accent = accent,
                            onClick = onJumpClick,
                            modifier = Modifier.testTag("control_jump_button")
                        )
                        ActionCircleButton(
                            isJump = false,
                            accent = accent,
                            onClick = onSlideClick,
                            modifier = Modifier.testTag("control_slide_button")
                        )
                    }
                }
            }
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = phase == GamePhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ForestVoid.copy(alpha = 0.72f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.88f),
                    shape = RoundedCornerShape(22.dp),
                    color = ForestNight.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hud_paused),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Score: $liveScore  •  Coins: $liveCoins  •  ${currentStage.speedLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = onResumeClick,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_resume_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ForestVoid)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_resume),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = onRestartClick,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_restart_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_restart),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSettingsClick,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_settings_button")
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_settings),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            OutlinedButton(
                                onClick = onHomeClick,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_home_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_home),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Game Over / High-Score Popup (centered, safe-area bounded, pinned Close & Play Again buttons)
        AnimatedVisibility(
            visible = phase == GamePhase.GAME_OVER && lastRunSummary != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (lastRunSummary != null) {
                GameOverOverlay(
                    summary = lastRunSummary,
                    onClose = onCloseGameOver,
                    onPlayAgain = onRestartClick,
                    onHistory = onHistoryClick,
                    onHome = onHomeClick
                )
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    isLeft: Boolean,
    accent: Color,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "hold_btn_scale"
    )

    DisposableEffect(Unit) {
        onDispose { onHoldChanged(false) }
    }

    Box(
        modifier = modifier
            .size(68.dp)
            .scale(scale)
            .background(
                color = if (pressed) accent.copy(alpha = 0.36f) else ForestVoid.copy(alpha = 0.56f),
                shape = CircleShape
            )
            .border(
                width = 2.dp,
                color = if (pressed) accent else Color.White.copy(alpha = 0.28f),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    try {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        onHoldChanged(true)
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) {
                                break
                            }
                        }
                    } finally {
                        pressed = false
                        onHoldChanged(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isLeft) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isLeft) "Move Left" else "Move Right",
            tint = Color.White,
            modifier = Modifier.size(36.dp)
        )
    }
}

@Composable
private fun ActionCircleButton(
    isJump: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "action_btn_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .size(60.dp)
            .scale(scale),
        shape = CircleShape,
        color = if (isPressed) accent.copy(alpha = 0.30f) else ForestVoid.copy(alpha = 0.60f),
        border = BorderStroke(1.8.dp, if (isPressed) accent else accent.copy(alpha = 0.62f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isJump) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (isJump) "Jump" else "Slide",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = if (isJump) "JUMP" else "SLIDE",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun GyroTiltIndicator(
    tilt: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(150.dp).height(14.dp),
        shape = RoundedCornerShape(50),
        color = ForestVoid.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .offset(x = (tilt.coerceIn(-1f, 1f) * 58f).dp)
                    .size(18.dp, 8.dp)
                    .background(accent, RoundedCornerShape(50))
            )
        }
    }
}

@Composable
fun GameOverOverlay(
    summary: RunEndSummary,
    onClose: () -> Unit,
    onPlayAgain: () -> Unit,
    onHistory: () -> Unit,
    onHome: () -> Unit
) {
    val theme = summary.themeUsed
    val accent = theme.composeAccent()
    val tintBg = theme.composeSurfaceTint().copy(alpha = 0.22f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid.copy(alpha = 0.82f))
            .background(tintBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.94f),
            shape = RoundedCornerShape(22.dp),
            color = ForestNight.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Pinned Top Header with clearly visible Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (summary.isNewRecord) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accent)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.EmojiEvents,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.game_over_new_record),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = if (summary.isNewRecord) "NEW HIGH SCORE!" else stringResource(R.string.game_over_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    OutlinedButton(
                        onClick = onClose,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 104.dp)
                            .testTag("gameover_close_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }

                // 2. Scrollable Middle Content (prevents overflow on short landscape screens)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth >= 460.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GameOverMetricBox(
                                    label = if (summary.isNewRecord) "NEW BEST" else "SCORE",
                                    value = summary.score.toString(),
                                    highlightColor = accent,
                                    modifier = Modifier.weight(1f).testTag("gameover_score")
                                )
                                GameOverMetricBox(
                                    label = "COINS",
                                    value = "+${summary.coinsEarned}",
                                    highlightColor = Color(0xFFFFD54F),
                                    modifier = Modifier.weight(1f).testTag("gameover_coins")
                                )
                                GameOverMetricBox(
                                    label = "DISTANCE",
                                    value = "${summary.distanceMeters}m",
                                    highlightColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f).testTag("gameover_distance")
                                )
                                GameOverMetricBox(
                                    label = "PREV BEST",
                                    value = summary.previousBest.toString(),
                                    highlightColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f).testTag("gameover_previous_best")
                                )
                                GameOverMetricBox(
                                    label = "TIME",
                                    value = formatDurationMs(summary.survivalMs),
                                    highlightColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GameOverMetricBox(
                                        label = if (summary.isNewRecord) "NEW BEST" else "SCORE",
                                        value = summary.score.toString(),
                                        highlightColor = accent,
                                        modifier = Modifier.weight(1f).testTag("gameover_score")
                                    )
                                    GameOverMetricBox(
                                        label = "COINS",
                                        value = "+${summary.coinsEarned}",
                                        highlightColor = Color(0xFFFFD54F),
                                        modifier = Modifier.weight(1f).testTag("gameover_coins")
                                    )
                                    GameOverMetricBox(
                                        label = "DIST",
                                        value = "${summary.distanceMeters}m",
                                        highlightColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f).testTag("gameover_distance")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GameOverMetricBox(
                                        label = "PREV BEST",
                                        value = summary.previousBest.toString(),
                                        highlightColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f).testTag("gameover_previous_best")
                                    )
                                    GameOverMetricBox(
                                        label = "TIME",
                                        value = formatDurationMs(summary.survivalMs),
                                        highlightColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Coins & Speed summary strip
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0E2118),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Coins Earned: +${summary.coinsEarned}  •  Total Coins: ${summary.totalCoins}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${summary.stageReached.speedLabel} • ${summary.stageReached.subtitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (summary.newlyUnlockedAchievements.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "ACHIEVEMENTS UNLOCKED",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                                summary.newlyUnlockedAchievements.forEach {
                                    Text(
                                        text = "• ${it.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Pinned Bottom Action Bar (always visible inside safe boundaries)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPlayAgain,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("gameover_play_again_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ForestVoid)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_play_again),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onHistory,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("gameover_history_button")
                    ) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("History", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onHome,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 48.dp)
                            .testTag("gameover_home_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_home),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameOverMetricBox(
    label: String,
    value: String,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E2118)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = highlightColor
            )
        }
    }
}
