package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StorageUsageReport
import com.example.domain.model.*
import com.example.engine.FlightSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun PhotoModeOverlay(
    snapshot: FlightSnapshot,
    filter: PhotoFilter,
    pose: BirdPose,
    zoom: Float,
    freeCamYawDeg: Float,
    freeCamPitchDeg: Float,
    lightIntensity: Float,
    onSelectFilter: (PhotoFilter) -> Unit,
    onSelectPose: (BirdPose) -> Unit,
    onZoomChange: (Float) -> Unit,
    onFreeCamYaw: (Float) -> Unit,
    onFreeCamPitch: (Float) -> Unit,
    onLightIntensity: (Float) -> Unit,
    onCycle3DCamera: () -> Unit,
    onCaptureShot: () -> Unit,
    onExitPhotoMode: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassCard(
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("photo_mode_overlay")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PHOTO MODE STUDIO", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${snapshot.activeWorld.title} • ${snapshot.activeDimension.label}", style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = onExitPhotoMode) {
                    Icon(Icons.Default.Close, contentDescription = "Exit photo mode")
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("COLOR FILTER", style = MaterialTheme.typography.labelSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PhotoFilter.entries) { f ->
                    FilterChip(selected = filter == f, onClick = { onSelectFilter(f) }, label = { Text(f.label) })
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("CHARACTER POSE", style = MaterialTheme.typography.labelSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BirdPose.entries) { p ->
                    FilterChip(selected = pose == p, onClick = { onSelectPose(p) }, label = { Text(p.label) })
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("Zoom (${"%.2f".format(zoom)}x)", style = MaterialTheme.typography.labelSmall)
            Slider(value = zoom, onValueChange = onZoomChange, valueRange = 0.65f..2.0f)

            if (snapshot.activeDimension == EngineDimension.MODE_3D) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Orbit Yaw (${freeCamYawDeg.toInt()}°)", style = MaterialTheme.typography.labelSmall)
                        Slider(value = freeCamYawDeg, onValueChange = onFreeCamYaw, valueRange = -180f..180f)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Orbit Pitch (${freeCamPitchDeg.toInt()}°)", style = MaterialTheme.typography.labelSmall)
                        Slider(value = freeCamPitchDeg, onValueChange = onFreeCamPitch, valueRange = -45f..45f)
                    }
                }
            }

            Text("Scene Lighting (${"%.2f".format(lightIntensity)}x)", style = MaterialTheme.typography.labelSmall)
            Slider(value = lightIntensity, onValueChange = onLightIntensity, valueRange = 0.4f..1.6f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (snapshot.activeDimension == EngineDimension.MODE_3D) {
                    OutlinedButton(onClick = onCycle3DCamera, modifier = Modifier.height(46.dp)) {
                        Icon(Icons.Default.Videocam, contentDescription = "3D Camera", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Camera")
                    }
                }
                Button(
                    onClick = onCaptureShot,
                    modifier = Modifier.weight(1f).height(46.dp).testTag("photo_capture_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Capture photo", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Capture to Vault")
                }
                OutlinedButton(onClick = onExitPhotoMode, modifier = Modifier.height(46.dp)) {
                    Text("Resume")
                }
            }
        }
    }
}

