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
    fun `home screen displays subtitle, coins pill, controls, and no Forest Points pill`() {
        composeTestRule.setContent {
            LastForestTheme {
                HomeScreen(
                    profile = PlayerProfileEntity(playerName = "Scout", totalCoins = 1450),
                    isGyroAvailable = true,
                    onPlayClick = {},
                    onThemesClick = {},
                    onHistoryClick = {},
                    onSettingsClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_control_buttons").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_control_gyroscope").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_points_pill").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_coins_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_weather_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lighting_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_audio_mode_chip").assertIsDisplayed()
        composeTestRule.onNodeWithText("1450 Coins").assertIsDisplayed()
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
            coinsEarned = 75,
            totalCoins = 545,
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
            coinsEarned = 40,
            totalCoins = 880,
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
    fun `forest shop uses Coins-only economy, shows 3D showroom buttons, and confirms purchases`() {
        var boughtTheme: GameTheme? = null
        var previewedCosmetic: CharacterCosmetic? = null
        composeTestRule.setContent {
            LastForestTheme {
                com.example.game.ui.screens.ThemesScreen(
                    profile = PlayerProfileEntity(totalCoins = 5000),
                    onSelectOrBuyTheme = { boughtTheme = it },
                    onSelectOrBuyCosmetic = {},
                    onSelectOrBuyEffect = {},
                    onOpenShowroom = { previewedCosmetic = it },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_points_balance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("themes_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shop_tab_effects").assertDoesNotExist()
        composeTestRule.onNodeWithText("5000 Coins").assertIsDisplayed()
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
        composeTestRule.onNodeWithTag("open_showroom_banner_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cosmetic_forest_emerald").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_3d_forest_emerald").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CharacterCosmetic.FOREST_EXPLORER, previewedCosmetic)

        composeTestRule.onNodeWithTag("shop_characters_grid")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("cosmetic_guardian_forest"))
        composeTestRule.onNodeWithTag("cosmetic_guardian_forest").assertIsDisplayed()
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
    fun `repository uses Coins-only economy, guards double-charging, unlocks shop items persistently, and resets cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LastForestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GameRepository(db.lastForestDao())
            repo.completeOnboarding("Ranger", ControlMode.BUTTONS)

            // Cannot purchase before earning coins
            val denied = repo.purchaseOrSelectTheme(GameTheme.GREEN_DAYLIGHT)
            assertTrue(denied is ShopPurchaseResult.InsufficientCoins)

            // Complete a run earning 400 Coins
            val summary = repo.recordCompletedRun(
                score = 150,
                survivalDurationMs = 95_000L,
                themeUsed = GameTheme.DARK_SPOOKY,
                controlModeUsed = ControlMode.BUTTONS,
                coinsEarned = 400,
                distanceMeters = 620
            )
            assertTrue(summary.isNewRecord)
            assertEquals(400, summary.coinsEarned)
            assertEquals(400, summary.totalCoins)
            assertTrue(summary.newlyUnlockedAchievements.contains(Achievement.FIRST_100_TREES))

            // Purchase Village Life theme (80 coins) -> 320 left
            val buyTheme = repo.purchaseOrSelectTheme(GameTheme.GREEN_DAYLIGHT)
            assertTrue(buyTheme is ShopPurchaseResult.PurchasedAndEquipped)

            // Purchase Level 2 Maya (120 coins) -> 200 left
            val buySkin = repo.purchaseOrSelectCosmetic(CharacterCosmetic.NIGHT_WANDERER)
            assertTrue(buySkin is ShopPurchaseResult.PurchasedAndEquipped)

            // Purchase Amber Trail effect (90 coins) -> 110 left
            val buyEffect = repo.purchaseOrSelectEffect(RunnerEffect.EMERALD_FIREFLIES)
            assertTrue(buyEffect is ShopPurchaseResult.PurchasedAndEquipped)

            val profile = repo.profileFlow.first()
            assertEquals(110, profile.totalCoins)
            assertEquals(GameTheme.GREEN_DAYLIGHT.id, profile.selectedThemeId)
            assertEquals(CharacterCosmetic.NIGHT_WANDERER.id, profile.selectedCosmeticId)
            assertEquals(RunnerEffect.EMERALD_FIREFLIES.id, profile.selectedEffectId)
            assertTrue(repo.unlockedThemeIds(profile).contains(GameTheme.GREEN_DAYLIGHT.id))
            assertTrue(repo.unlockedCosmeticIds(profile).contains(CharacterCosmetic.NIGHT_WANDERER.id))
            assertTrue(repo.unlockedEffectIds(profile).contains(RunnerEffect.EMERALD_FIREFLIES.id))

            // Re-equipping already unlocked item costs 0 (no double charging)
            val reEquip = repo.purchaseOrSelectTheme(GameTheme.GREEN_DAYLIGHT)
            assertTrue(reEquip is ShopPurchaseResult.EquippedExisting)
            assertEquals(110, repo.profileFlow.first().totalCoins)

            repo.resetAllProgress()
            val afterReset = repo.profileFlow.first()
            assertEquals(0, afterReset.personalBest)
            assertEquals(0, afterReset.totalCoins)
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

    @Test
    fun `all 4 bundled CC0 character GLB models exist with valid GLB v2 header`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expectedModels = listOf(
            "explorer_male.glb",
            "female_adventurer.glb",
            "female_alt.glb",
            "male_runner.glb"
        )
        val actual = context.assets.list("models")?.toSet().orEmpty()
        for (modelFile in expectedModels) {
            assertTrue("Missing character GLB models/$modelFile", actual.contains(modelFile))
            val bytes = context.assets.open("models/$modelFile").use { it.readBytes() }
            assertTrue("GLB $modelFile should be substantial (>500KB)", bytes.size > 500_000)
            val bb = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            assertEquals("Valid GLB magic for $modelFile", 0x46546C67, bb.int)
            assertEquals("Valid GLB v2 for $modelFile", 2, bb.int)
            assertEquals("Total size matches header for $modelFile", bytes.size, bb.int)
        }
        // Every CharacterCosmetic maps to one of the bundled GLB files
        for (cosmetic in CharacterCosmetic.entries) {
            assertTrue(
                "Cosmetic ${cosmetic.id} references missing model ${cosmetic.modelAssetFile}",
                actual.contains(cosmetic.modelAssetFile)
            )
        }
    }

    @Test
    fun `graphics quality tiers Low, Medium, and High have distinct rendering settings`() {
        val low = com.example.game.model.GraphicsQuality.LOW
        val med = com.example.game.model.GraphicsQuality.MEDIUM
        val high = com.example.game.model.GraphicsQuality.HIGH

        assertTrue("LOW should disable shadows", !low.shadowsEnabled)
        assertTrue("MEDIUM should enable shadows", med.shadowsEnabled)
        assertTrue("HIGH should enable shadows", high.shadowsEnabled)

        assertTrue("Draw distance should strictly increase LOW < MEDIUM < HIGH", low.drawDistance < med.drawDistance && med.drawDistance < high.drawDistance)
        assertTrue("Outer forest count should strictly increase LOW < MEDIUM < HIGH", low.outerForestCount < med.outerForestCount && med.outerForestCount < high.outerForestCount)
        assertTrue("Particle scale should strictly increase LOW < MEDIUM < HIGH", low.particleScale < med.particleScale && med.particleScale < high.particleScale)
        assertTrue("Prop detail tier should strictly increase LOW < MEDIUM < HIGH", low.propDetailTier < med.propDetailTier && med.propDetailTier < high.propDetailTier)
        assertTrue("HIGH should enable trilinear/high-quality filtering", high.highQualityFiltering && !low.highQualityFiltering && !med.highQualityFiltering)
    }

    @Test
    fun `pause freezes renderer simulation and audio engine without advancing game state`() {
        val engine = GameEngine()
        engine.startNewRun()
        val renderer = ForestGLRenderer(engine)
        val audio = com.example.game.audio.ProceduralAudioEngine()

        // Advance gameplay briefly before pausing
        repeat(20) { engine.stepGameplay(1f / 60f) }
        val snapBeforePause = engine.snapshot()

        // Simulate pausing
        renderer.isSimulationPaused = true
        renderer.isGameplayActive = false
        audio.setGameplayPaused(true)

        assertTrue("Audio must report paused during pause state", audio.isAudioPaused())
        assertTrue("Renderer simulation must be paused", renderer.isSimulationPaused)
        assertEquals("Distance must remain unchanged while paused", snapBeforePause.distanceMeters, engine.snapshot().distanceMeters)
        assertEquals("Score must remain unchanged while paused", snapBeforePause.score, engine.snapshot().score)

        // Simulate resuming
        renderer.isSimulationPaused = false
        renderer.isGameplayActive = true
        audio.setGameplayPaused(false)

        assertTrue("Audio must unpause on resume", !audio.isAudioPaused())
        repeat(20) { engine.stepGameplay(1f / 60f) }
        assertTrue("Distance must advance after resume", engine.snapshot().distanceMeters > snapBeforePause.distanceMeters)
    }

    @Test
    fun `warm forest synthesizer produces non-silent, finite, non-clipping audio in Adventure and Relax modes`() {
        val synth = com.example.game.audio.ForestMusicSynthesizer()
        val chunk = ShortArray(2048)

        for (mode in listOf(com.example.game.model.AudioMode.ADVENTURE, com.example.game.model.AudioMode.RELAX)) {
            for (weather in listOf(com.example.game.model.WeatherMode.SUNNY, com.example.game.model.WeatherMode.RAIN)) {
                var peak = 0
                var sumAbs = 0L
                repeat(8) {
                    synth.renderChunk(
                        out = chunk,
                        theme = GameTheme.DARK_SPOOKY,
                        mode = mode,
                        weather = weather,
                        targetIntensity = 0.4f,
                        volume = 0.8f
                    )
                    for (s in chunk) {
                        val a = kotlin.math.abs(s.toInt())
                        if (a > peak) peak = a
                        sumAbs += a
                    }
                }
                val avg = sumAbs.toDouble() / (chunk.size * 8)
                assertTrue("$mode / $weather must produce audible output (avg=$avg)", avg > 20.0)
                assertTrue("$mode / $weather must stay below hard clipping (peak=$peak)", peak < (Short.MAX_VALUE * 0.99).toInt())
            }
        }
    }

    @Test
    fun `character showroom state rotates cleanly 360 degrees and toggles renderer mode`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.game.ui.LastForestViewModel(app)

        vm.openShowroom(CharacterCosmetic.NIGHT_WANDERER)
        assertEquals(com.example.game.ui.MenuOverlay.SHOWROOM, vm.uiState.value.activeOverlay)
        assertEquals(CharacterCosmetic.NIGHT_WANDERER, vm.uiState.value.showroomCosmetic)
        assertTrue("Renderer should enter showroom mode", vm.glRenderer.isShowroomMode)

        vm.rotateShowroom(400f)
        val wrapped = vm.uiState.value.showroomYawDeg
        assertTrue("Yaw should wrap within 0..360, got $wrapped", wrapped in 0f..360f)

        vm.rotateShowroom(-500f)
        val wrappedNeg = vm.uiState.value.showroomYawDeg
        assertTrue("Negative yaw should wrap within 0..360, got $wrappedNeg", wrappedNeg in 0f..360f)

        vm.resetShowroomRotation()
        assertEquals(180f, vm.uiState.value.showroomYawDeg, 0.01f)

        vm.closeOverlay()
        assertEquals(com.example.game.ui.MenuOverlay.NONE, vm.uiState.value.activeOverlay)
        assertTrue("Closing showroom must exit showroom renderer mode", !vm.glRenderer.isShowroomMode)
    }

    @Test
    fun `no character has unwanted backpack enabled and legacy forestPoints migrate into Coins`() = runTest {
        for (cosmetic in CharacterCosmetic.entries) {
            assertTrue("Character ${cosmetic.id} must not enable backpack", !cosmetic.hasBackpack)
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LastForestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.lastForestDao().upsertProfile(PlayerProfileEntity(totalCoins = 120, forestPoints = 250))
            val repo = GameRepository(db.lastForestDao())
            val migrated = repo.ensureProfileExists()
            assertEquals("Legacy forestPoints must merge into totalCoins", 370, migrated.totalCoins)
            assertEquals("Legacy forestPoints must be zeroed after merge", 0, migrated.forestPoints)
        } finally {
            db.close()
        }
    }

    @Test
    fun `synthesizer produces distinct audio between Adventure vs Relax and across different worlds`() {
        val advDark = ShortArray(2048 * 4)
        val relDark = ShortArray(2048 * 4)
        val advNeon = ShortArray(2048 * 4)
        val chunk = ShortArray(2048)

        fun capture(target: ShortArray, theme: GameTheme, mode: com.example.game.model.AudioMode) {
            val s = com.example.game.audio.ForestMusicSynthesizer()
            for (b in 0 until 4) {
                s.renderChunk(chunk, theme, mode, com.example.game.model.WeatherMode.SUNNY, 0.5f, 0.8f)
                System.arraycopy(chunk, 0, target, b * 2048, 2048)
            }
        }
        capture(advDark, GameTheme.DARK_SPOOKY, com.example.game.model.AudioMode.ADVENTURE)
        capture(relDark, GameTheme.DARK_SPOOKY, com.example.game.model.AudioMode.RELAX)
        capture(advNeon, GameTheme.CYBERPUNK, com.example.game.model.AudioMode.ADVENTURE)

        fun meanAbsDiff(a: ShortArray, b: ShortArray): Double {
            var sum = 0.0
            for (i in a.indices) sum += kotlin.math.abs(a[i].toInt() - b[i].toInt())
            return sum / a.size
        }
        assertTrue(
            "Adventure and Relax must produce noticeably different waveforms",
            meanAbsDiff(advDark, relDark) > 50.0
        )
        assertTrue(
            "Different worlds must produce distinct music variations",
            meanAbsDiff(advDark, advNeon) > 50.0
        )
    }

    @Test
    @Config(qualifiers = "w840dp-h412dp-land")
    fun `records screen renders Close button cleanly and triggers onBack`() {
        var closed = false
        composeTestRule.setContent {
            LastForestTheme {
                com.example.game.ui.screens.HistoryStatsScreen(
                    profile = PlayerProfileEntity(playerName = "Scout", personalBest = 42),
                    history = emptyList(),
                    onBack = { closed = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_close_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Records Close button should invoke onBack", closed)
    }
}
