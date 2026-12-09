package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SGDataVaultSerializer
import com.example.domain.model.*
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader

@Composable
fun AudioStudioScreen(
    audioProfiles: List<AudioProfile>,
    activeProfile: AudioProfile,
    active2DProfileId: String,
    active3DProfileId: String,
    currentlyPreviewingSlotId: String?,
    onSelectProfile: (String) -> Unit,
    onBindDimensionProfile: (EngineDimension, String) -> Unit,
    onCreateProfile: (String, AudioProfile?) -> Unit,
    onRenameProfile: (AudioProfile, String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onUpdateProfile: ((AudioProfile) -> AudioProfile) -> Unit,
    onUpdateSlot: (String, (AudioSlotConfig) -> AudioSlotConfig) -> Unit,
    onUploadSlotAudio: (AudioSlot, Uri) -> Unit,
    onPreviewSlot: (AudioSlot) -> Unit,
    onStopPreview: () -> Unit,
    onResetSlot: (AudioSlot) -> Unit,
    computeWaveform: (AudioSlot) -> List<Float>,
    onImportAudioProfileJson: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(AudioCategory.BIRD) }
    var editingSlot by remember { mutableStateOf<AudioSlot?>(null) }
    var pendingUploadSlot by remember { mutableStateOf<AudioSlot?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var profileNameInput by remember { mutableStateOf("") }
    var importJsonInput by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pendingUploadSlot
        if (uri != null && target != null) {
            onUploadSlotAudio(target, uri)
        }
        pendingUploadSlot = null
    }

    val slotsInCategory = AudioSlot.entries.filter { it.category == selectedCategory }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Custom Audio Studio 2.0",
                subtitle = "${AudioSlot.entries.size} slots • Separate 2D & 3D profiles • MP3/WAV/OGG",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(SGDataVaultSerializer.serializeAudioProfile(activeProfile)))
                            onNotify("Audio profile JSON copied")
                        }) {
                            Icon(Icons.Default.IosShare, contentDescription = "Export profile")
                        }
                        IconButton(onClick = { showImportDialog = true }) {
                            Icon(Icons.Default.Download, contentDescription = "Import profile")
                        }
                    }
                }
            )
        }

        // Audio Profile Switcher + 2D/3D Engine Bindings
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AUDIO PROFILES (${audioProfiles.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            profileNameInput = "${activeProfile.name} Mix"
                            showProfileDialog = true
                        }) { Text("+ New / Dup") }
                        if (AudioPresetId.entries.none { it.id == activeProfile.id }) {
                            TextButton(onClick = { onDeleteProfile(activeProfile.id) }) {
                                Text("Delete", color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(audioProfiles, key = { it.id }) { prof ->
                        FilterChip(
                            selected = prof.id == activeProfile.id,
                            onClick = { onSelectProfile(prof.id) },
                            label = { Text(prof.name) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = active2DProfileId == activeProfile.id,
                        onClick = { onBindDimensionProfile(EngineDimension.MODE_2D, activeProfile.id) },
                        label = { Text(if (active2DProfileId == activeProfile.id) "Bound to 2D Engine" else "Use for 2D Engine") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = active3DProfileId == activeProfile.id,
                        onClick = { onBindDimensionProfile(EngineDimension.MODE_3D, activeProfile.id) },
                        label = { Text(if (active3DProfileId == activeProfile.id) "Bound to 3D Engine" else "Use for 3D Engine") },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                // Master Mixer & Advanced Audio Controls
                Text("Master Volume (${(activeProfile.masterVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = activeProfile.masterVolume,
                    onValueChange = { v -> onUpdateProfile { it.copy(masterVolume = v) } }
                )

                val catVol = activeProfile.categoryVolumes[selectedCategory.id] ?: 0.9f
                Text("${selectedCategory.label} Volume (${(catVol * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = catVol,
                    onValueChange = { v ->
                        onUpdateProfile { it.copy(categoryVolumes = it.categoryVolumes + (selectedCategory.id to v)) }
                    }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = activeProfile.duckingEnabled,
                            onCheckedChange = { b -> onUpdateProfile { it.copy(duckingEnabled = b) } }
                        )
                        Text("Dynamic Ducking", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = activeProfile.overlapPreventionEnabled,
                            onCheckedChange = { b -> onUpdateProfile { it.copy(overlapPreventionEnabled = b) } }
                        )
                        Text("Anti-Overlap", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // 6 Category Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioCategory.entries) { cat ->
                    FilterChip(
                        selected = cat == selectedCategory,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("audio_cat_${cat.id}")
                    )
                }
            }
        }

        // Audio Slots List
        items(slotsInCategory, key = { it.id }) { slot ->
            val cfg = activeProfile.slots[slot.id] ?: AudioSlotConfig(slot.id, loop = slot.defaultLoop)
            val isPlaying = currentlyPreviewingSlotId == slot.id
            val isExpanded = editingSlot == slot
            val peaks = remember(activeProfile.id, cfg.customFilePath, cfg.waveformPeaks) {
                computeWaveform(slot)
            }

            GlassCard(
                accentColor = if (cfg.customFilePath != null) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audio_slot_${slot.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = cfg.customFileName?.let { "Custom: $it" } ?: "Synth: ${activeProfile.basePreset.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (cfg.customFilePath != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (isPlaying) onStopPreview() else onPreviewSlot(slot) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = "Preview ${slot.label}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                pendingUploadSlot = slot
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.size(44.dp).testTag("upload_audio_${slot.id}")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = "Upload audio for ${slot.label}")
                        }
                        IconButton(
                            onClick = { editingSlot = if (isExpanded) null else slot },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                if (isExpanded) Icons.Default.ExpandLess else Icons.Default.Tune,
                                contentDescription = "Edit ${slot.label}"
                            )
                        }
                    }
                }

                // Waveform Display
                Spacer(Modifier.height(6.dp))
                WaveformView(
                    peaks = peaks,
                    trimStart = cfg.trimStartRatio,
                    trimEnd = cfg.trimEndRatio,
                    activeColor = if (cfg.muted) Color.Gray else MaterialTheme.colorScheme.primary
                )

                // Expanded Audio Editor
                if (isExpanded) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text("Volume (${(cfg.volume * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = cfg.volume,
                        onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(volume = v) } },
                        valueRange = 0f..1.5f
                    )

                    Text("Speed (${"%.2f".format(cfg.speed)}x) • Pitch (${"%.2f".format(cfg.pitch)}x)", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(
                            value = cfg.speed,
                            onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(speed = v) } },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.weight(1f)
                        )
                        Slider(
                            value = cfg.pitch,
                            onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(pitch = v) } },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Trim Start (${(cfg.trimStartRatio * 100).toInt()}%) — Trim End (${(cfg.trimEndRatio * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(
                            value = cfg.trimStartRatio,
                            onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(trimStartRatio = v.coerceAtMost(it.trimEndRatio - 0.05f)) } },
                            valueRange = 0f..0.9f,
                            modifier = Modifier.weight(1f)
                        )
                        Slider(
                            value = cfg.trimEndRatio,
                            onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(trimEndRatio = v.coerceAtLeast(it.trimStartRatio + 0.05f)) } },
                            valueRange = 0.1f..1.0f,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Fade In (${"%.1f".format(cfg.fadeInSec)}s) • Fade Out (${"%.1f".format(cfg.fadeOutSec)}s)", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(
                            value = cfg.fadeInSec,
                            onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(fadeInSec = v) } },
                            valueRange = 0f..2.5f,
                            modifier = Modifier.weight(1f)
                        )
                        Slider(
                            value = cfg.fadeOutSec,
                            onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(fadeOutSec = v) } },
                            valueRange = 0f..2.5f,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Stereo Pan (${if (cfg.stereoPan < -0.1f) "L" else if (cfg.stereoPan > 0.1f) "R" else "Center"})", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = cfg.stereoPan,
                        onValueChange = { v -> onUpdateSlot(slot.id) { it.copy(stereoPan = v) } },
                        valueRange = -1f..1f
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FilterChip(
                            selected = cfg.muted,
                            onClick = { onUpdateSlot(slot.id) { it.copy(muted = !it.muted) } },
                            label = { Text("Mute") }
                        )
                        FilterChip(
                            selected = cfg.loop,
                            onClick = { onUpdateSlot(slot.id) { it.copy(loop = !it.loop) } },
                            label = { Text("Loop") }
                        )
                        FilterChip(
                            selected = cfg.randomVariation,
                            onClick = { onUpdateSlot(slot.id) { it.copy(randomVariation = !it.randomVariation) } },
                            label = { Text("Jitter") }
                        )
                        OutlinedButton(onClick = { onResetSlot(slot) }) {
                            Text("Reset")
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Create / Rename Audio Profile") },
            text = {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (AudioPresetId.entries.none { it.id == activeProfile.id }) {
                        OutlinedButton(onClick = {
                            onRenameProfile(activeProfile, profileNameInput)
                            showProfileDialog = false
                        }) { Text("Rename") }
                    }
                    Button(onClick = {
                        onCreateProfile(profileNameInput, activeProfile)
                        showProfileDialog = false
                    }) { Text("Save New") }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Audio Profile JSON") },
            text = {
                OutlinedTextField(
                    value = importJsonInput,
                    onValueChange = { importJsonInput = it },
                    label = { Text("Paste Profile JSON") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportAudioProfileJson(importJsonInput)
                    importJsonInput = ""
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WaveformView(
    peaks: List<Float>,
    trimStart: Float,
    trimEnd: Float,
    activeColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val count = peaks.size.coerceAtLeast(1)
        val barW = (size.width / count) * 0.65f
        val step = size.width / count
        peaks.forEachIndexed { idx, amp ->
            val ratio = idx.toFloat() / count
            val inTrim = ratio in trimStart..trimEnd
            val h = (amp * size.height * 0.9f).coerceAtLeast(4f)
            drawRoundRect(
                color = if (inTrim) activeColor else Color.Gray.copy(alpha = 0.25f),
                topLeft = Offset(idx * step, (size.height - h) * 0.5f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(3f)
            )
        }
    }
}
