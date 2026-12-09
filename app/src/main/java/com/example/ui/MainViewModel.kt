package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioVisualCue
import com.example.audio.FlightAudioEngine
import com.example.audio.ProceduralSynth
import com.example.audio.WaveformExtractor
import com.example.data.*
import com.example.domain.model.*
import com.example.engine.EnginePhase
import com.example.engine.EngineSoundTrigger
import com.example.engine.FlightEngine
import com.example.engine.FlightSnapshot
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class TwoPlayerMatchState(
    val enabled: Boolean = false,
    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2",
    val currentTurn: Int = 1,
    val player1Score: Int? = null,
    val player2Score: Int? = null,
    val isTournament: Boolean = false,
    val round: Int = 1,
    val p1Wins: Int = 0,
    val p2Wins: Int = 0
)

data class ActiveGameSession(
    val isInGameplay: Boolean = false,
    val mode: GameMode = GameMode.CLASSIC,
    val bird: BirdCharacter = BirdCatalog.allBirds.first(),
    val snapshot: FlightSnapshot = FlightSnapshot(),
    val customLevel: CustomLevel? = null,
    val ghostReplay: ReplayRecord? = null,
    val challenge: ChallengePayload? = null,
    val isLevelTest: Boolean = false,
    val lastRunXpEarned: Int = 0,
    val lastRunCoinsEarned: Int = 0,
    val isNewHighScore: Boolean = false,
    val lastReplayRecord: ReplayRecord? = null
)

data class RedeemUiFeedback(
    val isSuccess: Boolean,
    val message: String
)

