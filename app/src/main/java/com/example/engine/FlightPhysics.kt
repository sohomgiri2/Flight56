package com.example.engine

import com.example.domain.model.*
import kotlin.math.*
import kotlin.random.Random

enum class EnginePhase {
    READY,
    COUNTDOWN,
    PLAYING,
    PAUSED,
    GAME_OVER,
    VICTORY
}

enum class EngineSoundTrigger {
    TAP,
    SECOND_TAP,
    SCORE,
    PERFECT_PASS,
    COMBO,
    COIN,
    NEAR_MISS,
    CHECKPOINT,
    SHIELD_BREAK,
    COLLISION,
    ABILITY,
    BOOST,
    BOSS_HIT,
    PORTAL_TRANSITION,
    VICTORY,
    GAME_OVER,
    COUNTDOWN_TICK
}

data class ActiveObstacle(
    var id: Int,
    var x: Float,
    var baseGapCenterY: Float, // 0..1000 virtual space
    var currentGapCenterY: Float,
    var gapHeight: Float,
    var width: Float,
    var isMoving: Boolean,
    var movePhase: Float,
    var moveAmplitude: Float,
    var moveSpeed: Float,
    var passed: Boolean = false,
    var sonarAlpha: Float = 1f,
    var colorHex: Long = 0xFF00E5FF
)

data class ActiveCoin(
    var id: Int,
    var x: Float,
    var y: Float,
    var radius: Float = 18f,
    var value: Int = 1,
    var isRare: Boolean = false,
    var isTreasure: Boolean = false,
    var collected: Boolean = false,
    var pulsePhase: Float = 0f
)

data class ActiveCheckpoint(
    var id: Int,
    var x: Float,
    var label: String,
    var reached: Boolean = false
)

data class ActiveEffectZone(
    var id: Int,
    var x: Float,
    var type: String,
    var triggered: Boolean = false
)

data class ActiveDimensionPortal(
    var id: Int,
    var x: Float,
    var y: Float,
    var radius: Float = 44f,
    var targetWorld: HoloWorld,
    var shiftsDimension: Boolean = false,
    var triggered: Boolean = false,
    var spinPhase: Float = 0f
)

data class CompanionState(
    var x: Float = 115f,
    var y: Float = 465f,
    var bobPhase: Float = 0f
)

data class Particle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var size: Float = 4f,
    var colorHex: Long = 0xFF00E5FF
)

data class TrailPoint(
    var x: Float,
    var y: Float,
    var age: Float
)

data class FloatingPopup(
    val id: Int,
    var text: String,
    var x: Float,
    var y: Float,
    var life: Float,
    var colorHex: Long
)

data class BossState(
    var active: Boolean = false,
    var bossIndex: Int = 1,
    var bossTotal: Int = 1,
    var bossName: String = "DREAD SENTINEL",
    var hp: Int = 12,
    var maxHp: Int = 12,
    var phase: Int = 1,
    var y: Float = 500f,
    var targetY: Float = 500f,
    var hitFlash: Float = 0f,
    var introTimer: Float = 0f
)

data class FlightSnapshot(
    val phase: EnginePhase = EnginePhase.READY,
    val countdownSec: Int = 0,
    val worldWidth: Float = 620f,
    val worldHeight: Float = 1000f,
    val birdX: Float = 175f,
    val birdY: Float = 500f,
    val birdVy: Float = 0f,
    val birdAngleDeg: Float = 0f,
    val birdRadius: Float = 21f,
    val wingFlapPhase: Float = 0f,
    val evolutionStage: Int = 1,
    val companionState: CompanionState = CompanionState(),
    val activeDimension: EngineDimension = EngineDimension.MODE_2D,
    val activeWorld: HoloWorld = HoloWorld.HOLOGRAPHIC_TUNNEL,
    val activeWeather: WeatherType = WeatherType.CLEAR,
    val score: Int = 0,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val coins: Int = 0,
    val treasuresFound: Int = 0,
    val perfectPasses: Int = 0,
    val nearMisses: Int = 0,
    val portalsEntered: Int = 0,
    val distanceMeters: Float = 0f,
    val elapsedSec: Float = 0f,
    val timeRemainingSec: Float = 0f,
    val shields: Int = 0,
    val abilityCooldownRemaining: Float = 0f,
    val abilityActiveRemaining: Float = 0f,
    val dashActive: Boolean = false,
    val slowMoActive: Boolean = false,
    val glideActive: Boolean = false,
    val magnetActive: Boolean = false,
    val gravityInverted: Boolean = false,
    val sonarPulseRemaining: Float = 0f,
    val windForce: Float = 0f,
    val screenShake: Float = 0f,
    val skyTimeSec: Float = 0f,
    val scrollDistance: Float = 0f,
    val rhythmBeatPhase: Float = 0f,
    val timeZoneLabel: String? = null,
    val eventBanner: String? = null,
    val boss: BossState = BossState(),
    val obstacles: List<ActiveObstacle> = emptyList(),
    val activeCoins: List<ActiveCoin> = emptyList(),
    val portals: List<ActiveDimensionPortal> = emptyList(),
    val checkpoints: List<ActiveCheckpoint> = emptyList(),
    val effectZones: List<ActiveEffectZone> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val trail: List<TrailPoint> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val trajectoryPoints: List<Pair<Float, Float>> = emptyList(),
    val ghostBirdY: Float? = null,
    val ghostBirdAngle: Float = 0f,
    val isReplayMode: Boolean = false
)

