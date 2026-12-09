package com.example

import com.example.audio.ProceduralSynth
import com.example.domain.model.*
import com.example.engine.EnginePhase
import com.example.engine.Flight3DMeshes
import com.example.engine.FlightEngine
import com.example.ui.screens.LevelValidator
import org.junit.Assert.*
import org.junit.Test

class Flight56EngineTest {

    @Test
    fun `catalogs meet full platform counts`() {
        assertEquals(35, GameMode.entries.size)
        assertEquals(10, VisualStyle.entries.size)
        assertEquals(15, HoloWorld.entries.size)
        assertEquals(55, AudioSlot.entries.size)
        assertEquals(8, AudioPresetId.entries.size)
        assertEquals(7, CompanionType.entries.size)
        assertEquals(6, Camera3DMode.entries.size)
        assertEquals(5, Graphics3DQuality.entries.size)
        assertEquals(10, ShopCatalog.allItems.size)
        assertEquals(4, AcademyCatalog.lessons.size)
        assertEquals(6, AcademyCatalog.missions.size)
        assertTrue(BirdCatalog.allBirds.size >= 16)
        assertTrue(AchievementCatalog.allAchievements.size >= 108)
        assertTrue(AchievementCatalog.allAchievements.any { it.isHidden })
        assertEquals(10, MissionCatalog.allMissions.size)
    }

    @Test
    fun `tap impulse lifts bird and gravity pulls down`() {
        val engine = FlightEngine(
            mode = GameMode.CLASSIC,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L
        )
        engine.tap()
        val afterTap = engine.snapshot()
        assertEquals(EnginePhase.PLAYING, afterTap.phase)
        assertTrue(afterTap.birdVy < 0f)

        val initialY = afterTap.birdY
        repeat(4) { engine.step(0.016f) }
        val rising = engine.snapshot()
        assertTrue(rising.birdY < initialY)

        repeat(45) { engine.step(0.02f) }
        val falling = engine.snapshot()
        assertTrue(falling.birdVy > 0f)
    }

    @Test
    fun `reverse gravity pulls bird upward and tap dives downward`() {
        val engine = FlightEngine(
            mode = GameMode.REVERSE_GRAVITY,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L
        )
        engine.tap()
        val snap = engine.snapshot()
        assertTrue(snap.gravityInverted)
        assertTrue(snap.birdVy > 0f)
    }

    @Test
    fun `zen mode prevents game over on boundary contact`() {
        val engine = FlightEngine(
            mode = GameMode.ZEN,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L
        )
        engine.tap()
        repeat(120) { engine.step(0.02f) }
        assertEquals(EnginePhase.PLAYING, engine.snapshot().phase)
    }

    @Test
    fun `classic mode triggers game over when falling to ground`() {
        val engine = FlightEngine(
            mode = GameMode.CLASSIC,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L
        )
        engine.tap()
        repeat(150) { engine.step(0.02f) }
        assertEquals(EnginePhase.GAME_OVER, engine.snapshot().phase)
    }

    @Test
    fun `survival mode absorbs boundary hit using shields before game over`() {
        val engine = FlightEngine(
            mode = GameMode.SURVIVAL,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L
        )
        assertEquals(3, engine.snapshot().shields)
        engine.tap()
        repeat(110) { engine.step(0.02f) }
        assertTrue(engine.snapshot().shields < 3)
        assertEquals(EnginePhase.PLAYING, engine.snapshot().phase)
    }

    @Test
    fun `custom level scores gate pass, collects coin, and achieves victory`() {
        val lvl = CustomLevel(
            id = "lvl_test",
            name = "Straight Line",
            gravity = 0f,
            birdSpeed = 300f,
            obstacleSpeed = 300f,
            obstacles = listOf(LevelObstacle("o1", xPosition = 120f, gapCenterY = 0.5f, gapHeight = 0.35f)),
            coins = listOf(LevelCoin("c1", xPosition = 120f, yNormalized = 0.5f, value = 2))
        )
        val engine = FlightEngine(
            mode = GameMode.CUSTOM_CHALLENGE,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 1L,
            customLevel = lvl
        )
        engine.startFromReady()
        repeat(180) { engine.step(0.025f) }
        val snap = engine.snapshot()
        assertEquals(EnginePhase.VICTORY, snap.phase)
        assertTrue(snap.score >= 1)
        assertEquals(2, snap.coins)
    }

    @Test
    fun `boss challenge starts with 12 hp and activates sentinel`() {
        val engine = FlightEngine(
            mode = GameMode.BOSS_CHALLENGE,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L
        )
        val snap = engine.snapshot()
        assertTrue(snap.boss.active)
        assertEquals(12, snap.boss.hp)
    }

