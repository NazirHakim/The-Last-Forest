package com.example.game.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.game.model.AudioMode
import com.example.game.model.CharacterCosmetic
import com.example.game.model.ControlMode
import com.example.game.model.GameTheme
import com.example.game.model.GraphicsQuality
import com.example.game.model.RunnerEffect
import com.example.game.model.TimeOfDayMode
import com.example.game.model.WeatherMode

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerName: String = "",
    val personalBest: Int = 0,
    val totalGamesPlayed: Int = 0,
    val totalTreesPassed: Int = 0,
    val longestSurvivalMs: Long = 0L,
    val totalTimePlayedMs: Long = 0L,
    val selectedThemeId: String = GameTheme.DARK_SPOOKY.id,
    val selectedCosmeticId: String = CharacterCosmetic.FOREST_EXPLORER.id,
    val controlModeId: String = ControlMode.BUTTONS.id,
    val gyroSensitivity: Float = 1.25f,
    val gyroCalibrationOffset: Float = 0f,
    val graphicsQualityId: String = GraphicsQuality.AUTO.id,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.7f,
    val sfxVolume: Float = 0.85f,
    val hasCompletedOnboarding: Boolean = false,
    val reviewRequested: Boolean = false,
    val unlockedAchievementsCsv: String = "",
    val forestPoints: Int = 0,
    val unlockedThemesCsv: String = GameTheme.DARK_SPOOKY.id,
    val unlockedCosmeticsCsv: String = CharacterCosmetic.FOREST_EXPLORER.id,
    val unlockedEffectsCsv: String = RunnerEffect.NONE.id,
    val selectedEffectId: String = RunnerEffect.NONE.id,
    val weatherModeId: String = WeatherMode.SUNNY.id,
    val audioModeId: String = AudioMode.ADVENTURE.id,
    val totalCoins: Int = 0,
    val timeOfDayModeId: String = TimeOfDayMode.AUTO.id
)

@Entity(tableName = "run_history")
data class RunHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playerName: String,
    val timestampMillis: Long,
    val score: Int,
    val survivalDurationMs: Long,
    val personalBestAtRun: Int,
    val themeId: String,
    val controlModeId: String,
    val isNewRecord: Boolean
)
