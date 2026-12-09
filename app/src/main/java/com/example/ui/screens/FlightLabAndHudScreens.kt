package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.engine.FlightEngine
import com.example.engine.FlightSnapshot
import com.example.engine.HybridCanvasRenderer.renderFlightScene
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldBoost
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun FlightLabScreen(
    flightLab: FlightLabConfig,
    preset: CustomizationPreset,
    settings: GameSettings,
    onUpdateLab: ((FlightLabConfig) -> FlightLabConfig) -> Unit,
    onUpdatePreset: ((CustomizationPreset) -> CustomizationPreset) -> Unit,
    onResetDefaults: () -> Unit,
    onLaunchSandbox2D: () -> Unit,
    onLaunchSim3D: () -> Unit
) {
    // Live Mini Test Simulator inside Flight Lab
    val miniBird = remember(preset.birdId) { BirdCatalog.findById(preset.birdId) }
    val miniEngine = remember(flightLab, preset, settings) {
        FlightEngine(
            mode = GameMode.SANDBOX_MODE,
            bird = miniBird,
            settings = settings,
            preset = preset,
            flightLab = flightLab.copy(enabled = true),
            initialDimension = EngineDimension.MODE_2D
        ).apply { reset(startWithCountdown = false) }
    }
    var miniSnap by remember { mutableStateOf(miniEngine.snapshot()) }

    LaunchedEffect(miniEngine) {
        while (isActive) {
            miniEngine.step(0.016f)
            miniSnap = miniEngine.snapshot()
            delay(16L)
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
                title = "Flight Lab",
                subtitle = "Experimental physics sandbox • Tune aerodynamics live",
                action = {
                    OutlinedButton(onClick = onResetDefaults, modifier = Modifier.height(44.dp)) {
                        Text("Reset")
                    }
                }
            )
        }

        // Interactive Live Mini Test Area
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LIVE MINI TEST ARENA (TAP TO FLAP)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Vy: ${miniSnap.birdVy.toInt()}", style = MaterialTheme.typography.labelSmall, color = EmeraldBoost)
                }
                Spacer(Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                        .pointerInput(miniEngine) {
                            detectTapGestures(onTap = { miniEngine.tap() })
                        }
                        .testTag("flight_lab_mini_canvas")
                ) {
                    renderFlightScene(
                        snapshot = miniSnap,
                        preset = preset,
                        settings = settings
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onLaunchSandbox2D,
                        modifier = Modifier.weight(1f).height(46.dp).testTag("launch_sandbox_2d")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Sandbox 2D", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sandbox 2D")
                    }
                    OutlinedButton(
                        onClick = onLaunchSim3D,
                        modifier = Modifier.weight(1f).height(46.dp).testTag("launch_sim_3d")
                    ) {
                        Icon(Icons.Default.ViewInAr, contentDescription = "3D Sim", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("3D Sim Test")
                    }
                }
            }
        }

        // Sliders Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Override Global Physics", style = MaterialTheme.typography.titleMedium)
                        Text("Apply custom lab physics to all modes (off = Sandbox & 3D Sim only)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = flightLab.enabled,
                        onCheckedChange = { b -> onUpdateLab { it.copy(enabled = b) } }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                LabSliderRow("Gravity", "${flightLab.gravity.toInt()} px/s²", flightLab.gravity, 600f..2200f) { v ->
                    onUpdateLab { it.copy(gravity = v) }
                }
                LabSliderRow("Jump Impulse", "${flightLab.jumpImpulse.toInt()}", flightLab.jumpImpulse, 300f..750f) { v ->
                    onUpdateLab { it.copy(jumpImpulse = v) }
                }
                LabSliderRow("Flight / Obstacle Speed", "${flightLab.obstacleSpeed.toInt()}", flightLab.obstacleSpeed, 150f..550f) { v ->
                    onUpdateLab { it.copy(flightSpeed = v, obstacleSpeed = v) }
                }
                LabSliderRow("Air Resistance", "${"%.2f".format(flightLab.airResistance)}", flightLab.airResistance, 0.05f..2.5f) { v ->
                    onUpdateLab { it.copy(airResistance = v) }
                }
                LabSliderRow("Wind Force", "${flightLab.wind.toInt()}", flightLab.wind, -260f..260f) { v ->
                    onUpdateLab { it.copy(wind = v) }
                }
                LabSliderRow("Character Weight", "${"%.2f".format(flightLab.characterWeight)}x", flightLab.characterWeight, 0.6f..1.6f) { v ->
                    onUpdateLab { it.copy(characterWeight = v) }
                }
                LabSliderRow("Tap Responsiveness", "${"%.2f".format(flightLab.responsiveness)}x", flightLab.responsiveness, 0.65f..1.5f) { v ->
                    onUpdateLab { it.copy(responsiveness = v) }
                }
                LabSliderRow("Difficulty Multiplier", "${"%.2f".format(flightLab.difficultyMultiplier)}x", flightLab.difficultyMultiplier, 0.7f..1.6f) { v ->
                    onUpdateLab { it.copy(difficultyMultiplier = v) }
                }
            }
        }

        // Bird Lab: Wing Animation & Particle Trail Tuning
        item {
            GlassCard(accentColor = EmeraldBoost) {
                Text("BIRD LAB • WINGS & TRAIL", style = MaterialTheme.typography.labelSmall, color = EmeraldBoost)
                Spacer(Modifier.height(6.dp))
                LabSliderRow("Wing Flap Speed", "${"%.2f".format(preset.wingAnimSpeed)}x", preset.wingAnimSpeed, 0.4f..2.0f) { v ->
                    onUpdatePreset { it.copy(wingAnimSpeed = v) }
                }
                LabSliderRow("Wing Flap Span", "${"%.2f".format(preset.wingAnimAmplitude)}x", preset.wingAnimAmplitude, 0.4f..1.8f) { v ->
                    onUpdatePreset { it.copy(wingAnimAmplitude = v) }
                }
                LabSliderRow("Trail Particle Density", "${"%.2f".format(preset.trailDensity)}x", preset.trailDensity, 0.3f..2.0f) { v ->
                    onUpdatePreset { it.copy(trailDensity = v) }
                }
                Spacer(Modifier.height(6.dp))
                Text("Wing Geometry", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WingStyle.entries) { ws ->
                        FilterChip(
                            selected = preset.wingStyle == ws,
                            onClick = { onUpdatePreset { it.copy(wingStyle = ws) } },
                            label = { Text(ws.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Particle Trail Style", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TrailStyle.entries) { ts ->
                        FilterChip(
                            selected = preset.trailStyle == ts,
                            onClick = { onUpdatePreset { it.copy(trailStyle = ts) } },
                            label = { Text(ts.label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Slider(value = value, onValueChange = onChange, valueRange = range)
}

@Composable
fun HudDesignerSection(
    hudConfig: HudConfig,
    onUpdateHud: ((HudConfig) -> HudConfig) -> Unit,
    onResetHud: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("ADVANCED HUD DESIGNER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = onResetHud) { Text("Reset HUD") }
        }
        Text("Score Anchor Position", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HudScorePosition.entries.forEach { pos ->
                FilterChip(
                    selected = hudConfig.scorePosition == pos,
                    onClick = { onUpdateHud { it.copy(scorePosition = pos) } },
                    label = { Text(pos.label) }
                )
            }
        }
        Text("HUD Opacity (${(hudConfig.transparency * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = hudConfig.transparency,
            onValueChange = { v -> onUpdateHud { it.copy(transparency = v) } },
            valueRange = 0.35f..1.0f
        )
        Text("HUD Widget Scale (${"%.2f".format(hudConfig.scale)}x)", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = hudConfig.scale,
            onValueChange = { v -> onUpdateHud { it.copy(scale = v) } },
            valueRange = 0.8f..1.25f
        )
        HudToggleRow("Show Mini-Map Radar", hudConfig.showMiniMap) { b -> onUpdateHud { it.copy(showMiniMap = b) } }
        HudToggleRow("Show Shield / Health Indicator", hudConfig.showHealthShieldBar) { b -> onUpdateHud { it.copy(showHealthShieldBar = b) } }
        HudToggleRow("Show Timer & Distance Progress", hudConfig.showProgressBar) { b -> onUpdateHud { it.copy(showProgressBar = b, showTimer = b) } }
        HudToggleRow("Show Ability Trigger Button", hudConfig.showAbilityButton) { b -> onUpdateHud { it.copy(showAbilityButton = b) } }
        HudToggleRow("Show Telemetry (FPS & Dimension)", hudConfig.showTelemetryInfo) { b -> onUpdateHud { it.copy(showTelemetryInfo = b) } }
    }
}

@Composable
private fun HudToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
