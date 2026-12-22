package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.PlayerProfileEntity
import com.example.game.model.AudioMode
import com.example.game.model.ControlMode
import com.example.game.model.GameTheme
import com.example.game.model.GraphicsQuality
import com.example.game.model.TimeOfDayMode
import com.example.game.model.WeatherMode
import com.example.ui.theme.CrimsonImpact
import com.example.ui.theme.ForestNight
import com.example.ui.theme.ForestVoid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: PlayerProfileEntity,
    isGyroAvailable: Boolean,
    liveGyroTilt: Float,
    calibrationBanner: String?,
    onWeatherModeChange: (WeatherMode) -> Unit = {},
    onTimeOfDayModeChange: (TimeOfDayMode) -> Unit = {},
    previewingAudioMode: AudioMode? = null,
    onAudioModeChange: (AudioMode) -> Unit = {},
    onPreviewAudioMode: (AudioMode) -> Unit = {},
    onMusicEnabledChange: (Boolean) -> Unit,
    onSfxEnabledChange: (Boolean) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onControlModeChange: (ControlMode) -> Unit,
    onGyroSensitivityChange: (Float) -> Unit,
    onRecalibrateGyro: () -> Unit,
    onGraphicsQualityChange: (GraphicsQuality) -> Unit,
    onOpenThemes: () -> Unit,
    onOpenHistory: () -> Unit,
    onUpdatePlayerName: (String) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var editableName by remember(profile.playerName) { mutableStateOf(profile.playerName) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }
    var showMusicCreditsDialog by remember { mutableStateOf(false) }

    val selectedControl = ControlMode.fromId(profile.controlModeId)
    val selectedQuality = GraphicsQuality.fromId(profile.graphicsQualityId)
    val selectedWeather = WeatherMode.fromId(profile.weatherModeId)
    val selectedTimeOfDay = TimeOfDayMode.fromId(profile.timeOfDayModeId)
    val selectedAudioMode = AudioMode.fromId(profile.audioModeId)
    val currentTheme = GameTheme.fromId(profile.selectedThemeId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header with spacious back arrow, wrapping title, and clearly visible Close button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = stringResource(R.string.settings_title).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("settings_close_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Close",
                    softWrap = false
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // One clean, unified scrollable settings surface — zero cramped side-by-side clipping
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 780.dp),
            shape = RoundedCornerShape(22.dp),
            color = ForestNight,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.34f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("settings_scroll_container")
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Weather
                UnifiedSettingBlock(
                    label = stringResource(R.string.settings_section_weather),
                    description = selectedWeather.subtitle
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherMode.entries.forEach { weather ->
                            FilterChip(
                                selected = selectedWeather == weather,
                                onClick = { onWeatherModeChange(weather) },
                                leadingIcon = {
                                    Icon(
                                        weatherIcon(weather),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = weather.displayName,
                                        softWrap = true
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("weather_mode_${weather.id}")
                            )
                        }
                    }
                }

                SettingsDivider()

                // Lighting (Day / Night)
                UnifiedSettingBlock(
                    label = stringResource(R.string.settings_section_lighting),
                    description = selectedTimeOfDay.subtitle
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeOfDayMode.entries.forEach { lighting ->
                            FilterChip(
                                selected = selectedTimeOfDay == lighting,
                                onClick = { onTimeOfDayModeChange(lighting) },
                                leadingIcon = {
                                    Icon(
                                        timeOfDayIcon(lighting),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = lighting.displayName,
                                        softWrap = true
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lighting_chip_${lighting.id}")
                            )
                        }
                    }
                }

                SettingsDivider()

                // Audio — 5 selectable bundled music styles + preview + volume controls
                UnifiedSettingBlock(
                    label = stringResource(R.string.settings_section_audio),
                    description = if (previewingAudioMode != null) {
                        "Previewing ${previewingAudioMode.displayName} • Tap Select to save your soundtrack."
                    } else {
                        "Now selected: ${selectedAudioMode.displayName} — ${selectedAudioMode.trackTitle} (${selectedAudioMode.durationText})."
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AudioMode.entries.forEach { mode ->
                            MusicStyleCard(
                                mode = mode,
                                isSelected = selectedAudioMode == mode,
                                isPreviewing = previewingAudioMode == mode,
                                onSelect = { onAudioModeChange(mode) },
                                onTogglePreview = { onPreviewAudioMode(mode) }
                            )
                        }
                    }

                    SettingsToggleRow(
                        label = stringResource(R.string.settings_music_label),
                        checked = profile.musicEnabled,
                        onCheckedChange = onMusicEnabledChange,
                        switchTestTag = "settings_music_switch"
                    )
                    Text(
                        text = "${stringResource(R.string.settings_music_volume)}: ${(profile.musicVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = profile.musicVolume,
                        onValueChange = onMusicVolumeChange,
                        enabled = profile.musicEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_music_volume_slider")
                    )

                    SettingsToggleRow(
                        label = stringResource(R.string.settings_sfx_label),
                        checked = profile.sfxEnabled,
                        onCheckedChange = onSfxEnabledChange,
                        switchTestTag = "settings_sfx_switch"
                    )
                    Text(
                        text = "${stringResource(R.string.settings_sfx_volume)}: ${(profile.sfxVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = profile.sfxVolume,
                        onValueChange = onSfxVolumeChange,
                        enabled = profile.sfxEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sfx_volume_slider")
                    )

                    OutlinedButton(
                        onClick = { showMusicCreditsDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_music_credits_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LibraryMusic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_music_credits_button),
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                SettingsDivider()

                // Controls
                UnifiedSettingBlock(label = stringResource(R.string.settings_section_controls)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedControl == mode,
                                onClick = { onControlModeChange(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        softWrap = true
                                    )
                                },
                                enabled = mode == ControlMode.BUTTONS || isGyroAvailable,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("control_mode_${mode.id}")
                            )
                        }
                    }

                    if (!isGyroAvailable) {
                        Text(
                            text = stringResource(R.string.settings_gyro_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        Text(
                            text = "${stringResource(R.string.settings_gyro_sensitivity)}: ${String.format("%.2fx", profile.gyroSensitivity)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = profile.gyroSensitivity,
                            onValueChange = onGyroSensitivityChange,
                            valueRange = 0.5f..2.5f,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onRecalibrateGyro,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_recalibrate_gyro")
                            ) {
                                Icon(
                                    Icons.Filled.ScreenRotation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_gyro_calibrate),
                                    softWrap = true
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .width(112.dp)
                                    .height(14.dp),
                                shape = RoundedCornerShape(50),
                                color = ForestVoid
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (liveGyroTilt.coerceIn(-1f, 1f) * 36f).dp)
                                            .size(14.dp, 8.dp)
                                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                        if (calibrationBanner != null) {
                            Text(
                                text = calibrationBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                SettingsDivider()

                // Graphics
                UnifiedSettingBlock(label = stringResource(R.string.settings_section_graphics)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GraphicsQuality.entries.forEach { quality ->
                                FilterChip(
                                    selected = selectedQuality == quality,
                                    onClick = { onGraphicsQualityChange(quality) },
                                    label = {
                                        Text(
                                            text = quality.label,
                                            softWrap = true
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("graphics_${quality.id}")
                                )
                            }
                        }
                        Text(
                            text = selectedQuality.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SettingsDivider()

                // Worlds / Theme
                UnifiedSettingBlock(label = stringResource(R.string.settings_section_themes)) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth >= 420.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = currentTheme.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = currentTheme.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = onOpenThemes,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_open_themes")
                                ) {
                                    Icon(
                                        Icons.Filled.Palette,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(text = "Choose World", softWrap = false, maxLines = 1)
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = currentTheme.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentTheme.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenThemes,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_open_themes")
                                ) {
                                    Icon(
                                        Icons.Filled.Palette,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(text = "Choose World", softWrap = false, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                SettingsDivider()

                // Player Profile & Stats
                UnifiedSettingBlock(label = stringResource(R.string.settings_section_player)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editableName,
                            onValueChange = { if (it.length <= 24) editableName = it },
                            label = { Text(stringResource(R.string.settings_player_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_player_name_input")
                        )
                        Button(
                            onClick = { onUpdatePlayerName(editableName) },
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("settings_save_name_button")
                        ) {
                            Text(text = "Save", softWrap = false, maxLines = 1)
                        }
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth >= 420.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Personal Best: ${profile.personalBest}  •  Runs: ${profile.totalGamesPlayed}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onOpenHistory,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_open_history")
                                ) {
                                    Icon(
                                        Icons.Filled.BarChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(text = "Stats & History", softWrap = false, maxLines = 1)
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Personal Best: ${profile.personalBest}  •  Runs: ${profile.totalGamesPlayed}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onOpenHistory,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_open_history")
                                ) {
                                    Icon(
                                        Icons.Filled.BarChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(text = "Stats & History", softWrap = false, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                SettingsDivider()

                // Information & Reset
                UnifiedSettingBlock(label = stringResource(R.string.settings_section_other)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAboutDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text = "About", softWrap = true)
                        }
                        OutlinedButton(
                            onClick = { showCreditsDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_credits_button")
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text = "Credits", softWrap = true)
                        }
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text = "Privacy", softWrap = true)
                        }
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_reset_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonImpact),
                        border = BorderStroke(1.dp, CrimsonImpact.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            Icons.Filled.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_reset_progress),
                            softWrap = true
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonImpact, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_reset_confirm_button")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(stringResource(R.string.settings_about_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.settings_about_body))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAboutDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.settings_privacy_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.settings_privacy_body))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPrivacyDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showCreditsDialog) {
        AlertDialog(
            onDismissRequest = { showCreditsDialog = false },
            title = { Text(stringResource(R.string.settings_credits_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringResource(R.string.settings_credits_body),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showCreditsDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showMusicCreditsDialog) {
        AlertDialog(
            onDismissRequest = { showMusicCreditsDialog = false },
            modifier = Modifier.testTag("music_credits_dialog"),
            title = { Text(stringResource(R.string.settings_music_credits_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_music_credits_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AudioMode.entries.forEach { mode ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = ForestVoid,
                            border = BorderStroke(1.dp, Color(mode.accentHex).copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${mode.displayName} — \"${mode.trackTitle}\" (${mode.durationText})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(mode.accentHex)
                                )
                                Text(
                                    text = "Artist / Composer: ${mode.composer}  •  ISRC: ${mode.isrc}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "License: ${mode.licenseName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "License URL: ${mode.licenseUrl}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Source: ${mode.sourceUrl}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Original Download: ${mode.downloadUrl}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Attribution Required: ${if (mode.attributionRequired) "Yes" else "No"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Modifications: ${mode.modifications}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = mode.attributionText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_music_credits_sfx_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showMusicCreditsDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("music_credits_close_button")
                ) {
                    Text(text = "Close", softWrap = false, maxLines = 1)
                }
            }
        )
    }
}

@Composable
private fun MusicStyleCard(
    mode: AudioMode,
    isSelected: Boolean,
    isPreviewing: Boolean,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit
) {
    val accent = Color(mode.accentHex)
    val borderColor = when {
        isSelected -> accent.copy(alpha = 0.90f)
        isPreviewing -> accent.copy(alpha = 0.60f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    }
    val cardBg = when {
        isSelected -> accent.copy(alpha = 0.14f)
        isPreviewing -> accent.copy(alpha = 0.08f)
        else -> ForestVoid.copy(alpha = 0.72f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_card_${mode.id}"),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            val wide = maxWidth >= 420.dp
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicIconBadge(mode = mode, accent = accent, isSelected = isSelected)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        MusicCardTextContent(mode = mode, accent = accent, isSelected = isSelected, isPreviewing = isPreviewing)
                    }
                    MusicCardActions(
                        mode = mode,
                        accent = accent,
                        isSelected = isSelected,
                        isPreviewing = isPreviewing,
                        onSelect = onSelect,
                        onTogglePreview = onTogglePreview
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MusicIconBadge(mode = mode, accent = accent, isSelected = isSelected)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MusicCardTextContent(mode = mode, accent = accent, isSelected = isSelected, isPreviewing = isPreviewing)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MusicCardActions(
                            mode = mode,
                            accent = accent,
                            isSelected = isSelected,
                            isPreviewing = isPreviewing,
                            onSelect = onSelect,
                            onTogglePreview = onTogglePreview
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicIconBadge(
    mode: AudioMode,
    accent: Color,
    isSelected: Boolean
) {
    Surface(
        modifier = Modifier.size(46.dp),
        shape = RoundedCornerShape(13.dp),
        color = accent.copy(alpha = if (isSelected) 0.24f else 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (isSelected) 0.72f else 0.35f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = audioModeIcon(mode),
                contentDescription = mode.displayName,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun MusicCardTextContent(
    mode: AudioMode,
    accent: Color,
    isSelected: Boolean,
    isPreviewing: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = mode.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (isPreviewing) {
            Text(
                text = "PREVIEWING",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                softWrap = false,
                maxLines = 1
            )
        }
    }
    Text(
        text = "${mode.trackTitle} • ${mode.durationText}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    Text(
        text = mode.subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MusicCardActions(
    mode: AudioMode,
    accent: Color,
    isSelected: Boolean,
    isPreviewing: Boolean,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit
) {
    OutlinedButton(
        onClick = onTogglePreview,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("music_preview_${mode.id}"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (isPreviewing) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (isPreviewing) accent else MaterialTheme.colorScheme.onSurface
        )
    ) {
        Icon(
            imageVector = if (isPreviewing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPreviewing) {
                "Pause preview of ${mode.displayName}"
            } else {
                "Play preview of ${mode.displayName}"
            },
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (isPreviewing) "Pause" else "Preview",
            softWrap = false,
            maxLines = 1
        )
    }

    if (isSelected) {
        Button(
            onClick = onSelect,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("audio_mode_${mode.id}"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = ForestVoid
            )
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Selected",
                softWrap = false,
                maxLines = 1
            )
        }
    } else {
        OutlinedButton(
            onClick = onSelect,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("audio_mode_${mode.id}"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
        ) {
            Text(
                text = "Select",
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UnifiedSettingBlock(
    label: String,
    description: String? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        content()
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    )
}
