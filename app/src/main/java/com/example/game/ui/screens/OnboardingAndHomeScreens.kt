package com.example.game.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

@Composable
fun LoadingScreen(
    progress: Float,
    theme: GameTheme
) {
    val accent = theme.composeAccent()
    val clamped = progress.coerceIn(0f, 1f)
    val inf = rememberInfiniteTransition(label = "loading_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_scale"
    )
    val mistAlpha by inf.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mist_alpha"
    )
    val kenBurnsScale by inf.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_ken_burns"
    )
    val motePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mote_phase"
    )
    val motes = remember {
        listOf(
            floatArrayOf(0.14f, 0.25f, 3.2f, 0.22f),
            floatArrayOf(0.28f, 0.72f, 2.4f, 0.16f),
            floatArrayOf(0.41f, 0.18f, 2.8f, 0.20f),
            floatArrayOf(0.57f, 0.65f, 3.5f, 0.18f),
            floatArrayOf(0.71f, 0.30f, 2.2f, 0.25f),
            floatArrayOf(0.84f, 0.58f, 3.0f, 0.21f),
            floatArrayOf(0.91f, 0.22f, 2.0f, 0.19f),
            floatArrayOf(0.22f, 0.48f, 2.6f, 0.17f),
            floatArrayOf(0.65f, 0.80f, 2.3f, 0.20f),
            floatArrayOf(0.78f, 0.42f, 2.9f, 0.15f)
        )
    }
    val tip = remember(clamped >= 0.5f) {
        if (clamped < 0.5f) "Swipe Left/Right to weave lanes • Swipe Up to jump low logs"
        else "Swipe Down to slide under hanging branches • Collect golden coins"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Photorealistic forest hero artwork with subtle Ken Burns motion
        Image(
            painter = painterResource(R.drawable.img_realistic_forest_hero_1797607963186),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(kenBurnsScale)
        )

        // Cinematic dark-emerald atmospheric gradient scrim for crisp typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ForestVoid.copy(alpha = 0.64f),
                            Color(0xFF0A1E15).copy(alpha = 0.48f),
                            ForestVoid.copy(alpha = 0.84f)
                        )
                    )
                )
        )

        // Subtle drifting forest light motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in motes.indices) {
                val m = motes[i]
                val driftY = (m[1] - motePhase * (0.28f + (i % 3) * 0.08f) + 1f) % 1f
                val driftX = m[0] + kotlin.math.sin((motePhase * 6.283f + i * 1.1f).toDouble()).toFloat() * 0.018f
                val pulseA = (0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin((motePhase * 6.283f + i * 0.9f).toDouble()).toFloat()))
                val cx = driftX * size.width
                val cy = driftY * size.height
                drawCircle(
                    color = accent.copy(alpha = m[3] * pulseA),
                    radius = m[2] * 3.2f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f * m[3] * pulseA),
                    radius = m[2],
                    center = Offset(cx, cy)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(300.dp)
                    .alpha(mistAlpha)
                    .background(
                        Brush.radialGradient(listOf(accent.copy(alpha = 0.52f), Color.Transparent)),
                        CircleShape
                    )
            )

        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(pulse)
                    .background(ForestNight.copy(alpha = 0.78f), CircleShape)
                    .border(1.5.dp, accent.copy(alpha = 0.65f), CircleShape)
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

            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ForestNight.copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped.coerceAtLeast(0.06f))
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.78f), accent, Color(0xFFA7F3D0))
                                )
                            )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (clamped < 0.98f) "Preparing jungle trail..." else "Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                    Text(
                        text = "${(clamped * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = ForestNight.copy(alpha = 0.76f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = tip,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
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

@OptIn(ExperimentalLayoutApi::class)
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle gradient scrim lets the live 3D jungle world shine through behind the menu
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ForestVoid.copy(alpha = 0.72f),
                            ForestVoid.copy(alpha = 0.24f),
                            ForestVoid.copy(alpha = 0.68f)
                        )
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
            // Top bar: Runner badge, Coins, Forest Points, Weather, Lighting, Audio mode, Settings
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val showChipLabels = maxWidth >= 900.dp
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
                                    horizontal = if (showChipLabels) 10.dp else 8.dp,
                                    vertical = 6.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetallicGoldCoinIcon(size = 18.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = profile.totalCoins.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = coinGold,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestNight.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                            modifier = Modifier.testTag("home_points_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (showChipLabels) 10.dp else 8.dp,
                                    vertical = 6.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Park,
                                    contentDescription = "Forest Points",
                                    tint = accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${profile.forestPoints} pts",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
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
                                    if (activeAudioMode == AudioMode.RELAX) Icons.Filled.Spa else Icons.Filled.MusicNote,
                                    contentDescription = "Audio mode ${activeAudioMode.displayName}",
                                    tint = if (activeAudioMode == AudioMode.RELAX) Color(0xFF9EEAF9) else accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (showChipLabels) {
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = activeAudioMode.displayName,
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
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.game_title_upper),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${activeTheme.displayName}  •  ${activeCosmetic.rankTitle}" +
                            if (activeEffect != RunnerEffect.NONE) "  •  ${activeEffect.displayName}" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))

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

                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onPlayClick,
                            modifier = Modifier
                                .height(54.dp)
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
                                    .height(54.dp)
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

                // Right card: Quick stats + Characters / Worlds / Records / Settings
                Surface(
                    modifier = Modifier
                        .weight(0.88f)
                        .widthIn(max = 380.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = ForestNight.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.24f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCharactersClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("characters_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Characters", softWrap = true, maxLines = 2)
                            }
                            OutlinedButton(
                                onClick = onThemesClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("themes_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Worlds", softWrap = true, maxLines = 2)
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onHistoryClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("history_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Records", softWrap = true, maxLines = 2)
                            }
                            OutlinedButton(
                                onClick = onSettingsClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_settings_panel_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Settings", softWrap = true, maxLines = 2)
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