class FlightEngine(
    private val mode: GameMode,
    private val bird: BirdCharacter,
    private val settings: GameSettings,
    private val preset: CustomizationPreset,
    private val seed: Long = System.currentTimeMillis(),
    private val customLevel: CustomLevel? = null,
    private val ghostReplay: ReplayRecord? = null,
    private val replayPlayback: ReplayRecord? = null,
    private val flightLab: FlightLabConfig = FlightLabConfig(),
    private val initialDimension: EngineDimension = if (mode.prefers3D) EngineDimension.MODE_3D else settings.preferredDimension,
    private val evolutionStage: Int = 1
) {
    private val virtualHeight = 1000f
    private var virtualWidth = 620f
    private val birdX = 175f
    private val birdRadius = 21f

    private var rng = Random(seed)
    private var phase = EnginePhase.READY
    private var countdownTimer = 0f
    private var lastCountdownTick = 0

    private var birdY = 500f
    private var birdVy = 0f
    private var birdAngle = 0f
    private var wingPhase = 0f

    private var activeDimension = initialDimension
    private var activeWorld = preset.world
    private var activeWeather = preset.weather
    private val companion = CompanionState(x = birdX - 58f, y = 468f)

    private var score = 0
    private var combo = 0
    private var bestCombo = 0
    private var coins = 0
    private var treasuresFound = 0
    private var perfectPasses = 0
    private var nearMisses = 0
    private var portalsEntered = 0
    private var distanceMeters = 0f
    private var elapsedSec = 0f
    private var timeRemaining = mode.timeLimitSec
    private var scrollDistance = 0f
    private var skyTimeSec = 0f
    private var screenShake = 0f

    private var shields = when (mode) {
        GameMode.SURVIVAL -> 3
        GameMode.SURVIVAL_EXTREME -> 1
        GameMode.ONE_LIFE_CHALLENGE -> 0
        else -> 0
    }
    private var abilityCooldown = 0f
    private var abilityActive = 0f
    private var invulnTimer = 0f
    private var sonarTimer = 0f
    private var windForce = 0f
    private var gravityFlipTimer = 0f
    private var checkpointY = 500f
    private var lastTapSec = -10f
    private var lastSpawnGapCenterY = 500f
    private var eventBanner: String? = null
    private var eventBannerTimer = 0f
    private var rhythmBeatPhase = 0f
    private var timeTravelSpeedMul = 1.0f
    private var timeZoneLabel: String? = null

    private var nextObstacleId = 1
    private var nextPopupId = 1
    private var nextPortalId = 1

    private val obstacles = mutableListOf<ActiveObstacle>()
    private val activeCoins = mutableListOf<ActiveCoin>()
    private val portals = mutableListOf<ActiveDimensionPortal>()
    private val checkpoints = mutableListOf<ActiveCheckpoint>()
    private val effectZones = mutableListOf<ActiveEffectZone>()
    private val trail = ArrayDeque<TrailPoint>(36)
    private val popups = mutableListOf<FloatingPopup>()

    private val particlePool = Array(140) { Particle() }
    private var particleCursor = 0

    private val boss = BossState()

    private val recordedEvents = mutableListOf<ReplayEvent>()
    private val recordedHighlights = mutableListOf<ReplayHighlight>()

    private var ghostSimY = 500f
    private var ghostSimVy = 0f
    private var ghostEventIdx = 0
    private var replayEventIdx = 0

    val pendingSounds = mutableListOf<EngineSoundTrigger>()
    var abilitiesUsedInRun: Int = 0
        private set

    private val useFlightLabOverrides: Boolean
        get() = mode == GameMode.SANDBOX_MODE || mode == GameMode.FLIGHT_SIMULATOR_3D || flightLab.enabled

    init {
        reset(startWithCountdown = false)
    }

    fun setViewportAspect(aspectRatioWidthOverHeight: Float) {
        virtualWidth = (virtualHeight * aspectRatioWidthOverHeight.coerceIn(0.45f, 2.4f))
    }

    fun setDimension(dim: EngineDimension) {
        if (activeDimension != dim) {
            activeDimension = dim
            invulnTimer = max(invulnTimer, 0.75f)
            emitParticles(birdX, birdY, 14, activeWorld.portalHex, 190f)
            showBanner("ENGINE: ${dim.label.uppercase()}", 1.6f)
        }
    }

    fun toggleDimension(): EngineDimension {
        val next = if (activeDimension == EngineDimension.MODE_2D) EngineDimension.MODE_3D else EngineDimension.MODE_2D
        setDimension(next)
        return next
    }

    fun forceSpawnPortal() {
        val worlds = HoloWorld.entries
        val nextWorld = worlds[(activeWorld.ordinal + 1) % worlds.size]
        portals.add(
            ActiveDimensionPortal(
                id = nextPortalId++,
                x = birdX + 260f,
                y = birdY.coerceIn(220f, 780f),
                targetWorld = nextWorld,
                shiftsDimension = true
            )
        )
        showBanner("PORTAL CALIBRATED: ${nextWorld.title.uppercase()}", 2.0f)
    }

    fun forceAdvanceBossPhase() {
        if (!boss.active) {
            configureBoss(index = 1, total = 3)
        }
        boss.hp = (boss.hp - 4).coerceAtLeast(1)
        boss.phase = (boss.phase + 1).coerceAtMost(3)
        boss.hitFlash = 1f
        showBanner("${boss.bossName} PHASE ${boss.phase}", 1.8f)
    }

    fun reset(startWithCountdown: Boolean = true) {
        rng = Random(seed)
        phase = if (startWithCountdown) EnginePhase.COUNTDOWN else EnginePhase.READY
        countdownTimer = if (startWithCountdown) 2.2f else 0f
        lastCountdownTick = 3

        birdY = 500f
        birdVy = 0f
        birdAngle = 0f
        wingPhase = 0f
        lastSpawnGapCenterY = 500f

        activeDimension = initialDimension
        activeWorld = preset.world
        activeWeather = preset.weather
        companion.x = birdX - 58f
        companion.y = 468f
        companion.bobPhase = 0f

        score = 0
        combo = 0
        bestCombo = 0
        coins = 0
        treasuresFound = 0
        perfectPasses = 0
        nearMisses = 0
        portalsEntered = 0
        distanceMeters = 0f
        elapsedSec = 0f
        timeRemaining = mode.timeLimitSec
        scrollDistance = 0f
        screenShake = 0f
        shields = when (mode) {
            GameMode.SURVIVAL -> 3
            GameMode.SURVIVAL_EXTREME -> 1
            else -> 0
        }
        abilityCooldown = 0f
        abilityActive = 0f
        invulnTimer = 0f
        sonarTimer = 1.0f
        windForce = 0f
        gravityFlipTimer = 0f
        checkpointY = 500f
        abilitiesUsedInRun = 0
        eventBanner = null
        eventBannerTimer = 0f
        rhythmBeatPhase = 0f
        timeTravelSpeedMul = 1.0f
        timeZoneLabel = null

        obstacles.clear()
        activeCoins.clear()
        portals.clear()
        checkpoints.clear()
        effectZones.clear()
        trail.clear()
        popups.clear()
        particlePool.forEach { it.active = false }
        recordedEvents.clear()
        recordedHighlights.clear()

        ghostSimY = 500f
        ghostSimVy = 0f
        ghostEventIdx = 0
        replayEventIdx = 0

        when (mode) {
            GameMode.BOSS_CHALLENGE -> configureBoss(index = 1, total = 1)
            GameMode.BOSS_RUSH -> configureBoss(index = 1, total = 3)
            else -> {
                boss.active = false
                boss.introTimer = 0f
            }
        }

        if (customLevel != null && customLevel.obstacles.isNotEmpty()) {
            activeWorld = HoloWorld.entries.find { it.id == customLevel.worldId } ?: preset.world
            activeWeather = WeatherType.entries.find { it.id == customLevel.weatherId } ?: preset.weather
            if (customLevel.is3D) activeDimension = EngineDimension.MODE_3D
            loadCustomLevelEntities(customLevel)
        } else {
            spawnInitialObstacles()
        }
    }

    private fun configureBoss(index: Int, total: Int) {
        boss.active = true
        boss.bossIndex = index
        boss.bossTotal = total
        boss.bossName = when (index) {
            1 -> "DREAD SENTINEL"
            2 -> "INFERNO COLOSSUS"
            else -> "CHRONO SOVEREIGN"
        }
        val maxHp = when (index) {
            1 -> if (total > 1) 10 else 12
            2 -> 14
            else -> 18
        }
        boss.hp = maxHp
        boss.maxHp = maxHp
        boss.phase = 1
        boss.y = 500f
        boss.hitFlash = 0f
        boss.introTimer = 2.2f
        showBanner("BOSS $index/$total: ${boss.bossName}", 2.2f)
    }

    fun startFromReady() {
        if (phase == EnginePhase.READY) {
            phase = EnginePhase.COUNTDOWN
            countdownTimer = 1.8f
            lastCountdownTick = 3
        }
    }

    fun pause() {
        if (phase == EnginePhase.PLAYING || phase == EnginePhase.COUNTDOWN) {
            phase = EnginePhase.PAUSED
        }
    }

    fun resume() {
        if (phase == EnginePhase.PAUSED) {
            phase = EnginePhase.PLAYING
        }
    }

    fun tap() {
        if (replayPlayback != null) return
        if (phase == EnginePhase.READY) {
            phase = EnginePhase.PLAYING
        }
        if (phase == EnginePhase.COUNTDOWN) {
            phase = EnginePhase.PLAYING
            countdownTimer = 0f
        }
        if (phase != EnginePhase.PLAYING) return

        val inverted = isCurrentlyGravityInverted()
        val labJump = if (useFlightLabOverrides) flightLab.jumpImpulse else 490f
        val labResp = if (useFlightLabOverrides) flightLab.responsiveness else 1.0f
        val baseImpulse = labJump * bird.impulseMultiplier * settings.tapSensitivity.coerceIn(0.65f, 1.45f) * labResp.coerceIn(0.65f, 1.5f)
        birdVy = if (inverted) baseImpulse else -baseImpulse

        val isDoubleTap = (elapsedSec - lastTapSec) < 0.23f
        lastTapSec = elapsedSec
        wingPhase = 1f
        sonarTimer = 1.15f

        recordedEvents.add(ReplayEvent(elapsedSec, "flap"))
        pendingSounds.add(if (isDoubleTap) EngineSoundTrigger.SECOND_TAP else EngineSoundTrigger.TAP)

        emitParticles(
            x = birdX - 10f,
            y = birdY + 6f,
            count = if (settings.batterySaver) 2 else 6,
            colorHex = preset.birdAccentHex,
            speed = 110f
        )
    }

    fun triggerAbility() {
        if (replayPlayback != null || phase != EnginePhase.PLAYING) return
        val ability = bird.ability
        if (ability == BirdAbility.NONE || abilityCooldown > 0f) return

        abilitiesUsedInRun++
        abilityCooldown = ability.cooldownSec
        recordedEvents.add(ReplayEvent(elapsedSec, "ability"))
        pendingSounds.add(EngineSoundTrigger.ABILITY)

        when (ability) {
            BirdAbility.DASH -> {
                abilityActive = 1.1f
                invulnTimer = 1.1f
                birdVy = 0f
                addPopup("HYPER DASH!", birdX, birdY - 50f, 0xFF00E5FF)
            }
            BirdAbility.GLIDE -> {
                abilityActive = 3.2f
                addPopup("AERO GLIDE", birdX, birdY - 50f, 0xFF2DD4BF)
            }
            BirdAbility.SHIELD -> {
                if (mode != GameMode.ONE_LIFE_CHALLENGE) {
                    shields = (shields + 1).coerceAtMost(3)
                    abilityActive = 0.8f
                    addPopup("AEGIS SHIELD +1", birdX, birdY - 50f, 0xFF00E676)
                } else {
                    invulnTimer = 0.7f
                    addPopup("BRIEF FOCUS!", birdX, birdY - 50f, 0xFF00E5FF)
                }
            }
            BirdAbility.SLOW_MO -> {
                abilityActive = 3.5f
                addPopup("CHRONO SLOW-MO", birdX, birdY - 50f, 0xFFA855F7)
            }
            BirdAbility.DOUBLE_TAP -> {
                val inverted = isCurrentlyGravityInverted()
                birdVy = if (inverted) 580f else -580f
                abilityActive = 1.0f
                addPopup("TWIN IMPULSE!", birdX, birdY - 50f, 0xFFFFD166)
            }
            BirdAbility.FLIGHT_BOOST -> {
                abilityActive = 3.5f
                birdVy = -180f
                pendingSounds.add(EngineSoundTrigger.BOOST)
                addPopup("TURBO + MAGNET", birdX, birdY - 50f, 0xFFFFB300)
            }
            BirdAbility.GRAVITY_INVERT -> {
                gravityFlipTimer = 3.0f
                abilityActive = 3.0f
                addPopup("FLUX FLIP!", birdX, birdY - 50f, 0xFFF472B6)
            }
            BirdAbility.NONE -> {}
        }

        emitParticles(birdX, birdY, 12, preset.birdPrimaryHex, 200f)
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        skyTimeSec += dt
        updateParticles(dt)
        updatePopups(dt)
        if (screenShake > 0f) screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        if (eventBannerTimer > 0f) {
            eventBannerTimer = (eventBannerTimer - dt).coerceAtLeast(0f)
            if (eventBannerTimer <= 0f) eventBanner = null
        }

        if (phase == EnginePhase.COUNTDOWN) {
            countdownTimer -= dt
            val tick = ceil(countdownTimer).toInt().coerceAtLeast(1)
            if (tick != lastCountdownTick && countdownTimer > 0f) {
                lastCountdownTick = tick
                pendingSounds.add(EngineSoundTrigger.COUNTDOWN_TICK)
            }
            if (countdownTimer <= 0f) {
                phase = EnginePhase.PLAYING
            }
            return
        }

        if (phase != EnginePhase.PLAYING) return

        elapsedSec += dt
        if (mode.timeLimitSec > 0f) {
            timeRemaining -= dt
            if (timeRemaining <= 0f) {
                timeRemaining = 0f
                phase = EnginePhase.VICTORY
                pendingSounds.add(EngineSoundTrigger.VICTORY)
                return
            }
        }

        // Rhythm pulse & Time Travel zones
        rhythmBeatPhase = (elapsedSec * 2.0f) % 1.0f
        if (mode == GameMode.TIME_TRAVEL) {
            val cycle = (elapsedSec % 10f)
            if (cycle < 5f) {
                timeTravelSpeedMul = 0.78f
                timeZoneLabel = "CHRONO SLOW ZONE"
            } else {
                timeTravelSpeedMul = 1.28f
                timeZoneLabel = "HYPER WARP ZONE"
            }
        }

        // Replay playback injection
        if (replayPlayback != null) {
            while (replayEventIdx < replayPlayback.events.size &&
                replayPlayback.events[replayEventIdx].timeSec <= elapsedSec
            ) {
                val ev = replayPlayback.events[replayEventIdx++]
                if (ev.type == "flap") {
                    val inv = isCurrentlyGravityInverted()
                    val imp = 490f * bird.impulseMultiplier * settings.tapSensitivity
                    birdVy = if (inv) imp else -imp
                    wingPhase = 1f
                    sonarTimer = 1.15f
                }
            }
        }

        // Ghost simulation
        if (ghostReplay != null) {
            while (ghostEventIdx < ghostReplay.events.size &&
                ghostReplay.events[ghostEventIdx].timeSec <= elapsedSec
            ) {
                val ev = ghostReplay.events[ghostEventIdx++]
                if (ev.type == "flap") {
                    ghostSimVy = if (mode.isReverseGravity) 490f else -490f
                }
            }
            val gGrav = mode.baseGravity * bird.weightMultiplier
            ghostSimVy += gGrav * dt
            ghostSimY = (ghostSimY + ghostSimVy * dt).coerceIn(40f, virtualHeight - 40f)
        }

        // Cooldowns & timers
        if (abilityCooldown > 0f) abilityCooldown = (abilityCooldown - dt).coerceAtLeast(0f)
        if (abilityActive > 0f) abilityActive = (abilityActive - dt).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (sonarTimer > 0f) sonarTimer = (sonarTimer - dt).coerceAtLeast(0f)
        if (gravityFlipTimer > 0f) gravityFlipTimer = (gravityFlipTimer - dt).coerceAtLeast(0f)
        if (wingPhase > 0f) wingPhase = (wingPhase - dt * 5f * preset.wingAnimSpeed.coerceIn(0.5f, 2.0f)).coerceAtLeast(0f)

        // Wind dynamics (including Flight Lab wind override)
        windForce = when {
            useFlightLabOverrides -> flightLab.wind
            mode == GameMode.NIGHTMARE || mode == GameMode.SURVIVAL_EXTREME -> sin(elapsedSec * 1.4f) * 240f
            mode == GameMode.SURVIVAL -> sin(elapsedSec * 0.9f) * (60f + score * 5f).coerceAtMost(220f)
            mode == GameMode.WEEKLY_CHALLENGE -> cos(elapsedSec * 1.1f) * 140f
            activeWorld == HoloWorld.FLOATING_ISLANDS || activeWorld == HoloWorld.SNOW_KINGDOM -> sin(elapsedSec * 0.7f) * 75f
            else -> 0f
        }

        // Physics integration
        val baseGrav = when {
            customLevel != null -> customLevel.gravity
            useFlightLabOverrides -> if (mode.isReverseGravity) -abs(flightLab.gravity) else flightLab.gravity
            else -> mode.baseGravity
        }
        val weightMul = if (useFlightLabOverrides) flightLab.characterWeight else bird.weightMultiplier
        val diffMul = if (useFlightLabOverrides) flightLab.difficultyMultiplier else settings.difficultyMultiplier
        val activeGrav = (if (gravityFlipTimer > 0f) -baseGrav else baseGrav) * weightMul * diffMul
        val airDrag = when {
            bird.ability == BirdAbility.GLIDE && abilityActive > 0f -> 2.2f
            useFlightLabOverrides -> flightLab.airResistance
            else -> 0.35f
        }

        birdVy += (activeGrav + windForce * 0.4f) * dt
        birdVy *= (1f - airDrag * dt).coerceIn(0.55f, 1f)
        if (bird.ability == BirdAbility.GLIDE && abilityActive > 0f && birdVy > 180f) {
            birdVy = 180f
        }
        birdY += birdVy * dt
        birdAngle = (birdVy / 14f).coerceIn(-38f, 65f)

        // Companion follow animation
        if (preset.companion != CompanionType.NONE) {
            companion.bobPhase += dt * 4.2f
            val targetCompanionY = (birdY - 34f + sin(companion.bobPhase) * 16f).coerceIn(36f, virtualHeight - 36f)
            companion.y += (targetCompanionY - companion.y) * (dt * 6f).coerceAtMost(1f)
            companion.x = birdX - 58f + cos(companion.bobPhase * 0.7f) * 8f
        }

        // Motion trail
        val maxTrail = (24 * preset.trailDensity.coerceIn(0.3f, 1.5f)).toInt().coerceIn(8, 36)
        if (!settings.reducedMotion) {
            while (trail.size >= maxTrail) trail.removeFirst()
            trail.addLast(TrailPoint(birdX - 18f, birdY, 0f))
        }
        val speed = computeScrollSpeed()
        val trailIter = trail.iterator()
        while (trailIter.hasNext()) {
            val pt = trailIter.next()
            pt.x -= speed * dt
            pt.age += dt
        }

        scrollDistance += speed * dt
        distanceMeters += (speed * dt) / 38f

        // Update Boss
        if (boss.active) {
            if (boss.introTimer > 0f) boss.introTimer = (boss.introTimer - dt).coerceAtLeast(0f)
            val bossSpeed = 1.1f + boss.phase * 0.55f + (boss.bossIndex - 1) * 0.35f
            boss.y = 500f + sin(elapsedSec * bossSpeed) * (200f + boss.phase * 18f)
            if (boss.hitFlash > 0f) boss.hitFlash = (boss.hitFlash - dt * 3f).coerceAtLeast(0f)
        }

        // Move & spawn world entities
        updateObstacles(dt, speed)
        updateCoins(dt, speed)
        updatePortals(dt, speed)
        updateCheckpointsAndZones(dt, speed)

        // Boundary check
        if (birdY - birdRadius < 0f || birdY + birdRadius > virtualHeight) {
            if (mode.isZenNoDeath || invulnTimer > 0f) {
                birdY = birdY.coerceIn(birdRadius + 8f, virtualHeight - birdRadius - 8f)
                birdVy = 0f
            } else if (shields > 0) {
                shields--
                invulnTimer = 1.3f
                birdY = 500f
                birdVy = 0f
                screenShake = 10f
                pendingSounds.add(EngineSoundTrigger.SHIELD_BREAK)
                addPopup("SHIELD SAVED!", birdX, birdY - 40f, 0xFF00E676)
            } else {
                triggerGameOver()
                return
            }
        }
    }

    private fun computeScrollSpeed(): Float {
        val base = when {
            customLevel != null -> customLevel.obstacleSpeed
            useFlightLabOverrides -> flightLab.obstacleSpeed
            else -> mode.baseSpeed
        }
        val escalation = when (mode) {
            GameMode.ENDLESS, GameMode.INFINITY_MODE -> (score * 4.2f).coerceAtMost(240f)
            GameMode.SPEED_RUSH -> (elapsedSec * 12f).coerceAtMost(320f)
            GameMode.NIGHTMARE, GameMode.SURVIVAL_EXTREME -> (score * 3.2f).coerceAtMost(195f)
            GameMode.SANDBOX_MODE -> 0f
            else -> (score * 1.5f).coerceAtMost(115f)
        }
        val diffMul = if (useFlightLabOverrides) flightLab.difficultyMultiplier else settings.difficultyMultiplier
        var speed = (base + escalation) * diffMul * timeTravelSpeedMul
        if (mode == GameMode.RHYTHM_FLIGHT) {
            speed *= (0.94f + sin(rhythmBeatPhase * 2f * PI.toFloat()) * 0.08f)
        }
        if (bird.ability == BirdAbility.DASH && abilityActive > 0f) speed *= 1.45f
        if (bird.ability == BirdAbility.SLOW_MO && abilityActive > 0f) speed *= 0.50f
        return speed
    }

    private fun updateObstacles(dt: Float, speed: Float) {
        val iter = obstacles.iterator()
        while (iter.hasNext()) {
            val obs = iter.next()
            obs.x -= speed * dt
            if (obs.isMoving) {
                obs.movePhase += obs.moveSpeed * dt
                val offset = sin(obs.movePhase) * (obs.moveAmplitude * virtualHeight)
                obs.currentGapCenterY = (obs.baseGapCenterY + offset)
                    .coerceIn(obs.gapHeight * 0.6f + 40f, virtualHeight - obs.gapHeight * 0.6f - 40f)
            }

            if (mode.isInvisibleObstacles) {
                val dist = abs(obs.x - birdX)
                val cloak = if (dist < 280f) 0.12f else 0.75f
                obs.sonarAlpha = if (sonarTimer > 0f) 0.92f else cloak
            } else {
                obs.sonarAlpha = 1f
            }

            // Scoring pass check
            if (!obs.passed && obs.x + obs.width * 0.5f < birdX - birdRadius) {
                obs.passed = true
                handleObstaclePassed(obs)
            }

            // Collision check (circle vs top & bottom pillar rectangles)
            val obsLeft = obs.x - obs.width * 0.5f * preset.obstacleScale
            val obsRight = obs.x + obs.width * 0.5f * preset.obstacleScale
            val gapTop = obs.currentGapCenterY - obs.gapHeight * 0.5f
            val gapBottom = obs.currentGapCenterY + obs.gapHeight * 0.5f

            if (birdX + birdRadius > obsLeft && birdX - birdRadius < obsRight) {
                val hitsTop = birdY - birdRadius < gapTop
                val hitsBottom = birdY + birdRadius > gapBottom
                if (hitsTop || hitsBottom) {
                    if (mode.isZenNoDeath || invulnTimer > 0f) {
                        // Phase softly in Zen or invuln
                    } else if (shields > 0) {
                        shields--
                        invulnTimer = 1.2f
                        screenShake = 10f
                        pendingSounds.add(EngineSoundTrigger.SHIELD_BREAK)
                        addPopup("SHIELD ABSORBED", birdX, birdY - 40f, 0xFF00E676)
                    } else if (mode == GameMode.PRACTICE && checkpoints.any { it.reached }) {
                        invulnTimer = 1.4f
                        birdY = checkpointY
                        birdVy = 0f
                        obs.passed = true
                        addPopup("CHECKPOINT RESPAWN", birdX, birdY - 40f, 0xFF38BDF8)
                    } else {
                        triggerGameOver()
                        return
                    }
                } else {
                    val topClearance = (birdY - birdRadius) - gapTop
                    val botClearance = gapBottom - (birdY + birdRadius)
                    if (min(topClearance, botClearance) in 1f..16f && !obs.passed) {
                        if (abs(obs.x - birdX) < 6f) {
                            nearMisses++
                            pendingSounds.add(EngineSoundTrigger.NEAR_MISS)
                            addPopup("NEAR MISS +1", birdX + 10f, birdY - 48f, 0xFFFFB300)
                            recordedEvents.add(ReplayEvent(elapsedSec, "near_miss", nearMisses))
                        }
                    }
                }
            }

            if (obs.x < -160f) {
                iter.remove()
            }
        }

        if (customLevel == null) {
            val spacing = when (mode) {
                GameMode.HARDCORE, GameMode.NIGHTMARE, GameMode.SURVIVAL_EXTREME, GameMode.ONE_LIFE_CHALLENGE -> 290f
                GameMode.SPEED_RUSH -> 340f
                else -> 320f
            }
            val spawnHorizon = maxOf(virtualWidth + 280f, 1020f)
            val rightmost = obstacles.maxOfOrNull { it.x } ?: 260f
            if (rightmost < spawnHorizon) {
                spawnProceduralObstacle(rightmost + spacing)
            }
        } else {
            if (obstacles.isEmpty() && customLevel.obstacles.isNotEmpty()) {
                phase = EnginePhase.VICTORY
                pendingSounds.add(EngineSoundTrigger.VICTORY)
            }
        }
    }

    private fun handleObstaclePassed(obs: ActiveObstacle) {
        val distFromCenter = abs(birdY - obs.currentGapCenterY)
        val isPerfect = distFromCenter < obs.gapHeight * 0.22f

        if (mode.isPerfectPassOnly && !isPerfect) {
            combo = 0
            score++
            pendingSounds.add(EngineSoundTrigger.SCORE)
            addPopup("EDGE PASS (COMBO LOST)", birdX, birdY - 40f, 0xFFFF3D57)
        } else {
            if (isPerfect) {
                perfectPasses++
                combo++
                bestCombo = max(bestCombo, combo)
                val bonus = if (combo >= 3) 2 else 1
                score += bonus
                pendingSounds.add(if (combo >= 3) EngineSoundTrigger.COMBO else EngineSoundTrigger.PERFECT_PASS)
                addPopup(
                    if (combo >= 2) "PERFECT x$combo!" else "PERFECT!",
                    birdX, birdY - 45f, 0xFF00E5FF
                )
                if (combo >= 5) {
                    recordedHighlights.add(ReplayHighlight(elapsedSec, "${combo}x Perfect Combo"))
                }
            } else {
                combo = 0
                score++
                pendingSounds.add(EngineSoundTrigger.SCORE)
            }
        }

        recordedEvents.add(ReplayEvent(elapsedSec, "score", score))

        // World Tour automatic world transition every 5 gates
        if (mode == GameMode.WORLD_TOUR && score > 0 && score % 5 == 0) {
            val nextW = HoloWorld.entries[(activeWorld.ordinal + 1) % HoloWorld.entries.size]
            activeWorld = nextW
            activeWeather = nextW.defaultWeather
            showBanner("WARP TO ${nextW.title.uppercase()}", 2.0f)
            pendingSounds.add(EngineSoundTrigger.PORTAL_TRANSITION)
        }

        // Infinity Mode random dynamic world/weather anomaly event every 10 passes
        if (mode == GameMode.INFINITY_MODE && score > 0 && score % 10 == 0) {
            val weathers = WeatherType.entries
            activeWeather = weathers[rng.nextInt(weathers.size)]
            showBanner("WEATHER SHIFT: ${activeWeather.label.uppercase()}", 2.0f)
        }

        // Boss Challenge & Boss Rush damage on pass
        if (boss.active) {
            boss.hp = (boss.hp - 1).coerceAtLeast(0)
            boss.hitFlash = 1f
            pendingSounds.add(EngineSoundTrigger.BOSS_HIT)
            emitParticles(virtualWidth - 90f, boss.y, 14, 0xFFFF3D57, 250f)
            val third = (boss.maxHp / 3).coerceAtLeast(1)
            boss.phase = when {
                boss.hp <= third -> 3
                boss.hp <= third * 2 -> 2
                else -> 1
            }
            if (boss.hp == 0) {
                score += 15
                if (boss.bossIndex < boss.bossTotal) {
                    emitParticles(virtualWidth - 90f, boss.y, 26, 0xFFFFB300, 320f)
                    configureBoss(index = boss.bossIndex + 1, total = boss.bossTotal)
                    pendingSounds.add(EngineSoundTrigger.PORTAL_TRANSITION)
                } else {
                    phase = EnginePhase.VICTORY
                    pendingSounds.add(EngineSoundTrigger.VICTORY)
                    recordedHighlights.add(ReplayHighlight(elapsedSec, "${boss.bossName} Defeated!"))
                }
            }
        }
    }

    private fun updateCoins(dt: Float, speed: Float) {
        val magnet = bird.ability == BirdAbility.FLIGHT_BOOST && abilityActive > 0f
        val iter = activeCoins.iterator()
        while (iter.hasNext()) {
            val c = iter.next()
            c.x -= speed * dt
            c.pulsePhase += dt * 4f
            if (!c.collected && magnet) {
                val dx = birdX - c.x
                val dy = birdY - c.y
                val dist = hypot(dx, dy)
                if (dist < 230f && dist > 1f) {
                    c.x += (dx / dist) * 360f * dt
                    c.y += (dy / dist) * 360f * dt
                }
            }
            if (!c.collected) {
                val dist = hypot(birdX - c.x, birdY - c.y)
                if (dist < birdRadius + c.radius) {
                    c.collected = true
                    coins += c.value
                    if (c.isTreasure) {
                        treasuresFound++
                        score += 2
                    } else if (mode == GameMode.COIN_RUSH) {
                        score += c.value
                    }
                    pendingSounds.add(EngineSoundTrigger.COIN)
                    val burstCol = when {
                        c.isTreasure -> 0xFFFFD166
                        c.isRare -> 0xFF00E5FF
                        else -> 0xFFFFB300
                    }
                    emitParticles(c.x, c.y, if (c.isRare || c.isTreasure) 16 else 8, burstCol, 175f)
                    val label = when {
                        c.isTreasure -> "+${c.value} TREASURE!"
                        c.isRare -> "+${c.value} RARE SHARD!"
                        else -> "+${c.value} COIN"
                    }
                    addPopup(label, c.x, c.y - 24f, burstCol)
                    recordedEvents.add(ReplayEvent(elapsedSec, if (c.isTreasure) "treasure" else "coin", coins))
                }
            }
            if (c.collected || c.x < -80f) {
                iter.remove()
            }
        }
    }

    private fun updatePortals(dt: Float, speed: Float) {
        val iter = portals.iterator()
        while (iter.hasNext()) {
            val portal = iter.next()
            portal.x -= speed * dt
            portal.spinPhase += dt * 3.5f

            if (!portal.triggered && hypot(birdX - portal.x, birdY - portal.y) < birdRadius + portal.radius) {
                portal.triggered = true
                portalsEntered++
                activeWorld = portal.targetWorld
                activeWeather = portal.targetWorld.defaultWeather
                invulnTimer = max(invulnTimer, 0.9f)
                if (mode == GameMode.PORTAL_RACE) {
                    score += 3
                    coins += 5
                    abilityActive = max(abilityActive, 1.4f)
                }
                if (portal.shiftsDimension && settings.allowDimensionShift2Dto3D) {
                    activeDimension = if (activeDimension == EngineDimension.MODE_2D) {
                        EngineDimension.MODE_3D
                    } else {
                        EngineDimension.MODE_2D
                    }
                }
                pendingSounds.add(EngineSoundTrigger.PORTAL_TRANSITION)
                emitParticles(portal.x, portal.y, 24, portal.targetWorld.portalHex, 260f)
                val shiftNote = if (portal.shiftsDimension && settings.allowDimensionShift2Dto3D) {
                    " • ${activeDimension.label.uppercase()}"
                } else ""
                showBanner("PORTAL: ${portal.targetWorld.title.uppercase()}$shiftNote", 2.2f)
                addPopup(if (mode == GameMode.PORTAL_RACE) "PORTAL +3 PTS!" else "DIMENSION SHIFT!", birdX, birdY - 56f, portal.targetWorld.portalHex)
            }

            if (portal.triggered || portal.x < -120f) {
                iter.remove()
            }
        }
    }

    private fun updateCheckpointsAndZones(dt: Float, speed: Float) {
        val cpIter = checkpoints.iterator()
        while (cpIter.hasNext()) {
            val cp = cpIter.next()
            cp.x -= speed * dt
            if (!cp.reached && cp.x < birdX) {
                cp.reached = true
                checkpointY = birdY
                pendingSounds.add(EngineSoundTrigger.CHECKPOINT)
                addPopup("CHECKPOINT: ${cp.label}", birdX, birdY - 60f, 0xFF38BDF8)
            }
            if (cp.x < -120f) cpIter.remove()
        }

        val ezIter = effectZones.iterator()
        while (ezIter.hasNext()) {
            val ez = ezIter.next()
            ez.x -= speed * dt
            if (!ez.triggered && abs(ez.x - birdX) < 34f) {
                ez.triggered = true
                when (ez.type) {
                    "boost" -> {
                        abilityActive = 2.0f
                        pendingSounds.add(EngineSoundTrigger.BOOST)
                        addPopup("SPEED RING!", birdX, birdY - 45f, 0xFF00E5FF)
                    }
                    "gravity_flip" -> {
                        gravityFlipTimer = 2.6f
                        addPopup("FLUX ZONE!", birdX, birdY - 45f, 0xFFF472B6)
                    }
                    "slow_mo" -> {
                        abilityActive = 2.5f
                        addPopup("CHRONO ZONE!", birdX, birdY - 45f, 0xFFA855F7)
                    }
                }
            }
            if (ez.x < -120f) ezIter.remove()
        }
    }

    private fun spawnInitialObstacles() {
        var x = maxOf(virtualWidth + 140f, 760f)
        repeat(5) {
            spawnProceduralObstacle(x)
            x += 320f
        }
    }

    private fun spawnProceduralObstacle(x: Float) {
        val diffMul = if (useFlightLabOverrides) flightLab.difficultyMultiplier else settings.difficultyMultiplier
        val gapRatio = (mode.gapRatio / diffMul.coerceIn(0.8f, 1.35f)).coerceIn(0.18f, 0.36f)
        val gapHeight = virtualHeight * gapRatio

        // Clamp vertical delta relative to previous obstacle so impossible jumps cannot be generated
        val minCenter = (gapHeight * 0.5f + 75f).coerceAtLeast(185f)
        val maxCenter = (virtualHeight - gapHeight * 0.5f - 75f).coerceAtMost(815f)
        val rawCenter = if (mode == GameMode.RHYTHM_FLIGHT) {
            500f + sin(nextObstacleId * 0.85f) * 210f
        } else {
            val maxJumpDelta = 260f
            val low = (lastSpawnGapCenterY - maxJumpDelta).coerceAtLeast(minCenter)
            val high = (lastSpawnGapCenterY + maxJumpDelta).coerceAtMost(maxCenter)
            low + rng.nextFloat() * (high - low).coerceAtLeast(10f)
        }
        val centerY = rawCenter.coerceIn(minCenter, maxCenter)
        lastSpawnGapCenterY = centerY

        val moving = mode.isMovingObstacles ||
            ((mode == GameMode.ENDLESS || mode == GameMode.INFINITY_MODE) && score >= 12 && rng.nextFloat() < 0.35f) ||
            (boss.active && boss.phase >= 2 && rng.nextFloat() < 0.5f)
        val id = nextObstacleId++

        obstacles.add(
            ActiveObstacle(
                id = id,
                x = x,
                baseGapCenterY = centerY,
                currentGapCenterY = centerY,
                gapHeight = gapHeight,
                width = 74f,
                isMoving = moving,
                movePhase = rng.nextFloat() * 6.28f,
                moveAmplitude = 0.08f + rng.nextFloat() * 0.05f,
                moveSpeed = 1.4f + rng.nextFloat() * 0.8f,
                colorHex = if (activeWorld != preset.world) activeWorld.accentHex else preset.obstacleColorHex
            )
        )

        // Coins, Rare Shards & Treasure Caches
        if (mode == GameMode.TREASURE_HUNT) {
            if (id % 3 == 0) {
                activeCoins.add(ActiveCoin(id * 10 + 99, x + 155f, (centerY + (rng.nextFloat() - 0.5f) * 140f).coerceIn(190f, 810f), radius = 25f, value = 15, isRare = true, isTreasure = true))
            } else {
                activeCoins.add(ActiveCoin(id * 10, x, centerY, value = 2))
            }
        } else if (mode.isCoinRush) {
            for (k in -1..1) {
                activeCoins.add(ActiveCoin(id * 10 + k + 2, x + k * 42f, centerY + k * 14f, value = 1))
            }
        } else if ((mode == GameMode.INFINITY_MODE || mode == GameMode.EXPLORATION_MODE) && rng.nextFloat() < 0.25f) {
            val isChest = rng.nextFloat() < 0.35f
            activeCoins.add(ActiveCoin(id * 10, x, centerY, radius = if (isChest) 24f else 22f, value = if (isChest) 12 else 5, isRare = true, isTreasure = isChest))
        } else if (rng.nextFloat() < 0.58f) {
            activeCoins.add(ActiveCoin(id * 10, x, centerY, value = 1))
        }

        // Dimension Shift & Speed Portals between gates
        val shouldSpawnPortal = when (mode) {
            GameMode.PORTAL_RACE -> id % 2 == 0
            GameMode.DIMENSION_CHALLENGE -> id % 4 == 0
            GameMode.INFINITY_MODE, GameMode.EXPLORATION_MODE -> id % 7 == 0
            else -> false
        }
        if (shouldSpawnPortal) {
            val worlds = HoloWorld.entries
            val nextW = worlds[(activeWorld.ordinal + 1 + rng.nextInt(3)) % worlds.size]
            val shiftDim = mode == GameMode.DIMENSION_CHALLENGE || (mode != GameMode.PORTAL_RACE && settings.allowDimensionShift2Dto3D && rng.nextFloat() < 0.55f)
            portals.add(
                ActiveDimensionPortal(
                    id = nextPortalId++,
                    x = x + 160f,
                    y = centerY.coerceIn(220f, 780f),
                    targetWorld = nextW,
                    shiftsDimension = shiftDim
                )
            )
        }

        // Checkpoints in Practice
        if (mode == GameMode.PRACTICE && id % 5 == 0) {
            checkpoints.add(ActiveCheckpoint(id, x + 150f, "CP-${id / 5}"))
        }
    }

    private fun loadCustomLevelEntities(level: CustomLevel) {
        level.obstacles.forEachIndexed { idx, o ->
            obstacles.add(
                ActiveObstacle(
                    id = idx + 1,
                    x = o.xPosition + 260f,
                    baseGapCenterY = o.gapCenterY * virtualHeight,
                    currentGapCenterY = o.gapCenterY * virtualHeight,
                    gapHeight = o.gapHeight * virtualHeight,
                    width = o.width,
                    isMoving = o.isMoving,
                    movePhase = idx * 0.7f,
                    moveAmplitude = o.moveAmplitude,
                    moveSpeed = o.moveSpeed,
                    colorHex = o.colorHex
                )
            )
        }
        level.coins.forEachIndexed { idx, c ->
            activeCoins.add(ActiveCoin(idx + 1, c.xPosition + 260f, c.yNormalized * virtualHeight, value = c.value))
        }
        level.checkpoints.forEachIndexed { idx, cp ->
            checkpoints.add(ActiveCheckpoint(idx + 1, cp.xPosition + 260f, cp.label))
        }
        level.effectZones.forEachIndexed { idx, ez ->
            effectZones.add(ActiveEffectZone(idx + 1, ez.xPosition + 260f, ez.type))
        }
    }

    private fun triggerGameOver() {
        phase = EnginePhase.GAME_OVER
        screenShake = if (settings.screenShakeEnabled && !settings.reducedMotion) 18f else 0f
        pendingSounds.add(EngineSoundTrigger.COLLISION)
        pendingSounds.add(EngineSoundTrigger.GAME_OVER)
        recordedEvents.add(ReplayEvent(elapsedSec, "death", score))
        emitParticles(birdX, birdY, 28, preset.birdAccentHex, 280f)
    }

    private fun emitParticles(x: Float, y: Float, count: Int, colorHex: Long, speed: Float) {
        if (settings.reducedMotion) return
        val scaledCount = (count * settings.particleIntensity * settings.graphicsQuality.particleMultiplier).toInt().coerceIn(0, 32)
        repeat(scaledCount) {
            val p = particlePool[particleCursor]
            particleCursor = (particleCursor + 1) % particlePool.size
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val mag = (0.3f + rng.nextFloat() * 0.7f) * speed
            p.active = true
            p.x = x
            p.y = y
            p.vx = cos(angle) * mag
            p.vy = sin(angle) * mag
            p.life = 0.45f + rng.nextFloat() * 0.45f
            p.maxLife = p.life
            p.size = 3.5f + rng.nextFloat() * 4.5f
            p.colorHex = colorHex
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particlePool) {
            if (!p.active) continue
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f) p.active = false
        }
    }

    private fun addPopup(text: String, x: Float, y: Float, colorHex: Long) {
        popups.add(FloatingPopup(nextPopupId++, text, x, y, 0.9f, colorHex))
    }

    private fun showBanner(text: String, durationSec: Float) {
        eventBanner = text
        eventBannerTimer = durationSec
    }

    private fun updatePopups(dt: Float) {
        val it = popups.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.y -= 55f * dt
            p.life -= dt
            if (p.life <= 0f) it.remove()
        }
    }

    private fun isCurrentlyGravityInverted(): Boolean {
        return mode.isReverseGravity xor (gravityFlipTimer > 0f)
    }

    private fun computeTrainingTrajectory(): List<Pair<Float, Float>> {
        if (!mode.isTrainingGuides || phase != EnginePhase.PLAYING) return emptyList()
        val pts = mutableListOf<Pair<Float, Float>>()
        var px = birdX
        var py = birdY
        var pvy = birdVy
        val g = (if (isCurrentlyGravityInverted()) -mode.baseGravity else mode.baseGravity) * bird.weightMultiplier
        val speed = computeScrollSpeed()
        val simDt = 0.045f
        repeat(10) {
            pvy += g * simDt
            py += pvy * simDt
            px += speed * simDt * 0.7f
            pts.add(px to py.coerceIn(20f, virtualHeight - 20f))
        }
        return pts
    }

    fun buildReplayRecord(title: String): ReplayRecord = ReplayRecord(
        id = "rep_${System.currentTimeMillis()}",
        title = title,
        modeId = mode.id,
        worldId = activeWorld.id,
        birdId = bird.id,
        seed = seed,
        score = score,
        bestCombo = bestCombo,
        coinsCollected = coins,
        durationSec = elapsedSec,
        events = recordedEvents.toList(),
        highlights = recordedHighlights.toList()
    )

    fun snapshot(): FlightSnapshot = FlightSnapshot(
        phase = phase,
        countdownSec = ceil(countdownTimer).toInt().coerceAtLeast(0),
        worldWidth = virtualWidth,
        worldHeight = virtualHeight,
        birdX = birdX,
        birdY = birdY,
        birdVy = birdVy,
        birdAngleDeg = birdAngle,
        birdRadius = birdRadius,
        wingFlapPhase = wingPhase,
        evolutionStage = evolutionStage,
        companionState = companion.copy(),
        activeDimension = activeDimension,
        activeWorld = activeWorld,
        activeWeather = activeWeather,
        score = score,
        combo = combo,
        bestCombo = bestCombo,
        coins = coins,
        treasuresFound = treasuresFound,
        perfectPasses = perfectPasses,
        nearMisses = nearMisses,
        portalsEntered = portalsEntered,
        distanceMeters = distanceMeters,
        elapsedSec = elapsedSec,
        timeRemainingSec = timeRemaining,
        shields = shields,
        abilityCooldownRemaining = abilityCooldown,
        abilityActiveRemaining = abilityActive,
        dashActive = bird.ability == BirdAbility.DASH && abilityActive > 0f,
        slowMoActive = bird.ability == BirdAbility.SLOW_MO && abilityActive > 0f,
        glideActive = bird.ability == BirdAbility.GLIDE && abilityActive > 0f,
        magnetActive = bird.ability == BirdAbility.FLIGHT_BOOST && abilityActive > 0f,
        gravityInverted = isCurrentlyGravityInverted(),
        sonarPulseRemaining = sonarTimer,
        windForce = windForce,
        screenShake = screenShake,
        skyTimeSec = skyTimeSec,
        scrollDistance = scrollDistance,
        rhythmBeatPhase = rhythmBeatPhase,
        timeZoneLabel = timeZoneLabel,
        eventBanner = eventBanner,
        boss = boss.copy(),
        obstacles = obstacles.map { it.copy() },
        activeCoins = activeCoins.map { it.copy() },
        portals = portals.map { it.copy() },
        checkpoints = checkpoints.map { it.copy() },
        effectZones = effectZones.map { it.copy() },
        particles = particlePool.filter { it.active }.map { it.copy() },
        trail = trail.map { it.copy() },
        popups = popups.toList(),
        trajectoryPoints = computeTrainingTrajectory(),
        ghostBirdY = if (ghostReplay != null) ghostSimY else null,
        ghostBirdAngle = (ghostSimVy / 14f).coerceIn(-35f, 55f),
        isReplayMode = replayPlayback != null
    )
}
