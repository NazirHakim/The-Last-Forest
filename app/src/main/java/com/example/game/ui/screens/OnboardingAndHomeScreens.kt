package com.example.game.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.PlayerProfileEntity
import com.example.game.model.AudioMode
import com.example.game.model.CharacterCosmetic
import com.example.game.model.ControlMode
import com.example.game.model.GameTheme
import com.example.game.model.RunnerEffect
import com.example.game.model.TimeOfDayMode
import com.example.game.model.WeatherMode
import com.example.game.ui.components.ControlIllustration
import com.example.game.ui.components.LastForestEmblem
import com.example.game.ui.components.MetallicGoldCoinIcon
import com.example.game.ui.components.WandererLevelPreview
import com.example.ui.theme.ForestNight
import com.example.ui.theme.ForestVoid

internal fun weatherIcon(mode: WeatherMode): ImageVector = when (mode) {
    WeatherMode.SUNNY -> Icons.Filled.WbSunny
    WeatherMode.RAIN -> Icons.Filled.Grain
    WeatherMode.SNOW -> Icons.Filled.AcUnit
    WeatherMode.WIND -> Icons.Filled.Air
}

internal fun timeOfDayIcon(mode: TimeOfDayMode): ImageVector = when (mode) {
    TimeOfDayMode.AUTO -> Icons.Filled.BrightnessAuto
    TimeOfDayMode.DAY -> Icons.Filled.WbSunny
    TimeOfDayMode.NIGHT -> Icons.Filled.DarkMode
}

internal fun audioModeIcon(mode: AudioMode): ImageVector = when (mode) {
    AudioMode.ADVENTURE_ENERGY -> Icons.Filled.MusicNote
    AudioMode.CHILL -> Icons.Filled.Headphones
    AudioMode.RELAXING_PIANO -> Icons.Filled.Piano
    AudioMode.JAZZ -> Icons.Filled.GraphicEq
    AudioMode.GYM_MOTIVATION -> Icons.Filled.FitnessCenter
}

internal fun audioModeShortLabel(mode: AudioMode): String = when (mode) {
    AudioMode.ADVENTURE_ENERGY -> "Adventure"
    AudioMode.CHILL -> "Chill"
    AudioMode.RELAXING_PIANO -> "Piano"
    AudioMode.JAZZ -> "Jazz"
    AudioMode.GYM_MOTIVATION -> "Gym"
}