@Composable
fun DeveloperSecretRoomScreen(
    profile: PlayerProfile,
    gl3DFps: Int,
    glFallbackTriggered: Boolean,
    storageReport: StorageUsageReport,
    developerCodes: List<RewardCodeConfig>,
    onGrantCoins: () -> Unit,
    onUnlockAllWorlds: () -> Unit,
    onPreviewAchievement: () -> Unit,
    onLaunch3DSim: () -> Unit,
    onSaveRewardCode: (String, Int, String) -> Unit,
    onToggleRewardCode: (String, Boolean) -> Unit,
    onDeleteRewardCode: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var showMatrixEgg by remember { mutableStateOf(false) }
    var tick by remember { mutableFloatStateOf(0f) }
    var newCodeText by remember { mutableStateOf("") }
    var newCodeCoinsText by remember { mutableStateOf("5000") }
    var newCodeBannerText by remember { mutableStateOf("") }

    LaunchedEffect(showMatrixEgg) {
        while (showMatrixEgg && isActive) {
            tick += 0.05f
            delay(32L)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("developer_secret_room"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "FLIGHT56 DEVELOPMENT",
                subtitle = "Secret Engineering Diagnostics & Easter Egg Vault",
                action = {
                    OutlinedButton(onClick = onNavigateBack) { Text("Exit Lab") }
                }
            )
        }

        item {
            GlassCard(accentColor = EmeraldBoost) {
                Text("STUDIO CREDENTIALS", style = MaterialTheme.typography.labelSmall, color = EmeraldBoost)
                Spacer(Modifier.height(6.dp))
                Text("Designed & Developed by Sohom Giri", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Developer Handle: @itz_sg_063", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text("Studio: MUSIC56 DEVELOPMENT STUDIO", style = MaterialTheme.typography.titleMedium)
            }
        }

        item {
            GlassCard {
                Text("ENGINE DIAGNOSTICS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                val diagLines = listOf(
                    "Game Modes Registered: ${GameMode.entries.size}",
                    "HoloSpace 2D/3D Worlds: ${HoloWorld.entries.size}",
                    "Audio Studio Slots: ${AudioSlot.entries.size}",
                    "Trophies Cataloged: ${AchievementCatalog.allAchievements.size}",
                    "Birds Unlocked: ${profile.unlockedBirdIds.size} / ${BirdCatalog.allBirds.size}",
                    "Last 3D GL FPS Telemetry: $gl3DFps FPS (Fallback triggered: $glFallbackTriggered)",
                    "SG DataVault Footprints: ${storageReport.totalBytes} bytes"
                )
                diagLines.forEach { line ->
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            GlassCard {
                Text("TESTING & QA TOOLS", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onGrantCoins, modifier = Modifier.weight(1f).height(46.dp)) {
                        Text("+100 Coins")
                    }
                    Button(onClick = onUnlockAllWorlds, modifier = Modifier.weight(1f).height(46.dp)) {
                        Text("Unlock Worlds")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPreviewAchievement, modifier = Modifier.weight(1f).height(46.dp)) {
                        Text("Test Trophy Toast")
                    }
                    OutlinedButton(onClick = onLaunch3DSim, modifier = Modifier.weight(1f).height(46.dp)) {
                        Text("Launch 3D Sim")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showMatrixEgg = !showMatrixEgg },
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(if (showMatrixEgg) "Hide Protocol-56 Matrix Visualizer" else "Activate Protocol-56 Matrix Easter Egg")
                }
            }
        }

        // Hidden Developer Reward Code System
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Text("DEVELOPER REWARD CODE SYSTEM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Active profile (${profile.playerName}) redeemed IDs: ${profile.redeemedCodeIds.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newCodeText,
                        onValueChange = { newCodeText = it },
                        label = { Text("New Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = newCodeCoinsText,
                        onValueChange = { newCodeCoinsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Coins") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newCodeBannerText,
                    onValueChange = { newCodeBannerText = it },
                    label = { Text("Custom Reward Message (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val coins = newCodeCoinsText.toIntOrNull() ?: 5000
                        onSaveRewardCode(newCodeText, coins, newCodeBannerText)
                        newCodeText = ""
                        newCodeBannerText = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add reward code", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Register Future Reward Code")
                }

                if (developerCodes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    developerCodes.forEach { rc ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${rc.normalizedCode} (+${RedeemCodeRegistry.formatCoins(rc.coinsReward)})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                                )
                                Text(rc.bannerMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = rc.active,
                                onCheckedChange = { onToggleRewardCode(rc.codeId, it) }
                            )
                            IconButton(onClick = { onDeleteRewardCode(rc.codeId) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete reward code")
                            }
                        }
                    }
                }
            }
        }

        if (showMatrixEgg) {
            item {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF020C06))
                ) {
                    val cols = 22
                    val spacing = size.width / cols
                    for (c in 0 until cols) {
                        val y = ((c * 37f + tick * (140f + (c % 5) * 30f)) % size.height)
                        drawLine(
                            color = Color(0xFF00FF66).copy(alpha = 0.85f),
                            start = Offset(c * spacing + 8f, y - 34f),
                            end = Offset(c * spacing + 8f, y),
                            strokeWidth = 4f
                        )
                    }
                }
            }
        }
    }
}