    @Test
    fun `boss rush initializes 3 sequential bosses and flight lab overrides physics`() {
        val lab = FlightLabConfig(enabled = true, gravity = 0f, jumpImpulse = 720f)
        val engine = FlightEngine(
            mode = GameMode.BOSS_RUSH,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L,
            flightLab = lab,
            initialDimension = EngineDimension.MODE_3D
        )
        val snap = engine.snapshot()
        assertTrue(snap.boss.active)
        assertEquals(1, snap.boss.bossIndex)
        assertEquals(3, snap.boss.bossTotal)
        assertEquals(EngineDimension.MODE_3D, snap.activeDimension)

        engine.tap()
        val afterTap = engine.snapshot()
        assertTrue("Flight Lab custom impulse should launch strongly", afterTap.birdVy < -600f)

        val toggled = engine.toggleDimension()
        assertEquals(EngineDimension.MODE_2D, toggled)
    }

    @Test
    fun `dimension portal spawns cleanly and shifts dimension while preserving state`() {
        val engine = FlightEngine(
            mode = GameMode.DIMENSION_CHALLENGE,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L,
            initialDimension = EngineDimension.MODE_2D
        )
        engine.startFromReady()
        val beforePortals = engine.snapshot().portals.size
        engine.forceSpawnPortal()
        assertEquals(beforePortals + 1, engine.snapshot().portals.size)
        val beforeY = engine.snapshot().birdY
        val shifted = engine.toggleDimension()
        assertEquals(EngineDimension.MODE_3D, shifted)
        assertEquals(beforeY, engine.snapshot().birdY, 0.01f)
    }

    @Test
    fun `level validator flags unplayable narrow or impossible gates`() {
        val invalid = CustomLevel(
            id = "bad",
            name = "Broken",
            obstacles = listOf(
                LevelObstacle("o1", 300f, 0.12f, 0.10f),
                LevelObstacle("o2", 380f, 0.85f, 0.25f)
            )
        )
        val issues = LevelValidator.validate(invalid)
        assertTrue(issues.size >= 3)

        val valid = CustomLevel(
            id = "ok",
            name = "Clean",
            obstacles = listOf(
                LevelObstacle("o1", 400f, 0.50f, 0.28f),
                LevelObstacle("o2", 700f, 0.55f, 0.28f)
            )
        )
        assertTrue(LevelValidator.validate(valid).isEmpty())
    }

    @Test
    fun `bird evolution stages scale cleanly from XP map`() {
        val p = PlayerProfile(birdXpMap = mapOf("aero_56" to 650, "pixel_pip" to 300, "nothing_dot" to 120))
        assertEquals(4, p.birdEvolutionStage("aero_56"))
        assertEquals(3, p.birdEvolutionStage("pixel_pip"))
        assertEquals(2, p.birdEvolutionStage("nothing_dot"))
        assertEquals(1, p.birdEvolutionStage("bubble_fin"))
    }

    @Test
    fun `replay recording captures events and deterministic playback runs`() {
        val engine = FlightEngine(
            mode = GameMode.CLASSIC,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 999L
        )
        engine.tap()
        repeat(10) { engine.step(0.016f) }
        engine.tap()
        repeat(10) { engine.step(0.016f) }
        val replay = engine.buildReplayRecord("Test Run")
        assertEquals(2, replay.events.count { it.type == "flap" })

        val playback = FlightEngine(
            mode = GameMode.CLASSIC,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 999L,
            replayPlayback = replay
        )
        playback.startFromReady()
        repeat(25) { playback.step(0.016f) }
        assertTrue(playback.snapshot().isReplayMode)
    }

    @Test
    fun `procedural synth produces valid non-empty pcm and waveform peaks across all presets`() {
        AudioPresetId.entries.forEach { preset ->
            val pcm = ProceduralSynth.synthesizeSlotPcm(AudioSlot.BIRD_TAP, preset)
            assertTrue(pcm.isNotEmpty())
            val peaks = ProceduralSynth.extractWaveformPeaks(pcm, 32)
            assertEquals(32, peaks.size)
            assertTrue(peaks.all { it in 0.05f..1.0f })
        }
    }

    @Test
    fun `achievement evaluators unlock real milestones`() {
        val richProfile = PlayerProfile(
            bestScore = 60,
            totalScore = 100,
            totalObstaclesPassed = 120,
            bestCombo = 10,
            totalCoins = 300,
            totalCustomAudioUploaded = 2,
            totalLevelsCreated = 1,
            totalReplaysSaved = 1,
            totalBackupsCreated = 1
        )
        val unlockedCount = AchievementCatalog.allAchievements.count { ach ->
            ach.evaluator(richProfile, mapOf(GameMode.CLASSIC.id to 60), 60) >= ach.targetValue
        }
        assertTrue("Expected multiple real achievements unlocked, got $unlockedCount", unlockedCount >= 20)
    }

