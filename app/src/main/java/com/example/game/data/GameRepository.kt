package com.example.game.data

import com.example.game.engine.DifficultyProgression
import com.example.game.model.Achievement
import com.example.game.model.AudioMode
import com.example.game.model.CharacterCosmetic
import com.example.game.model.ControlMode
import com.example.game.model.GameTheme
import com.example.game.model.GraphicsQuality
import com.example.game.model.RunEndSummary
import com.example.game.model.RunnerEffect
import com.example.game.model.TimeOfDayMode
import com.example.game.model.WeatherMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface ShopPurchaseResult {
    data object EquippedExisting : ShopPurchaseResult
    data class PurchasedAndEquipped(val cost: Int, val remainingCoins: Int) : ShopPurchaseResult
    data class InsufficientCoins(val neededMore: Int) : ShopPurchaseResult
}

class GameRepository(private val dao: LastForestDao) {

    private val purchaseMutex = Mutex()

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val historyFlow: Flow<List<RunHistoryEntity>> = dao.observeRunHistory()

    suspend fun ensureProfileExists(): PlayerProfileEntity {
        val existing = dao.getProfileOnce()
        if (existing != null) {
            // Preserve legacy player progress: fold any pre-coins-only forestPoints balance into totalCoins
            if (existing.forestPoints > 0) {
                val migrated = existing.copy(
                    totalCoins = existing.totalCoins + existing.forestPoints,
                    forestPoints = 0
                )
                dao.upsertProfile(migrated)
                return migrated
            }
            return existing
        }
        val created = PlayerProfileEntity()
        dao.upsertProfile(created)
        return created
    }

    suspend fun completeOnboarding(playerName: String, controlMode: ControlMode? = null) {
        val cleanName = playerName.trim().ifEmpty { "Survivor" }
        val current = ensureProfileExists()
        dao.upsertProfile(
            current.copy(
                playerName = cleanName,
                controlModeId = controlMode?.id ?: current.controlModeId,
                hasCompletedOnboarding = true
            )
        )
    }

    suspend fun updatePlayerName(playerName: String) {
        val cleanName = playerName.trim().ifEmpty { "Survivor" }
        val current = ensureProfileExists()
        dao.upsertProfile(current.copy(playerName = cleanName))
    }

    fun unlockedThemeIds(profile: PlayerProfileEntity): Set<String> {
        val parsed = parseCsv(profile.unlockedThemesCsv).toMutableSet()
        parsed.add(GameTheme.DARK_SPOOKY.id)
        parsed.add(GameTheme.fromId(profile.selectedThemeId).id)
        return parsed
    }

    fun unlockedCosmeticIds(profile: PlayerProfileEntity): Set<String> {
        val parsed = parseCsv(profile.unlockedCosmeticsCsv).map { CharacterCosmetic.fromId(it).id }.toMutableSet()
        parsed.add(CharacterCosmetic.FOREST_EXPLORER.id)
        parsed.add(CharacterCosmetic.fromId(profile.selectedCosmeticId).id)
        return parsed
    }

    fun unlockedEffectIds(profile: PlayerProfileEntity): Set<String> {
        val parsed = parseCsv(profile.unlockedEffectsCsv).toMutableSet()
        parsed.add(RunnerEffect.NONE.id)
        parsed.add(RunnerEffect.fromId(profile.selectedEffectId).id)
        return parsed
    }

    suspend fun purchaseOrSelectTheme(theme: GameTheme): ShopPurchaseResult = purchaseMutex.withLock {
        val current = ensureProfileExists()
        val unlocked = unlockedThemeIds(current).toMutableSet()
        if (unlocked.contains(theme.id) || theme.unlockPointsCost <= 0) {
            unlocked.add(theme.id)
            dao.upsertProfile(
                current.copy(
                    selectedThemeId = theme.id,
                    unlockedThemesCsv = unlocked.joinToString(",")
                )
            )
            return@withLock ShopPurchaseResult.EquippedExisting
        }
        val cost = theme.unlockPointsCost
        if (current.totalCoins < cost) {
            return@withLock ShopPurchaseResult.InsufficientCoins(cost - current.totalCoins)
        }
        val remaining = current.totalCoins - cost
        unlocked.add(theme.id)
        val updatedCsv = unlocked.joinToString(",")
        val unlockedAchievements = checkThemeCollectorAchievement(current, unlocked.size)
        dao.upsertProfile(
            current.copy(
                totalCoins = remaining,
                selectedThemeId = theme.id,
                unlockedThemesCsv = updatedCsv,
                unlockedAchievementsCsv = unlockedAchievements
            )
        )
        ShopPurchaseResult.PurchasedAndEquipped(cost, remaining)
    }

