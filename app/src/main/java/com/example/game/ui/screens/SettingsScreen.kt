package com.example.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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

@Composable
fun SettingsScreen(
    profile: PlayerProfileEntity,
    isGyroAvailable: Boolean,
    liveGyroTilt: Float,
    calibrationBanner: String?,
    onWeatherModeChange: (WeatherMode) -> Unit = {},
    onTimeOfDayModeChange: (TimeOfDayMode) -> Unit = {},
    onAudioModeChange: (AudioMode) -> Unit = {},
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

    val selectedControl = ControlMode.fromId(profile.controlModeId)
    val selectedQuality = GraphicsQuality.fromId(profile.graphicsQualityId)
    val selectedWeather = WeatherMode.fromId(profile.weatherModeId)
    val selectedTimeOfDay = TimeOfDayMode.fromId(profile.timeOfDayModeId)
    val selectedAudioMode = AudioMode.fromId(profile.audioModeId)
    val currentTheme = GameTheme.fromId(profile.selectedThemeId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestVoid.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_title).uppercase(),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left column: Weather, Audio Mode & Controls
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsCard(title = stringResource(R.string.settings_section_weather)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeatherMode.entries.forEach { weather ->
                            FilterChip(
                                selected = selectedWeather == weather,
                                onClick = { onWeatherModeChange(weather) },
                                leadingIcon = {
                                    Icon(
                                        weatherIcon(weather),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(weather.displayName, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("weather_mode_${weather.id}")
                            )
                        }
                    }
                    Text(
                        text = selectedWeather.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SettingsCard(title = stringResource(R.string.settings_section_lighting)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeOfDayMode.entries.forEach { lighting ->
                            FilterChip(
                                selected = selectedTimeOfDay == lighting,
                                onClick = { onTimeOfDayModeChange(lighting) },
                                leadingIcon = {
                                    Icon(
                                        timeOfDayIcon(lighting),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(lighting.displayName, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("lighting_chip_${lighting.id}")
                            )
                        }
                    }
                    Text(
                        text = selectedTimeOfDay.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SettingsCard(title = stringResource(R.string.settings_section_audio)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AudioMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedAudioMode == mode,
                                onClick = { onAudioModeChange(mode) },
                                leadingIcon = {
                                    Icon(
                                        if (mode == AudioMode.RELAX) Icons.Filled.Spa else Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.displayName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("audio_mode_${mode.id}")
                            )
                        }
                    }
                    Text(
                        text = selectedAudioMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_music_label), style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = profile.musicEnabled,
                            onCheckedChange = onMusicEnabledChange,
                            modifier = Modifier.testTag("settings_music_switch")
                        )
                    }
                    Text(
                        "${stringResource(R.string.settings_music_volume)}: ${(profile.musicVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = profile.musicVolume,
                        onValueChange = onMusicVolumeChange,
                        enabled = profile.musicEnabled
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_sfx_label), style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = profile.sfxEnabled,
                            onCheckedChange = onSfxEnabledChange,
                            modifier = Modifier.testTag("settings_sfx_switch")
                        )
                    }
                    Text(
                        "${stringResource(R.string.settings_sfx_volume)}: ${(profile.sfxVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = profile.sfxVolume,
                        onValueChange = onSfxVolumeChange,
                        enabled = profile.sfxEnabled
                    )
                }

                SettingsCard(title = stringResource(R.string.settings_section_controls)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedControl == mode,
                                onClick = { onControlModeChange(mode) },
                                label = { Text(mode.label) },
                                enabled = mode == ControlMode.BUTTONS || isGyroAvailable,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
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
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${stringResource(R.string.settings_gyro_sensitivity)}: ${String.format("%.2fx", profile.gyroSensitivity)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = profile.gyroSensitivity,
                            onValueChange = onGyroSensitivityChange,
                            valueRange = 0.5f..2.5f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = onRecalibrateGyro,
                                modifier = Modifier.height(48.dp).testTag("settings_recalibrate_gyro")
                            ) {
                                Icon(Icons.Filled.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_gyro_calibrate))
                            }
                            Surface(
                                modifier = Modifier.width(100.dp).height(14.dp),
                                shape = RoundedCornerShape(50),
                                color = ForestVoid
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (liveGyroTilt.coerceIn(-1f, 1f) * 38f).dp)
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
            }

            // Right column: Graphics, Themes, Player & Other
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsCard(title = stringResource(R.string.settings_section_graphics)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { quality ->
                            FilterChip(
                                selected = selectedQuality == quality,
                                onClick = { onGraphicsQualityChange(quality) },
                                label = { Text(quality.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("graphics_${quality.id}")
                            )
                        }
                    }
                }

                SettingsCard(title = stringResource(R.string.settings_section_themes)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentTheme.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                currentTheme.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = onOpenThemes,
                            modifier = Modifier.height(48.dp).testTag("settings_open_themes")
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Choose")
                        }
                    }
                }

                SettingsCard(title = stringResource(R.string.settings_section_player)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editableName,
                            onValueChange = { if (it.length <= 24) editableName = it },
                            label = { Text(stringResource(R.string.settings_player_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_player_name_input")
                        )
                        Button(
                            onClick = { onUpdatePlayerName(editableName) },
                            modifier = Modifier.height(52.dp).testTag("settings_save_name_button")
                        ) {
                            Text("Save")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Personal Best: ${profile.personalBest}  •  Runs: ${profile.totalGamesPlayed}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.height(48.dp).testTag("settings_open_history")
                        ) {
                            Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stats & History")
                        }
                    }
                }

                SettingsCard(title = stringResource(R.string.settings_section_other)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAboutDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("About", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showCreditsDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_credits_button")
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Credits", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Privacy", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonImpact),
                        border = BorderStroke(1.dp, CrimsonImpact.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_reset_progress))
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
                    modifier = Modifier.testTag("settings_reset_confirm_button")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(stringResource(R.string.settings_about_title)) },
            text = { Text(stringResource(R.string.settings_about_body)) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.settings_privacy_title)) },
            text = { Text(stringResource(R.string.settings_privacy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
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
                TextButton(onClick = { showCreditsDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ForestNight,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.34f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
