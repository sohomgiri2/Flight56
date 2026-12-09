package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.domain.model.*
import com.example.engine.EnginePhase
import com.example.ui.MainViewModel
import com.example.ui.components.AchievementBannerOverlay
import com.example.ui.components.Flight56Logo
import com.example.ui.components.SecretRewardCelebrationOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Flight56RootApp(viewModel: MainViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val localProfiles by viewModel.localProfiles.collectAsStateWithLifecycle()
    val modeScores by viewModel.modeScores.collectAsStateWithLifecycle()
    val customLevels by viewModel.customLevels.collectAsStateWithLifecycle()
    val levelDraft by viewModel.levelDraft.collectAsStateWithLifecycle()
    val replays by viewModel.replays.collectAsStateWithLifecycle()
    val audioProfiles by viewModel.audioProfiles.collectAsStateWithLifecycle()
    val activeAudioProfile by viewModel.activeAudioProfile.collectAsStateWithLifecycle()
    val active2DProfileId by viewModel.activeAudio2DProfileId.collectAsStateWithLifecycle()
    val active3DProfileId by viewModel.activeAudio3DProfileId.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val activePreset by viewModel.activePreset.collectAsStateWithLifecycle()
    val unlockedAchievements by viewModel.unlockedAchievements.collectAsStateWithLifecycle()
    val missionProgress by viewModel.missionProgress.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val flightLab by viewModel.flightLab.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val twoPlayer by viewModel.twoPlayer.collectAsStateWithLifecycle()
    val achievementBanner by viewModel.achievementBanner.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val storageReport by viewModel.storageReport.collectAsStateWithLifecycle()
    val customBirdBitmap by viewModel.customBirdBitmap.collectAsStateWithLifecycle()
    val customBgBitmap by viewModel.customBgBitmap.collectAsStateWithLifecycle()
    val audioVisualCue by viewModel.audioVisualCue.collectAsStateWithLifecycle()
    val previewingSlot by viewModel.currentlyPreviewingSlot.collectAsStateWithLifecycle()
    val replaySnap by viewModel.replayEngineSnapshot.collectAsStateWithLifecycle()
    val replaySpeed by viewModel.replaySpeed.collectAsStateWithLifecycle()
    val replayPlaying by viewModel.replayPlaying.collectAsStateWithLifecycle()

    val isPhotoMode by viewModel.isPhotoMode.collectAsStateWithLifecycle()
    val photoFilter by viewModel.photoFilter.collectAsStateWithLifecycle()
    val photoPose by viewModel.photoPose.collectAsStateWithLifecycle()
    val photoZoom by viewModel.photoZoom.collectAsStateWithLifecycle()
    val freeCamYawDeg by viewModel.freeCamYawDeg.collectAsStateWithLifecycle()
    val freeCamPitchDeg by viewModel.freeCamPitchDeg.collectAsStateWithLifecycle()
    val photoLightIntensity by viewModel.photoLightIntensity.collectAsStateWithLifecycle()
    val coinTransactions by viewModel.coinTransactions.collectAsStateWithLifecycle()
    val runHistory by viewModel.runHistory.collectAsStateWithLifecycle()
    val skillSummary by viewModel.skillSummary.collectAsStateWithLifecycle()
    val gl3DFps by viewModel.gl3DFps.collectAsStateWithLifecycle()
    val glFallbackTriggered by viewModel.gl3DFallbackTriggered.collectAsStateWithLifecycle()
    val developerRewardCodes by viewModel.developerRewardCodes.collectAsStateWithLifecycle()
    val redeemFeedback by viewModel.redeemFeedback.collectAsStateWithLifecycle()
    val isRedeemingCode by viewModel.isRedeemingCode.collectAsStateWithLifecycle()
    val secretRewardCelebration by viewModel.secretRewardCelebration.collectAsStateWithLifecycle()

    var devRoomUnlocked by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(850L)
        showSplash = false
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(achievementBanner) {
        if (achievementBanner != null) {
            delay(3200L)
            viewModel.dismissAchievementBanner()
        }
    }

    LaunchedEffect(secretRewardCelebration) {
        if (secretRewardCelebration != null) {
            delay(4800L)
            viewModel.dismissSecretRewardCelebration()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (session.isInGameplay) {
            BackHandler {
                when {
                    isPhotoMode -> viewModel.exitPhotoMode()
                    session.snapshot.phase == EnginePhase.PLAYING || session.snapshot.phase == EnginePhase.COUNTDOWN -> viewModel.pauseGame()
                    session.snapshot.phase == EnginePhase.PAUSED -> viewModel.resumeGame()
                    else -> viewModel.exitGameplay()
                }
            }
            GameplayArenaScreen(
                session = session,
                preset = activePreset,
                settings = settings,
                twoPlayer = twoPlayer,
                bestModeScore = modeScores[session.mode.id] ?: 0,
                customBirdBitmap = customBirdBitmap,
                customBgBitmap = customBgBitmap,
                audioVisualCue = audioVisualCue,
                isPhotoMode = isPhotoMode,
                photoFilter = photoFilter,
                photoPose = photoPose,
                photoZoom = photoZoom,
                freeCamYawDeg = freeCamYawDeg,
                freeCamPitchDeg = freeCamPitchDeg,
                photoLightIntensity = photoLightIntensity,
                gl3DFps = gl3DFps,
                glFallbackTriggered = glFallbackTriggered,
                onViewportAspect = viewModel::updateViewportAspect,
                onTap = viewModel::onGameTap,
                onTriggerAbility = viewModel::onTriggerAbility,
                onToggleDimension = viewModel::toggleLiveDimension,
                onCycle3DCamera = viewModel::cycle3DCameraMode,
                onReport3DFps = viewModel::report3DTelemetry,
                on3DFallback = viewModel::trigger3DFallbackTo2D,
                onEnterPhotoMode = viewModel::enterPhotoMode,
                onExitPhotoMode = viewModel::exitPhotoMode,
                onPhotoFilter = viewModel::setPhotoFilter,
                onPhotoPose = viewModel::setPhotoPose,
                onPhotoZoom = viewModel::setPhotoZoom,
                onFreeCamYaw = viewModel::setFreeCamYaw,
                onFreeCamPitch = viewModel::setFreeCamPitch,
                onPhotoLightIntensity = viewModel::setPhotoLightIntensity,
                onCapturePhotoShot = viewModel::capturePhotoModeShot,
                onPause = viewModel::pauseGame,
                onResume = viewModel::resumeGame,
                onRestart = viewModel::restartGame,
                onExit = viewModel::exitGameplay,
                onSaveReplay = viewModel::saveLastReplayToStudio,
                onNextTwoPlayerTurn = {
                    viewModel.startNewGame(session.mode, session.customLevel, session.ghostReplay, session.challenge)
                },
                onNotify = viewModel::notifyMessage
            )
        } else {
            val navController = rememberNavController()
            val backStack by navController.currentBackStackEntryAsState()
            val currentRoute = backStack?.destination?.route ?: NavDestination.Home.route
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()

            val visibleDestinations = remember(devRoomUnlocked) {
                NavDestination.entries.filter { devRoomUnlocked || it != NavDestination.DeveloperRoom }
            }

            fun navigateTo(dest: NavDestination) {
                viewModel.audioEngine.playSlot(AudioSlot.UI_MENU_OPEN, emitVisualCue = false)
                navController.navigate(dest.route) {
                    popUpTo(NavDestination.Home.route) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.widthIn(max = 300.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Flight56Logo(compact = false)
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(8.dp))
                            visibleDestinations.forEach { dest ->
                                NavigationDrawerItem(
                                    label = { Text(dest.label) },
                                    selected = currentRoute == dest.route,
                                    icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        navigateTo(dest)
                                    },
                                    modifier = Modifier.testTag("drawer_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 700.dp
                    val primaryTabs = listOf(
                        NavDestination.Home,
                        NavDestination.Play,
                        NavDestination.Birds,
                        NavDestination.Worlds,
                        NavDestination.FlightLab
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isWideScreen) {
                            NavigationRail(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                            ) {
                                visibleDestinations.forEach { dest ->
                                    NavigationRailItem(
                                        selected = currentRoute == dest.route,
                                        onClick = { navigateTo(dest) },
                                        icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                                        label = { Text(dest.label) }
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Flight56Logo(compact = true)
                                    },
                                    navigationIcon = {
                                        if (!isWideScreen) {
                                            IconButton(
                                                onClick = { scope.launch { drawerState.open() } },
                                                modifier = Modifier.size(48.dp).testTag("open_drawer_button")
                                            ) {
                                                Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                                            }
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = { navigateTo(NavDestination.Settings) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                                        }
                                        IconButton(
                                            onClick = { navigateTo(NavDestination.About) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Info, contentDescription = "About Sohom Giri")
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                if (!isWideScreen) {
                                    NavigationBar {
                                        primaryTabs.forEach { dest ->
                                            NavigationBarItem(
                                                selected = currentRoute == dest.route,
                                                onClick = { navigateTo(dest) },
                                                icon = { Icon(iconForDestination(dest), contentDescription = dest.label) },
                                                label = { Text(dest.label) },
                                                modifier = Modifier.testTag("nav_${dest.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = NavDestination.Home.route,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                composable(NavDestination.Home.route) {
                                    HomeScreen(
                                        profile = profile,
                                        selectedMode = selectedMode,
                                        preset = activePreset,
                                        preferredDimension = settings.preferredDimension,
                                        modeScores = modeScores,
                                        unlockedAchCount = unlockedAchievements.size,
                                        onNavigate = ::navigateTo,
                                        onQuickPlay = { m ->
                                            viewModel.selectMode(m)
                                            viewModel.startNewGame(mode = m)
                                        }
                                    )
                                }
                                composable(NavDestination.Play.route) {
                                    PlayLobbyScreen(
                                        selectedMode = selectedMode,
                                        modeScores = modeScores,
                                        replays = replays,
                                        customLevels = customLevels,
                                        twoPlayer = twoPlayer,
                                        preferredDimension = settings.preferredDimension,
                                        onSelectMode = viewModel::selectMode,
                                        onSelectDimension = { dim -> viewModel.updateSettings { it.copy(preferredDimension = dim) } },
                                        onUpdateTwoPlayer = viewModel::updateTwoPlayer,
                                        onStartGame = { mode, lvl, ghost, dimOverride ->
                                            viewModel.startNewGame(
                                                mode = mode,
                                                customLevel = lvl,
                                                ghostReplay = ghost,
                                                dimensionOverride = dimOverride
                                            )
                                        },
                                        onImportChallengeJson = { json -> viewModel.importJsonString("challenge", json) }
                                    )
                                }
                                composable(NavDestination.Birds.route) {
                                    BirdsScreen(
                                        profile = profile,
                                        activePreset = activePreset,
                                        onSelectBird = viewModel::selectBird,
                                        onUnlockBird = viewModel::unlockBirdWithCoins,
                                        onToggleFavorite = viewModel::toggleFavoriteBird,
                                        onSelectCompanion = { comp ->
                                            viewModel.updateActivePreset {
                                                it.copy(
                                                    companion = comp,
                                                    companionColorHex = comp.defaultHex
                                                )
                                            }
                                        }
                                    )
                                }
                                composable(NavDestination.Worlds.route) {
                                    WorldsScreen(
                                        profile = profile,
                                        activeWorld = activePreset.world,
                                        activeWeather = activePreset.weather,
                                        onSelectWorld = viewModel::selectWorld,
                                        onSelectWeather = { w -> viewModel.updateActivePreset { it.copy(weather = w) } },
                                        onLaunchInWorld = { dim ->
                                            viewModel.startNewGame(selectedMode, dimensionOverride = dim)
                                        }
                                    )
                                }
                                composable(NavDestination.Customization.route) {
                                    CustomizationScreen(
                                        presets = presets,
                                        activePreset = activePreset,
                                        settings = settings,
                                        customBirdBitmap = customBirdBitmap,
                                        customBgBitmap = customBgBitmap,
                                        onUpdatePreset = viewModel::updateActivePreset,
                                        onSaveNewPreset = viewModel::saveAsNewPreset,
                                        onActivatePreset = viewModel::activatePreset,
                                        onDeletePreset = viewModel::deletePreset,
                                        onUploadBirdImage = viewModel::uploadCustomBirdImage,
                                        onUploadBgImage = viewModel::uploadCustomBgImage
                                    )
                                }
                                composable(NavDestination.AudioStudio.route) {
                                    AudioStudioScreen(
                                        audioProfiles = audioProfiles,
                                        activeProfile = activeAudioProfile,
                                        active2DProfileId = active2DProfileId,
                                        active3DProfileId = active3DProfileId,
                                        currentlyPreviewingSlotId = previewingSlot,
                                        onSelectProfile = viewModel::selectAudioProfile,
                                        onBindDimensionProfile = viewModel::bindDimensionAudioProfile,
                                        onCreateProfile = viewModel::createAudioProfile,
                                        onRenameProfile = viewModel::renameAudioProfile,
                                        onDeleteProfile = viewModel::deleteAudioProfile,
                                        onUpdateProfile = viewModel::updateAudioProfile,
                                        onUpdateSlot = viewModel::updateAudioSlot,
                                        onUploadSlotAudio = viewModel::uploadCustomAudioForSlot,
                                        onPreviewSlot = { slot -> viewModel.audioEngine.previewSlot(slot) },
                                        onStopPreview = { viewModel.audioEngine.stopPreview() },
                                        onResetSlot = viewModel::resetAudioSlot,
                                        computeWaveform = viewModel::computeSlotWaveform,
                                        onImportAudioProfileJson = { json -> viewModel.importJsonString("audio", json) },
                                        onNotify = viewModel::notifyMessage
                                    )
                                }
                                composable(NavDestination.LevelCreator.route) {
                                    LevelCreatorScreen(
                                        levels = customLevels,
                                        draftLevel = levelDraft,
                                        onSaveLevel = viewModel::saveCustomLevel,
                                        onAutoSaveDraft = viewModel::autoSaveLevelDraft,
                                        onDuplicateLevel = viewModel::duplicateCustomLevel,
                                        onDeleteLevel = viewModel::deleteCustomLevel,
                                        onTestPlayLevel = { lvl ->
                                            viewModel.startNewGame(
                                                mode = GameMode.CUSTOM_CHALLENGE,
                                                customLevel = lvl,
                                                isLevelTest = true,
                                                dimensionOverride = if (lvl.is3D) EngineDimension.MODE_3D else EngineDimension.MODE_2D
                                            )
                                        },
                                        onImportLevelJson = { json -> viewModel.importJsonString("level", json) },
                                        onNotify = viewModel::notifyMessage
                                    )
                                }
                                composable(NavDestination.FlightLab.route) {
                                    FlightLabScreen(
                                        flightLab = flightLab,
                                        preset = activePreset,
                                        settings = settings,
                                        onUpdateLab = viewModel::updateFlightLab,
                                        onUpdatePreset = viewModel::updateActivePreset,
                                        onResetDefaults = viewModel::resetFlightLabDefaults,
                                        onLaunchSandbox2D = {
                                            viewModel.startNewGame(mode = GameMode.SANDBOX_MODE, dimensionOverride = EngineDimension.MODE_2D)
                                        },
                                        onLaunchSim3D = {
                                            viewModel.startNewGame(mode = GameMode.FLIGHT_SIMULATOR_3D, dimensionOverride = EngineDimension.MODE_3D)
                                        }
                                    )
                                }
                                composable(NavDestination.FlightAcademy.route) {
                                    FlightAcademyScreen(
                                        profile = profile,
                                        skillSummary = skillSummary,
                                        onStartDrill = { mode, dim ->
                                            viewModel.selectMode(mode)
                                            viewModel.startNewGame(mode = mode, dimensionOverride = dim)
                                        }
                                    )
                                }
                                composable(NavDestination.Shop.route) {
                                    ShopAndEconomyScreen(
                                        profile = profile,
                                        preset = activePreset,
                                        transactions = coinTransactions,
                                        onPurchaseOrEquip = viewModel::purchaseShopItem,
                                        onOpenVault = { navigateTo(NavDestination.Statistics) }
                                    )
                                }
                                composable(NavDestination.ReplayStudio.route) {
                                    ReplayStudioScreen(
                                        replays = replays,
                                        preset = activePreset,
                                        settings = settings,
                                        activeSnapshot = replaySnap,
                                        isPlaying = replayPlaying,
                                        playbackSpeed = replaySpeed,
                                        onPlayReplay = viewModel::startReplayPlayback,
                                        onTogglePlayPause = viewModel::toggleReplayPlayPause,
                                        onStopReplay = viewModel::stopReplayPlayback,
                                        onSetSpeed = viewModel::setReplaySpeed,
                                        onToggleFavorite = viewModel::toggleReplayFavorite,
                                        onCaptureScreenshot = viewModel::captureReplayScreenshot,
                                        onDeleteReplay = viewModel::deleteReplay,
                                        onNotify = viewModel::notifyMessage
                                    )
                                }
                                composable(NavDestination.Achievements.route) {
                                    AchievementsScreen(
                                        profile = profile,
                                        modeScores = modeScores,
                                        unlockedMap = unlockedAchievements,
                                        missionProgress = missionProgress,
                                        onClaimMission = viewModel::claimMissionReward
                                    )
                                }
                                composable(NavDestination.Statistics.route) {
                                    StatisticsAndVaultScreen(
                                        profile = profile,
                                        localProfiles = localProfiles,
                                        modeScores = modeScores,
                                        leaderboard = leaderboard,
                                        backups = backups,
                                        storageReport = storageReport,
                                        skillSummary = skillSummary,
                                        runHistory = runHistory,
                                        onUpdatePlayerName = viewModel::updatePlayerName,
                                        onUpdateAvatar = viewModel::updatePlayerAvatar,
                                        onCreateLocalProfile = viewModel::createLocalProfile,
                                        onSwitchLocalProfile = viewModel::switchLocalProfile,
                                        onDeleteLocalProfile = viewModel::deleteLocalProfile,
                                        onCreateBackup = { viewModel.createManualBackup() },
                                        onRestoreBackup = viewModel::restoreBackup,
                                        onExportVaultUri = viewModel::exportVaultToUri,
                                        onImportVaultUri = viewModel::importVaultFromUri,
                                        onImportVaultJsonText = { json -> viewModel.importJsonString("vault", json) },
                                        onRunRecovery = viewModel::runVaultRecovery,
                                        onClearAllData = viewModel::clearAllVaultData
                                    )
                                }
                                composable(NavDestination.Settings.route) {
                                    SettingsScreen(
                                        settings = settings,
                                        activeProfile = profile,
                                        redeemFeedback = redeemFeedback,
                                        isRedeemingCode = isRedeemingCode,
                                        onApplyRedeemCode = viewModel::applyRedeemCode,
                                        onClearRedeemFeedback = viewModel::clearRedeemFeedback,
                                        onUpdateSettings = viewModel::updateSettings
                                    )
                                }
                                composable(NavDestination.About.route) {
                                    AboutCreditsScreen(
                                        onUnlockDeveloperRoom = {
                                            devRoomUnlocked = true
                                            viewModel.notifyMessage("FLIGHT56 DEVELOPMENT room unlocked")
                                            navigateTo(NavDestination.DeveloperRoom)
                                        }
                                    )
                                }
                                composable(NavDestination.DeveloperRoom.route) {
                                    DeveloperSecretRoomScreen(
                                        profile = profile,
                                        gl3DFps = gl3DFps,
                                        glFallbackTriggered = glFallbackTriggered,
                                        storageReport = storageReport,
                                        developerCodes = developerRewardCodes,
                                        onGrantCoins = { viewModel.devGrantCoins(100) },
                                        onUnlockAllWorlds = viewModel::devUnlockAllWorlds,
                                        onPreviewAchievement = viewModel::devPreviewAchievementBanner,
                                        onLaunch3DSim = {
                                            viewModel.startNewGame(mode = GameMode.FLIGHT_SIMULATOR_3D, dimensionOverride = EngineDimension.MODE_3D)
                                        },
                                        onSaveRewardCode = viewModel::devSaveRewardCode,
                                        onToggleRewardCode = viewModel::devToggleRewardCode,
                                        onDeleteRewardCode = viewModel::devDeleteRewardCode,
                                        onNavigateBack = { navigateTo(NavDestination.Home) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Global Achievement Toast Overlay
        AchievementBannerOverlay(
            achievement = achievementBanner,
            onDismiss = viewModel::dismissAchievementBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
        )

        // Secret Reward Celebration Animation Overlay
        SecretRewardCelebrationOverlay(
            celebration = secretRewardCelebration,
            onDismiss = viewModel::dismissSecretRewardCelebration
        )

        // Animated Splash Screen Overlay
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF06080D), Color(0xFF0E1624))
                        )
                    )
                    .clickable { showSplash = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_emblem_1796780349328),
                        contentDescription = "FLIGHT56 Splash Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(110.dp).clip(CircleShape)
                    )
                    Flight56Logo(compact = false)
                    Text(
                        text = "Designed & Developed by Sohom Giri (@itz_sg_063)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.width(180.dp).height(4.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun iconForDestination(dest: NavDestination): ImageVector = when (dest) {
    NavDestination.Home -> Icons.Default.Home
    NavDestination.Play -> Icons.Default.SportsEsports
    NavDestination.Birds -> Icons.Default.FlutterDash
    NavDestination.Worlds -> Icons.Default.Public
    NavDestination.Customization -> Icons.Default.Palette
    NavDestination.AudioStudio -> Icons.Default.GraphicEq
    NavDestination.LevelCreator -> Icons.Default.Construction
    NavDestination.FlightLab -> Icons.Default.Science
    NavDestination.FlightAcademy -> Icons.Default.School
    NavDestination.Shop -> Icons.Default.Storefront
    NavDestination.ReplayStudio -> Icons.Default.Movie
    NavDestination.Achievements -> Icons.Default.EmojiEvents
    NavDestination.Statistics -> Icons.Default.Storage
    NavDestination.Settings -> Icons.Default.Tune
    NavDestination.About -> Icons.Default.Info
    NavDestination.DeveloperRoom -> Icons.Default.Terminal
}
