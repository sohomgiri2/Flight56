package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioVisualCue
import com.example.data.SGDataVaultSerializer
import com.example.domain.model.*
import com.example.engine.EnginePhase
import com.example.engine.Flight3DViewport
import com.example.engine.HybridCanvasRenderer.renderFlightScene
import com.example.ui.ActiveGameSession
import com.example.ui.TwoPlayerMatchState
import com.example.ui.components.AudioVisualCueBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber

private enum class ModeCategoryFilter(val label: String) {
    ALL("All (${GameMode.entries.size})"),
    ARCADE("Classic & Arcade"),
    UNIVERSE("3D & Universe"),
    BOSS_SURVIVAL("Boss & Survival"),
    LAB_PRACTICE("Practice & Lab")
}

@Composable
fun PlayLobbyScreen(
    selectedMode: GameMode,
    modeScores: Map<String, Int>,
    replays: List<ReplayRecord>,
    customLevels: List<CustomLevel>,
    twoPlayer: TwoPlayerMatchState,
    preferredDimension: EngineDimension,
    onSelectMode: (GameMode) -> Unit,
    onSelectDimension: (EngineDimension) -> Unit,
    onUpdateTwoPlayer: (TwoPlayerMatchState) -> Unit,
    onStartGame: (GameMode, CustomLevel?, ReplayRecord?, EngineDimension?) -> Unit,
    onImportChallengeJson: (String) -> Unit
) {
    var selectedGhostId by remember { mutableStateOf<String?>(null) }
    var selectedCustomLevelId by remember { mutableStateOf(customLevels.firstOrNull()?.id) }
    var showChallengeDialog by remember { mutableStateOf(false) }
    var challengeInput by remember { mutableStateOf("") }
    var modeFilter by remember { mutableStateOf(ModeCategoryFilter.ALL) }

    val selectedGhost = replays.find { it.id == selectedGhostId }
    val selectedLevel = customLevels.find { it.id == selectedCustomLevelId }

    val filteredModes = remember(modeFilter) {
        when (modeFilter) {
            ModeCategoryFilter.ALL -> GameMode.entries
            ModeCategoryFilter.ARCADE -> listOf(
                GameMode.CLASSIC, GameMode.ENDLESS, GameMode.SPEED_RUSH, GameMode.TIME_ATTACK,
                GameMode.COIN_RUSH, GameMode.PERFECT_PASS, GameMode.REVERSE_GRAVITY,
                GameMode.MOVING_OBSTACLES, GameMode.INVISIBLE_OBSTACLES, GameMode.RHYTHM_FLIGHT,
                GameMode.TREASURE_HUNT
            )
            ModeCategoryFilter.UNIVERSE -> listOf(
                GameMode.INFINITY_MODE, GameMode.DIMENSION_CHALLENGE, GameMode.WORLD_TOUR,
                GameMode.EXPLORATION_MODE, GameMode.FLIGHT_SIMULATOR_3D, GameMode.TIME_TRAVEL,
                GameMode.GHOST_RIVAL, GameMode.PORTAL_RACE
            )
            ModeCategoryFilter.BOSS_SURVIVAL -> listOf(
                GameMode.BOSS_CHALLENGE, GameMode.BOSS_RUSH, GameMode.HARDCORE,
                GameMode.NIGHTMARE, GameMode.SURVIVAL, GameMode.SURVIVAL_EXTREME,
                GameMode.ONE_LIFE_CHALLENGE, GameMode.DAILY_CHALLENGE, GameMode.WEEKLY_CHALLENGE,
                GameMode.TOURNAMENT
            )
            ModeCategoryFilter.LAB_PRACTICE -> listOf(
                GameMode.PRACTICE, GameMode.TRAINING, GameMode.ZEN,
                GameMode.MISSION_MODE, GameMode.CUSTOM_CHALLENGE, GameMode.SANDBOX_MODE
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Flight Command",
                subtitle = "${GameMode.entries.size} modes • Genuine 2D + 3D Universe • Ghost & 2P",
                action = {
                    OutlinedButton(onClick = { showChallengeDialog = true }) {
                        Icon(Icons.Default.QrCode, contentDescription = "Challenge JSON", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Challenge")
                    }
                }
            )
        }

        // Launch Bar, 2D/3D Engine Switch & Competition Options
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedMode.title, style = MaterialTheme.typography.titleLarge)
                        Text(selectedMode.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Best: ${modeScores[selectedMode.id] ?: 0} • ${selectedMode.scoreMultiplier}x XP/Score",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onStartGame(
                                selectedMode,
                                if (selectedMode == GameMode.CUSTOM_CHALLENGE) selectedLevel else null,
                                selectedGhost,
                                preferredDimension
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("launch_selected_mode_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Start flight")
                        Spacer(Modifier.width(4.dp))
                        Text("START")
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngineDimension.entries.forEach { dim ->
                        FilterChip(
                            selected = preferredDimension == dim,
                            onClick = { onSelectDimension(dim) },
                            label = { Text(dim.label) },
                            leadingIcon = {
                                Icon(
                                    if (dim == EngineDimension.MODE_3D) Icons.Default.ViewInAr else Icons.Default.Layers,
                                    contentDescription = dim.label,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("engine_dim_${dim.id}")
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Local 2-Player / Tournament", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (twoPlayer.enabled) "Active: ${twoPlayer.player1Name} vs ${twoPlayer.player2Name} (${twoPlayer.p1Wins}-${twoPlayer.p2Wins})"
                            else "Alternate runs on one device & track series wins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = twoPlayer.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateTwoPlayer(
                                twoPlayer.copy(
                                    enabled = enabled,
                                    isTournament = selectedMode == GameMode.TOURNAMENT,
                                    currentTurn = 1,
                                    player1Score = null,
                                    player2Score = null
                                )
                            )
                        }
                    )
                }

                if (replays.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Ghost Replay Race", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedGhostId == null,
                                onClick = { selectedGhostId = null },
                                label = { Text("No Ghost") }
                            )
                        }
                        items(replays.take(4), key = { it.id }) { rep ->
                            FilterChip(
                                selected = selectedGhostId == rep.id,
                                onClick = { selectedGhostId = rep.id },
                                label = { Text("${rep.score}pt Ghost", maxLines = 1) }
                            )
                        }
                    }
                }

                if (selectedMode == GameMode.CUSTOM_CHALLENGE && customLevels.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Select Custom Level", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(customLevels, key = { it.id }) { lvl ->
                            FilterChip(
                                selected = selectedCustomLevelId == lvl.id,
                                onClick = { selectedCustomLevelId = lvl.id },
                                label = { Text(lvl.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ModeCategoryFilter.entries) { filter ->
                    FilterChip(
                        selected = modeFilter == filter,
                        onClick = { modeFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        // Filtered Modes List
        items(filteredModes, key = { it.id }) { mode ->
            val isSelected = mode == selectedMode
            val best = modeScores[mode.id] ?: 0
            GlassCard(
                accentColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
                onClick = { onSelectMode(mode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mode_card_${mode.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(mode.title, style = MaterialTheme.typography.titleMedium)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "${mode.scoreMultiplier}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (mode.prefers3D) {
                                Surface(shape = RoundedCornerShape(6.dp), color = SolarAmber.copy(alpha = 0.2f)) {
                                    Text("3D", style = MaterialTheme.typography.labelSmall, color = SolarAmber, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("BEST $best", style = MaterialTheme.typography.labelLarge, color = if (best > 0) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isSelected) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onStartGame(
                                        mode,
                                        if (mode == GameMode.CUSTOM_CHALLENGE) selectedLevel else null,
                                        selectedGhost,
                                        if (mode.prefers3D) EngineDimension.MODE_3D else preferredDimension
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                            ) {
                                Text("FLY")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChallengeDialog) {
        AlertDialog(
            onDismissRequest = { showChallengeDialog = false },
            title = { Text("Import Friend Challenge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste shareable FLIGHT56 challenge JSON to race the exact same seed and target score.")
                    OutlinedTextField(
                        value = challengeInput,
                        onValueChange = { challengeInput = it },
                        label = { Text("Challenge JSON") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onImportChallengeJson(challengeInput)
                    showChallengeDialog = false
                }) { Text("Launch Challenge") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showChallengeDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
fun GameplayArenaScreen(
    session: ActiveGameSession,
    preset: CustomizationPreset,
    settings: GameSettings,
    twoPlayer: TwoPlayerMatchState,
    bestModeScore: Int,
    customBirdBitmap: ImageBitmap?,
    customBgBitmap: ImageBitmap?,
    audioVisualCue: AudioVisualCue?,
    isPhotoMode: Boolean,
    photoFilter: PhotoFilter,
    photoPose: BirdPose,
    photoZoom: Float,
    freeCamYawDeg: Float,
    freeCamPitchDeg: Float,
    photoLightIntensity: Float,
    gl3DFps: Int,
    glFallbackTriggered: Boolean,
    onViewportAspect: (Float) -> Unit,
    onTap: () -> Unit,
    onTriggerAbility: () -> Unit,
    onToggleDimension: () -> Unit,
    onCycle3DCamera: () -> Unit,
    onReport3DFps: (Int) -> Unit,
    on3DFallback: (String) -> Unit,
    onEnterPhotoMode: () -> Unit,
    onExitPhotoMode: () -> Unit,
    onPhotoFilter: (PhotoFilter) -> Unit,
    onPhotoPose: (BirdPose) -> Unit,
    onPhotoZoom: (Float) -> Unit,
    onFreeCamYaw: (Float) -> Unit,
    onFreeCamPitch: (Float) -> Unit,
    onPhotoLightIntensity: (Float) -> Unit,
    onCapturePhotoShot: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
    onSaveReplay: () -> Unit,
    onNextTwoPlayerTurn: () -> Unit,
    onNotify: (String) -> Unit
) {
    val snap = session.snapshot
    val clipboard = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }
    val hud = preset.hudConfig

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val use3D = snap.activeDimension == EngineDimension.MODE_3D && !glFallbackTriggered

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.Spacebar, Key.DirectionUp, Key.W -> {
                            onTap()
                            true
                        }
                        Key.E -> {
                            onTriggerAbility()
                            true
                        }
                        Key.P -> {
                            if (snap.phase == EnginePhase.PAUSED) onResume() else onPause()
                            true
                        }
                        Key.R -> {
                            onRestart()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .onSizeChanged { sz ->
                if (sz.height > 0) {
                    onViewportAspect(sz.width.toFloat() / sz.height.toFloat())
                }
            }
            .pointerInput(snap.phase, isPhotoMode) {
                if (!isPhotoMode) {
                    detectTapGestures(onTap = { onTap() })
                }
            }
            .testTag("gameplay_canvas")
    ) {
        // Real-time 3D OpenGL ES Engine OR 2D Hybrid Canvas Renderer
        Box(modifier = Modifier.fillMaxSize()) {
            if (use3D) {
                Flight3DViewport(
                    snapshot = snap,
                    preset = preset,
                    settings = settings,
                    poseOverride = if (isPhotoMode) photoPose else null,
                    isPhotoMode = isPhotoMode,
                    photoFilter = photoFilter,
                    photoZoom = photoZoom,
                    freeCamYawDeg = freeCamYawDeg,
                    freeCamPitchDeg = freeCamPitchDeg,
                    photoLightIntensity = photoLightIntensity,
                    onTelemetry = { fps, _ -> onReport3DFps(fps) },
                    onFallbackTo2D = on3DFallback,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = if (isPhotoMode) photoZoom else 1f,
                            scaleY = if (isPhotoMode) photoZoom else 1f
                        )
                ) {
                    renderFlightScene(
                        snapshot = snap,
                        preset = preset,
                        settings = settings,
                        customBirdBitmap = customBirdBitmap,
                        customBgBitmap = customBgBitmap,
                        photoFilter = if (isPhotoMode) photoFilter else PhotoFilter.NONE,
                        poseOverride = if (isPhotoMode) photoPose else null
                    )
                }
            }
        }

        // Top HUD (Respects HudConfig transparency, scale, anchor, and toggles)
        if (!isPhotoMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .alpha(hud.transparency.coerceIn(0.4f, 1f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x990B0E14),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.graphicsLayer(scaleX = hud.scale, scaleY = hud.scale)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${snap.score}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = Color.White,
                                modifier = Modifier.testTag("hud_score")
                            )
                            if (preset.hudLayout != HudLayoutStyle.MINIMAL_CORNER) {
                                Column {
                                    Text(
                                        "${session.mode.title} • ${snap.activeWorld.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(snap.activeWorld.portalHex)
                                    )
                                    val sub = buildString {
                                        if (snap.combo >= 2) append("x${snap.combo} COMBO ")
                                        if (hud.showHealthShieldBar && snap.shields > 0) append("• ${snap.shields} SHD ")
                                        if (hud.showTimer && session.mode.timeLimitSec > 0f) append("• ${snap.timeRemainingSec.toInt()}s ")
                                        if (twoPlayer.enabled) append("• P${twoPlayer.currentTurn} ")
                                    }.ifBlank { "Coins: ${snap.coins} • ${snap.distanceMeters.toInt()}m" }
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Live 2D <-> 3D Engine Switch Chip
                        Surface(
                            onClick = onToggleDimension,
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xAA0B0E14),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("live_dimension_toggle")
                        ) {
                            Text(
                                if (use3D) "3D" else "2D",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        if (use3D) {
                            Surface(
                                onClick = onCycle3DCamera,
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xAA0B0E14),
                                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    Icons.Default.Videocam,
                                    contentDescription = "Cycle 3D camera",
                                    tint = SolarAmber,
                                    modifier = Modifier.padding(6.dp).size(18.dp)
                                )
                            }
                        }

                        if ((settings.showDebugFps || hud.showTelemetryInfo)) {
                            Surface(shape = RoundedCornerShape(8.dp), color = Color(0x99000000)) {
                                Text(
                                    "${if (use3D) gl3DFps else settings.targetFps} FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBoost,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onPause,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0x990B0E14))
                                .testTag("gameplay_pause_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause game", tint = Color.White)
                        }
                    }
                }

                // Event / Dimension Shift / Time Travel / Rival Delta / 2D Fallback Banner
                val bannerText = snap.eventBanner ?: snap.timeZoneLabel
                if (!bannerText.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xBB0B0E14),
                        border = BorderStroke(1.dp, Color(snap.activeWorld.portalHex))
                    ) {
                        Text(
                            bannerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                val rivalTarget = session.challenge?.targetScore ?: session.ghostReplay?.score ?: bestModeScore
                if (rivalTarget > 0) {
                    val delta = snap.score - rivalTarget
                    val deltaLabel = when {
                        delta > 0 -> "RIVAL AHEAD +$delta"
                        delta == 0 -> "RIVAL TIED ($rivalTarget)"
                        else -> "TARGET $rivalTarget (${delta})"
                    }
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xAA0B0E14),
                        border = BorderStroke(1.dp, if (delta >= 0) EmeraldBoost else SolarAmber)
                    ) {
                        Text(
                            deltaLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (delta >= 0) EmeraldBoost else SolarAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (glFallbackTriggered) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xAA3A1A1F),
                        border = BorderStroke(1.dp, SolarAmber)
                    ) {
                        Text(
                            "2D Compatibility Fallback Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Boss Sentinel / Colossus / Sovereign HP Bar
                if (snap.boss.active) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xAA0B0E14),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                "${snap.boss.bossName} (${snap.boss.bossIndex}/${snap.boss.bossTotal}) • PHASE ${snap.boss.phase} (${snap.boss.hp}/${snap.boss.maxHp})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { snap.boss.hp.toFloat() / snap.boss.maxHp.coerceAtLeast(1) },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Mini-Map Radar Strip
                if (hud.showMiniMap && snap.phase == EnginePhase.PLAYING) {
                    Spacer(Modifier.height(6.dp))
                    Canvas(
                        modifier = Modifier
                            .width(120.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x880B0E14))
                    ) {
                        val mapBy = (snap.birdY / snap.worldHeight).coerceIn(0f, 1f) * size.height
                        drawCircle(Color(0xFF00E5FF), 3.5f, Offset(16f, mapBy))
                        snap.obstacles.take(4).forEach { obs ->
                            val mx = (obs.x / (snap.worldWidth * 1.4f)).coerceIn(0f, 1f) * size.width
                            val my = (obs.currentGapCenterY / snap.worldHeight).coerceIn(0f, 1f) * size.height
                            drawRect(Color.White.copy(alpha = 0.55f), Offset(mx, 0f), Size(2f, my - 4f))
                            drawRect(Color.White.copy(alpha = 0.55f), Offset(mx, my + 4f), Size(2f, size.height - my))
                        }
                        snap.portals.forEach { pt ->
                            val mx = (pt.x / (snap.worldWidth * 1.4f)).coerceIn(0f, 1f) * size.width
                            val my = (pt.y / snap.worldHeight).coerceIn(0f, 1f) * size.height
                            drawCircle(Color(pt.targetWorld.portalHex), 4f, Offset(mx, my))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                AudioVisualCueBadge(cue = audioVisualCue, enabled = settings.visualAudioCues)
            }
        }

        // Ability Trigger Button
        if (!isPhotoMode && hud.showAbilityButton && session.bird.ability != BirdAbility.NONE && snap.phase == EnginePhase.PLAYING) {
            val ready = snap.abilityCooldownRemaining <= 0f
            val btnSize = if (settings.largeControls) 72.dp else 58.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(20.dp),
                contentAlignment = if (settings.leftHandedMode) Alignment.BottomStart else Alignment.BottomEnd
            ) {
                FilledTonalButton(
                    onClick = onTriggerAbility,
                    enabled = ready,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("ability_button"),
                    contentPadding = PaddingValues(4.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (ready) MaterialTheme.colorScheme.primary else Color(0x88141A26),
                        contentColor = if (ready) Color(0xFF0B0E14) else Color.White
                    )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Bolt, contentDescription = session.bird.ability.title, modifier = Modifier.size(20.dp))
                        Text(
                            if (ready) "ACT" else "${snap.abilityCooldownRemaining.toInt() + 1}s",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // Countdown Overlay
        if (!isPhotoMode && (snap.phase == EnginePhase.COUNTDOWN || snap.phase == EnginePhase.READY)) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (snap.phase == EnginePhase.COUNTDOWN) "${snap.countdownSec}" else "TAP TO FLY",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Text(
                        text = if (twoPlayer.enabled) "TURN: ${if (twoPlayer.currentTurn == 1) twoPlayer.player1Name else twoPlayer.player2Name}"
                        else "${session.bird.name} • ${session.mode.title} (${snap.activeDimension.label})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Pause Overlay (with Photo Mode launch)
        if (snap.phase == EnginePhase.PAUSED && !isPhotoMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB0B0E14)),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(modifier = Modifier.widthIn(max = 340.dp).padding(20.dp)) {
                    Text("FLIGHT PAUSED", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = onResume, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("RESUME")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onEnterPhotoMode, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_photo_mode_button")) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Photo Mode", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PHOTO MODE")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("RESTART")
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("EXIT TO HANGAR")
                    }
                }
            }
        }

        // Photo Mode Studio Overlay
        if (isPhotoMode) {
            PhotoModeOverlay(
                snapshot = snap,
                filter = photoFilter,
                pose = photoPose,
                zoom = photoZoom,
                freeCamYawDeg = freeCamYawDeg,
                freeCamPitchDeg = freeCamPitchDeg,
                lightIntensity = photoLightIntensity,
                onSelectFilter = onPhotoFilter,
                onSelectPose = onPhotoPose,
                onZoomChange = onPhotoZoom,
                onFreeCamYaw = onFreeCamYaw,
                onFreeCamPitch = onFreeCamPitch,
                onLightIntensity = onPhotoLightIntensity,
                onCycle3DCamera = onCycle3DCamera,
                onCaptureShot = onCapturePhotoShot,
                onExitPhotoMode = onExitPhotoMode
            )
        }

        // Game Over / Victory Results Screen
        if (snap.phase == EnginePhase.GAME_OVER || snap.phase == EnginePhase.VICTORY) {
            val isWin = snap.phase == EnginePhase.VICTORY
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC0B0E14)),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    accentColor = if (isWin) EmeraldBoost else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .padding(20.dp)
                ) {
                    Text(
                        text = if (isWin) "VICTORY!" else "FLIGHT ENDED",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (isWin) EmeraldBoost else MaterialTheme.colorScheme.secondary
                    )
                    if (session.isNewHighScore) {
                        Text("NEW PERSONAL BEST!", style = MaterialTheme.typography.labelLarge, color = SolarAmber)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("SCORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${snap.score}", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("results_score"))
                        }
                        Column {
                            Text("DISTANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${snap.distanceMeters.toInt()}m", style = MaterialTheme.typography.headlineMedium)
                        }
                        Column {
                            Text("REWARDS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+${session.lastRunXpEarned} XP • +${session.lastRunCoinsEarned}C", style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                        }
                    }

                    if (twoPlayer.enabled) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(
                                    "2-PLAYER MATCH: ${twoPlayer.player1Name} (${twoPlayer.player1Score ?: "-"}) vs ${twoPlayer.player2Name} (${twoPlayer.player2Score ?: "-"})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (twoPlayer.player2Score != null) {
                                    val winner = when {
                                        (twoPlayer.player1Score ?: 0) > twoPlayer.player2Score -> "${twoPlayer.player1Name} Wins!"
                                        twoPlayer.player2Score > (twoPlayer.player1Score ?: 0) -> "${twoPlayer.player2Name} Wins!"
                                        else -> "Draw!"
                                    }
                                    Text(winner, style = MaterialTheme.typography.titleMedium, color = EmeraldBoost)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    if (twoPlayer.enabled && twoPlayer.player2Score == null) {
                        Button(onClick = onNextTwoPlayerTurn, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("START ${twoPlayer.player2Name.uppercase()} TURN")
                        }
                    } else {
                        Button(
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("results_restart_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Restart")
                            Spacer(Modifier.width(6.dp))
                            Text("FLY AGAIN")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSaveReplay,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save Replay", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Replay", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val payload = ChallengePayload(
                                    challengeId = "ch_${System.currentTimeMillis()}",
                                    creatorName = "Pilot-56",
                                    modeId = session.mode.id,
                                    worldId = snap.activeWorld.id,
                                    seed = session.lastReplayRecord?.seed ?: 56L,
                                    targetScore = snap.score.coerceAtLeast(1)
                                )
                                clipboard.setText(AnnotatedString(SGDataVaultSerializer.serializeChallenge(payload)))
                                onNotify("Challenge JSON copied to clipboard")
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Challenge", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Challenge", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("BACK TO MODES")
                    }
                }
            }
        }
    }
}