    suspend fun purchaseOrSelectCosmetic(cosmetic: CharacterCosmetic): ShopPurchaseResult = purchaseMutex.withLock {
        val current = ensureProfileExists()
        val unlocked = unlockedCosmeticIds(current).toMutableSet()
        if (unlocked.contains(cosmetic.id) || cosmetic.unlockPointsCost <= 0) {
            unlocked.add(cosmetic.id)
            dao.upsertProfile(
                current.copy(
                    selectedCosmeticId = cosmetic.id,
                    unlockedCosmeticsCsv = unlocked.joinToString(",")
                )
            )
            return@withLock ShopPurchaseResult.EquippedExisting
        }
        val cost = cosmetic.unlockPointsCost
        if (current.totalCoins < cost) {
            return@withLock ShopPurchaseResult.InsufficientCoins(cost - current.totalCoins)
        }
        val remaining = current.totalCoins - cost
        unlocked.add(cosmetic.id)
        dao.upsertProfile(
            current.copy(
                totalCoins = remaining,
                selectedCosmeticId = cosmetic.id,
                unlockedCosmeticsCsv = unlocked.joinToString(",")
            )
        )
        ShopPurchaseResult.PurchasedAndEquipped(cost, remaining)
    }

    suspend fun purchaseOrSelectEffect(effect: RunnerEffect): ShopPurchaseResult = purchaseMutex.withLock {
        val current = ensureProfileExists()
        val unlocked = unlockedEffectIds(current).toMutableSet()
        if (unlocked.contains(effect.id) || effect.unlockPointsCost <= 0) {
            unlocked.add(effect.id)
            dao.upsertProfile(
                current.copy(
                    selectedEffectId = effect.id,
                    unlockedEffectsCsv = unlocked.joinToString(",")
                )
            )
            return@withLock ShopPurchaseResult.EquippedExisting
        }
        val cost = effect.unlockPointsCost
        if (current.totalCoins < cost) {
            return@withLock ShopPurchaseResult.InsufficientCoins(cost - current.totalCoins)
        }
        val remaining = current.totalCoins - cost
        unlocked.add(effect.id)
        dao.upsertProfile(
            current.copy(
                totalCoins = remaining,
                selectedEffectId = effect.id,
                unlockedEffectsCsv = unlocked.joinToString(",")
            )
        )
        ShopPurchaseResult.PurchasedAndEquipped(cost, remaining)
    }

    suspend fun updateControlMode(mode: ControlMode) {
        val current = ensureProfileExists()
        dao.upsertProfile(current.copy(controlModeId = mode.id))
    }

    suspend fun updateGyroSettings(sensitivity: Float, calibrationOffset: Float) {
        val current = ensureProfileExists()
        dao.upsertProfile(
            current.copy(
                gyroSensitivity = sensitivity.coerceIn(0.5f, 2.5f),
                gyroCalibrationOffset = calibrationOffset
            )
        )
    }

    suspend fun updateGraphicsQuality(quality: GraphicsQuality) {
        val current = ensureProfileExists()
        dao.upsertProfile(current.copy(graphicsQualityId = quality.id))
    }

    suspend fun updateWeatherMode(weather: WeatherMode) {
        val current = ensureProfileExists()
        dao.upsertProfile(current.copy(weatherModeId = weather.id))
    }

    suspend fun updateTimeOfDayMode(mode: TimeOfDayMode) {
        val current = ensureProfileExists()
        dao.upsertProfile(current.copy(timeOfDayModeId = mode.id))
    }

    suspend fun updateAudioMode(mode: AudioMode) {
        val current = ensureProfileExists()
        dao.upsertProfile(current.copy(audioModeId = mode.id))
    }

    suspend fun updateAudioSettings(
        musicEnabled: Boolean? = null,
        sfxEnabled: Boolean? = null,
        musicVolume: Float? = null,
        sfxVolume: Float? = null
    ) {
        val current = ensureProfileExists()
        dao.upsertProfile(
            current.copy(
                musicEnabled = musicEnabled ?: current.musicEnabled,
                sfxEnabled = sfxEnabled ?: current.sfxEnabled,
                musicVolume = (musicVolume ?: current.musicVolume).coerceIn(0f, 1f),
                sfxVolume = (sfxVolume ?: current.sfxVolume).coerceIn(0f, 1f)
            )
        )
    }

    suspend fun markReviewRequested() {
        val current = ensureProfileExists()
        dao.upsertProfile(current.copy(reviewRequested = true))
    }

