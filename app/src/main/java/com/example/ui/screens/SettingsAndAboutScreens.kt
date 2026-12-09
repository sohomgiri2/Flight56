package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.*
import com.example.ui.RedeemUiFeedback
import com.example.ui.components.Flight56Logo
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldBoost

@Composable
fun SettingsScreen(
    settings: GameSettings,
    activeProfile: PlayerProfile,
    redeemFeedback: RedeemUiFeedback?,
    isRedeemingCode: Boolean,
    onApplyRedeemCode: (String) -> Unit,
    onClearRedeemFeedback: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit
) {
    var redeemInput by remember(activeProfile.profileId) { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Advanced Settings",
                subtitle = "Gameplay physics, 2D/3D engines, cameras, & accessibility"
            )
        }

        // Redeem Code Section
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Default.CardGiftcard,
                            contentDescription = "Redeem Code",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Redeem Code",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${activeProfile.playerName} • ${RedeemCodeRegistry.formatCoins(activeProfile.totalCoins)} Coins",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = redeemInput,
                        onValueChange = {
                            redeemInput = it
                            if (redeemFeedback != null) onClearRedeemFeedback()
                        },
                        placeholder = { Text("Enter your secret code") },
                        singleLine = true,
                        enabled = !isRedeemingCode,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { if (!isRedeemingCode) onApplyRedeemCode(redeemInput) }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("redeem_code_input")
                    )
                    Button(
                        onClick = { onApplyRedeemCode(redeemInput) },
                        enabled = !isRedeemingCode,
                        modifier = Modifier
                            .height(52.dp)
                            .defaultMinSize(minWidth = 86.dp)
                            .testTag("redeem_code_apply_button")
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
                if (redeemFeedback != null) {
                    Spacer(Modifier.height(10.dp))
                    val feedbackTint = if (redeemFeedback.isSuccess) EmeraldBoost else MaterialTheme.colorScheme.error
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = feedbackTint.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_code_feedback")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (redeemFeedback.isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = if (redeemFeedback.isSuccess) "Reward applied" else "Redeem error",
                                tint = feedbackTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = redeemFeedback.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = feedbackTint,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Gameplay Controls
        item {
            GlassCard {
                Text("GAMEPLAY & CONTROLS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text("Tap Sensitivity (${"%.2f".format(settings.tapSensitivity)}x)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = settings.tapSensitivity,
                    onValueChange = { v -> onUpdateSettings { it.copy(tapSensitivity = v) } },
                    valueRange = 0.65f..1.45f
                )
                Text("Difficulty Scale (${"%.2f".format(settings.difficultyMultiplier)}x)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = settings.difficultyMultiplier,
                    onValueChange = { v -> onUpdateSettings { it.copy(difficultyMultiplier = v) } },
                    valueRange = 0.75f..1.45f
                )
                SettingSwitchRow("Left-Handed Ability Controls", settings.leftHandedMode) { b ->
                    onUpdateSettings { it.copy(leftHandedMode = b) }
                }
                SettingSwitchRow("Vibration & Haptics", settings.vibrationEnabled) { b ->
                    onUpdateSettings { it.copy(vibrationEnabled = b) }
                }
                if (settings.vibrationEnabled) {
                    Text("Haptic Intensity (${(settings.hapticIntensity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = settings.hapticIntensity,
                        onValueChange = { v -> onUpdateSettings { it.copy(hapticIntensity = v) } },
                        valueRange = 0.2f..1.0f
                    )
                }
            }
        }

        // 3D Engine & Camera Controls
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Text("3D ENGINE & CAMERA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text("Default Flight Dimension", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngineDimension.entries.forEach { dim ->
                        FilterChip(
                            selected = settings.preferredDimension == dim,
                            onClick = { onUpdateSettings { it.copy(preferredDimension = dim) } },
                            label = { Text(dim.label) },
                            modifier = Modifier.testTag("settings_dim_${dim.id}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("3D Camera Mode", style = MaterialTheme.typography.bodyMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Camera3DMode.entries) { cam ->
                        FilterChip(
                            selected = settings.camera3DMode == cam,
                            onClick = { onUpdateSettings { it.copy(camera3DMode = cam) } },
                            label = { Text(cam.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("3D Graphics Quality", style = MaterialTheme.typography.bodyMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Graphics3DQuality.entries) { q3d ->
                        FilterChip(
                            selected = settings.graphics3DQuality == q3d,
                            onClick = { onUpdateSettings { it.copy(graphics3DQuality = q3d) } },
                            label = { Text(q3d.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Camera Distance (${"%.2f".format(settings.camera3DDistance)}x)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = settings.camera3DDistance,
                    onValueChange = { v -> onUpdateSettings { it.copy(camera3DDistance = v) } },
                    valueRange = 0.6f..1.8f
                )
                Text("Camera Pitch Angle (${settings.camera3DAngleDeg.toInt()}°)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = settings.camera3DAngleDeg,
                    onValueChange = { v -> onUpdateSettings { it.copy(camera3DAngleDeg = v) } },
                    valueRange = 0f..45f
                )
                Text("Field of View (${settings.camera3DFov.toInt()}°)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = settings.camera3DFov,
                    onValueChange = { v -> onUpdateSettings { it.copy(camera3DFov = v) } },
                    valueRange = 45f..85f
                )
                SettingSwitchRow("3D Dynamic Shadows", settings.shadows3DEnabled) { b ->
                    onUpdateSettings { it.copy(shadows3DEnabled = b) }
                }
                SettingSwitchRow("3D Anti-Aliasing", settings.antiAliasing3DEnabled) { b ->
                    onUpdateSettings { it.copy(antiAliasing3DEnabled = b) }
                }
                SettingSwitchRow("3D Bloom & Energy Glow", settings.bloom3DEnabled) { b ->
                    onUpdateSettings { it.copy(bloom3DEnabled = b) }
                }
                SettingSwitchRow("3D Atmospheric Depth Fog", settings.depthFog3DEnabled) { b ->
                    onUpdateSettings { it.copy(depthFog3DEnabled = b) }
                }
                SettingSwitchRow("Allow 2D ↔ 3D Portal Shifts", settings.allowDimensionShift2Dto3D) { b ->
                    onUpdateSettings { it.copy(allowDimensionShift2Dto3D = b) }
                }
            }
        }

        // Graphics & Performance
        item {
            GlassCard {
                Text("GRAPHICS & PERFORMANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GraphicsQuality.entries) { q ->
                        FilterChip(
                            selected = settings.graphicsQuality == q,
                            onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                            label = { Text(q.name) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Target FPS (${settings.targetFps})", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90, 120).forEach { fps ->
                        FilterChip(
                            selected = settings.targetFps == fps,
                            onClick = { onUpdateSettings { it.copy(targetFps = fps) } },
                            label = { Text("${fps}fps") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Particle Intensity (${(settings.particleIntensity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = settings.particleIntensity,
                    onValueChange = { v -> onUpdateSettings { it.copy(particleIntensity = v) } },
                    valueRange = 0f..1.5f
                )
                Text("Glow Intensity (${(settings.glowIntensity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = settings.glowIntensity,
                    onValueChange = { v -> onUpdateSettings { it.copy(glowIntensity = v) } },
                    valueRange = 0f..1.5f
                )
                SettingSwitchRow("Screen Shake", settings.screenShakeEnabled) { b ->
                    onUpdateSettings { it.copy(screenShakeEnabled = b) }
                }
                SettingSwitchRow("Motion Trails & Blur", settings.motionBlurEnabled) { b ->
                    onUpdateSettings { it.copy(motionBlurEnabled = b) }
                }
                SettingSwitchRow("Battery Saver Mode (30 FPS)", settings.batterySaver) { b ->
                    onUpdateSettings { it.copy(batterySaver = b) }
                }
                SettingSwitchRow("Show FPS Telemetry", settings.showDebugFps) { b ->
                    onUpdateSettings { it.copy(showDebugFps = b) }
                }
            }
        }

        // Interface & Accessibility
        item {
            GlassCard {
                Text("INTERFACE & ACCESSIBILITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                SettingSwitchRow("Premium Dark Theme", settings.darkTheme) { b ->
                    onUpdateSettings { it.copy(darkTheme = b) }
                }
                SettingSwitchRow("High Contrast Mode", settings.highContrast) { b ->
                    onUpdateSettings { it.copy(highContrast = b) }
                }
                SettingSwitchRow("Reduced Motion", settings.reducedMotion) { b ->
                    onUpdateSettings { it.copy(reducedMotion = b) }
                }
                SettingSwitchRow("Large Touch Controls", settings.largeControls) { b ->
                    onUpdateSettings { it.copy(largeControls = b) }
                }
                SettingSwitchRow("Visual Audio Event Cues", settings.visualAudioCues) { b ->
                    onUpdateSettings { it.copy(visualAudioCues = b) }
                }
                SettingSwitchRow("Automatic SG DataVault Backups", settings.autoBackupEnabled) { b ->
                    onUpdateSettings { it.copy(autoBackupEnabled = b) }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AboutCreditsScreen(
    onUnlockDeveloperRoom: () -> Unit = {}
) {
    var tapCount by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            GlassCard(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable {
                        tapCount += 1
                        if (tapCount >= 5) {
                            tapCount = 0
                            onUnlockDeveloperRoom()
                        }
                    }
                    .testTag("about_header_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_emblem_1796780349328),
                        contentDescription = "MUSIC56 Development Studio Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(CircleShape)
                    )
                    Column {
                        Flight56Logo(compact = false)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Version 2.0 • Infinite Universe Platform",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (tapCount in 2..4) {
                            Text(
                                text = "Dev Lab (${5 - tapCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("CREATOR & STUDIO IDENTITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text("Designed & Developed by Sohom Giri", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("An Independent Creation by Sohom Giri", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                Text("Developer: Sohom Giri", style = MaterialTheme.typography.bodyMedium)
                Text("Developer Handle: @itz_sg_063", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text("Studio: MUSIC56 DEVELOPMENT STUDIO", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            }
        }

        item {
            GlassCard {
                Text("ABOUT FLIGHT56", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "FLIGHT56 — Fly Beyond Limits is an independent 2D + OpenGL ES 3D arcade flying universe engineered with a delta-time physics engine, ${GameMode.entries.size} gameplay modes (including Infinity Mode & 3-Boss Rush), ${HoloWorld.entries.size} HoloSpace worlds, Character Evolution & Companions, Flight Lab physics sandbox, a ${AudioSlot.entries.size}-slot Audio Studio 2.0 with separate 2D/3D mixes, Photo Mode Studio, 2D/3D Level Creator, deterministic Replay Studio, ${AchievementCatalog.allAchievements.size}+ achievements, and the SG DataVault multi-profile persistence engine.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        item {
            GlassCard {
                Text("CREDITS, LIBRARIES & LICENSES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text("• Jetpack Compose, Material 3 & OpenGL ES 2.0 (Apache License 2.0)", style = MaterialTheme.typography.bodyMedium)
                Text("• AndroidX Room, DataStore & Navigation (Apache License 2.0)", style = MaterialTheme.typography.bodyMedium)
                Text("• Kotlin Coroutines & Standard Library (Apache License 2.0)", style = MaterialTheme.typography.bodyMedium)
                Text("• Google Fonts: Space Grotesk, Plus Jakarta Sans, JetBrains Mono (SIL Open Font License 1.1)", style = MaterialTheme.typography.bodyMedium)
                Text("• SG DataVault Architecture & Procedural Synth Engine by Sohom Giri", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(
                    "© 2026 Sohom Giri (@itz_sg_063) • MUSIC56 DEVELOPMENT STUDIO. All rights reserved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