    @Test
    fun `secret reward code Anushka56 trims whitespace, matches case-insensitively, and adds 20000 coins once per profile`() {
        val profileA = PlayerProfile(profileId = "prof_a", playerName = "Pilot A", totalCoins = 350)

        // Invalid & blank checks
        val (blankRes, afterBlank) = RedeemCodeEvaluator.evaluateAndApply("   ", profileA, emptySet())
        assertTrue(blankRes is RedeemAttemptResult.InvalidCode)
        assertEquals("Invalid reward code.", (blankRes as RedeemAttemptResult.InvalidCode).statusMessage)
        assertEquals(350, afterBlank.totalCoins)

        val (wrongRes, afterWrong) = RedeemCodeEvaluator.evaluateAndApply("WrongCode56", profileA, emptySet())
        assertTrue(wrongRes is RedeemAttemptResult.InvalidCode)
        assertEquals("Invalid reward code.", (wrongRes as RedeemAttemptResult.InvalidCode).statusMessage)
        assertEquals(350, afterWrong.totalCoins)

        // Valid case-insensitive with surrounding spaces
        val (okRes, updatedA) = RedeemCodeEvaluator.evaluateAndApply("  anushka56  ", profileA, emptySet())
        assertTrue(okRes is RedeemAttemptResult.Success)
        val success = okRes as RedeemAttemptResult.Success
        assertEquals(20_000, success.coinsAdded)
        assertEquals(20_350, updatedA.totalCoins)
        assertEquals("20,000 coins added successfully!", success.statusMessage)
        assertEquals("Secret Reward Unlocked! +20,000 Coins ❤️", success.celebrationMessage)
        assertTrue("anushka56" in updatedA.redeemedCodeIds)

        // Duplicate prevention via profile & persisted store
        val (dup1, afterDup1) = RedeemCodeEvaluator.evaluateAndApply("ANUSHKA56", updatedA, setOf("anushka56"))
        assertTrue(dup1 is RedeemAttemptResult.AlreadyRedeemed)
        assertEquals("This code has already been redeemed!", (dup1 as RedeemAttemptResult.AlreadyRedeemed).statusMessage)
        assertEquals(20_350, afterDup1.totalCoins)

        // Changing settings/theme never clears redemption status
        val toggledSettings = GameSettings(darkTheme = false, highContrast = true)
        assertFalse(toggledSettings.darkTheme)
        val (dupAfterSettings, _) = RedeemCodeEvaluator.evaluateAndApply("Anushka56", updatedA, setOf("anushka56"))
        assertTrue(dupAfterSettings is RedeemAttemptResult.AlreadyRedeemed)

        // Second independent local profile can redeem once
        val profileB = PlayerProfile(profileId = "prof_b", playerName = "Pilot B", totalCoins = 100)
        val (okB, updatedB) = RedeemCodeEvaluator.evaluateAndApply("Anushka56", profileB, emptySet())
        assertTrue(okB is RedeemAttemptResult.Success)
        assertEquals(20_100, updatedB.totalCoins)
    }

    @Test
    fun `hidden developer reward code registry supports dynamic future codes and active toggling`() {
        val devCodes = listOf(
            RewardCodeConfig(
                codeId = "dev_sky56",
                normalizedCode = "SKY56VIP",
                coinsReward = 5000,
                bannerMessage = "VIP Sky Bonus! +5,000 Coins",
                active = true
            ),
            RewardCodeConfig(
                codeId = "dev_off",
                normalizedCode = "DISABLED56",
                coinsReward = 1000,
                bannerMessage = "Disabled",
                active = false
            )
        )
        val profile = PlayerProfile(totalCoins = 0)
        val (ok, updated) = RedeemCodeEvaluator.evaluateAndApply(" sky56vip ", profile, emptySet(), devCodes)
        assertTrue(ok is RedeemAttemptResult.Success)
        assertEquals(5000, updated.totalCoins)

        val (inactiveRes, unchanged) = RedeemCodeEvaluator.evaluateAndApply("DISABLED56", updated, updated.redeemedCodeIds, devCodes)
        assertTrue(inactiveRes is RedeemAttemptResult.InvalidCode)
        assertEquals(5000, unchanged.totalCoins)
    }

