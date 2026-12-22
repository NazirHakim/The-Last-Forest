package com.example

import com.example.game.engine.CollisionDetector
import com.example.game.engine.DifficultyProgression
import com.example.game.engine.GameEngine
import com.example.game.engine.GameEngineListener
import com.example.game.engine.PlayerController
import com.example.game.engine.TreeGenerator
import com.example.game.model.ControlMode
import com.example.game.model.DifficultyStage
import com.example.game.model.TreeVariant
import com.example.game.renderer.ForestGLRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class GameEngineTest {

    @Test
    fun `speed progression ramps smoothly from Speed 1 to Speed 6 with lively start and fair gaps`() {
        assertEquals(DifficultyStage.STAGE_1_ENTRANCE, DifficultyProgression.stageFor(0f, 0))
        assertEquals("Speed 1", DifficultyProgression.stageFor(0f, 0).speedLabel)
        assertEquals(DifficultyStage.STAGE_2_DEEP_FOREST, DifficultyProgression.stageFor(60f, 20))
        assertEquals(DifficultyStage.STAGE_3_DARK_WOODS, DifficultyProgression.stageFor(120f, 40))
        assertEquals(DifficultyStage.STAGE_4_FORBIDDEN, DifficultyProgression.stageFor(190f, 60))
        assertEquals(DifficultyStage.STAGE_5_NIGHTMARE, DifficultyProgression.stageFor(270f, 90))
        assertEquals(DifficultyStage.STAGE_6_OVERDRIVE, DifficultyProgression.stageFor(360f, 120))
        assertEquals("Speed 6", DifficultyStage.STAGE_6_OVERDRIVE.title)

        val s0 = DifficultyProgression.forwardSpeed(0f, score = 0)
        val s60 = DifficultyProgression.forwardSpeed(60f, score = 40)
        val s180 = DifficultyProgression.forwardSpeed(180f, score = 120)
        val s400 = DifficultyProgression.forwardSpeed(400f, score = 300)

        assertTrue("Starting speed should be engaging (~12.8 m/s), got $s0", s0 in 12.5f..13.2f)
        assertTrue(s0 < s60)
        assertTrue(s60 < s180)
        assertTrue(s180 < s400)
        assertTrue("Max speed should stay reaction-friendly", DifficultyProgression.forwardSpeed(2000f, score = 1000) <= 28.6f)

        val initialGapSeconds = DifficultyProgression.spawnDistanceInterval(0f, 0) / s0
        assertTrue("Opening wave cadence should give >=1.6s reaction time, got $initialGapSeconds", initialGapSeconds >= 1.6f)

        assertTrue(DifficultyProgression.maxTreesPerWave(0f, score = 200) > DifficultyProgression.maxTreesPerWave(0f, score = 0))
        assertTrue(DifficultyProgression.maxTreesPerWave(1000f, score = 1000) <= 2)
        assertTrue(DifficultyProgression.spawnDistanceInterval(0f, score = 200) < DifficultyProgression.spawnDistanceInterval(0f, score = 0))
        assertTrue(DifficultyProgression.safeCorridorHalfWidth(1800f, score = 900) >= 1.35f)
    }

    @Test
    fun `left and right controls project onto screen-left and screen-right consistently`() {
        val controller = PlayerController()
        // Hold Left button
        repeat(30) {
            controller.update(0.016f, 16f, ControlMode.BUTTONS, leftHeld = true, rightHeld = false, gyroTiltNormalized = 0f)
        }
        assertTrue("Logical left input should yield negative logical X", controller.x < 0f)

        // Camera at (0, 2.72, -5.15) looking at (0, 1.48, +22) with up (0, 1, 0):
        // View-space X basis is forward x up = (0,0,+1) x (0,+1,0) = (-1, 0, 0).
        // Therefore viewX = dot(worldPos, (-1, 0, 0)) = -worldX.
        // Screen-left requires viewX < 0!
        val leftWorldX = ForestGLRenderer.toWorldX(controller.x)
        val leftViewX = -leftWorldX
        assertTrue("Left movement must project to negative view-space X (screen LEFT)", leftViewX < 0f)

        // Reset and hold Right button
        controller.reset()
        repeat(30) {
            controller.update(0.016f, 16f, ControlMode.BUTTONS, leftHeld = false, rightHeld = true, gyroTiltNormalized = 0f)
        }
        val rightWorldX = ForestGLRenderer.toWorldX(controller.x)
        val rightViewX = -rightWorldX
        assertTrue("Right movement must project to positive view-space X (screen RIGHT)", rightViewX > 0f)

        // Gyroscope left tilt (< 0) and right tilt (> 0) match the same direction
        controller.reset()
        repeat(30) {
            controller.update(0.016f, 16f, ControlMode.GYROSCOPE, leftHeld = false, rightHeld = false, gyroTiltNormalized = -0.8f)
        }
        assertTrue(-ForestGLRenderer.toWorldX(controller.x) < 0f)
    }

    @Test
    fun `player controller moves smoothly without teleportation and stays bounded`() {
        val controller = PlayerController()
        var prevX = controller.x
        repeat(60) {
            controller.update(0.016f, 16f, ControlMode.BUTTONS, leftHeld = true, rightHeld = false, gyroTiltNormalized = 0f)
            val delta = abs(controller.x - prevX)
            assertTrue("Expected smooth movement without teleportation, delta=$delta", delta <= PlayerController.MAX_LATERAL_SPEED * 0.016f + 0.01f)
            prevX = controller.x
        }
        assertTrue(controller.x >= -PlayerController.MAX_X)
        assertTrue(controller.x < -1.5f)

        val cycleBefore = controller.runCycle
        repeat(90) {
            controller.update(0.016f, 18f, ControlMode.GYROSCOPE, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0.85f)
        }
        assertTrue(controller.x > 1.0f)
        assertTrue(controller.x <= PlayerController.MAX_X)
        assertNotEquals(cycleBefore, controller.runCycle)
    }

    @Test
    fun `trees approach from horizon, pass player, recycle cleanly, and keep passable route through Stage 5`() {
        val gen = TreeGenerator(random = Random(2026))
        gen.resetAndSeedInitialForest()

        val seenVariants = mutableSetOf<TreeVariant>()
        var observedHorizonSpawn = false
        var observedRecycle = false

        var simTime = 0f
        var simScore = 0
        while (simTime < 950f) {
            val dt = 0.05f
            val speed = DifficultyProgression.forwardSpeed(simTime, simScore)
            val activeBefore = gen.pool.count { it.active && it.z < -8f }
            gen.update(speed * dt, simTime, simScore)
            val activeAfter = gen.pool.count { it.active && it.z < -8f }
            if (activeBefore > activeAfter) observedRecycle = true

            for (tree in gen.pool) {
                if (tree.active && !tree.isDecorativeBorder) {
                    seenVariants.add(tree.variant)
                    if (tree.z > 80f) observedHorizonSpawn = true
                    if (tree.z < -0.6f && !tree.passed) {
                        tree.passed = true
                        simScore++
                    }
                }
            }

            val nearbyTrees = gen.pool.filter { it.active && !it.isDecorativeBorder && it.z in -0.5f..2.5f }
            if (nearbyTrees.isNotEmpty()) {
                var foundSafeSpot = false
                var probeX = -PlayerController.MAX_X
                while (probeX <= PlayerController.MAX_X) {
                    if (CollisionDetector.findCollision(probeX, 0f, nearbyTrees) == null) {
                        foundSafeSpot = true
                        break
                    }
                    probeX += 0.22f
                }
                assertTrue("Expected passable route at t=$simTime score=$simScore", foundSafeSpot)
            }
            simTime += dt
        }

        assertTrue("Expected trees spawning near horizon", observedHorizonSpawn)
        assertTrue("Expected trees recycling behind camera", observedRecycle)
        assertTrue("Expected multiple tree silhouettes over long run", seenVariants.size >= 4)
        assertEquals("Pool size must remain fixed with zero allocations", 160, gen.pool.size)
    }

    @Test
    fun `game engine scores trees once on pass and triggers collision then game over`() {
        val engine = GameEngine(treeGenerator = TreeGenerator(random = Random(99)))
        var passedEvents = 0
        var collided = false
        var deathDone = false

        engine.setListener(object : GameEngineListener {
            override fun onTreePassed(newScore: Int) { passedEvents++ }
            override fun onFootstep() = Unit
            override fun onPlayerCollided(finalScore: Int, survivalMs: Long) { collided = true }
            override fun onDeathAnimationFinished(finalScore: Int, survivalMs: Long) { deathDone = true }
        })

        engine.startNewRun()
        engine.trees.forEach { it.reset() }
        engine.trees[0].apply {
            active = true
            isDecorativeBorder = false
            x = 3.5f
            z = 1.5f
            trunkRadius = 0.45f
        }
        engine.trees[1].apply {
            active = true
            isDecorativeBorder = false
            x = 0f
            z = 9.0f
            trunkRadius = 0.50f
        }

        repeat(15) { engine.stepGameplay(0.03f) }
        assertEquals(1, engine.score)
        assertEquals(1, passedEvents)
        assertFalse(collided)

        repeat(40) {
            if (!collided) engine.stepGameplay(0.03f)
        }
        assertTrue("Expected collision with centered tree", collided)
        assertTrue(engine.isDying)

        repeat(40) { engine.stepGameplay(0.03f) }
        assertTrue("Expected death animation completion", deathDone)
        assertFalse(engine.isRunning)
    }

    @Test
    fun `collision detector ignores decorative border trees`() {
        val engine = GameEngine()
        engine.startNewRun()
        engine.trees.forEach { it.reset() }
        engine.trees[0].apply {
            active = true
            isDecorativeBorder = true
            x = 0f
            z = 0f
            trunkRadius = 1.0f
        }
        assertNull(CollisionDetector.findCollision(0f, 0f, engine.trees))

        engine.trees[0].isDecorativeBorder = false
        assertNotNull(CollisionDetector.findCollision(0f, 0f, engine.trees))
    }

    @Test
    fun `v3 botanical trees, environment props, lofted wanderer meshes, and realistic biomes build cleanly`() {
        val trees = listOf(
            com.example.game.renderer.MeshFactory.buildPineBotanicalTree(),
            com.example.game.renderer.MeshFactory.buildOakBotanicalTree(),
            com.example.game.renderer.MeshFactory.buildCypressBotanicalTree(),
            com.example.game.renderer.MeshFactory.buildTwinTrunkBotanicalTree(),
            com.example.game.renderer.MeshFactory.buildDeadwoodBotanicalTree()
        )
        for (tree in trees) {
            assertTrue(tree.barkMesh.vertexCount > 100)
            assertTrue(tree.canopyMesh.vertexCount > 12)
        }
        assertTrue(com.example.game.renderer.MeshFactory.buildGroundMesh().vertexCount > 100)
        assertTrue(com.example.game.renderer.MeshFactory.buildFernClusterMesh().vertexCount >= 36)
        assertTrue(com.example.game.renderer.MeshFactory.buildFallenLogMesh().vertexCount > 40)
        assertTrue(com.example.game.renderer.MeshFactory.buildBoulderMesh().vertexCount > 40)
        assertTrue(com.example.game.renderer.MeshFactory.buildWandererJacketTorso().vertexCount > 150)
        assertTrue(com.example.game.renderer.MeshFactory.buildWandererHoodHead().vertexCount > 120)
        assertTrue(com.example.game.renderer.MeshFactory.buildWandererBackpack().vertexCount > 120)

        for (theme in com.example.game.model.GameTheme.entries) {
            assertFalse(theme.displayName.contains("8-Bit", ignoreCase = true))
            assertFalse(theme.displayName.contains("Cartoon", ignoreCase = true))
        }

        // Verify World 1 (Moonlit Ancient Forest) maintains non-crushed luminance contrast
        val world1 = com.example.game.model.GameTheme.DARK_SPOOKY
        val skyBottomBlue = (world1.skyBottomColor and 0xFFL).toInt()
        val pathRed = ((world1.pathColor shr 16) and 0xFFL).toInt()
        val trunkRed = ((world1.trunkColor shr 16) and 0xFFL).toInt()
        assertTrue("Sky horizon must not be crushed black", skyBottomBlue >= 0x35)
        assertTrue("Forest path must be clearly distinguishable", pathRed >= 0x45)
        assertTrue("Tree bark must have visible tone", trunkRed >= 0x50)

        val renderer = com.example.game.renderer.ForestGLRenderer(GameEngine())
        assertNull(renderer.diagnosticMessage)
    }

    @Test
    fun `young hooded runner kinematics enforce forward lean, forward elbows, and backward knees`() {
        var sawAlternatingHip = false
        for (i in 0 until 64) {
            val phase = i * 0.25f
            val pose = com.example.game.renderer.YoungRunnerKinematics.solve(phase, isDying = false, deathProgress = 0f)
            assertTrue("Torso must lean forward (+X -> +Z), got ${pose.torsoLeanDeg}", pose.torsoLeanDeg > 8f)
            assertTrue("Left elbow must bend forward (<0), got ${pose.leftElbowDeg}", pose.leftElbowDeg < -60f)
            assertTrue("Right elbow must bend forward (<0), got ${pose.rightElbowDeg}", pose.rightElbowDeg < -60f)
            assertTrue("Left knee must bend backward (>=0), got ${pose.leftKneeDeg}", pose.leftKneeDeg >= 0f)
            assertTrue("Right knee must bend backward (>=0), got ${pose.rightKneeDeg}", pose.rightKneeDeg >= 0f)
            assertTrue("Hip height stays grounded", pose.hipY in 0.60f..0.80f)
            if (pose.leftHipDeg * pose.rightHipDeg < -100f) sawAlternatingHip = true
        }
        assertTrue("Expected natural alternating leg swing", sawAlternatingHip)
    }

    @Test
    fun `world-locked road segments recycle seamlessly with zero gaps or overlaps`() {
        val engine = GameEngine()
        engine.startNewRun()
        repeat(600) {
            engine.stepGameplay(0.033f)
            val sortedZs = engine.roadSegments.map { it.z }.sorted()
            for (i in 0 until sortedZs.lastIndex) {
                val gap = sortedZs[i + 1] - sortedZs[i]
                assertEquals(
                    "Road segments must stay seamlessly contiguous",
                    GameEngine.ROAD_SEGMENT_LENGTH,
                    gap,
                    0.01f
                )
            }
        }
        assertTrue(engine.roadSegments.maxOf { it.seedIndex } > GameEngine.ROAD_SEGMENT_COUNT)
    }

    @Test
    fun `road adventure catalog has 24 unique worlds with 3 flagship full custom 3D stages`() {
        val worlds = com.example.game.model.GameTheme.entries
        assertEquals(24, worlds.size)
        assertEquals(24, worlds.map { it.id }.toSet().size)
        assertEquals(24, worlds.map { it.worldNumber }.toSet().size)
        assertEquals(3, worlds.count { it.isFullCustomStage })

        val scenery = com.example.game.renderer.RoadSceneryFactory.buildAll()
        assertTrue(scenery.roadDeck.vertexCount >= 72)
        assertTrue(scenery.curbsAndShoulders.vertexCount >= 84)
        assertTrue(scenery.sedanCar.body.vertexCount > 150)
        assertTrue(scenery.motorcycle.body.vertexCount > 100)
        assertTrue(scenery.villageHouse.body.vertexCount > 100)
        assertTrue(scenery.cityBuilding.body.vertexCount > 100)
        assertTrue(scenery.roadBarrier.body.vertexCount > 80)

        assertTrue(scenery.cottageKit.walls.vertexCount > 36)
        assertTrue(scenery.cottageKit.roof.vertexCount > 24)
        assertTrue(scenery.cottageKit.woodTrim.vertexCount > 100)
        assertTrue(scenery.cottageKit.stoneBase.vertexCount > 80)
        assertTrue(scenery.tallHouseKit.walls.vertexCount > 36)
        assertTrue(scenery.villageShopKit.awning.vertexCount > 40)
        assertTrue(scenery.courtyardWallKit.woodGate.vertexCount > 100)
        assertTrue(scenery.utilityPoleKit.cables.vertexCount > 100)
        assertTrue(scenery.detailedSedan.trimAndTires.vertexCount > 200)
        assertTrue(scenery.detailedMotorcycle.trimAndTires.vertexCount > 200)

        val runner = com.example.game.renderer.YoungRunnerMeshFactory.buildAll()
        assertTrue(runner.torso.vertexCount > 150)
        assertTrue(runner.hoodHead.vertexCount > 150)
        assertTrue(runner.backpack.vertexCount > 150)
        assertTrue(runner.shinShoe.vertexCount > 100)
        assertTrue("Oval joint sphere mesh must be built", runner.jointSphere.vertexCount > 36)
        assertTrue("Terrain shoulders must be wide enough to prevent blue side gaps",
            com.example.game.renderer.RoadSceneryFactory.SHOULDER_OUTER_X >= 90f)
        assertTrue("Border trees must spawn outside roadside vehicles",
            TreeGenerator.BORDER_FOREST_MIN_X >= 9.0f)
        assertNotNull(com.example.game.data.LastForestDatabase.MIGRATION_2_3)
    }

    @Test
    fun `three lane stepping jump slide physics obstacle clearance and coins work cleanly`() {
        val controller = PlayerController()
        assertEquals(0, controller.laneIndex)
        controller.stepLaneLeft()
        assertEquals(-1, controller.laneIndex)
        controller.stepLaneLeft()
        assertEquals(-1, controller.laneIndex) // clamped
        controller.stepLaneRight()
        controller.stepLaneRight()
        assertEquals(1, controller.laneIndex)

        // Jump physics arc
        assertTrue(controller.triggerJump())
        assertTrue(controller.isJumping)
        repeat(10) {
            controller.update(0.02f, 14f, ControlMode.BUTTONS, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0f)
        }
        assertTrue("Runner must be airborne during jump", controller.y > 0.65f)

        // Slide fast-falls if triggered mid-air and activates slide on landing
        assertTrue(controller.triggerSlide())
        assertTrue("Fast-fall should drive negative vertical velocity", controller.vy < 0f)
        repeat(15) {
            controller.update(0.02f, 14f, ControlMode.BUTTONS, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0f)
        }
        assertFalse("Runner should have fast-fallen to ground", controller.isJumping)
        assertTrue("Slide should engage immediately on landing", controller.isSliding)

        // Low log cleared while airborne, hits while grounded
        val lowLog = com.example.game.model.TreeObstacle().apply {
            active = true
            isDecorativeBorder = false
            obstacleType = com.example.game.model.ObstacleType.LOW_LOG
            x = 0f
            z = 0f
            trunkRadius = 0.60f
        }
        assertNotNull(CollisionDetector.findCollision(0f, 0f, 0f, false, listOf(lowLog)))
        assertNull(CollisionDetector.findCollision(0f, 0.85f, 0f, false, listOf(lowLog)))

        // High branch cleared while sliding, hits while upright
        val highBranch = com.example.game.model.TreeObstacle().apply {
            active = true
            isDecorativeBorder = false
            obstacleType = com.example.game.model.ObstacleType.HIGH_BRANCH
            x = 0f
            z = 0f
            trunkRadius = 0.60f
        }
        assertNotNull(CollisionDetector.findCollision(0f, 0f, 0f, false, listOf(highBranch)))
        assertNull(CollisionDetector.findCollision(0f, 0f, 0f, true, listOf(highBranch)))

        // Coin collection & jump/slide kinematics poses + tight backpack bounds
        val engine = GameEngine(treeGenerator = TreeGenerator(random = Random(77)))
        var coinsEvent = 0
        var speedChanged = false
        engine.setListener(object : GameEngineListener {
            override fun onTreePassed(newScore: Int) = Unit
            override fun onFootstep() = Unit
            override fun onPlayerCollided(finalScore: Int, survivalMs: Long) = Unit
            override fun onDeathAnimationFinished(finalScore: Int, survivalMs: Long) = Unit
            override fun onCoinCollected(newCoinCount: Int) { coinsEvent = newCoinCount }
            override fun onSpeedTierChanged(newStage: DifficultyStage) { speedChanged = true }
        })
        engine.startNewRun()
        engine.trees.forEach { it.reset() }
        engine.coins.forEach { it.reset() }
        engine.coins[0].apply {
            active = true
            collected = false
            x = 0f
            y = 0.72f
            z = 0.8f
        }
        repeat(10) { engine.stepGameplay(0.02f) }
        assertEquals(1, engine.coinsCollected)
        assertEquals(1, coinsEvent)
        assertFalse("Speed tier listener should not fire until Speed 2", speedChanged)

        // Runner kinematics jump & slide poses and tight backpack lock
        val jumpPose = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.5f, isDying = false, deathProgress = 0f, isJumping = true, isSliding = false, slideProgress = 0f
        )
        val slidePose = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.5f, isDying = false, deathProgress = 0f, isJumping = false, isSliding = true, slideProgress = 0.5f
        )
        assertTrue(jumpPose.hipY > com.example.game.renderer.YoungRunnerKinematics.BASE_HIP_Y)
        assertTrue(slidePose.hipY < com.example.game.renderer.YoungRunnerKinematics.BASE_HIP_Y)
        assertTrue(abs(jumpPose.packBobY) <= 0.008f)
        assertTrue(abs(slidePose.packSwayDeg) <= 1.5f)
        for (i in 0 until 24) {
            val runPose = com.example.game.renderer.YoungRunnerKinematics.solve(i * 0.3f, false, 0f)
            assertTrue("Backpack bob should stay tight, got ${runPose.packBobY}", abs(runPose.packBobY) <= 0.008f)
            assertTrue("Backpack sway should stay tight, got ${runPose.packSwayDeg}", abs(runPose.packSwayDeg) <= 1.5f)
        }

        // WeatherMode & AudioMode sanity
        assertEquals(4, com.example.game.model.WeatherMode.entries.size)
        assertEquals(com.example.game.model.WeatherMode.RAIN, com.example.game.model.WeatherMode.fromId("rain"))
        assertEquals(com.example.game.model.WeatherMode.SNOW, com.example.game.model.WeatherMode.fromId("snow"))
        assertEquals(com.example.game.model.WeatherMode.WIND, com.example.game.model.WeatherMode.fromId("wind"))
        assertTrue(com.example.game.model.WeatherMode.RAIN.wetnessBoost > 0.5f)
        assertTrue(com.example.game.model.WeatherMode.SNOW.snowAmount > 0.5f)
        assertTrue(com.example.game.model.WeatherMode.WIND.windStrength > 1.0f)
        assertEquals(5, com.example.game.model.AudioMode.entries.size)
        assertEquals(com.example.game.model.AudioMode.ADVENTURE_ENERGY, com.example.game.model.AudioMode.fromId("adventure"))
        assertEquals(com.example.game.model.AudioMode.CHILL, com.example.game.model.AudioMode.fromId("chill"))
        assertEquals(com.example.game.model.AudioMode.RELAX, com.example.game.model.AudioMode.fromId("relax"))
        assertEquals(com.example.game.model.AudioMode.JAZZ, com.example.game.model.AudioMode.fromId("jazz"))
        assertEquals(com.example.game.model.AudioMode.GYM_MOTIVATION, com.example.game.model.AudioMode.fromId("gym_motivation"))
    }

    @Test
    fun `border tree clearance math prevents canopy overlap with vehicles and uses varied species`() {
        val scales = listOf(0.9f, 1.15f, 1.45f)
        for (variant in TreeVariant.entries) {
            val localRadius = TreeGenerator.canopyRadiusLocal(variant)
            assertTrue("Canopy radius for $variant must be positive", localRadius > 0.5f)
            for (scale in scales) {
                val minX = TreeGenerator.minBorderTrunkX(variant, scale, TreeGenerator.VEHICLE_OUTER_EDGE_X)
                val canopyInnerEdge = minX - localRadius * scale
                assertTrue(
                    "Canopy edge ($canopyInnerEdge) for $variant @ $scale must clear vehicle edge (${TreeGenerator.VEHICLE_OUTER_EDGE_X})",
                    canopyInnerEdge >= TreeGenerator.VEHICLE_OUTER_EDGE_X - 0.001f
                )
            }
        }

        val gen = TreeGenerator(random = Random(42))
        gen.resetAndSeedInitialForest()
        val borderTrees = gen.pool.filter { it.active && it.isDecorativeBorder }
        assertTrue("Expected populated decorative border forest", borderTrees.size >= 20)
        val borderVariants = borderTrees.map { it.variant }.toSet()
        assertTrue("Expected diverse tree species in border forest, got $borderVariants", borderVariants.size >= 4)
        for (tree in borderTrees) {
            val expectedMin = TreeGenerator.minBorderTrunkX(tree.variant, tree.widthScale, TreeGenerator.VEHICLE_OUTER_EDGE_X)
            assertTrue(
                "Border tree ${tree.variant} at x=${tree.x} must be >= $expectedMin",
                abs(tree.x) >= expectedMin - 0.05f
            )
        }
    }

    @Test
    fun `landing absorption timer activates on normal landing and skips on slide fast-fall`() {
        val controller = PlayerController()
        assertEquals(0f, controller.landingProgress, 0.0001f)

        // Normal jump -> let gravity land naturally
        assertTrue(controller.triggerJump())
        var sawLandingActive = false
        repeat(80) {
            controller.update(0.02f, 14f, ControlMode.BUTTONS, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0f)
            if (!controller.isJumping && controller.landingProgress > 0f) {
                sawLandingActive = true
            }
        }
        assertTrue("Normal touchdown should activate landingProgress", sawLandingActive)
        assertEquals("Landing timer should decay back to 0", 0f, controller.landingProgress, 0.001f)

        // Jump -> triggerSlide mid-air -> fast-fall into slide (landingProgress stays 0)
        controller.reset()
        assertEquals(0f, controller.landingProgress, 0.0001f)
        assertTrue(controller.triggerJump())
        repeat(6) {
            controller.update(0.02f, 14f, ControlMode.BUTTONS, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0f)
        }
        assertTrue(controller.triggerSlide())
        repeat(20) {
            controller.update(0.02f, 14f, ControlMode.BUTTONS, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0f)
            if (!controller.isJumping && controller.isSliding) {
                assertEquals("Fast-fall into slide must skip upright landing bounce", 0f, controller.landingProgress, 0.001f)
            }
        }
    }

    @Test
    fun `runner kinematics respond to idle breathing sprint speed landing impact turning bank and lock backpack`() {
        val idleA = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.0f,
            isDying = false,
            deathProgress = 0f,
            isJumping = false,
            isSliding = false,
            slideProgress = 0f,
            forwardSpeed = 0f,
            lateralVelocity = 0f,
            landingProgress = 0f,
            isIdle = true
        )
        val idleB = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 1.57f,
            isDying = false,
            deathProgress = 0f,
            isJumping = false,
            isSliding = false,
            slideProgress = 0f,
            forwardSpeed = 0f,
            lateralVelocity = 0f,
            landingProgress = 0f,
            isIdle = true
        )
        assertTrue("Idle pose should stay nearly upright", idleA.torsoLeanDeg in 0f..10f)
        assertNotEquals("Idle breathing should vary subtle hip/shoulder motion", idleA.hipY, idleB.hipY, 0.0001f)

        val slowRun = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.6f, isDying = false, deathProgress = 0f,
            isJumping = false, isSliding = false, slideProgress = 0f,
            forwardSpeed = 12.8f, lateralVelocity = 0f, landingProgress = 0f, isIdle = false
        )
        val fastRun = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.6f, isDying = false, deathProgress = 0f,
            isJumping = false, isSliding = false, slideProgress = 0f,
            forwardSpeed = 28.0f, lateralVelocity = 0f, landingProgress = 0f, isIdle = false
        )
        assertTrue("Higher sprint speed should increase forward torso lean", fastRun.torsoLeanDeg > slowRun.torsoLeanDeg)

        val landPose = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.6f, isDying = false, deathProgress = 0f,
            isJumping = false, isSliding = false, slideProgress = 0f,
            forwardSpeed = 14.0f, lateralVelocity = 0f, landingProgress = 0.5f, isIdle = false
        )
        assertTrue("Landing absorption should lower hip height", landPose.hipY < slowRun.hipY)
        assertTrue("Landing absorption should bend knees", landPose.leftKneeDeg > 15f && landPose.rightKneeDeg > 15f)

        val turnRightPose = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.6f, isDying = false, deathProgress = 0f,
            isJumping = false, isSliding = false, slideProgress = 0f,
            forwardSpeed = 16.0f, lateralVelocity = 10.0f, landingProgress = 0f, isIdle = false
        )
        assertTrue("Turning should apply torso bank", abs(turnRightPose.torsoBankDeg) > 1.0f)
        assertTrue("Turning should apply subtle torso yaw", abs(turnRightPose.torsoYawDeg) > 1.0f)

        for (pose in listOf(idleA, slowRun, fastRun, landPose, turnRightPose)) {
            assertTrue("Backpack bob must stay tightly locked, got ${pose.packBobY}", abs(pose.packBobY) <= 0.006f)
            assertTrue("Backpack sway must stay tightly locked, got ${pose.packSwayDeg}", abs(pose.packSwayDeg) <= 0.9f)
        }
    }

    @Test
    fun `upgraded runner kinematics provide head stabilization, ankle articulation, asymmetry, and smooth blending`() {
        val runA = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.0f, isDying = false, deathProgress = 0f,
            isJumping = false, isSliding = false, slideProgress = 0f,
            forwardSpeed = 16.0f, lateralVelocity = 9.0f, landingProgress = 0f, isIdle = false
        )
        val runHalf = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = kotlin.math.PI.toFloat(), isDying = false, deathProgress = 0f,
            isJumping = false, isSliding = false, slideProgress = 0f,
            forwardSpeed = 16.0f, lateralVelocity = 0f, landingProgress = 0f, isIdle = false
        )
        assertTrue("Head pitch compensation should counter forward torso lean", runA.headPitchCompDeg < 0f)
        assertTrue("Head yaw compensation should counter turning torso yaw", runA.headYawCompDeg != 0f)
        assertTrue(
            "Ankle angles should articulate during stride",
            abs(runA.leftAnkleDeg) > 0.5f || abs(runA.rightAnkleDeg) > 0.5f
        )
        // Subtle natural asymmetry: left hip at phase 0 vs right hip at phase PI are close but not robotically identical
        assertNotEquals(
            "Left/right stride should include subtle human asymmetry",
            runA.leftHipDeg,
            runHalf.rightHipDeg,
            0.01f
        )

        val idle = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.2f, isDying = false, deathProgress = 0f,
            isJumping = false, isSliding = false, slideProgress = 0f,
            forwardSpeed = 0f, lateralVelocity = 0f, landingProgress = 0f, isIdle = true
        )
        val jump = com.example.game.renderer.YoungRunnerKinematics.solve(
            runCycle = 0.2f, isDying = false, deathProgress = 0f,
            isJumping = true, isSliding = false, slideProgress = 0f,
            forwardSpeed = 18.0f, lateralVelocity = 0f, landingProgress = 0f, isIdle = false
        )
        val blendStart = com.example.game.renderer.YoungRunnerKinematics.blend(idle, jump, 0f)
        val blendMid = com.example.game.renderer.YoungRunnerKinematics.blend(idle, jump, 0.5f)
        val blendEnd = com.example.game.renderer.YoungRunnerKinematics.blend(idle, jump, 1f)
        assertEquals(idle.hipY, blendStart.hipY, 0.0001f)
        assertEquals(jump.hipY, blendEnd.hipY, 0.0001f)
        assertTrue(
            "Midpoint blend hipY should lie between idle and jump",
            blendMid.hipY in minOf(idle.hipY, jump.hipY)..maxOf(idle.hipY, jump.hipY)
        )
        assertTrue(
            "Midpoint blend torso lean should lie between idle and jump",
            blendMid.torsoLeanDeg in minOf(idle.torsoLeanDeg, jump.torsoLeanDeg)..maxOf(idle.torsoLeanDeg, jump.torsoLeanDeg)
        )
    }

    @Test
    fun `time of day mode embossed coin disc runner mesh density and coin burst pool work cleanly`() {
        // TimeOfDayMode parsing & fallback
        assertEquals(3, com.example.game.model.TimeOfDayMode.entries.size)
        assertEquals(com.example.game.model.TimeOfDayMode.AUTO, com.example.game.model.TimeOfDayMode.fromId("auto"))
        assertEquals(com.example.game.model.TimeOfDayMode.DAY, com.example.game.model.TimeOfDayMode.fromId("day"))
        assertEquals(com.example.game.model.TimeOfDayMode.NIGHT, com.example.game.model.TimeOfDayMode.fromId("night"))
        assertEquals(com.example.game.model.TimeOfDayMode.AUTO, com.example.game.model.TimeOfDayMode.fromId("unknown"))
        assertNotNull(com.example.game.data.LastForestDatabase.MIGRATION_3_4)

        // Beveled milled coin disc has high-craft geometry (28 segments * 36 verts = 1008)
        val scenery = com.example.game.renderer.RoadSceneryFactory.buildAll()
        assertTrue("Expected >= 200 coin disc vertices, got ${scenery.coinDisc.vertexCount}", scenery.coinDisc.vertexCount >= 900)

        // Upgraded lofted runner meshes are rich and non-primitive
        val runner = com.example.game.renderer.YoungRunnerMeshFactory.buildAll()
        assertTrue("Expected sculpted torso > 250 verts, got ${runner.torso.vertexCount}", runner.torso.vertexCount > 250)
        assertTrue("Expected layered hair & head > 250 verts, got ${runner.hoodHead.vertexCount}", runner.hoodHead.vertexCount > 250)
        assertTrue("Expected ergonomic backpack > 250 verts, got ${runner.backpack.vertexCount}", runner.backpack.vertexCount > 250)
        assertTrue("Expected sculpted hand/forearm > 180 verts, got ${runner.forearmHand.vertexCount}", runner.forearmHand.vertexCount > 180)
        assertTrue("Expected lofted running shoe/shin > 180 verts, got ${runner.shinShoe.vertexCount}", runner.shinShoe.vertexCount > 180)

        // Zero-allocation coin pickup sparkle burst pool activates and fades out cleanly
        val engine = GameEngine()
        engine.startNewRun()
        assertTrue(engine.coinBursts.none { it.active })
        engine.emitCoinBurst(0.5f, 1.0f, 2.0f)
        assertEquals(8, engine.coinBursts.count { it.active })
        repeat(40) { engine.stepGameplay(0.03f) }
        assertTrue("Coin bursts should deactivate after maxAge", engine.coinBursts.none { it.active })
    }

    @Test
    fun `character heights proportions collision and jump arc match realistically`() {
        // Every character is reduced to balanced trail proportions (~1.39m–1.46m)
        for (cosmetic in com.example.game.model.CharacterCosmetic.entries) {
            assertTrue(
                "${cosmetic.name} height should be in 1.35..1.50m, got ${cosmetic.targetHeightMeters}",
                cosmetic.targetHeightMeters in 1.35f..1.50f
            )
            assertFalse("${cosmetic.name} must have no hood attachment", cosmetic.hasHoodAttachment)
            assertFalse("${cosmetic.name} must have no backpack", cosmetic.hasBackpack)
            assertFalse("${cosmetic.name} must have no guardian halo", cosmetic.hasGuardianHalo)
        }
        assertTrue(
            "Maya (NIGHT_WANDERER) should have athletic width boost",
            com.example.game.model.CharacterCosmetic.NIGHT_WANDERER.widthScaleX > 1.08f
        )
        assertTrue(
            "Forest Guardian should have broad ranger proportions",
            com.example.game.model.CharacterCosmetic.GUARDIAN_OF_THE_FOREST.widthScaleX >= 1.05f
        )
        assertEquals(0.30f, PlayerController.PLAYER_RADIUS, 0.001f)
        assertEquals(0.54f, CollisionDetector.LOW_LOG_CLEAR_HEIGHT, 0.001f)

        // Full jump trajectory: realistic ~1.1m apex (not towering > 2m!), ~0.50s airtime, clears LOW_LOG cleanly
        val controller = PlayerController()
        assertTrue(controller.triggerJump())
        var maxY = 0f
        var airtime = 0f
        val dt = 0.01f
        repeat(120) {
            if (!controller.isJumping) return@repeat
            controller.update(dt, 13.5f, ControlMode.BUTTONS, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0f)
            if (controller.y > maxY) maxY = controller.y
            airtime += dt
        }
        assertTrue("Jump peak should clear LOW_LOG (0.54m) comfortably, got $maxY", maxY > 0.90f)
        assertTrue("Jump peak should not float above ~1.30m, got $maxY", maxY < 1.30f)
        assertTrue("Jump airtime should be crisp (0.42..0.60s), got $airtime", airtime in 0.42f..0.60f)
        assertFalse("Runner should land back on ground", controller.isJumping)
        assertEquals(0f, controller.y, 0.001f)
    }

    @Test
    fun `stage 8 alpine border trees stay well clear of cottages and recycle deterministically`() {
        val gen = TreeGenerator(random = Random(42))
        gen.resetAndSeedInitialForest()
        val alpineMin = TreeGenerator.minBorderTrunkX(
            variant = com.example.game.model.TreeVariant.PINE_CONIFER,
            widthScale = 1.1f,
            obstacleOuterX = 14.8f
        )
        assertTrue("Alpine tree trunks must clear cottages at +/-11.2f, got $alpineMin", alpineMin > 14.8f)
        repeat(60) {
            gen.update(distanceAdvanced = 4.0f, elapsedSeconds = 20f, score = 20)
        }
        val activeBorders = gen.pool.filter { it.active && it.isDecorativeBorder }
        assertTrue("Expected populated border trees after recycling, got ${activeBorders.size}", activeBorders.size >= 16)
    }

    @Test
    fun `maya leo and aria have zero moving back attachments and guardian has no fluttering scarf`() {
        val noBackTargets = listOf(
            com.example.game.model.CharacterCosmetic.FOREST_EXPLORER,
            com.example.game.model.CharacterCosmetic.NIGHT_WANDERER,
            com.example.game.model.CharacterCosmetic.SHADOW_RUNNER,
            com.example.game.model.CharacterCosmetic.FOREST_SURVIVOR
        )
        for (cosmetic in noBackTargets) {
            assertFalse("${cosmetic.displayName} must not have scarf attachment", cosmetic.hasScarfAttachment)
            assertFalse("${cosmetic.displayName} must not have shoulder crest", cosmetic.hasShoulderCrest)
            assertFalse("${cosmetic.displayName} must not have backpack", cosmetic.hasBackpack)
            assertFalse("${cosmetic.displayName} must not have hood attachment", cosmetic.hasHoodAttachment)
        }
        assertFalse(
            "Guardian must not have fluttering back scarf",
            com.example.game.model.CharacterCosmetic.GUARDIAN_OF_THE_FOREST.hasScarfAttachment
        )
    }

    @Test
    fun `aria has balanced higher longer jump arc clearing low log reliably without being overpowered`() {
        fun simulateJump(cosmetic: com.example.game.model.CharacterCosmetic, forwardSpeed: Float = 13.5f): Triple<Float, Float, Float> {
            val c = PlayerController()
            c.activeCosmetic = cosmetic
            assertTrue(c.triggerJump())
            var maxY = 0f
            var airtime = 0f
            val dt = 0.01f
            repeat(150) {
                if (!c.isJumping) return@repeat
                c.update(dt, forwardSpeed, ControlMode.BUTTONS, leftHeld = false, rightHeld = false, gyroTiltNormalized = 0f)
                if (c.y > maxY) maxY = c.y
                airtime += dt
            }
            assertFalse("${cosmetic.name} should land cleanly", c.isJumping)
            assertEquals(0f, c.y, 0.001f)
            return Triple(maxY, airtime, airtime * forwardSpeed)
        }

        val (explorerPeak, explorerAir, explorerDist) = simulateJump(com.example.game.model.CharacterCosmetic.FOREST_EXPLORER)
        val (ariaPeak, ariaAir, ariaDist) = simulateJump(com.example.game.model.CharacterCosmetic.FOREST_SURVIVOR)

        assertTrue("Aria peak ($ariaPeak) should clear LOW_LOG comfortably", ariaPeak > CollisionDetector.LOW_LOG_CLEAR_HEIGHT + 0.70f)
        assertTrue("Aria peak ($ariaPeak) should exceed baseline ($explorerPeak)", ariaPeak > explorerPeak + 0.20f)
        assertTrue("Aria peak ($ariaPeak) must stay balanced (<= 1.75m)", ariaPeak <= 1.75f)
        assertTrue("Aria airtime ($ariaAir) should exceed baseline ($explorerAir)", ariaAir > explorerAir + 0.06f)
        assertTrue("Aria horizontal jump distance ($ariaDist) should exceed baseline ($explorerDist)", ariaDist > explorerDist + 0.8f)

        // Verify GameEngine forwards activeCosmetic and reset preserves it
        val engine = GameEngine()
        engine.activeCosmetic = com.example.game.model.CharacterCosmetic.FOREST_SURVIVOR
        engine.startNewRun()
        assertEquals(com.example.game.model.CharacterCosmetic.FOREST_SURVIVOR, engine.activeCosmetic)
        assertTrue(engine.triggerJump())
        repeat(20) { engine.stepGameplay(0.016f) }
        assertTrue("Aria should easily clear LOW_LOG mid-jump", engine.snapshot().y > CollisionDetector.LOW_LOG_CLEAR_HEIGHT)
    }
}
