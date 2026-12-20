package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.game.data.GameRepository
import com.example.game.data.LastForestDatabase
import com.example.game.data.PlayerProfileEntity
import com.example.game.data.ShopPurchaseResult
import com.example.game.engine.GameEngine
import com.example.game.model.Achievement
import com.example.game.model.CharacterCosmetic
import com.example.game.model.ControlMode
import com.example.game.model.DifficultyStage
import com.example.game.model.GamePhase
import com.example.game.model.GameTheme
import com.example.game.model.RunEndSummary
import com.example.game.model.RunnerEffect
import com.example.game.renderer.ForestGLRenderer
import com.example.game.ui.screens.GameOverOverlay
import com.example.game.ui.screens.GameplayScreen
import com.example.game.ui.screens.HomeScreen
import com.example.game.ui.screens.OnboardingScreen
import com.example.ui.theme.LastForestTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches The Last Forest`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("The Last Forest", appName)
    }

    @Test
    fun `onboarding screen captures player name, control selection, and triggers start`() {
        var submittedName: String? = null
        var submittedMode: ControlMode? = null
        composeTestRule.setContent {
            LastForestTheme {
                OnboardingScreen(
                    isGyroAvailable = true,
                    onStart = { name, mode ->
                        submittedName = name
                        submittedMode = mode
                    }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("What should we call you?").assertIsDisplayed()
        composeTestRule.onNodeWithText("HOW WOULD YOU LIKE TO PLAY?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_name_input").performTextInput("Aria")
        composeTestRule.onNodeWithTag("onboarding_control_gyroscope").performClick()
        composeTestRule.onNodeWithTag("onboarding_start_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Aria", submittedName)
        assertEquals(ControlMode.GYROSCOPE, submittedMode)
    }

    @Test
    fun `home screen displays HOW WOULD YOU LIKE TO PLAY and Forest Points`() {
        composeTestRule.setContent {
            LastForestTheme {
                HomeScreen(
                    profile = PlayerProfileEntity(playerName = "Scout", forestPoints = 1450),
                    isGyroAvailable = true,
                    onPlayClick = {},
                    onThemesClick = {},
                    onHistoryClick = {},
                    onSettingsClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_control_buttons").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_control_gyroscope").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_points_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_coins_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_weather_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lighting_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_audio_mode_chip").assertIsDisplayed()
        composeTestRule.onNodeWithText("1450 pts").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w840dp-h412dp-land")
    fun `settings screen displays independent Day and Night lighting chips and updates mode`() {
        var selectedLighting: com.example.game.model.TimeOfDayMode? = null
        composeTestRule.setContent {
            LastForestTheme {
                com.example.game.ui.screens.SettingsScreen(
                    profile = PlayerProfileEntity(timeOfDayModeId = com.example.game.model.TimeOfDayMode.AUTO.id),
                    isGyroAvailable = true,
                    liveGyroTilt = 0f,
                    calibrationBanner = null,
                    onTimeOfDayModeChange = { selectedLighting = it },
                    onMusicEnabledChange = {},
                    onSfxEnabledChange = {},
                    onMusicVolumeChange = {},
                    onSfxVolumeChange = {},
                    onControlModeChange = {},
                    onGyroSensitivityChange = {},
                    onRecalibrateGyro = {},
                    onGraphicsQualityChange = {},
                    onOpenThemes = {},
                    onOpenHistory = {},
                    onUpdatePlayerName = {},
                    onResetProgress = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lighting_chip_auto").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lighting_chip_day").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lighting_chip_night").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lighting_chip_night").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.game.model.TimeOfDayMode.NIGHT, selectedLighting)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-port")
    fun `settings screen renders cleanly on narrow portrait phone and scrolls to all controls`() {
        var backCalled = false
        composeTestRule.setContent {
            LastForestTheme {
                com.example.game.ui.screens.SettingsScreen(
                    profile = PlayerProfileEntity(
                        playerName = "Scout",
                        controlModeId = ControlMode.GYROSCOPE.id
                    ),
                    isGyroAvailable = true,
                    liveGyroTilt = 0f,
                    calibrationBanner = null,
                    onTimeOfDayModeChange = {},
                    onMusicEnabledChange = {},
                    onSfxEnabledChange = {},
                    onMusicVolumeChange = {},
                    onSfxVolumeChange = {},
                    onControlModeChange = {},
                    onGyroSensitivityChange = {},
                    onRecalibrateGyro = {},
                    onGraphicsQualityChange = {},
                    onOpenThemes = {},
                    onOpenHistory = {},
                    onUpdatePlayerName = {},
                    onResetProgress = {},
                    onBack = { backCalled = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lighting_chip_auto").assertIsDisplayed()

        // Ensure scrollable container reaches lower sections on narrow width
        composeTestRule.onNodeWithTag("settings_scroll_container")
            .performScrollToNode(hasTestTag("settings_recalibrate_gyro"))
        composeTestRule.onNodeWithTag("settings_recalibrate_gyro").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_scroll_container")
            .performScrollToNode(hasTestTag("settings_credits_button"))
        composeTestRule.onNodeWithTag("settings_credits_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_scroll_container")
            .performScrollToNode(hasTestTag("settings_reset_button"))
        composeTestRule.onNodeWithTag("settings_reset_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_close_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Close button should invoke onBack", backCalled)
    }

    @Test
    @Config(qualifiers = "w568dp-h320dp-land")
    fun `settings screen keeps close button and key sections reachable on compact landscape phone`() {
        composeTestRule.setContent {
            LastForestTheme {
                com.example.game.ui.screens.SettingsScreen(
                    profile = PlayerProfileEntity(),
                    isGyroAvailable = true,
                    liveGyroTilt = 0f,
                    calibrationBanner = null,
                    onTimeOfDayModeChange = {},
                    onMusicEnabledChange = {},
                    onSfxEnabledChange = {},
                    onMusicVolumeChange = {},
                    onSfxVolumeChange = {},
                    onControlModeChange = {},
                    onGyroSensitivityChange = {},
                    onRecalibrateGyro = {},
                    onGraphicsQualityChange = {},
                    onOpenThemes = {},
                    onOpenHistory = {},
                    onUpdatePlayerName = {},
                    onResetProgress = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_scroll_container")
            .performScrollToNode(hasTestTag("settings_open_themes"))
        composeTestRule.onNodeWithTag("settings_open_themes").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_scroll_container")
            .performScrollToNode(hasTestTag("settings_open_history"))
        composeTestRule.onNodeWithTag("settings_open_history").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun `high score popup shows close button, play again, and improvement on compact landscape screen`() {
        var closedClicked = false
        var playAgainClicked = false
        val summary = RunEndSummary(
            score = 145,
            previousBest = 110,
            isNewRecord = true,
            survivalMs = 95_000L,
            themeUsed = GameTheme.DARK_SPOOKY,
            forestPointsEarned = 145,
            totalForestPoints = 545,
            stageReached = DifficultyStage.STAGE_3_DARK_WOODS,
            newlyUnlockedAchievements = listOf(Achievement.FIRST_100_TREES)
        )

        composeTestRule.setContent {
            LastForestTheme {
                GameOverOverlay(
                    summary = summary,
                    onClose = { closedClicked = true },
                    onPlayAgain = { playAgainClicked = true },
                    onHistory = {},
                    onHome = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gameover_score").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_previous_best").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_coins").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_distance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_play_again_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_close_button").performClick()
        composeTestRule.onNodeWithTag("gameover_play_again_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(closedClicked)
        assertTrue(playAgainClicked)
    }

    @Test
    @Config(qualifiers = "w915dp-h412dp-land")
    fun `high score popup keeps close and action buttons visible on wide 20-9 landscape`() {
        val summary = RunEndSummary(
            score = 80,
            previousBest = 110,
            isNewRecord = false,
            survivalMs = 52_000L,
            themeUsed = GameTheme.CYBERPUNK,
            forestPointsEarned = 80,
            totalForestPoints = 880,
            stageReached = DifficultyStage.STAGE_2_DEEP_FOREST
        )
        composeTestRule.setContent {
            LastForestTheme {
                GameOverOverlay(
                    summary = summary,
                    onClose = {},
                    onPlayAgain = {},
                    onHistory = {},
                    onHome = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gameover_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_play_again_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_history_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("gameover_home_button").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w840dp-h412dp-land")
    fun `forest shop displays worlds, character levels 1-5, visual effects, and confirms purchases`() {
        var boughtTheme: GameTheme? = null
        composeTestRule.setContent {
            LastForestTheme {
                com.example.game.ui.screens.ThemesScreen(
                    profile = PlayerProfileEntity(forestPoints = 5000),
                    onSelectOrBuyTheme = { boughtTheme = it },
                    onSelectOrBuyCosmetic = {},
                    onSelectOrBuyEffect = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_points_balance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("world_selector_pager").assertIsDisplayed()
        // Advance from World 1 (Dark Highway) -> World 2 (Neon City) -> World 3 (Village Life)
        composeTestRule.onNodeWithTag("world_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("world_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_card_green_daylight").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_confirm_purchase").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GameTheme.GREEN_DAYLIGHT, boughtTheme)

        composeTestRule.onNodeWithTag("shop_tab_characters").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cosmetic_forest_emerald").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shop_characters_grid")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("cosmetic_guardian_forest"))
        composeTestRule.onNodeWithTag("cosmetic_guardian_forest").assertIsDisplayed()

        composeTestRule.onNodeWithTag("shop_tab_effects").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("effect_card_effect_fireflies").assertIsDisplayed()
    }

    @Test
    fun `gameplay screen renders score, best, stage badge, pause, and left-right controls`() {
        var pausedClicked = false
        val renderer = ForestGLRenderer(GameEngine())
        composeTestRule.setContent {
            LastForestTheme {
                GameplayScreen(
                    phase = GamePhase.PLAYING,
                    liveScore = 42,
                    currentStage = DifficultyStage.STAGE_2_DEEP_FOREST,
                    profile = PlayerProfileEntity(personalBest = 90, controlModeId = ControlMode.BUTTONS.id),
                    isGyroAvailable = false,
                    liveGyroTilt = 0f,
                    lastRunSummary = null,
                    glRenderer = renderer,
                    onLeftHoldChanged = {},
                    onRightHoldChanged = {},
                    onPauseClick = { pausedClicked = true },
                    onResumeClick = {},
                    onRestartClick = {},
                    onSettingsClick = {},
                    onHistoryClick = {},
                    onHomeClick = {},
                    onToggleSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hud_score").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_distance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_coins").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_speed_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_left_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_right_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_jump_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_slide_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_pause_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(pausedClicked)
    }

    @Test
    fun `score icon stays stationary when score changes from single digit to multi digit`() {
        val scoreState = androidx.compose.runtime.mutableStateOf(1)
        val distanceState = androidx.compose.runtime.mutableStateOf(4)
        val coinsState = androidx.compose.runtime.mutableStateOf(1)
        val renderer = ForestGLRenderer(GameEngine())
        composeTestRule.setContent {
            LastForestTheme {
                GameplayScreen(
                    phase = GamePhase.PLAYING,
                    liveScore = scoreState.value,
                    liveCoins = coinsState.value,
                    liveDistanceMeters = distanceState.value,
                    profile = PlayerProfileEntity(personalBest = 90, controlModeId = ControlMode.BUTTONS.id),
                    isGyroAvailable = false,
                    liveGyroTilt = 0f,
                    lastRunSummary = null,
                    glRenderer = renderer,
                    onLeftHoldChanged = {},
                    onRightHoldChanged = {},
                    onPauseClick = {},
                    onResumeClick = {},
                    onRestartClick = {},
                    onSettingsClick = {},
                    onHistoryClick = {},
                    onHomeClick = {},
                    onToggleSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        val scoreIconBefore = composeTestRule.onNodeWithTag("hud_score_icon_container")
            .fetchSemanticsNode().boundsInRoot
        val coinTextBefore = composeTestRule.onNodeWithTag("hud_coins")
            .fetchSemanticsNode().boundsInRoot

        composeTestRule.runOnUiThread {
            scoreState.value = 999
            distanceState.value = 999
            coinsState.value = 99
        }
        composeTestRule.waitForIdle()

        val scoreIconAfter = composeTestRule.onNodeWithTag("hud_score_icon_container")
            .fetchSemanticsNode().boundsInRoot
        val coinTextAfter = composeTestRule.onNodeWithTag("hud_coins")
            .fetchSemanticsNode().boundsInRoot

        assertEquals("Score icon left position must not move", scoreIconBefore.left, scoreIconAfter.left, 0.5f)
        assertEquals("Score icon top position must not move", scoreIconBefore.top, scoreIconAfter.top, 0.5f)
        assertEquals("Score icon width must stay fixed", scoreIconBefore.width, scoreIconAfter.width, 0.5f)
        assertEquals("Score icon height must stay fixed", scoreIconBefore.height, scoreIconAfter.height, 0.5f)
        assertEquals("Coin readout left position must stay stable", coinTextBefore.left, coinTextAfter.left, 0.5f)
    }

    @Test
    fun `simplified startup loading screen shows spinner only while actively loading`() {
        val loadingState = androidx.compose.runtime.mutableStateOf(true)
        composeTestRule.setContent {
            LastForestTheme {
                com.example.game.ui.screens.LoadingScreen(
                    isLoading = loadingState.value,
                    theme = GameTheme.DARK_SPOOKY
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_loading_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("startup_loading_indicator").assertIsDisplayed()

        composeTestRule.runOnUiThread { loadingState.value = false }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_loading_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("startup_loading_indicator").assertDoesNotExist()
    }

    @Test
    fun `texture GL surface view creates as opaque TextureView and surfaces GL diagnostics`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val renderer = ForestGLRenderer(GameEngine(), context)
        val glView = com.example.game.renderer.ForestGLSurfaceView(context, renderer)
        assertTrue(glView is android.view.TextureView)
        assertTrue(glView.isOpaque)

        renderer.reportSurfaceDiagnostic("Test EGL warning")
        composeTestRule.setContent {
            LastForestTheme {
                GameplayScreen(
                    phase = GamePhase.PLAYING,
                    liveScore = 5,
                    profile = PlayerProfileEntity(),
                    isGyroAvailable = false,
                    liveGyroTilt = 0f,
                    lastRunSummary = null,
                    glRenderer = renderer,
                    onLeftHoldChanged = {},
                    onRightHoldChanged = {},
                    onPauseClick = {},
                    onResumeClick = {},
                    onRestartClick = {},
                    onSettingsClick = {},
                    onHistoryClick = {},
                    onHomeClick = {},
                    onToggleSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        if (BuildConfig.DEBUG) {
            composeTestRule.onNodeWithTag("dev_render_diagnostic").assertIsDisplayed()
        }
    }

    @Test
    fun `repository earns Forest Points 1-to-1, unlocks shop items persistently, and resets cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LastForestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(db.lastForestDao())
            repo.completeOnboarding("Ranger", ControlMode.BUTTONS)

            // Cannot purchase before earning points
            val denied = repo.purchaseOrSelectTheme(GameTheme.GREEN_DAYLIGHT)
            assertTrue(denied is ShopPurchaseResult.InsufficientPoints)

            // Pass 3,800 trees -> earn 3,800 Forest Points
            val summary = repo.recordCompletedRun(
                score = 3800,
                survivalDurationMs = 250_000L,
                themeUsed = GameTheme.DARK_SPOOKY,
                controlModeUsed = ControlMode.BUTTONS
            )
            assertTrue(summary.isNewRecord)
            assertEquals(3800, summary.forestPointsEarned)
            assertEquals(3800, summary.totalForestPoints)
            assertTrue(summary.newlyUnlockedAchievements.contains(Achievement.FIRST_100_TREES))

            // Purchase Village Life theme (800 pts) -> 3,000 left
            val buyTheme = repo.purchaseOrSelectTheme(GameTheme.GREEN_DAYLIGHT)
            assertTrue(buyTheme is ShopPurchaseResult.PurchasedAndEquipped)

            // Purchase Level 2 Night Runner (1,500 pts) -> 1,500 left
            val buySkin = repo.purchaseOrSelectCosmetic(CharacterCosmetic.NIGHT_WANDERER)
            assertTrue(buySkin is ShopPurchaseResult.PurchasedAndEquipped)

            // Purchase Amber Road Sparks effect (1,200 pts) -> 300 left
            val buyEffect = repo.purchaseOrSelectEffect(RunnerEffect.EMERALD_FIREFLIES)
            assertTrue(buyEffect is ShopPurchaseResult.PurchasedAndEquipped)

            val profile = repo.profileFlow.first()
            assertEquals(300, profile.forestPoints)
            assertEquals(GameTheme.GREEN_DAYLIGHT.id, profile.selectedThemeId)
            assertEquals(CharacterCosmetic.NIGHT_WANDERER.id, profile.selectedCosmeticId)
            assertEquals(RunnerEffect.EMERALD_FIREFLIES.id, profile.selectedEffectId)
            assertTrue(repo.unlockedThemeIds(profile).contains(GameTheme.GREEN_DAYLIGHT.id))
            assertTrue(repo.unlockedCosmeticIds(profile).contains(CharacterCosmetic.NIGHT_WANDERER.id))
            assertTrue(repo.unlockedEffectIds(profile).contains(RunnerEffect.EMERALD_FIREFLIES.id))

            // Re-equipping already unlocked item costs 0
            val reEquip = repo.purchaseOrSelectTheme(GameTheme.DARK_SPOOKY)
            assertTrue(reEquip is ShopPurchaseResult.EquippedExisting)
            assertEquals(300, repo.profileFlow.first().forestPoints)

            repo.resetAllProgress()
            val afterReset = repo.profileFlow.first()
            assertEquals(0, afterReset.personalBest)
            assertEquals(0, afterReset.forestPoints)
            assertTrue(repo.historyFlow.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `database migration 1 to 2 preserves existing stats and converts trees into Forest Points`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test.db"
        context.deleteDatabase(dbName)

        // Create a real v1 database file with existing player data
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS player_profile (
                                id INTEGER NOT NULL PRIMARY KEY,
                                playerName TEXT NOT NULL,
                                personalBest INTEGER NOT NULL,
                                totalGamesPlayed INTEGER NOT NULL,
                                totalTreesPassed INTEGER NOT NULL,
                                longestSurvivalMs INTEGER NOT NULL,
                                totalTimePlayedMs INTEGER NOT NULL,
                                selectedThemeId TEXT NOT NULL,
                                selectedCosmeticId TEXT NOT NULL,
                                controlModeId TEXT NOT NULL,
                                gyroSensitivity REAL NOT NULL,
                                gyroCalibrationOffset REAL NOT NULL,
                                graphicsQualityId TEXT NOT NULL,
                                musicEnabled INTEGER NOT NULL,
                                sfxEnabled INTEGER NOT NULL,
                                musicVolume REAL NOT NULL,
                                sfxVolume REAL NOT NULL,
                                hasCompletedOnboarding INTEGER NOT NULL,
                                reviewRequested INTEGER NOT NULL,
                                unlockedAchievementsCsv TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS run_history (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                playerName TEXT NOT NULL,
                                timestampMillis INTEGER NOT NULL,
                                score INTEGER NOT NULL,
                                survivalDurationMs INTEGER NOT NULL,
                                personalBestAtRun INTEGER NOT NULL,
                                themeId TEXT NOT NULL,
                                controlModeId TEXT NOT NULL,
                                isNewRecord INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO player_profile VALUES (
                                1, 'Veteran', 92, 12, 1350, 88000, 500000,
                                'green_daylight', 'forest_emerald', 'buttons',
                                1.25, 0.0, 'high', 1, 1, 0.7, 0.85, 1, 0, 'first_100_trees'
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, LastForestDatabase::class.java, dbName)
            .addMigrations(
                LastForestDatabase.MIGRATION_1_2,
                LastForestDatabase.MIGRATION_2_3,
                LastForestDatabase.MIGRATION_3_4
            )
            .allowMainThreadQueries()
            .build()
        try {
            val profile = migratedDb.lastForestDao().getProfileOnce()!!
            assertEquals("Veteran", profile.playerName)
            assertEquals(92, profile.personalBest)
            assertEquals(1350, profile.totalTreesPassed)
            assertEquals(1350, profile.forestPoints)
            assertEquals("sunny", profile.weatherModeId)
            assertEquals("auto", profile.timeOfDayModeId)
            assertEquals("adventure", profile.audioModeId)
            assertEquals(0, profile.totalCoins)
            assertTrue(profile.unlockedThemesCsv.contains("green_daylight"))
            assertTrue(profile.unlockedThemesCsv.contains("dark_spooky"))
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `bundled explorer_male glb contains valid GLB v2 header, 65 joints, 4 meshes, 3 materials, 6 textures, and 8 animations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = context.assets.open("models/explorer_male.glb").use { it.readBytes() }
        assertTrue("GLB should be substantial real asset (>500KB)", bytes.size > 500_000)

        val bb = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        assertEquals("Valid GLB magic", 0x46546C67, bb.int)
        assertEquals("Valid GLB version 2", 2, bb.int)
        val totalLen = bb.int
        assertEquals(bytes.size, totalLen)

        val jsonLen = bb.int
        val jsonType = bb.int
        assertEquals("First chunk must be JSON", 0x4E4F534A, jsonType)
        val jsonBytes = ByteArray(jsonLen)
        bb.get(jsonBytes)
        val json = org.json.JSONObject(String(jsonBytes, Charsets.UTF_8))

        assertEquals(4, json.getJSONArray("meshes").length())
        assertEquals(1, json.getJSONArray("skins").length())
        assertEquals(65, json.getJSONArray("skins").getJSONObject(0).getJSONArray("joints").length())
        assertEquals(6, json.getJSONArray("textures").length())

        val materials = json.getJSONArray("materials")
        val matNames = (0 until materials.length()).map { materials.getJSONObject(it).getString("name") }.toSet()
        assertTrue(matNames.containsAll(setOf("MI_Explorer_Body", "MI_Explorer_Eyes", "MI_Explorer_Hair")))

        val anims = json.getJSONArray("animations")
        val animNames = (0 until anims.length()).map { anims.getJSONObject(it).getString("name") }.toSet()
        val expectedClips = setOf(
            "Idle_Loop",
            "Jog_Fwd_Loop",
            "Sprint_Loop",
            "Jump_Start",
            "Jump_Loop",
            "Jump_Land",
            "Crouch_Fwd_Loop",
            "Death01"
        )
        assertEquals(expectedClips, animNames)
    }

    @Test
    fun `bundled Poly Haven CC0 PBR textures exist and are non-empty in assets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expectedFiles = listOf(
            "bark_brown_diff.jpg",
            "bark_brown_nor.jpg",
            "forest_floor_diff.jpg",
            "forest_floor_nor.jpg",
            "mud_leaves_diff.jpg",
            "mud_leaves_nor.jpg",
            "mossy_rock_diff.jpg",
            "mossy_rock_nor.jpg",
            "forest_leaves_diff.jpg",
            "forest_leaves_nor.jpg"
        )
        val actual = context.assets.list("textures")?.toSet().orEmpty()
        for (name in expectedFiles) {
            assertTrue("Missing texture asset textures/$name", actual.contains(name))
            val len = context.assets.open("textures/$name").use { it.readBytes().size }
            assertTrue("Texture textures/$name should be non-empty (>10KB)", len > 10_000)
        }
    }
}