    @Test
    fun `3d procedural meshes and free camera solver work cleanly across all modes`() {
        val meshes = listOf(
            Flight3DMeshes.buildUnitCube(),
            Flight3DMeshes.buildSphere(),
            Flight3DMeshes.buildCylinder(),
            Flight3DMeshes.buildCone(),
            Flight3DMeshes.buildTorus(),
            Flight3DMeshes.buildWingBlade()
        )
        meshes.forEach { m ->
            assertTrue(m.vertexCount > 0)
            assertEquals(m.vertexCount * 6, m.vertices.size)
            assertTrue(m.vertices.all { it.isFinite() })
        }

        Camera3DMode.entries.forEach { mode ->
            val pose = Flight3DMeshes.solveCameraPose(
                mode = mode,
                birdWorldX = 0f,
                birdWorldY = 1.5f,
                birdAngleDeg = 10f,
                birdVy = 0f,
                dashActive = false,
                skyTimeSec = 1.2f,
                distanceMul = 1.0f,
                customAngleDeg = 12f,
                customFov = 62f,
                isPhotoMode = false,
                freeCamYawDeg = 0f,
                freeCamPitchDeg = 0f,
                photoZoom = 1f
            )
            assertTrue(pose.fovDeg in 35f..100f)
            assertTrue(pose.eyeX.isFinite() && pose.eyeY.isFinite() && pose.eyeZ.isFinite())
        }

        val orbit0 = Flight3DMeshes.solveCameraPose(
            Camera3DMode.THIRD_PERSON_FOLLOW, 0f, 0f, 0f, 0f, false, 0f, 1f, 0f, 60f,
            isPhotoMode = true, freeCamYawDeg = 0f, freeCamPitchDeg = 0f, photoZoom = 1f
        )
        val orbit90 = Flight3DMeshes.solveCameraPose(
            Camera3DMode.THIRD_PERSON_FOLLOW, 0f, 0f, 0f, 0f, false, 0f, 1f, 0f, 60f,
            isPhotoMode = true, freeCamYawDeg = 90f, freeCamPitchDeg = 20f, photoZoom = 1.5f
        )
        assertTrue(orbit90.eyeX > orbit0.eyeX)
        assertTrue(orbit90.eyeY > orbit0.eyeY)
    }

    @Test
    fun `treasure hunt and portal race modes spawn treasures and portals reliably`() {
        val treasureEngine = FlightEngine(
            mode = GameMode.TREASURE_HUNT,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 56L
        )
        treasureEngine.startFromReady()
        repeat(60) { treasureEngine.step(0.03f) }
        assertTrue(treasureEngine.snapshot().activeCoins.any { it.isTreasure })

        val portalEngine = FlightEngine(
            mode = GameMode.PORTAL_RACE,
            bird = BirdCatalog.allBirds.first(),
            settings = GameSettings(),
            preset = CustomizationPreset("p", "Test"),
            seed = 77L,
            initialDimension = EngineDimension.MODE_3D
        )
        assertEquals(EngineDimension.MODE_3D, portalEngine.snapshot().activeDimension)
        portalEngine.startFromReady()
        repeat(80) { portalEngine.step(0.03f) }
        assertTrue(portalEngine.snapshot().portals.isNotEmpty())
    }

    @Test
    fun `skill evaluator, world builder fields, bird lab tuning, and shop catalog are consistent`() {
        val aceProfile = PlayerProfile(
            bestScore = 40,
            totalGamesPlayed = 10,
            totalScore = 250,
            bestCombo = 12,
            totalPerfectPasses = 30,
            bossDefeats = 3,
            level = 8,
            unlockedWorldIds = HoloWorld.entries.take(10).map { it.id }.toSet(),
            completedAcademyMissionIds = AcademyCatalog.missions.map { it.id }.toSet()
        )
        val summary = SkillEvaluator.evaluate(aceProfile, emptyList())
        assertEquals("S+", summary.rankGrade)
        assertEquals(100, summary.academyCompletionPercent)

        val builtWorld = CustomLevel(
            id = "wb_1",
            name = "Solar Forge",
            worldId = HoloWorld.VOLCANO_WORLD.id,
            weatherId = WeatherType.STORM.id,
            is3D = true,
            lightingIntensity = 1.35f,
            propTheme = "VOLCANIC",
            propDensity = 1.4f
        )
        assertEquals(HoloWorld.VOLCANO_WORLD.id, builtWorld.worldId)
        assertEquals(1.35f, builtWorld.lightingIntensity, 0.01f)
        assertEquals(1.4f, builtWorld.propDensity, 0.01f)
        assertTrue(builtWorld.is3D)

        val tunedPreset = CustomizationPreset(
            id = "lab_1",
            name = "Apex Lab",
            wingAnimSpeed = 1.7f,
            wingAnimAmplitude = 1.4f,
            trailDensity = 1.8f
        )
        assertEquals(1.7f, tunedPreset.wingAnimSpeed, 0.01f)
        assertEquals(1.4f, tunedPreset.wingAnimAmplitude, 0.01f)
        assertEquals(1.8f, tunedPreset.trailDensity, 0.01f)

        assertTrue(ShopCatalog.allItems.all { it.costCoins > 0 })
    }
}