@Composable
fun LoadingScreen(
    isLoading: Boolean = true,
    theme: GameTheme
) {
    val accent = theme.composeAccent()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("startup_loading_screen")
    ) {
        // Static high-quality forest background artwork
        Image(
            painter = painterResource(R.drawable.img_realistic_forest_hero_1797607963186),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle dark-emerald scrim for clean title legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ForestVoid.copy(alpha = 0.62f),
                            Color(0xFF0A1E15).copy(alpha = 0.50f),
                            ForestVoid.copy(alpha = 0.82f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(ForestNight.copy(alpha = 0.80f), CircleShape)
                        .border(1.5.dp, accent.copy(alpha = 0.60f), CircleShape)
                        .padding(18.dp)
                ) {
                    LastForestEmblem(size = 56.dp, accentColor = accent)
                }

                Text(
                    text = stringResource(R.string.game_title_upper),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.game_subtitle),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )

                if (isLoading) {
                    Spacer(Modifier.height(6.dp))
                    CircularProgressIndicator(
                        color = accent,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("startup_loading_indicator")
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    isGyroAvailable: Boolean = false,
    liveGyroTilt: Float = 0f,
    calibrationBanner: String? = null,
    onRecalibrateGyro: () -> Unit = {},
    onControlPreviewSelected: (ControlMode) -> Unit = {},
    onStart: (String, ControlMode) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(ControlMode.BUTTONS) }
    val accent = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ForestVoid.copy(alpha = 0.72f),
                            ForestVoid.copy(alpha = 0.42f),
                            ForestVoid.copy(alpha = 0.74f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(
                modifier = Modifier.weight(0.95f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LastForestEmblem(size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.game_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.game_title_upper),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Weave between trunks, jump low logs, slide under vines & collect coins across 24 living worlds.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                modifier = Modifier
                    .weight(1.15f)
                    .widthIn(max = 470.dp),
                shape = RoundedCornerShape(22.dp),
                color = ForestNight.copy(alpha = 0.92f),
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            RoundedCornerShape(22.dp)
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_prompt),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 24) nameInput = it },
                        placeholder = { Text(stringResource(R.string.onboarding_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onStart(nameInput, selectedMode) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    Text(
                        text = "HOW WOULD YOU LIKE TO PLAY?",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ControlOptionCard(
                            title = "Touch Controls",
                            subtitle = "Hold Left / Right",
                            isGyro = false,
                            selected = selectedMode == ControlMode.BUTTONS,
                            enabled = true,
                            accent = accent,
                            onClick = {
                                selectedMode = ControlMode.BUTTONS
                                onControlPreviewSelected(ControlMode.BUTTONS)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_control_buttons")
                        )
                        ControlOptionCard(
                            title = "Gyroscope Controls",
                            subtitle = if (isGyroAvailable) "Tilt device left/right" else "Sensor unavailable",
                            isGyro = true,
                            selected = selectedMode == ControlMode.GYROSCOPE,
                            enabled = isGyroAvailable,
                            accent = accent,
                            onClick = {
                                selectedMode = ControlMode.GYROSCOPE
                                onControlPreviewSelected(ControlMode.GYROSCOPE)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_control_gyroscope")
                        )
                    }

                    if (selectedMode == ControlMode.GYROSCOPE && isGyroAvailable) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0E2118),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Hold device comfortably in landscape, then tap Calibrate and tilt to test steering:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = onRecalibrateGyro,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Calibrate")
                                    }
                                    GyroLiveBar(tilt = liveGyroTilt, accent = accent)
                                }
                                if (calibrationBanner != null) {
                                    Text(calibrationBanner, style = MaterialTheme.typography.labelSmall, color = accent)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onStart(nameInput, selectedMode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("onboarding_start_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_start),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

private enum class HomeShowcaseScene(
    val id: String,
    val label: String,
    val drawableRes: Int,
    val alignment: Alignment
) {
    TRAIL(
        id = "trail",
        label = "Trail",
        drawableRes = R.drawable.img_home_hero_left_runner,
        alignment = BiasAlignment(-0.55f, 0.0f)
    ),
    CLEARING(
        id = "clearing",
        label = "Clearing",
        drawableRes = R.drawable.img_home_forest_clearing,
        alignment = Alignment.Center
    ),
    RIDGE(
        id = "ridge",
        label = "Ridge",
        drawableRes = R.drawable.img_home_forest_ridge,
        alignment = Alignment.Center
    )
}

@Composable
fun HomeScreen(
    profile: PlayerProfileEntity,
    isGyroAvailable: Boolean = false,
    liveGyroTilt: Float = 0f,
    isGyroTestingOpen: Boolean = false,
    calibrationBanner: String? = null,
    onSelectControlMode: (ControlMode) -> Unit = {},
    onToggleGyroTest: (Boolean) -> Unit = {},
    onRecalibrateGyro: () -> Unit = {},
    onGyroSensitivityChange: (Float) -> Unit = {},
    onCycleWeather: () -> Unit = {},
    onCycleTimeOfDay: () -> Unit = {},
    onToggleAudioMode: () -> Unit = {},
    onPlayClick: () -> Unit,
    onCharactersClick: () -> Unit = {},
    onThemesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val activeTheme = GameTheme.fromId(profile.selectedThemeId)
    val activeCosmetic = CharacterCosmetic.fromId(profile.selectedCosmeticId)
    val activeEffect = RunnerEffect.fromId(profile.selectedEffectId)
    val activeWeather = WeatherMode.fromId(profile.weatherModeId)
    val activeTimeOfDay = TimeOfDayMode.fromId(profile.timeOfDayModeId)
    val activeAudioMode = AudioMode.fromId(profile.audioModeId)
    val selectedControl = if (ControlMode.fromId(profile.controlModeId) == ControlMode.GYROSCOPE && isGyroAvailable) {
        ControlMode.GYROSCOPE
    } else {
        ControlMode.BUTTONS
    }
    val accent = activeTheme.composeAccent()
    val coinGold = Color(0xFFF2C94C)
    var selectedScene by remember { mutableStateOf(HomeShowcaseScene.TRAIL) }
    val titleShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.78f),
            offset = Offset(0f, 3f),
            blurRadius = 10f
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Crossfading cinematic forest backdrop; default TRAIL frames the runner cleanly on the LEFT
        Crossfade(
            targetState = selectedScene,
            animationSpec = tween(durationMillis = 420),
            label = "home_scene_backdrop",
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_scene_backdrop")
        ) { scene ->
            Image(
                painter = painterResource(id = scene.drawableRes),
                contentDescription = "${scene.label} forest artwork",
                contentScale = ContentScale.Crop,
                alignment = scene.alignment,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Subtle gradient scrim preserves full runner visibility on the left while keeping right card & UI crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ForestVoid.copy(alpha = 0.36f),
                        0.28f to ForestVoid.copy(alpha = 0.14f),
                        0.50f to ForestVoid.copy(alpha = 0.30f),
                        0.72f to ForestVoid.copy(alpha = 0.64f),
                        1.0f to ForestVoid.copy(alpha = 0.80f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ForestVoid.copy(alpha = 0.44f),
                        0.22f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1.0f to ForestVoid.copy(alpha = 0.62f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Runner badge, Coins, Weather, Lighting, Audio mode, Settings
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val showChipLabels = maxWidth >= 680.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (showChipLabels) 8.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showChipLabels) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ForestNight.copy(alpha = 0.80f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LastForestEmblem(size = 20.dp, accentColor = accent)
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = profile.playerName.ifBlank { "Runner" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestNight.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, coinGold.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("home_coins_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (showChipLabels) 12.dp else 9.dp,
                                    vertical = 6.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetallicGoldCoinIcon(size = 18.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${profile.totalCoins} Coins",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = coinGold,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (showChipLabels) 8.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestNight.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onCycleWeather)
                                .testTag("home_weather_chip")
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .widthIn(min = 48.dp)
                                    .padding(horizontal = if (showChipLabels) 12.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    weatherIcon(activeWeather),
                                    contentDescription = "Weather ${activeWeather.displayName}",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (showChipLabels) {
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = activeWeather.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestNight.copy(alpha = 0.80f),
                            border = BorderStroke(
                                1.dp,
                                if (activeTimeOfDay == TimeOfDayMode.NIGHT) Color(0xFF9FB8FF).copy(alpha = 0.45f)
                                else if (activeTimeOfDay == TimeOfDayMode.DAY) Color(0xFFFFD54F).copy(alpha = 0.42f)
                                else Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onCycleTimeOfDay)
                                .testTag("home_lighting_chip")
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .widthIn(min = 48.dp)
                                    .padding(horizontal = if (showChipLabels) 11.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    timeOfDayIcon(activeTimeOfDay),
                                    contentDescription = "Lighting ${activeTimeOfDay.displayName}",
                                    tint = when (activeTimeOfDay) {
                                        TimeOfDayMode.DAY -> Color(0xFFFFD54F)
                                        TimeOfDayMode.NIGHT -> Color(0xFF9FB8FF)
                                        TimeOfDayMode.AUTO -> accent
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                if (showChipLabels) {
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = activeTimeOfDay.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestNight.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onToggleAudioMode)
                                .testTag("home_audio_mode_chip")
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .widthIn(min = 48.dp)
                                    .padding(horizontal = if (showChipLabels) 12.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    audioModeIcon(activeAudioMode),
                                    contentDescription = "Audio mode ${activeAudioMode.displayName}",
                                    tint = Color(activeAudioMode.accentHex),
                                    modifier = Modifier.size(18.dp)
                                )
                                if (showChipLabels) {
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = audioModeShortLabel(activeAudioMode),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier
                                .background(ForestNight.copy(alpha = 0.80f), RoundedCornerShape(14.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Center landscape layout: Hero + Play CTA on left, Stats & Menu Card on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight()
                        .padding(top = 4.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Upper-left title block keeps the middle-left open so the runner silhouette is clearly visible
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.game_title_upper),
                            style = MaterialTheme.typography.displayMedium.copy(shadow = titleShadow),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.game_subtitle),
                            style = MaterialTheme.typography.labelLarge.copy(shadow = titleShadow),
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_subtitle")
                        )
                        Text(
                            text = "${activeTheme.displayName}  •  ${activeCosmetic.rankTitle}",
                            style = MaterialTheme.typography.bodyMedium.copy(shadow = titleShadow),
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Lower-left controls & PLAY CTA anchored cleanly without obscuring the runner
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ControlOptionCard(
                                title = "Touch Controls",
                                subtitle = "Tap / Swipe • Jump & Slide",
                                isGyro = false,
                                selected = selectedControl == ControlMode.BUTTONS,
                                enabled = true,
                                accent = accent,
                                onClick = { onSelectControlMode(ControlMode.BUTTONS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_control_buttons")
                            )
                            ControlOptionCard(
                                title = "Gyroscope",
                                subtitle = if (isGyroAvailable) "Tilt to steer • Tap Jump/Slide" else "Unavailable",
                                isGyro = true,
                                selected = selectedControl == ControlMode.GYROSCOPE,
                                enabled = isGyroAvailable,
                                accent = accent,
                                onClick = {
                                    onSelectControlMode(ControlMode.GYROSCOPE)
                                    onToggleGyroTest(true)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_control_gyroscope")
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onPlayClick,
                                modifier = Modifier
                                    .height(52.dp)
                                    .widthIn(min = 210.dp)
                                    .testTag("play_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = ForestVoid
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_play),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (selectedControl == ControlMode.GYROSCOPE && isGyroAvailable) {
                                OutlinedButton(
                                    onClick = { onToggleGyroTest(true) },
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("home_gyro_calibrate_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Calibrate")
                                }
                            }
                        }
                    }
                }

                // Right card: Quick stats + Characters / Worlds / Records / Settings + Forest Scenes gallery
                Surface(
                    modifier = Modifier
                        .weight(0.92f)
                        .widthIn(max = 396.dp)
                        .testTag("home_right_stats_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = ForestNight.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.24f))
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeStatPill(
                                label = "BEST",
                                value = profile.personalBest.toString(),
                                icon = {
                                    Icon(
                                        Icons.Outlined.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            HomeStatPill(
                                label = "RUNS",
                                value = profile.totalGamesPlayed.toString(),
                                icon = {
                                    Icon(
                                        Icons.Filled.DirectionsRun,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCharactersClick,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("characters_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                WandererLevelPreview(
                                    cosmetic = activeCosmetic,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.action_characters),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onThemesClick,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("themes_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_themes),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onHistoryClick,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_history),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onSettingsClick,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_settings_panel_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_settings),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Compact atmospheric showcase strip — sits cleanly inside menu card without overlapping buttons/scores/text
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HomeShowcaseScene.entries.forEach { scene ->
                                val isActive = scene == selectedScene
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (isActive) 1.8.dp else 1.dp,
                                            color = if (isActive) accent else Color.White.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedScene = scene }
                                        .testTag("home_scene_${scene.id}")
                                ) {
                                    Image(
                                        painter = painterResource(id = scene.drawableRes),
                                        contentDescription = "${scene.label} scene",
                                        contentScale = ContentScale.Crop,
                                        alignment = scene.alignment,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0.3f to Color.Transparent,
                                                    1.0f to ForestVoid.copy(alpha = 0.80f)
                                                )
                                            )
                                    )
                                    Text(
                                        text = scene.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) accent else Color.White.copy(alpha = 0.90f),
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(horizontal = 4.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Gyroscope Guide, Calibration & Live Test Modal on Start Screen
        if (isGyroTestingOpen) {
            AlertDialog(
                onDismissRequest = { onToggleGyroTest(false) },
                title = { Text("Gyroscope Controls Setup") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "1. Hold your phone naturally in landscape with both hands.\n2. Tap Calibrate Neutral Angle to lock your resting position.\n3. Tilt left or right to test the steering bar below before running:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onRecalibrateGyro,
                                modifier = Modifier.height(48.dp).testTag("gyro_modal_calibrate")
                            ) {
                                Icon(Icons.Filled.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Calibrate")
                            }
                            GyroLiveBar(tilt = liveGyroTilt, accent = accent)
                        }
                        if (calibrationBanner != null) {
                            Text(calibrationBanner, style = MaterialTheme.typography.labelMedium, color = accent)
                        }
                        Text(
                            text = "Sensitivity: ${String.format("%.2fx", profile.gyroSensitivity)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = profile.gyroSensitivity,
                            onValueChange = onGyroSensitivityChange,
                            valueRange = 0.5f..2.5f
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onToggleGyroTest(false) },
                        modifier = Modifier.testTag("gyro_modal_done")
                    ) {
                        Text("Ready")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        onSelectControlMode(ControlMode.BUTTONS)
                        onToggleGyroTest(false)
                    }) {
                        Text("Switch to Touch")
                    }
                }
            )
        }
    }
}

@Composable
private fun ControlOptionCard(
    title: String,
    subtitle: String,
    isGyro: Boolean,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else ForestNight.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlIllustration(
                isGyro = isGyro,
                accent = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (selected) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "Selected",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GyroLiveBar(tilt: Float, accent: Color) {
    Surface(
        modifier = Modifier.width(120.dp).height(16.dp),
        shape = RoundedCornerShape(50),
        color = ForestVoid,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .offset(x = (tilt.coerceIn(-1f, 1f) * 46f).dp)
                    .size(16.dp, 9.dp)
                    .background(accent, RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun HomeStatPill(
    label: String,
    value: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E2118)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