    suspend fun recordCompletedRun(
        score: Int,
        survivalDurationMs: Long,
        themeUsed: GameTheme,
        controlModeUsed: ControlMode,
        coinsEarned: Int = 0,
        distanceMeters: Int = 0,
        timestampMillis: Long = System.currentTimeMillis()
    ): RunEndSummary {
        val current = ensureProfileExists()
        val cleanScore = score.coerceAtLeast(0)
        val cleanCoins = coinsEarned.coerceAtLeast(0)
        val previousBest = current.personalBest
        val isNewRecord = cleanScore > previousBest
        val newPersonalBest = maxOf(previousBest, cleanScore)
        val newTotalTrees = current.totalTreesPassed + cleanScore
        val newTotalCoins = current.totalCoins + cleanCoins
        val newTotalGames = current.totalGamesPlayed + 1
        val newLongestSurvival = maxOf(current.longestSurvivalMs, survivalDurationMs)
        val newTotalTime = current.totalTimePlayedMs + survivalDurationMs

        val unlockedThemes = unlockedThemeIds(current)
        val unlockedSet = parseCsv(current.unlockedAchievementsCsv).toMutableSet()
        val newlyUnlockedAchievements = mutableListOf<Achievement>()

        for (achievement in Achievement.entries) {
            if (unlockedSet.contains(achievement.id)) continue
            val currentMetric = when (achievement.metricType) {
                Achievement.MetricType.TOTAL_TREES -> newTotalTrees
                Achievement.MetricType.TOTAL_GAMES -> newTotalGames
                Achievement.MetricType.BEST_RUN_SCORE -> newPersonalBest
                Achievement.MetricType.BEST_SURVIVAL_SECONDS -> (newLongestSurvival / 1000L).toInt()
                Achievement.MetricType.TOTAL_SURVIVAL_SECONDS -> (newTotalTime / 1000L).toInt()
                Achievement.MetricType.UNLOCKED_THEMES -> unlockedThemes.size
            }
            if (currentMetric >= achievement.targetValue) {
                unlockedSet.add(achievement.id)
                newlyUnlockedAchievements.add(achievement)
            }
        }

        val updatedProfile = current.copy(
            personalBest = newPersonalBest,
            totalGamesPlayed = newTotalGames,
            totalTreesPassed = newTotalTrees,
            totalCoins = newTotalCoins,
            longestSurvivalMs = newLongestSurvival,
            totalTimePlayedMs = newTotalTime,
            unlockedAchievementsCsv = unlockedSet.joinToString(",")
        )
        dao.upsertProfile(updatedProfile)

        dao.insertRun(
            RunHistoryEntity(
                playerName = current.playerName.ifBlank { "Survivor" },
                timestampMillis = timestampMillis,
                score = cleanScore,
                survivalDurationMs = survivalDurationMs,
                personalBestAtRun = newPersonalBest,
                themeId = themeUsed.id,
                controlModeId = controlModeUsed.id,
                isNewRecord = isNewRecord
            )
        )

        val stageReached = DifficultyProgression.stageFor(survivalDurationMs / 1000f, cleanScore)

        return RunEndSummary(
            score = cleanScore,
            previousBest = previousBest,
            isNewRecord = isNewRecord,
            survivalMs = survivalDurationMs,
            themeUsed = themeUsed,
            forestPointsEarned = cleanCoins,
            totalForestPoints = newTotalCoins,
            coinsEarned = cleanCoins,
            totalCoins = newTotalCoins,
            distanceMeters = distanceMeters.coerceAtLeast(0),
            stageReached = stageReached,
            newlyUnlockedAchievements = newlyUnlockedAchievements
        )
    }

    suspend fun resetAllProgress() {
        val current = ensureProfileExists()
        dao.clearRunHistory()
        dao.upsertProfile(
            PlayerProfileEntity(
                id = 1,
                playerName = current.playerName,
                hasCompletedOnboarding = current.hasCompletedOnboarding,
                musicEnabled = current.musicEnabled,
                sfxEnabled = current.sfxEnabled,
                musicVolume = current.musicVolume,
                sfxVolume = current.sfxVolume,
                controlModeId = current.controlModeId,
                gyroSensitivity = current.gyroSensitivity,
                gyroCalibrationOffset = current.gyroCalibrationOffset,
                graphicsQualityId = current.graphicsQualityId,
                weatherModeId = current.weatherModeId,
                timeOfDayModeId = current.timeOfDayModeId,
                audioModeId = current.audioModeId
            )
        )
    }

    private fun checkThemeCollectorAchievement(profile: PlayerProfileEntity, unlockedThemeCount: Int): String {
        val set = parseCsv(profile.unlockedAchievementsCsv).toMutableSet()
        if (unlockedThemeCount >= Achievement.THEME_COLLECTOR.targetValue) {
            set.add(Achievement.THEME_COLLECTOR.id)
        }
        return set.joinToString(",")
    }

    private fun parseCsv(csv: String): List<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotBlank() }
}
