package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.SGDataVaultSerializer
import com.example.domain.model.*
import com.example.engine.FlightSnapshot
import com.example.engine.HybridCanvasRenderer.renderFlightScene
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.SolarAmber
import java.io.File

@Composable
fun ReplayStudioScreen(
    replays: List<ReplayRecord>,
    preset: CustomizationPreset,
    settings: GameSettings,
    activeSnapshot: FlightSnapshot?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onPlayReplay: (ReplayRecord) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopReplay: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleFavorite: (ReplayRecord) -> Unit,
    onCaptureScreenshot: (ReplayRecord) -> Unit,
    onDeleteReplay: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedReplay by remember { mutableStateOf<ReplayRecord?>(null) }

    DisposableEffect(Unit) {
        onDispose { onStopReplay() }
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
                title = "Replay Studio",
                subtitle = "${replays.size} saved runs • Deterministic slow-mo & highlights"
            )
        }

        // Active Replay Cinema Player
        if (activeSnapshot != null && selectedReplay != null) {
            val rep = selectedReplay!!
            item {
                GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Text("PLAYBACK: ${rep.title}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                    ) {
                        renderFlightScene(activeSnapshot, preset, settings)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (activeSnapshot.elapsedSec / rep.durationSec.coerceAtLeast(0.5f)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause Replay"
                                )
                            }
                            IconButton(onClick = { onPlayReplay(rep) }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Default.Replay, contentDescription = "Restart Replay")
                            }
                            IconButton(onClick = {
                                onStopReplay()
                                selectedReplay = null
                            }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close Player")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.25f, 0.5f, 1.0f, 2.0f).forEach { spd ->
                                FilterChip(
                                    selected = playbackSpeed == spd,
                                    onClick = { onSetSpeed(spd) },
                                    label = { Text("${spd}x") }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (replays.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No Replays Saved Yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Complete a flight and tap 'Save Replay' on the Results screen to analyze runs in slow-motion.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(replays, key = { it.id }) { rep ->
            GlassCard(modifier = Modifier.fillMaxWidth().testTag("replay_card_${rep.id}")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rep.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Score ${rep.score} • Combo x${rep.bestCombo} • ${"%.1f".format(rep.durationSec)}s • ${rep.events.size} events",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rep.highlights.isNotEmpty()) {
                            Text(
                                "Highlights: ${rep.highlights.joinToString { it.label }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarAmber
                            )
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(rep) }, modifier = Modifier.size(44.dp)) {
                        Icon(
                            if (rep.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Favorite replay",
                            tint = if (rep.isFavorite) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Screenshot thumbnail if captured
                rep.screenshotPath?.let { path ->
                    val bmp = remember(path) {
                        val f = File(path)
                        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                    }
                    if (bmp != null) {
                        Spacer(Modifier.height(8.dp))
                        Image(
                            bitmap = bmp,
                            contentDescription = "Replay screenshot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            selectedReplay = rep
                            onPlayReplay(rep)
                        },
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Watch", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Watch")
                    }
                    OutlinedButton(
                        onClick = { onCaptureScreenshot(rep) },
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Screenshot", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Snap")
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(SGDataVaultSerializer.serializeReplay(rep)))
                            onNotify("Replay JSON copied")
                        },
                        modifier = Modifier.height(42.dp)
                    ) { Text("Share") }
                    IconButton(onClick = { onDeleteReplay(rep.id) }, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete replay", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    profile: PlayerProfile,
    modeScores: Map<String, Int>,
    unlockedMap: Map<String, Long>,
    missionProgress: Map<String, MissionProgress>,
    onClaimMission: (Mission) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var categoryFilter by remember { mutableStateOf<AchievementCategory?>(null) }
    val allAchs = AchievementCatalog.allAchievements
    val filteredAchs = allAchs.filter { categoryFilter == null || it.category == categoryFilter }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Achievements & Missions",
                subtitle = "${unlockedMap.size}/${allAchs.size} Unlocked • Real gameplay milestones"
            )
        }

        item {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Trophies (${allAchs.size})") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Missions (${MissionCatalog.allMissions.size})") })
            }
        }

        if (activeTab == 0) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            label = { Text("All (${allAchs.size})") }
                        )
                    }
                    items(AchievementCategory.entries) { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            items(filteredAchs, key = { it.id }) { ach ->
                val unlocked = unlockedMap.containsKey(ach.id)
                val currentVal = ach.evaluator(profile, modeScores, profile.bestScore)
                val ratio = (currentVal.toFloat() / ach.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f)
                val hiddenMasked = ach.isHidden && !unlocked

                GlassCard(
                    accentColor = if (unlocked) SolarAmber else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (hiddenMasked) "Hidden Protocol" else ach.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (unlocked) SolarAmber else MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                if (hiddenMasked) "Discover secret flight condition to reveal." else ach.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = if (unlocked) "Unlocked" else "Locked",
                            tint = if (unlocked) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (unlocked) 1f else ratio },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (unlocked) SolarAmber else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (unlocked) "COMPLETED" else "${currentVal.coerceAtMost(ach.targetValue)} / ${ach.targetValue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) EmeraldBoost else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "+${ach.rewardXp} XP • +${ach.rewardCoins}C",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        } else {
            items(MissionCatalog.allMissions, key = { it.id }) { m ->
                val prog = missionProgress[m.id] ?: MissionProgress(m.id, 0, false)
                val readyToClaim = prog.progress >= m.target && !prog.claimed
                GlassCard(accentColor = if (readyToClaim) EmeraldBoost else null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${m.frequency.label.uppercase()} • ${m.title}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(m.description, style = MaterialTheme.typography.titleMedium)
                            Text("Reward: +${m.rewardXp} XP, +${m.rewardCoins} Coins", style = MaterialTheme.typography.bodyMedium, color = SolarAmber)
                        }
                        if (prog.claimed) {
                            Text("CLAIMED", style = MaterialTheme.typography.labelLarge, color = EmeraldBoost)
                        } else if (readyToClaim) {
                            Button(onClick = { onClaimMission(m) }) { Text("CLAIM") }
                        } else {
                            Text("${prog.progress}/${m.target}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (prog.progress.toFloat() / m.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )
                }
            }
        }
    }
}