data class SecretRewardCelebration(
    val headline: String,
    val coinsAdded: Int,
    val newBalance: Int,
    val profileName: String
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SGDataVaultRepository(application)
    val audioEngine = FlightAudioEngine(application)

    val profile: StateFlow<PlayerProfile> = repo.profileFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProfile())

    val modeScores: StateFlow<Map<String, Int>> = repo.modeScoresFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val customLevels: StateFlow<List<CustomLevel>> = repo.customLevelsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val replays: StateFlow<List<ReplayRecord>> = repo.replaysFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val audioProfiles: StateFlow<List<AudioProfile>> = repo.audioProfilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AudioProfile.builtInPresets())

    val activeAudioProfileId: StateFlow<String> = repo.activeAudioProfileIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AudioPresetId.ORIGINAL_ARCADE.id)

    val activeAudio2DProfileId: StateFlow<String> = repo.activeAudio2DProfileIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AudioPresetId.ORIGINAL_ARCADE.id)

    val activeAudio3DProfileId: StateFlow<String> = repo.activeAudio3DProfileIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AudioPresetId.FUTURISTIC.id)

    val activeAudioProfile: StateFlow<AudioProfile> = combine(audioProfiles, activeAudioProfileId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull() ?: AudioProfile.builtInPresets().first()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AudioProfile.builtInPresets().first())

    val localProfiles: StateFlow<List<PlayerProfile>> = repo.localProfilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val developerRewardCodes: StateFlow<List<RewardCodeConfig>> = repo.developerRewardCodesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val coinTransactions: StateFlow<List<CoinTransaction>> = repo.coinTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val runHistory: StateFlow<List<RunHistoryEntry>> = repo.runHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val skillSummary: StateFlow<SkillRatingSummary> = combine(profile, runHistory) { p, rh ->
        SkillEvaluator.evaluate(p, rh)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SkillRatingSummary("D", 0, 0f, 0, 0))

    val flightLab: StateFlow<FlightLabConfig> = repo.flightLabFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, FlightLabConfig())

    val levelDraft: StateFlow<CustomLevel?> = repo.levelDraftFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val presets: StateFlow<List<CustomizationPreset>> = repo.customizationPresetsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, listOf(SGDataVaultRepository.defaultCustomizationPreset()))

    val activePresetId: StateFlow<String> = repo.activePresetIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "default_cyber")

    val activePreset: StateFlow<CustomizationPreset> = combine(presets, activePresetId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull() ?: SGDataVaultRepository.defaultCustomizationPreset()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SGDataVaultRepository.defaultCustomizationPreset())

    val unlockedAchievements: StateFlow<Map<String, Long>> = repo.unlockedAchievementsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val missionProgress: StateFlow<Map<String, MissionProgress>> = repo.missionStatesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val leaderboard: StateFlow<List<LocalLeaderboardEntry>> = repo.leaderboardFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val backups: StateFlow<List<VaultBackupEntity>> = repo.backupsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val settings: StateFlow<GameSettings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameSettings())

    val audioVisualCue: StateFlow<AudioVisualCue?> = audioEngine.visualCue
    val currentlyPreviewingSlot: StateFlow<String?> = audioEngine.currentlyPreviewingSlot

    private val _selectedMode = MutableStateFlow(GameMode.CLASSIC)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _session = MutableStateFlow(ActiveGameSession())
    val session: StateFlow<ActiveGameSession> = _session.asStateFlow()

    private val _twoPlayer = MutableStateFlow(TwoPlayerMatchState())
    val twoPlayer: StateFlow<TwoPlayerMatchState> = _twoPlayer.asStateFlow()

    private val _achievementBanner = MutableStateFlow<Achievement?>(null)
    val achievementBanner: StateFlow<Achievement?> = _achievementBanner.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _storageReport = MutableStateFlow(StorageUsageReport(0, 0, 0, 0))
    val storageReport: StateFlow<StorageUsageReport> = _storageReport.asStateFlow()

    private val _customBirdBitmap = MutableStateFlow<ImageBitmap?>(null)
    val customBirdBitmap: StateFlow<ImageBitmap?> = _customBirdBitmap.asStateFlow()

    private val _customBgBitmap = MutableStateFlow<ImageBitmap?>(null)
    val customBgBitmap: StateFlow<ImageBitmap?> = _customBgBitmap.asStateFlow()

    private val _replayEngineSnapshot = MutableStateFlow<FlightSnapshot?>(null)
    val replayEngineSnapshot: StateFlow<FlightSnapshot?> = _replayEngineSnapshot.asStateFlow()

    private val _replaySpeed = MutableStateFlow(1.0f)
    val replaySpeed: StateFlow<Float> = _replaySpeed.asStateFlow()

    private val _replayPlaying = MutableStateFlow(false)
    val replayPlaying: StateFlow<Boolean> = _replayPlaying.asStateFlow()

    // Photo Mode & 3D Telemetry
    private val _isPhotoMode = MutableStateFlow(false)
    val isPhotoMode: StateFlow<Boolean> = _isPhotoMode.asStateFlow()

    private val _photoFilter = MutableStateFlow(PhotoFilter.NONE)
    val photoFilter: StateFlow<PhotoFilter> = _photoFilter.asStateFlow()

    private val _photoPose = MutableStateFlow(BirdPose.SOARING)
    val photoPose: StateFlow<BirdPose> = _photoPose.asStateFlow()

    private val _photoZoom = MutableStateFlow(1.0f)
    val photoZoom: StateFlow<Float> = _photoZoom.asStateFlow()

    private val _freeCamYawDeg = MutableStateFlow(28f)
    val freeCamYawDeg: StateFlow<Float> = _freeCamYawDeg.asStateFlow()

    private val _freeCamPitchDeg = MutableStateFlow(14f)
    val freeCamPitchDeg: StateFlow<Float> = _freeCamPitchDeg.asStateFlow()

    private val _photoLightIntensity = MutableStateFlow(1.0f)
    val photoLightIntensity: StateFlow<Float> = _photoLightIntensity.asStateFlow()

    private val _gl3DFps = MutableStateFlow(60)
    val gl3DFps: StateFlow<Int> = _gl3DFps.asStateFlow()

    private val _gl3DFallbackTriggered = MutableStateFlow(false)
    val gl3DFallbackTriggered: StateFlow<Boolean> = _gl3DFallbackTriggered.asStateFlow()

    private val _redeemFeedback = MutableStateFlow<RedeemUiFeedback?>(null)
    val redeemFeedback: StateFlow<RedeemUiFeedback?> = _redeemFeedback.asStateFlow()

    private val _isRedeemingCode = MutableStateFlow(false)
    val isRedeemingCode: StateFlow<Boolean> = _isRedeemingCode.asStateFlow()

    private val _secretRewardCelebration = MutableStateFlow<SecretRewardCelebration?>(null)
    val secretRewardCelebration: StateFlow<SecretRewardCelebration?> = _secretRewardCelebration.asStateFlow()

    private var activeEngine: FlightEngine? = null
    private var loopJob: Job? = null
    private var replayEngine: FlightEngine? = null
    private var replayJob: Job? = null
    private var runFinalized = false

    init {
        viewModelScope.launch {
            repo.ensureSeededDefaults()
            refreshStorageUsage()
        }
        viewModelScope.launch {
            combine(
                audioProfiles,
                activeAudioProfileId,
                activeAudio2DProfileId,
                activeAudio3DProfileId,
                session
            ) { list, studioId, id2d, id3d, sess ->
                val targetId = if (sess.isInGameplay) {
                    if (sess.snapshot.activeDimension == EngineDimension.MODE_3D) id3d else id2d
                } else studioId
                list.find { it.id == targetId } ?: list.firstOrNull() ?: AudioProfile.builtInPresets().first()
            }.collect { prof ->
                audioEngine.updateProfile(prof)
            }
        }
        viewModelScope.launch {
            activePreset.collect { p ->
                _customBirdBitmap.value = decodeImageBitmap(p.customBirdImagePath)
                _customBgBitmap.value = decodeImageBitmap(p.customBgImagePath)
            }
        }
    }

    private suspend fun decodeImageBitmap(path: String?): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val f = File(path)
        if (!f.exists()) return@withContext null
        runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
    }

    fun clearStatusMessage() { _statusMessage.value = null }
    fun dismissAchievementBanner() { _achievementBanner.value = null }
    fun notifyMessage(msg: String) { _statusMessage.value = msg }

    fun selectMode(mode: GameMode) {
        _selectedMode.value = mode
        audioEngine.playSlot(AudioSlot.UI_BUTTON_CLICK, emitVisualCue = false)
    }

    fun updateTwoPlayer(state: TwoPlayerMatchState) {
        _twoPlayer.value = state
    }

    fun startNewGame(
        mode: GameMode = _selectedMode.value,
        customLevel: CustomLevel? = null,
        ghostReplay: ReplayRecord? = null,
        challenge: ChallengePayload? = null,
        isLevelTest: Boolean = false,
        dimensionOverride: EngineDimension? = null
    ) {
        stopGameLoop()
        runFinalized = false
        _isPhotoMode.value = false
        _gl3DFallbackTriggered.value = false
        val preset = activePreset.value
        val bird = BirdCatalog.findById(preset.birdId)
        val effectiveMode = if (customLevel != null) GameMode.CUSTOM_CHALLENGE else mode
        val initialDim = dimensionOverride ?: when {
            customLevel?.is3D == true -> EngineDimension.MODE_3D
            effectiveMode.prefers3D -> EngineDimension.MODE_3D
            else -> settings.value.preferredDimension
        }

        val seed = when {
            challenge != null -> challenge.seed
            effectiveMode == GameMode.DAILY_CHALLENGE -> {
                SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()).toLongOrNull() ?: 20261208L
            }
            effectiveMode == GameMode.WEEKLY_CHALLENGE -> {
                val cal = Calendar.getInstance()
                (cal.get(Calendar.YEAR) * 100L + cal.get(Calendar.WEEK_OF_YEAR))
            }
            else -> System.currentTimeMillis()
        }

        val evoStage = profile.value.birdEvolutionStage(bird.id)
        val engine = FlightEngine(
            mode = effectiveMode,
            bird = bird,
            settings = settings.value,
            preset = preset,
            seed = seed,
            customLevel = customLevel,
            ghostReplay = ghostReplay,
            flightLab = flightLab.value,
            initialDimension = initialDim,
            evolutionStage = evoStage
        )
        engine.reset(startWithCountdown = true)
        activeEngine = engine

        _session.value = ActiveGameSession(
            isInGameplay = true,
            mode = effectiveMode,
            bird = bird,
            snapshot = engine.snapshot(),
            customLevel = customLevel,
            ghostReplay = ghostReplay,
            challenge = challenge,
            isLevelTest = isLevelTest
        )

        audioEngine.playSlot(AudioSlot.GAME_START)
        startAppropriateMusicAndEnvironment(effectiveMode, preset)
        startGameLoop()
    }

    private fun startAppropriateMusicAndEnvironment(mode: GameMode, preset: CustomizationPreset) {
        val musicSlot = when (mode) {
            GameMode.BOSS_CHALLENGE, GameMode.BOSS_RUSH -> AudioSlot.MUSIC_BOSS
            GameMode.ENDLESS, GameMode.SPEED_RUSH, GameMode.INFINITY_MODE -> AudioSlot.MUSIC_ENDLESS
            else -> AudioSlot.MUSIC_CLASSIC
        }
        audioEngine.startMusic(musicSlot)

        val envSlot = when (preset.weather) {
            WeatherType.RAIN, WeatherType.STORM -> AudioSlot.ENV_RAIN
            else -> when (preset.world) {
                HoloWorld.UNDERWATER -> AudioSlot.ENV_WATER
                HoloWorld.GALAXY, HoloWorld.NEON_UNIVERSE, HoloWorld.HOLOGRAPHIC_TUNNEL, HoloWorld.INFINITE_UNIVERSE -> AudioSlot.ENV_SPACE
                HoloWorld.FLOATING_ISLANDS, HoloWorld.CRYSTAL_WORLD, HoloWorld.SNOW_KINGDOM -> AudioSlot.ENV_WIND
                HoloWorld.FANTASY_KINGDOM, HoloWorld.DREAM_WORLD -> AudioSlot.ENV_FOREST
                else -> AudioSlot.ENV_AMBIENT
            }
        }
        audioEngine.startEnvironment(envSlot)
    }

    fun updateViewportAspect(aspectRatio: Float) {
        activeEngine?.setViewportAspect(aspectRatio)
    }

    fun onGameTap() {
        activeEngine?.tap()
        triggerHaptic(light = true)
    }

    fun onTriggerAbility() {
        activeEngine?.triggerAbility()
        triggerHaptic(light = false)
    }

    fun pauseGame() {
        activeEngine?.pause()
        audioEngine.playSlot(AudioSlot.PAUSE, emitVisualCue = false)
        activeEngine?.let { _session.update { s -> s.copy(snapshot = it.snapshot()) } }
    }

    fun resumeGame() {
        activeEngine?.resume()
        audioEngine.playSlot(AudioSlot.RESUME, emitVisualCue = false)
        activeEngine?.let { _session.update { s -> s.copy(snapshot = it.snapshot()) } }
    }

    fun restartGame() {
        val s = _session.value
        audioEngine.playSlot(AudioSlot.RESTART, emitVisualCue = false)
        startNewGame(s.mode, s.customLevel, s.ghostReplay, s.challenge, s.isLevelTest)
    }

    fun exitGameplay() {
        stopGameLoop()
        _isPhotoMode.value = false
        audioEngine.stopMusic()
        audioEngine.stopEnvironment()
        _session.value = ActiveGameSession(isInGameplay = false)
    }

    fun toggleLiveDimension() {
        val eng = activeEngine ?: return
        val next = eng.toggleDimension()
        audioEngine.playSlot(AudioSlot.PORTAL_TRANSITION)
        _session.update { it.copy(snapshot = eng.snapshot()) }
        _statusMessage.value = "Switched to ${next.label}"
    }

    fun cycle3DCameraMode() {
        val all = Camera3DMode.entries
        val cur = settings.value.camera3DMode
        val next = all[(cur.ordinal + 1) % all.size]
        updateSettings { it.copy(camera3DMode = next) }
        _statusMessage.value = "3D Camera: ${next.label}"
    }

    fun report3DTelemetry(fps: Int) {
        _gl3DFps.value = fps
    }

    fun trigger3DFallbackTo2D(reason: String) {
        _gl3DFallbackTriggered.value = true
        activeEngine?.setDimension(EngineDimension.MODE_2D)
        _statusMessage.value = "2D Fallback active ($reason)"
    }

    fun enterPhotoMode() {
        pauseGame()
        _freeCamYawDeg.value = 28f
        _freeCamPitchDeg.value = 14f
        _photoLightIntensity.value = 1.0f
        _photoZoom.value = 1.0f
        _isPhotoMode.value = true
    }

    fun exitPhotoMode() {
        _isPhotoMode.value = false
    }

    fun setPhotoFilter(f: PhotoFilter) { _photoFilter.value = f }
    fun setPhotoPose(p: BirdPose) { _photoPose.value = p }
    fun setPhotoZoom(z: Float) { _photoZoom.value = z.coerceIn(0.65f, 2.0f) }
    fun setFreeCamYaw(deg: Float) { _freeCamYawDeg.value = deg.coerceIn(-180f, 180f) }
    fun setFreeCamPitch(deg: Float) { _freeCamPitchDeg.value = deg.coerceIn(-45f, 45f) }
    fun setPhotoLightIntensity(intensity: Float) { _photoLightIntensity.value = intensity.coerceIn(0.4f, 1.6f) }

    fun capturePhotoModeShot() {
        val snap = _session.value.snapshot
        val sess = _session.value
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = Bitmap.createBitmap(720, 405, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(android.graphics.Color.parseColor("#0B0E14"))
            val p = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#00E5FF")
                textSize = 30f
                isAntiAlias = true
            }
            canvas.drawText("FLIGHT56 PHOTO STUDIO • ${snap.activeWorld.title}", 28f, 64f, p)
            p.color = android.graphics.Color.WHITE
            p.textSize = 22f
            canvas.drawText("${sess.bird.name} • Filter: ${_photoFilter.value.label} • Pose: ${_photoPose.value.label}", 28f, 120f, p)
            canvas.drawText("Score ${snap.score} • Distance ${snap.distanceMeters.toInt()}m • ${snap.activeDimension.label}", 28f, 165f, p)
            p.color = android.graphics.Color.parseColor("#FF3D57")
            canvas.drawText("Designed & Developed by Sohom Giri (@itz_sg_063)", 28f, 340f, p)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 95, baos)
            val path = repo.saveBitmapBytesToVault(baos.toByteArray(), "photo").getOrNull()
            refreshStorageUsage()
            _statusMessage.value = if (path != null) "Photo saved to SG DataVault" else "Unable to save photo"
        }
    }

    private fun startGameLoop() {
        loopJob = viewModelScope.launch {
            val targetFps = if (settings.value.batterySaver) 30 else settings.value.targetFps.coerceIn(30, 120)
            val frameDelayMs = (1000L / targetFps).coerceAtLeast(8L)
            var lastNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs

                val engine = activeEngine ?: break
                engine.step(dt)
                drainEngineSounds(engine)
                val snap = engine.snapshot()
                _session.update { it.copy(snapshot = snap) }

                if ((snap.phase == EnginePhase.GAME_OVER || snap.phase == EnginePhase.VICTORY) && !runFinalized) {
                    runFinalized = true
                    finalizeRun(engine, snap)
                }
                delay(frameDelayMs)
            }
        }
    }

    private fun stopGameLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    private fun drainEngineSounds(engine: FlightEngine) {
        if (engine.pendingSounds.isEmpty()) return
        val triggers = engine.pendingSounds.toList()
        engine.pendingSounds.clear()
        val snap = engine.snapshot()
        val is3D = snap.activeDimension == EngineDimension.MODE_3D
        triggers.forEach { t ->
            val pan = if (is3D) {
                when (t) {
                    EngineSoundTrigger.BOSS_HIT -> 0.55f
                    EngineSoundTrigger.PORTAL_TRANSITION -> 0.0f
                    EngineSoundTrigger.COIN, EngineSoundTrigger.SCORE, EngineSoundTrigger.NEAR_MISS ->
                        ((snap.birdY - 0.5f) * 0.7f).coerceIn(-0.6f, 0.6f)
                    else -> null
                }
            } else null
            val slot = when (t) {
                EngineSoundTrigger.TAP -> AudioSlot.BIRD_TAP
                EngineSoundTrigger.SECOND_TAP -> AudioSlot.SECOND_TAP
                EngineSoundTrigger.SCORE -> AudioSlot.SCORE_INCREASE
                EngineSoundTrigger.PERFECT_PASS -> AudioSlot.PERFECT_PASS
                EngineSoundTrigger.COMBO -> AudioSlot.COMBO
                EngineSoundTrigger.COIN -> AudioSlot.COIN_COLLECTION
                EngineSoundTrigger.NEAR_MISS -> AudioSlot.BONUS_REWARD
                EngineSoundTrigger.CHECKPOINT -> AudioSlot.CHECKPOINT
                EngineSoundTrigger.SHIELD_BREAK -> AudioSlot.SHIELD
                EngineSoundTrigger.COLLISION -> {
                    triggerHaptic(light = false)
                    AudioSlot.COLLISION
                }
                EngineSoundTrigger.ABILITY -> AudioSlot.SPECIAL_ABILITY
                EngineSoundTrigger.BOOST -> AudioSlot.BOOST
                EngineSoundTrigger.BOSS_HIT -> AudioSlot.OBSTACLE_TOUCH
                EngineSoundTrigger.PORTAL_TRANSITION -> AudioSlot.PORTAL_TRANSITION
                EngineSoundTrigger.VICTORY -> AudioSlot.VICTORY
                EngineSoundTrigger.GAME_OVER -> AudioSlot.GAME_OVER
                EngineSoundTrigger.COUNTDOWN_TICK -> AudioSlot.COUNTDOWN
            }
            audioEngine.playSlot(slot, spatialPanOverride = pan)
        }
    }

    private fun finalizeRun(engine: FlightEngine, snap: FlightSnapshot) {
        audioEngine.stopMusic()
        audioEngine.stopEnvironment()

        val sess = _session.value
        val mode = sess.mode
        val prevBest = modeScores.value[mode.id] ?: 0
        val isNewBest = snap.score > prevBest && snap.score > 0
        if (isNewBest) {
            audioEngine.playSlot(AudioSlot.NEW_HIGH_SCORE)
        }

        val xpGain = ((snap.score * 10 * mode.scoreMultiplier) + snap.perfectPasses * 6 + snap.coins * 3).toInt().coerceAtLeast(10)
        val coinGain = snap.coins + (snap.score / 5) + if (snap.phase == EnginePhase.VICTORY) 15 else 0
        val replay = engine.buildReplayRecord("${mode.title} • ${snap.score}")

        _session.update {
            it.copy(
                lastRunXpEarned = xpGain,
                lastRunCoinsEarned = coinGain,
                isNewHighScore = isNewBest,
                lastReplayRecord = replay
            )
        }

        // Handle 2-Player Turn-Based updates
        val tp = _twoPlayer.value
        if (tp.enabled) {
            if (tp.currentTurn == 1) {
                _twoPlayer.value = tp.copy(player1Score = snap.score, currentTurn = 2)
            } else {
                val p1 = tp.player1Score ?: 0
                val p2 = snap.score
                val p1W = tp.p1Wins + if (p1 > p2) 1 else 0
                val p2W = tp.p2Wins + if (p2 > p1) 1 else 0
                _twoPlayer.value = tp.copy(player2Score = p2, p1Wins = p1W, p2Wins = p2W)
            }
        }

        viewModelScope.launch {
            repo.saveModeScore(mode.id, snap.score)

            val cur = profile.value
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val newStreak = if (cur.lastPlayedDate == today || cur.lastPlayedDate.isBlank()) cur.dailyStreak else cur.dailyStreak + 1

            val completedAcademy = cur.completedAcademyMissionIds.toMutableSet()
            var academyBonusXp = 0
            var academyBonusCoins = 0
            val newlyCompletedAcademy = mutableListOf<AcademyMission>()
            AcademyCatalog.missions.forEach { m ->
                if (m.mode == mode && snap.score >= m.targetScore && m.id !in completedAcademy) {
                    completedAcademy.add(m.id)
                    academyBonusXp += m.rewardXp
                    academyBonusCoins += m.rewardCoins
                    newlyCompletedAcademy.add(m)
                }
            }

            var newXp = cur.xp + xpGain + academyBonusXp
            var newLvl = cur.level
            while (newXp >= (newLvl * 250L + 150L)) {
                newXp -= (newLvl * 250L + 150L)
                newLvl++
            }

            // Auto-unlock birds & worlds by level
            val unlockedBirds = cur.unlockedBirdIds.toMutableSet()
            BirdCatalog.allBirds.filter { it.unlockCostCoins == 0 || (it.unlockLevel <= newLvl && it.unlockCostCoins <= 260) }
                .forEach { if (newLvl >= it.unlockLevel && it.unlockLevel > 1) unlockedBirds.add(it.id) }
            if (snap.score >= 5) unlockedBirds.add("nothing_dot")

            val unlockedWorlds = cur.unlockedWorldIds.toMutableSet()
            HoloWorld.entries.filter { it.unlockLevel <= newLvl }.forEach { unlockedWorlds.add(it.id) }

            val updatedBirdXp = cur.birdXpMap.toMutableMap()
            updatedBirdXp[sess.bird.id] = (updatedBirdXp[sess.bird.id] ?: 0) + xpGain + academyBonusXp

            val bossWinCount = if ((mode == GameMode.BOSS_CHALLENGE || mode == GameMode.BOSS_RUSH) && snap.phase == EnginePhase.VICTORY) 1 else 0
            val balanceAfterRun = cur.totalCoins + coinGain
            val finalBalance = balanceAfterRun + academyBonusCoins

            val updatedProfile = cur.copy(
                totalScore = cur.totalScore + snap.score,
                bestScore = maxOf(cur.bestScore, snap.score),
                totalGamesPlayed = cur.totalGamesPlayed + 1,
                totalObstaclesPassed = cur.totalObstaclesPassed + snap.score,
                totalFlightTimeSec = cur.totalFlightTimeSec + snap.elapsedSec.toLong().coerceAtLeast(1L),
                totalDistanceMeters = cur.totalDistanceMeters + snap.distanceMeters.toLong(),
                bestCombo = maxOf(cur.bestCombo, snap.bestCombo),
                totalCoins = finalBalance,
                xp = newXp,
                level = newLvl,
                dailyStreak = newStreak,
                lastPlayedDate = today,
                unlockedBirdIds = unlockedBirds,
                birdXpMap = updatedBirdXp,
                unlockedWorldIds = unlockedWorlds,
                totalPerfectPasses = cur.totalPerfectPasses + snap.perfectPasses,
                totalNearMisses = cur.totalNearMisses + snap.nearMisses,
                bossDefeats = cur.bossDefeats + bossWinCount,
                totalPortalsEntered = cur.totalPortalsEntered + snap.portalsEntered,
                totalAbilitiesUsed = cur.totalAbilitiesUsed + engine.abilitiesUsedInRun,
                completedAcademyMissionIds = completedAcademy,
                totalTreasuresFound = cur.totalTreasuresFound + snap.treasuresFound
            )
            repo.saveProfile(updatedProfile)

            val nowMs = System.currentTimeMillis()
            if (coinGain > 0) {
                repo.recordCoinTransaction(
                    CoinTransaction(
                        id = "tx_run_$nowMs",
                        timestampMs = nowMs,
                        deltaCoins = coinGain,
                        balanceAfter = balanceAfterRun,
                        reason = "${mode.title} Flight Reward",
                        category = "Gameplay"
                    )
                )
            }
            if (newlyCompletedAcademy.isNotEmpty()) {
                repo.recordCoinTransaction(
                    CoinTransaction(
                        id = "tx_acad_$nowMs",
                        timestampMs = nowMs + 1,
                        deltaCoins = academyBonusCoins,
                        balanceAfter = finalBalance,
                        reason = "Academy: ${newlyCompletedAcademy.joinToString { it.title }}",
                        category = "Academy"
                    )
                )
                _statusMessage.value = "Academy Mission Complete: +$academyBonusCoins Coins!"
            }

            repo.recordRunHistory(
                RunHistoryEntry(
                    id = "rh_$nowMs",
                    timestampMs = nowMs,
                    modeId = mode.id,
                    worldId = snap.activeWorld.id,
                    birdId = sess.bird.id,
                    dimensionId = snap.activeDimension.id,
                    score = snap.score,
                    distanceMeters = snap.distanceMeters,
                    durationSec = snap.elapsedSec,
                    coinsEarned = coinGain + academyBonusCoins,
                    treasuresFound = snap.treasuresFound
                )
            )

            if (snap.score > 0) {
                repo.addLeaderboardEntry(
                    LocalLeaderboardEntry(
                        id = "lb_$nowMs",
                        playerName = updatedProfile.playerName,
                        modeId = mode.id,
                        birdId = sess.bird.id,
                        score = snap.score,
                        combo = snap.bestCombo
                    )
                )
            }

            updateMissionsAfterRun(mode, snap, updatedProfile)
            evaluateAchievements(updatedProfile, modeScores.value + (mode.id to maxOf(prevBest, snap.score)), snap.score)

            if (settings.value.autoBackupEnabled && updatedProfile.totalGamesPlayed % 5 == 0) {
                repo.createBackup("Auto Backup #${updatedProfile.totalGamesPlayed}", isAuto = true)
            }
            refreshStorageUsage()
        }
    }

    private suspend fun updateMissionsAfterRun(mode: GameMode, snap: FlightSnapshot, p: PlayerProfile) {
        val period = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val currentMap = missionProgress.value
        MissionCatalog.allMissions.forEach { m ->
            val prev = currentMap[m.id] ?: MissionProgress(m.id, 0, false)
            if (prev.claimed) return@forEach
            val nextProg = when (m.metricKey) {
                "obstacles" -> prev.progress + snap.score
                "coins" -> prev.progress + snap.coins
                "perfect" -> prev.progress + snap.perfectPasses
                "daily_score" -> if (mode == GameMode.DAILY_CHALLENGE) maxOf(prev.progress, snap.score) else prev.progress
                "games" -> prev.progress + 1
                "nearmiss" -> prev.progress + snap.nearMisses
                "boss" -> if (mode == GameMode.BOSS_CHALLENGE && snap.phase == EnginePhase.VICTORY) prev.progress + 1 else prev.progress
                "total_obstacles" -> p.totalObstaclesPassed
                "total_coins" -> p.totalCoins
                "levels" -> p.totalLevelsCreated
                else -> prev.progress
            }.coerceAtMost(m.target)
            repo.saveMissionProgress(prev.copy(progress = nextProg), period)
        }
    }

    fun claimMissionReward(mission: Mission) {
        viewModelScope.launch {
            val mp = missionProgress.value[mission.id] ?: return@launch
            if (mp.claimed || mp.progress < mission.target) return@launch
            val period = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            repo.saveMissionProgress(mp.copy(claimed = true), period)
            val p = profile.value
            val nextCoins = p.totalCoins + mission.rewardCoins
            repo.saveProfile(p.copy(xp = p.xp + mission.rewardXp, totalCoins = nextCoins))
            if (mission.rewardCoins > 0) {
                repo.recordCoinTransaction(
                    CoinTransaction(
                        id = "tx_mis_${System.currentTimeMillis()}_${mission.id}",
                        timestampMs = System.currentTimeMillis(),
                        deltaCoins = mission.rewardCoins,
                        balanceAfter = nextCoins,
                        reason = "Mission: ${mission.title}",
                        category = "Mission"
                    )
                )
            }
            audioEngine.playSlot(AudioSlot.MISSION_COMPLETE)
            _statusMessage.value = "Mission claimed: +${mission.rewardXp} XP, +${mission.rewardCoins} Coins"
        }
    }

    private suspend fun evaluateAchievements(p: PlayerProfile, scores: Map<String, Int>, lastRunScore: Int) {
        val unlocked = unlockedAchievements.value
        var bonusXp = 0L
        var bonusCoins = 0
        var latestUnlocked: Achievement? = null

        AchievementCatalog.allAchievements.forEach { ach ->
            if (!unlocked.containsKey(ach.id)) {
                val value = ach.evaluator(p, scores, lastRunScore)
                if (value >= ach.targetValue) {
                    repo.unlockAchievement(ach.id, value)
                    bonusXp += ach.rewardXp
                    bonusCoins += ach.rewardCoins
                    latestUnlocked = ach
                }
            }
        }

        if (latestUnlocked != null) {
            val refreshed = p.copy(xp = p.xp + bonusXp, totalCoins = p.totalCoins + bonusCoins)
            // Unlock Studio Signature bird if >= 15 achievements
            val totalAch = unlocked.size + 1
            val finalProfile = if (totalAch >= 15) {
                refreshed.copy(unlockedBirdIds = refreshed.unlockedBirdIds + "studio_56")
            } else refreshed
            repo.saveProfile(finalProfile)
            _achievementBanner.value = latestUnlocked
            audioEngine.playSlot(AudioSlot.ACHIEVEMENT_UNLOCK)
        }
    }

    fun saveLastReplayToStudio() {
        val rec = _session.value.lastReplayRecord ?: return
        viewModelScope.launch {
            repo.saveReplay(rec)
            val p = profile.value.copy(totalReplaysSaved = profile.value.totalReplaysSaved + 1)
            repo.saveProfile(p)
            evaluateAchievements(p, modeScores.value, rec.score)
            _statusMessage.value = "Saved replay '${rec.title}' to Replay Studio"
        }
    }

    fun captureReplayScreenshot(replay: ReplayRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = Bitmap.createBitmap(480, 270, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(android.graphics.Color.parseColor("#0B0E14"))
            val p = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#00E5FF")
                textSize = 28f
                isAntiAlias = true
            }
            canvas.drawText("FLIGHT56 • ${replay.title}", 24f, 64f, p)
            p.color = android.graphics.Color.WHITE
            p.textSize = 22f
            canvas.drawText("Score: ${replay.score}  |  Combo: x${replay.bestCombo}  |  Coins: ${replay.coinsCollected}", 24f, 120f, p)
            p.color = android.graphics.Color.parseColor("#FF3D57")
            canvas.drawText("Duration: ${"%.1f".format(replay.durationSec)}s  |  MUSIC56 STUDIO", 24f, 175f, p)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 95, baos)
            val path = repo.saveBitmapBytesToVault(baos.toByteArray(), "shot").getOrNull()
            if (path != null) {
                repo.saveReplay(replay.copy(screenshotPath = path))
                _statusMessage.value = "Screenshot captured to SG DataVault"
            }
        }
    }

    fun toggleReplayFavorite(replay: ReplayRecord) {
        viewModelScope.launch {
            repo.saveReplay(replay.copy(isFavorite = !replay.isFavorite))
        }
    }

    fun deleteReplay(id: String) {
        viewModelScope.launch { repo.deleteReplay(id) }
    }

    // Replay Studio deterministic playback
    fun startReplayPlayback(replay: ReplayRecord) {
        stopReplayPlayback()
        val mode = GameMode.entries.find { it.id == replay.modeId } ?: GameMode.CLASSIC
        val bird = BirdCatalog.findById(replay.birdId)
        val preset = activePreset.value.copy(
            world = HoloWorld.entries.find { it.id == replay.worldId } ?: activePreset.value.world
        )
        val engine = FlightEngine(
            mode = mode,
            bird = bird,
            settings = settings.value,
            preset = preset,
            seed = replay.seed,
            replayPlayback = replay
        )
        engine.reset(startWithCountdown = false)
        engine.startFromReady()
        // Immediately enter PLAYING
        engine.step(0.01f)
        replayEngine = engine
        _replayPlaying.value = true
        _replayEngineSnapshot.value = engine.snapshot()

        replayJob = viewModelScope.launch {
            while (isActive) {
                if (_replayPlaying.value) {
                    val eng = replayEngine ?: break
                    val dt = 0.016f * _replaySpeed.value
                    eng.step(dt)
                    val snap = eng.snapshot()
                    _replayEngineSnapshot.value = snap
                    if (snap.phase == EnginePhase.GAME_OVER || snap.phase == EnginePhase.VICTORY || snap.elapsedSec >= replay.durationSec + 0.5f) {
                        _replayPlaying.value = false
                    }
                }
                delay(16L)
            }
        }
    }

    fun setReplaySpeed(speed: Float) { _replaySpeed.value = speed.coerceIn(0.25f, 2.5f) }
    fun toggleReplayPlayPause() { _replayPlaying.value = !_replayPlaying.value }
    fun stopReplayPlayback() {
        replayJob?.cancel()
        replayJob = null
        replayEngine = null
        _replayPlaying.value = false
        _replayEngineSnapshot.value = null
    }

    // Bird & World Unlocks
    fun selectBird(bird: BirdCharacter) {
        if (bird.id !in profile.value.unlockedBirdIds) return
        viewModelScope.launch {
            val cur = activePreset.value
            repo.saveCustomizationPreset(
                cur.copy(
                    birdId = bird.id,
                    birdPrimaryHex = bird.primaryColorHex,
                    birdAccentHex = bird.accentColorHex,
                    wingStyle = bird.wingStyle,
                    eyeStyle = bird.eyeStyle,
                    accessory = bird.accessory,
                    trailStyle = bird.trailStyle
                )
            )
            audioEngine.playSlot(AudioSlot.UI_TOGGLE, emitVisualCue = false)
            _statusMessage.value = "Equipped ${bird.name}"
        }
    }

    fun unlockBirdWithCoins(bird: BirdCharacter) {
        val p = profile.value
        if (bird.id in p.unlockedBirdIds) return
        if (p.totalCoins < bird.unlockCostCoins) {
            audioEngine.playSlot(AudioSlot.UI_ERROR, emitVisualCue = false)
            _statusMessage.value = "Need ${bird.unlockCostCoins} coins to unlock ${bird.name}"
            return
        }
        viewModelScope.launch {
            val nextBalance = p.totalCoins - bird.unlockCostCoins
            val updated = p.copy(
                totalCoins = nextBalance,
                unlockedBirdIds = p.unlockedBirdIds + bird.id
            )
            repo.saveProfile(updated)
            repo.recordCoinTransaction(
                CoinTransaction(
                    id = "tx_bird_${System.currentTimeMillis()}_${bird.id}",
                    timestampMs = System.currentTimeMillis(),
                    deltaCoins = -bird.unlockCostCoins,
                    balanceAfter = nextBalance,
                    reason = "Unlocked Bird: ${bird.name}",
                    category = "Shop"
                )
            )
            evaluateAchievements(updated, modeScores.value, 0)
            audioEngine.playSlot(AudioSlot.BONUS_REWARD)
            _statusMessage.value = "Unlocked ${bird.name}!"
        }
    }

    fun purchaseShopItem(item: ShopItem) {
        val p = profile.value
        val alreadyOwned = item.id in p.unlockedShopItemIds ||
            (item.unlockWorld != null && item.unlockWorld.id in p.unlockedWorldIds)
        if (alreadyOwned) {
            equipShopItem(item)
            return
        }
        if (p.totalCoins < item.costCoins) {
            audioEngine.playSlot(AudioSlot.UI_ERROR, emitVisualCue = false)
            _statusMessage.value = "Need ${item.costCoins} coins for ${item.title}"
            return
        }
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val nextBalance = p.totalCoins - item.costCoins
            val nextWorlds = if (item.unlockWorld != null) p.unlockedWorldIds + item.unlockWorld.id else p.unlockedWorldIds
            val updated = p.copy(
                totalCoins = nextBalance,
                unlockedShopItemIds = p.unlockedShopItemIds + item.id,
                unlockedWorldIds = nextWorlds
            )
            repo.saveProfile(updated)
            repo.recordCoinTransaction(
                CoinTransaction(
                    id = "tx_shop_${nowMs}_${item.id}",
                    timestampMs = nowMs,
                    deltaCoins = -item.costCoins,
                    balanceAfter = nextBalance,
                    reason = "Purchased ${item.title}",
                    category = "Shop"
                )
            )
            equipShopItemInternal(item)
            audioEngine.playSlot(AudioSlot.BONUS_REWARD)
            _statusMessage.value = "Unlocked & Equipped ${item.title}!"
        }
    }

    fun equipShopItem(item: ShopItem) {
        viewModelScope.launch {
            equipShopItemInternal(item)
            audioEngine.playSlot(AudioSlot.UI_TOGGLE, emitVisualCue = false)
            _statusMessage.value = "Equipped ${item.title}"
        }
    }

    private suspend fun equipShopItemInternal(item: ShopItem) {
        val cur = activePreset.value
        val updated = cur.copy(
            wingStyle = item.wingStyle ?: cur.wingStyle,
            trailStyle = item.trailStyle ?: cur.trailStyle,
            accessory = item.accessoryStyle ?: cur.accessory,
            companion = item.companionType ?: cur.companion,
            world = item.unlockWorld ?: cur.world
        )
        repo.saveCustomizationPreset(updated)
    }

    fun toggleFavoriteBird(birdId: String) {
        viewModelScope.launch {
            val p = profile.value
            val next = if (birdId in p.favoriteBirdIds) p.favoriteBirdIds - birdId else p.favoriteBirdIds + birdId
            repo.saveProfile(p.copy(favoriteBirdIds = next))
        }
    }

    fun selectWorld(world: HoloWorld) {
        if (world.id !in profile.value.unlockedWorldIds) {
            _statusMessage.value = "Reach Pilot Level ${world.unlockLevel} to unlock ${world.title}"
            return
        }
        viewModelScope.launch {
            repo.saveCustomizationPreset(activePreset.value.copy(world = world))
            audioEngine.playSlot(AudioSlot.UI_TAB_SWITCH, emitVisualCue = false)
            _statusMessage.value = "Entered HoloSpace: ${world.title}"
        }
    }

    // Customization Studio
    fun updateActivePreset(transform: (CustomizationPreset) -> CustomizationPreset) {
        viewModelScope.launch {
            repo.saveCustomizationPreset(transform(activePreset.value))
        }
    }

    fun saveAsNewPreset(name: String) {
        viewModelScope.launch {
            val newId = "preset_${System.currentTimeMillis()}"
            val copy = activePreset.value.copy(id = newId, name = name.ifBlank { "Custom Preset" })
            repo.saveCustomizationPreset(copy)
            repo.setActivePresetId(newId)
            _statusMessage.value = "Saved preset '${copy.name}'"
        }
    }

    fun activatePreset(id: String) {
        viewModelScope.launch { repo.setActivePresetId(id) }
    }

    fun deletePreset(id: String) {
        if (presets.value.size <= 1) return
        viewModelScope.launch {
            repo.deleteCustomizationPreset(id)
            val fallback = presets.value.firstOrNull { it.id != id }?.id ?: "default_cyber"
            repo.setActivePresetId(fallback)
        }
    }

    fun uploadCustomBirdImage(uri: Uri) {
        viewModelScope.launch {
            repo.copyImageUriToVault(uri, "bird").onSuccess { path ->
                updateActivePreset { it.copy(customBirdImagePath = path) }
                _statusMessage.value = "Custom bird artwork applied"
            }.onFailure {
                _statusMessage.value = "Image upload failed: ${it.message}"
            }
        }
    }

    fun uploadCustomBgImage(uri: Uri) {
        viewModelScope.launch {
            repo.copyImageUriToVault(uri, "bg").onSuccess { path ->
                updateActivePreset { it.copy(customBgImagePath = path) }
                _statusMessage.value = "Custom background image applied"
            }.onFailure {
                _statusMessage.value = "Image upload failed: ${it.message}"
            }
        }
    }

    // Custom Audio Studio 2.0
    fun selectAudioProfile(id: String) {
        viewModelScope.launch {
            repo.setActiveAudioProfileId(id)
            audioEngine.playSlot(AudioSlot.UI_TAB_SWITCH, emitVisualCue = false)
        }
    }

    fun bindDimensionAudioProfile(dim: EngineDimension, profileId: String) {
        viewModelScope.launch {
            repo.setActiveAudioProfileForDimension(dim, profileId)
            _statusMessage.value = "Assigned profile to ${dim.label}"
        }
    }

    fun createAudioProfile(name: String, duplicateFrom: AudioProfile? = null) {
        viewModelScope.launch {
            val id = "ap_${System.currentTimeMillis()}"
            val base = duplicateFrom ?: activeAudioProfile.value
            val next = base.copy(id = id, name = name.ifBlank { "Custom Profile" }, basePreset = AudioPresetId.CUSTOM)
            repo.saveAudioProfile(next)
            repo.setActiveAudioProfileId(id)
            _statusMessage.value = "Audio profile '${next.name}' created"
        }
    }

    fun renameAudioProfile(profileToRename: AudioProfile, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repo.saveAudioProfile(profileToRename.copy(name = newName.trim()))
        }
    }

    fun deleteAudioProfile(id: String) {
        if (AudioPresetId.entries.any { it.id == id }) {
            _statusMessage.value = "Built-in profiles cannot be deleted"
            return
        }
        viewModelScope.launch {
            repo.deleteAudioProfile(id)
            repo.setActiveAudioProfileId(AudioPresetId.ORIGINAL_ARCADE.id)
        }
    }

    fun updateAudioProfile(transform: (AudioProfile) -> AudioProfile) {
        viewModelScope.launch {
            repo.saveAudioProfile(transform(activeAudioProfile.value))
        }
    }

    fun updateAudioSlot(slotId: String, transform: (AudioSlotConfig) -> AudioSlotConfig) {
        viewModelScope.launch {
            val prof = activeAudioProfile.value
            val cur = prof.slots[slotId] ?: AudioSlotConfig(slotId)
            val updatedSlots = prof.slots + (slotId to transform(cur))
            repo.saveAudioProfile(prof.copy(slots = updatedSlots))
        }
    }

    fun uploadCustomAudioForSlot(slot: AudioSlot, uri: Uri) {
        viewModelScope.launch {
            repo.copyAudioUriToVault(uri, slot.id).onSuccess { (path, fileName) ->
                val peaks = WaveformExtractor.extractPeaksFromFile(path)
                updateAudioSlot(slot.id) { cfg ->
                    cfg.copy(
                        customFilePath = path,
                        customFileName = fileName,
                        waveformPeaks = peaks,
                        trimStartRatio = 0f,
                        trimEndRatio = 1f
                    )
                }
                val p = profile.value.copy(totalCustomAudioUploaded = profile.value.totalCustomAudioUploaded + 1)
                repo.saveProfile(p)
                evaluateAchievements(p, modeScores.value, 0)
                refreshStorageUsage()
                _statusMessage.value = "Assigned '$fileName' to ${slot.label}"
            }.onFailure {
                _statusMessage.value = "Audio upload error: ${it.message}"
            }
        }
    }

    fun resetAudioSlot(slot: AudioSlot) {
        viewModelScope.launch {
            updateAudioSlot(slot.id) {
                AudioSlotConfig(slotId = slot.id, loop = slot.defaultLoop)
            }
            _statusMessage.value = "Reset ${slot.label} to default synth"
        }
    }

    fun computeSlotWaveform(slot: AudioSlot): List<Float> {
        val cfg = activeAudioProfile.value.slots[slot.id]
        if (cfg != null && cfg.waveformPeaks.isNotEmpty()) return cfg.waveformPeaks
        val pcm = ProceduralSynth.synthesizeSlotPcm(slot, activeAudioProfile.value.basePreset)
        return ProceduralSynth.extractWaveformPeaks(pcm)
    }

    // Level Creator
    fun saveCustomLevel(level: CustomLevel) {
        viewModelScope.launch {
            repo.saveCustomLevel(level.copy(updatedAtMs = System.currentTimeMillis()))
            repo.saveLevelDraft(null)
            val p = profile.value.copy(totalLevelsCreated = customLevels.value.size.coerceAtLeast(1))
            repo.saveProfile(p)
            evaluateAchievements(p, modeScores.value, 0)
            _statusMessage.value = "Saved level '${level.name}'"
        }
    }

    fun autoSaveLevelDraft(level: CustomLevel) {
        viewModelScope.launch {
            repo.saveLevelDraft(level)
        }
    }

    fun duplicateCustomLevel(level: CustomLevel) {
        viewModelScope.launch {
            val copy = level.copy(
                id = "lvl_${System.currentTimeMillis()}",
                name = "${level.name} Copy",
                updatedAtMs = System.currentTimeMillis()
            )
            repo.saveCustomLevel(copy)
        }
    }

    fun deleteCustomLevel(id: String) {
        viewModelScope.launch { repo.deleteCustomLevel(id) }
    }

    // Flight Lab
    fun updateFlightLab(transform: (FlightLabConfig) -> FlightLabConfig) {
        viewModelScope.launch {
            repo.saveFlightLabConfig(transform(flightLab.value))
        }
    }

    fun resetFlightLabDefaults() {
        viewModelScope.launch {
            repo.saveFlightLabConfig(FlightLabConfig())
            _statusMessage.value = "Flight Lab physics restored to defaults"
        }
    }

    // Multi-Profile Local Accounts
    fun createLocalProfile(name: String) {
        viewModelScope.launch {
            val created = repo.createLocalProfile(name)
            _redeemFeedback.value = null
            _statusMessage.value = "Switched to new profile '${created.playerName}'"
        }
    }

    fun switchLocalProfile(profileId: String) {
        viewModelScope.launch {
            repo.switchLocalProfile(profileId)
            _redeemFeedback.value = null
            _statusMessage.value = "Active profile switched"
        }
    }

    fun deleteLocalProfile(profileId: String) {
        viewModelScope.launch {
            repo.deleteLocalProfile(profileId)
            _redeemFeedback.value = null
            _statusMessage.value = "Profile deleted"
        }
    }

    // Secret Reward Code Redemption
    fun applyRedeemCode(rawCode: String) {
        if (_isRedeemingCode.value) return
        _isRedeemingCode.value = true
        viewModelScope.launch {
            try {
                val activeName = profile.value.playerName
                when (val res = repo.redeemRewardCodeAtomically(rawCode)) {
                    is RedeemAttemptResult.Success -> {
                        audioEngine.playSlot(AudioSlot.BONUS_REWARD)
                        refreshStorageUsage()
                        _redeemFeedback.value = RedeemUiFeedback(isSuccess = true, message = res.statusMessage)
                        _secretRewardCelebration.value = SecretRewardCelebration(
                            headline = res.celebrationMessage,
                            coinsAdded = res.coinsAdded,
                            newBalance = res.newCoinBalance,
                            profileName = activeName
                        )
                    }
                    is RedeemAttemptResult.AlreadyRedeemed -> {
                        audioEngine.playSlot(AudioSlot.UI_ERROR, emitVisualCue = false)
                        _redeemFeedback.value = RedeemUiFeedback(isSuccess = false, message = res.statusMessage)
                    }
                    is RedeemAttemptResult.InvalidCode -> {
                        audioEngine.playSlot(AudioSlot.UI_ERROR, emitVisualCue = false)
                        _redeemFeedback.value = RedeemUiFeedback(isSuccess = false, message = res.statusMessage)
                    }
                }
            } finally {
                _isRedeemingCode.value = false
            }
        }
    }

    fun dismissSecretRewardCelebration() {
        _secretRewardCelebration.value = null
    }

    fun clearRedeemFeedback() {
        _redeemFeedback.value = null
    }

    fun devSaveRewardCode(rawCode: String, coins: Int, bannerMessage: String) {
        viewModelScope.launch {
            repo.saveDeveloperRewardCode(rawCode, coins, bannerMessage).onSuccess { cfg ->
                _statusMessage.value = "[DEV] Saved code ${cfg.normalizedCode} (+${cfg.coinsReward} coins)"
            }.onFailure {
                _statusMessage.value = "[DEV] ${it.message ?: "Invalid reward code config"}"
            }
        }
    }

    fun devToggleRewardCode(codeId: String, active: Boolean) {
        viewModelScope.launch {
            repo.toggleDeveloperRewardCode(codeId, active)
        }
    }

    fun devDeleteRewardCode(codeId: String) {
        viewModelScope.launch {
            repo.deleteDeveloperRewardCode(codeId)
            _statusMessage.value = "[DEV] Reward code removed"
        }
    }

    // Developer Testing Room Tools
    fun devGrantCoins(amount: Int = 100) {
        viewModelScope.launch {
            val p = profile.value
            val nextCoins = p.totalCoins + amount
            repo.saveProfile(p.copy(totalCoins = nextCoins))
            repo.recordCoinTransaction(
                CoinTransaction(
                    id = "tx_dev_${System.currentTimeMillis()}",
                    timestampMs = System.currentTimeMillis(),
                    deltaCoins = amount,
                    balanceAfter = nextCoins,
                    reason = "Developer Studio Grant",
                    category = "Developer"
                )
            )
            _statusMessage.value = "[DEV] Granted +$amount Coins"
        }
    }

    fun devUnlockAllWorlds() {
        viewModelScope.launch {
            val p = profile.value
            repo.saveProfile(p.copy(unlockedWorldIds = HoloWorld.entries.map { it.id }.toSet()))
            _statusMessage.value = "[DEV] Unlocked all 15 Worlds"
        }
    }

    fun devPreviewAchievementBanner() {
        val sample = AchievementCatalog.allAchievements.first()
        _achievementBanner.value = sample
    }

    fun devSpawnPortalInActiveGame() {
        activeEngine?.forceSpawnPortal()
    }

    fun devAdvanceBossInActiveGame() {
        activeEngine?.forceAdvanceBossPhase()
    }

    // Player Profile, Settings & SG DataVault
    fun updatePlayerName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(playerName = name.trim().take(28)))
        }
    }

    fun updatePlayerAvatar(birdId: String) {
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(avatarId = birdId))
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch {
            repo.saveSettings(transform(settings.value))
        }
    }

    fun createManualBackup(label: String = "Manual Vault Snapshot") {
        viewModelScope.launch {
            repo.createBackup(label, isAuto = false)
            val p = profile.value.copy(totalBackupsCreated = profile.value.totalBackupsCreated + 1)
            repo.saveProfile(p)
            evaluateAchievements(p, modeScores.value, 0)
            refreshStorageUsage()
            _statusMessage.value = "SG DataVault backup saved"
        }
    }

    fun restoreBackup(backupId: String) {
        viewModelScope.launch {
            repo.restoreFromBackupId(backupId).onSuccess {
                refreshStorageUsage()
                _statusMessage.value = "SG DataVault restored from backup"
            }.onFailure {
                _statusMessage.value = "Restore failed: ${it.message}"
            }
        }
    }

    fun exportVaultToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = repo.exportFullVaultJson()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot write to target file")
            }.onSuccess {
                _statusMessage.value = "SG DataVault exported as JSON"
            }.onFailure {
                _statusMessage.value = "Export failed: ${it.message}"
            }
        }
    }

    fun importVaultFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.readText() ?: error("Cannot read file")
                repo.restoreFromJson(json).getOrThrow()
            }.onSuccess {
                refreshStorageUsage()
                _statusMessage.value = "SG DataVault imported & validated successfully"
            }.onFailure {
                _statusMessage.value = "Import rejected: ${it.message}"
            }
        }
    }

    fun importJsonString(kind: String, rawJson: String) {
        viewModelScope.launch {
            when (kind) {
                "vault" -> repo.restoreFromJson(rawJson).onSuccess {
                    _statusMessage.value = "SG DataVault restored from JSON"
                }.onFailure { _statusMessage.value = "Invalid Vault JSON: ${it.message}" }
                "level" -> runCatching { SGDataVaultSerializer.deserializeLevel(rawJson) }.onSuccess { lvl ->
                    repo.saveCustomLevel(lvl.copy(id = "lvl_${System.currentTimeMillis()}"))
                    _statusMessage.value = "Imported level '${lvl.name}'"
                }.onFailure { _statusMessage.value = "Invalid Level JSON" }
                "audio" -> runCatching { SGDataVaultSerializer.deserializeAudioProfile(rawJson) }.onSuccess { ap ->
                    val newId = "ap_${System.currentTimeMillis()}"
                    repo.saveAudioProfile(ap.copy(id = newId))
                    repo.setActiveAudioProfileId(newId)
                    _statusMessage.value = "Imported audio profile '${ap.name}'"
                }.onFailure { _statusMessage.value = "Invalid Audio Profile JSON" }
                "challenge" -> SGDataVaultSerializer.deserializeChallenge(rawJson).onSuccess { ch ->
                    val m = GameMode.entries.find { it.id == ch.modeId } ?: GameMode.CLASSIC
                    startNewGame(mode = m, challenge = ch)
                }.onFailure { _statusMessage.value = "Invalid Challenge JSON" }
            }
        }
    }

    fun runVaultRecovery() {
        viewModelScope.launch {
            _statusMessage.value = repo.runRecoveryRepair()
            refreshStorageUsage()
        }
    }

    fun clearAllVaultData() {
        viewModelScope.launch {
            repo.clearAllUserData()
            refreshStorageUsage()
            _statusMessage.value = "SG DataVault reset to clean defaults"
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            _storageReport.value = repo.computeStorageUsage()
        }
    }

    private fun triggerHaptic(light: Boolean) {
        val s = settings.value
        if (!s.vibrationEnabled) return
        val ctx = getApplication<Application>()
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val ms = if (light) (12 * s.hapticIntensity).toLong().coerceAtLeast(6L)
            else (42 * s.hapticIntensity).toLong().coerceAtLeast(15L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = ((if (light) 90 else 200) * s.hapticIntensity).toInt().coerceIn(20, 255)
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        stopReplayPlayback()
        audioEngine.release()
    }
}
