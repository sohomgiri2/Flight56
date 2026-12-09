package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StorageUsageReport
import com.example.data.VaultBackupEntity
import com.example.domain.model.*
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBadge
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.SolarAmber
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StatisticsAndVaultScreen(
    profile: PlayerProfile,
    localProfiles: List<PlayerProfile>,
    modeScores: Map<String, Int>,
    leaderboard: List<LocalLeaderboardEntry>,
    backups: List<VaultBackupEntity>,
    storageReport: StorageUsageReport,
    skillSummary: SkillRatingSummary,
    runHistory: List<RunHistoryEntry>,
    onUpdatePlayerName: (String) -> Unit,
    onUpdateAvatar: (String) -> Unit,
    onCreateLocalProfile: (String) -> Unit,
    onSwitchLocalProfile: (String) -> Unit,
    onDeleteLocalProfile: (String) -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit,
    onExportVaultUri: (Uri) -> Unit,
    onImportVaultUri: (Uri) -> Unit,
    onImportVaultJsonText: (String) -> Unit,
    onRunRecovery: () -> Unit,
    onClearAllData: () -> Unit
) {
    var nameInput by remember(profile.playerName) { mutableStateOf(profile.playerName) }
    var newProfileInput by remember { mutableStateOf("") }
    var showConfirmClear by remember { mutableStateOf(false) }
    var showJsonImportDialog by remember { mutableStateOf(false) }
    var jsonInput by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportVaultUri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportVaultUri) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Player Universe & SG DataVault",
                subtitle = "Multi-profile accounts, telemetry & permanent backups"
            )
        }

        // Local Multi-Profile Accounts Switcher
        item {
            GlassCard {
                Text("LOCAL PILOT PROFILES (${localProfiles.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(localProfiles, key = { it.profileId }) { lp ->
                        FilterChip(
                            selected = lp.profileId == profile.profileId,
                            onClick = { onSwitchLocalProfile(lp.profileId) },
                            label = { Text("${lp.playerName} (L${lp.level})") },
                            trailingIcon = if (localProfiles.size > 1 && lp.profileId != profile.profileId) {
                                {
                                    IconButton(
                                        onClick = { onDeleteLocalProfile(lp.profileId) },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Delete profile", modifier = Modifier.size(14.dp))
                                    }
                                }
                            } else null
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newProfileInput,
                        onValueChange = { newProfileInput = it },
                        label = { Text("New Local Profile Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newProfileInput.isNotBlank()) {
                                onCreateLocalProfile(newProfileInput)
                                newProfileInput = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Text("+ Add") }
                }
            }
        }

        // Player Profile Editor
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Text("ACTIVE PILOT PROFILE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Pilot Callsign") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUpdatePlayerName(nameInput) },
                        modifier = Modifier.height(52.dp)
                    ) { Text("Save") }
                }
                Spacer(Modifier.height(10.dp))
                Text("AVATAR CHARACTER", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BirdCatalog.allBirds.filter { it.id in profile.unlockedBirdIds }) { bird ->
                        FilterChip(
                            selected = profile.avatarId == bird.id,
                            onClick = { onUpdateAvatar(bird.id) },
                            label = { Text(bird.name) }
                        )
                    }
                }
            }
        }

        // Lifetime Statistics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge("BEST SCORE", "${profile.bestScore}", Icons.Default.EmojiEvents, SolarAmber, Modifier.weight(1f))
                    StatBadge("TOTAL SCORE", "${profile.totalScore}", Icons.Default.Score, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge("FLIGHTS", "${profile.totalGamesPlayed}", Icons.Default.FlightTakeoff, EmeraldBoost, Modifier.weight(1f))
                    StatBadge("BEST COMBO", "x${profile.bestCombo}", Icons.Default.Bolt, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge("DISTANCE", "${profile.totalDistanceMeters}m", Icons.Default.Explore, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatBadge("PORTALS", "${profile.totalPortalsEntered}", Icons.Default.Cyclone, SolarAmber, Modifier.weight(1f))
                }
            }
        }

        // Flight Analytics & Rival Comparison Card
        item {
            val latestRun = runHistory.firstOrNull()
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("FLIGHT ANALYTICS & RIVAL BENCHMARK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "RANK ${skillSummary.rankGrade} (${skillSummary.ratingScore})",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarAmber
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Avg Score: ${"%.1f".format(skillSummary.averageScore)} • Treasures: ${profile.totalTreasuresFound} • Worlds: ${skillSummary.worldCompletionPercent}% • Academy: ${skillSummary.academyCompletionPercent}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (latestRun != null) {
                    val deltaBest = latestRun.score - profile.bestScore
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Latest Sortie: ${latestRun.score} pts (${if (deltaBest >= 0) "Tied/New PB" else "$deltaBest vs PB"}) • ${latestRun.distanceMeters.toInt()}m in ${"%.1f".format(latestRun.durationSec)}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (deltaBest >= 0) EmeraldBoost else SolarAmber
                    )
                }
                if (runHistory.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    runHistory.take(5).forEach { rh ->
                        val mTitle = GameMode.entries.find { it.id == rh.modeId }?.title ?: rh.modeId
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$mTitle (${if (rh.dimensionId == EngineDimension.MODE_3D.id) "3D" else "2D"})", style = MaterialTheme.typography.bodyMedium)
                            Text("${rh.score} pt • +${rh.coinsEarned}C", style = MaterialTheme.typography.labelLarge, color = SolarAmber)
                        }
                    }
                }
            }
        }

        // Per-Mode Records & Local Leaderboard
        item {
            GlassCard {
                Text("LOCAL LEADERBOARD (TOP RUNS)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                if (leaderboard.isEmpty()) {
                    Text("No recorded runs yet. Fly any mode to set local records!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    leaderboard.take(8).forEachIndexed { idx, entry ->
                        val modeName = GameMode.entries.find { it.id == entry.modeId }?.title ?: entry.modeId
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("#${idx + 1} ${entry.playerName} • $modeName", style = MaterialTheme.typography.bodyMedium)
                            Text("${entry.score} (x${entry.combo})", style = MaterialTheme.typography.labelLarge, color = SolarAmber)
                        }
                    }
                }
            }
        }

        // SG DataVault Control Center
        item {
            GlassCard(accentColor = EmeraldBoost) {
                Text("SG DATAVAULT • BY SOHOM GIRI", style = MaterialTheme.typography.labelSmall, color = EmeraldBoost)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Storage Used: ${formatBytes(storageReport.totalBytes)} (DB ${formatBytes(storageReport.databaseBytes)}, Audio ${formatBytes(storageReport.audioFilesBytes)}, Media ${formatBytes(storageReport.imageFilesBytes)}, Backups ${formatBytes(storageReport.backupBytes)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCreateBackup,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("vault_backup_button")
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = "Backup", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Backup Now")
                    }
                    OutlinedButton(
                        onClick = { exportLauncher.launch("flight56_sg_datavault.json") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("vault_export_button")
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Export JSON", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export JSON")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Import file", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import File")
                    }
                    OutlinedButton(
                        onClick = { showJsonImportDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Paste JSON")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRunRecovery,
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) { Text("Recovery Check") }
                    OutlinedButton(
                        onClick = { showConfirmClear = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("vault_clear_button")
                    ) { Text("Clear Data") }
                }

                if (backups.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text("SAVED SNAPSHOTS (${backups.size})", style = MaterialTheme.typography.labelSmall)
                    val fmt = remember { SimpleDateFormat("MMM dd HH:mm", Locale.US) }
                    backups.take(5).forEach { bk ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bk.label, style = MaterialTheme.typography.bodyMedium)
                                Text("${fmt.format(Date(bk.createdAtMs))} • ${formatBytes(bk.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onRestoreBackup(bk.id) }) { Text("Restore") }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmClear) {
        ConfirmDestructiveDialog(
            title = "Erase All SG DataVault Records?",
            message = "This permanently deletes scores, custom levels, replays, uploaded audio files, and presets on this device. Export a JSON backup first if you want to keep them.",
            confirmLabel = "Erase Everything",
            onConfirm = {
                showConfirmClear = false
                onClearAllData()
            },
            onDismiss = { showConfirmClear = false }
        )
    }

    if (showJsonImportDialog) {
        AlertDialog(
            onDismissRequest = { showJsonImportDialog = false },
            title = { Text("Restore SG DataVault JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste SG DataVault JSON") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportVaultJsonText(jsonInput)
                    jsonInput = ""
                    showJsonImportDialog = false
                }) { Text("Validate & Restore") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showJsonImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "${bytes}B"
        bytes < 1024 * 1024 -> "${bytes / 1024}KB"
        else -> "${"%.2f".format(bytes / (1024f * 1024f))}MB"
    }
}
