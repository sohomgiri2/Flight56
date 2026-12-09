package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.engine.FlightSnapshot
import com.example.engine.HybridCanvasRenderer.renderFlightScene
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader

@Composable
fun CustomizationScreen(
    presets: List<CustomizationPreset>,
    activePreset: CustomizationPreset,
    settings: GameSettings,
    customBirdBitmap: ImageBitmap?,
    customBgBitmap: ImageBitmap?,
    onUpdatePreset: ((CustomizationPreset) -> CustomizationPreset) -> Unit,
    onSaveNewPreset: (String) -> Unit,
    onActivatePreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onUploadBirdImage: (Uri) -> Unit,
    onUploadBgImage: (Uri) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewPresetDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    val birdImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onUploadBirdImage)
    }
    val bgImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onUploadBgImage)
    }

    val colorSwatches = listOf(
        0xFF00E5FFL, 0xFFFF3D57L, 0xFFFFB300L, 0xFF00E676L,
        0xFFA855F7L, 0xFFF472B6L, 0xFFF5F7FAL, 0xFF38BDF8L
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Customization Studio",
                subtitle = "Design Bird, Obstacles, Worlds & UI presets",
                action = {
                    Button(onClick = { showNewPresetDialog = true }, modifier = Modifier.height(44.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Save preset", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Preset")
                    }
                }
            )
        }

        // Live Engine Scene Preview
        item {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(MaterialTheme.shapes.large)
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            ) {
                renderFlightScene(
                    snapshot = FlightSnapshot(
                        birdX = 180f,
                        birdY = 500f,
                        birdAngleDeg = -8f,
                        wingFlapPhase = 0.5f,
                        scrollDistance = 120f,
                        skyTimeSec = 1.2f
                    ),
                    preset = activePreset,
                    settings = settings,
                    customBirdBitmap = customBirdBitmap,
                    customBgBitmap = customBgBitmap
                )
            }
        }

        // Saved Presets Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets, key = { it.id }) { p ->
                    FilterChip(
                        selected = p.id == activePreset.id,
                        onClick = { onActivatePreset(p.id) },
                        label = { Text(p.name) },
                        trailingIcon = if (presets.size > 1 && p.id == activePreset.id) {
                            {
                                IconButton(
                                    onClick = { onDeletePreset(p.id) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Delete preset", modifier = Modifier.size(14.dp))
                                }
                            }
                        } else null
                    )
                }
            }
        }

        // 4 Studio Category Tabs
        item {
            val tabs = listOf("Bird", "Obstacles", "World", "UI")
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title) },
                        modifier = Modifier.testTag("custom_tab_${title.lowercase()}")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // BIRD STUDIO
                item {
                    GlassCard {
                        Text("CUSTOM BIRD IMAGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    birdImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = "Pick bird image")
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Bird Image")
                            }
                            if (activePreset.customBirdImagePath != null) {
                                OutlinedButton(
                                    onClick = { onUpdatePreset { it.copy(customBirdImagePath = null) } },
                                    modifier = Modifier.height(48.dp)
                                ) { Text("Clear") }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text("PRIMARY & ACCENT COLORS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            colorSwatches.forEach { hex ->
                                val selected = activePreset.birdPrimaryHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (selected) 3.dp else 1.dp, Color.White, CircleShape)
                                        .clickable { onUpdatePreset { it.copy(birdPrimaryHex = hex) } }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text("WING STYLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WingStyle.entries) { ws ->
                                FilterChip(
                                    selected = activePreset.wingStyle == ws,
                                    onClick = { onUpdatePreset { it.copy(wingStyle = ws) } },
                                    label = { Text(ws.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("EYE STYLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EyeStyle.entries) { es ->
                                FilterChip(
                                    selected = activePreset.eyeStyle == es,
                                    onClick = { onUpdatePreset { it.copy(eyeStyle = es) } },
                                    label = { Text(es.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("ACCESSORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AccessoryStyle.entries) { acc ->
                                FilterChip(
                                    selected = activePreset.accessory == acc,
                                    onClick = { onUpdatePreset { it.copy(accessory = acc) } },
                                    label = { Text(acc.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("FLIGHT TRAIL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TrailStyle.entries) { ts ->
                                FilterChip(
                                    selected = activePreset.trailStyle == ts,
                                    onClick = { onUpdatePreset { it.copy(trailStyle = ts) } },
                                    label = { Text(ts.label) }
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                // OBSTACLE STUDIO
                item {
                    GlassCard {
                        Text("OBSTACLE DESIGN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ObstacleDesign.entries) { od ->
                                FilterChip(
                                    selected = activePreset.obstacleDesign == od,
                                    onClick = { onUpdatePreset { it.copy(obstacleDesign = od) } },
                                    label = { Text(od.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("OBSTACLE COLOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            colorSwatches.forEach { hex ->
                                val selected = activePreset.obstacleColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (selected) 3.dp else 1.dp, Color.White, CircleShape)
                                        .clickable { onUpdatePreset { it.copy(obstacleColorHex = hex) } }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Glow Intensity (${"%.2f".format(activePreset.obstacleGlow)})", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = activePreset.obstacleGlow,
                            onValueChange = { v -> onUpdatePreset { it.copy(obstacleGlow = v) } },
                            valueRange = 0f..1.5f
                        )

                        Text("Obstacle Width Scale (${"%.2f".format(activePreset.obstacleScale)}x)", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = activePreset.obstacleScale,
                            onValueChange = { v -> onUpdatePreset { it.copy(obstacleScale = v) } },
                            valueRange = 0.75f..1.35f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Animated Obstacle Accents", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = activePreset.obstacleAnimated,
                                onCheckedChange = { b -> onUpdatePreset { it.copy(obstacleAnimated = b) } }
                            )
                        }
                    }
                }
            }
            2 -> {
                // WORLD & VISUAL ENGINE STUDIO
                item {
                    GlassCard {
                        Text("HYBRID VISUAL ENGINE STYLE (10 STYLES)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VisualStyle.entries) { vs ->
                                FilterChip(
                                    selected = activePreset.visualStyle == vs,
                                    onClick = { onUpdatePreset { it.copy(visualStyle = vs) } },
                                    label = { Text(vs.title) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("CUSTOM BACKGROUND IMAGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    bgImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Wallpaper, contentDescription = "Pick background")
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Background")
                            }
                            if (activePreset.customBgImagePath != null) {
                                OutlinedButton(
                                    onClick = { onUpdatePreset { it.copy(customBgImagePath = null) } },
                                    modifier = Modifier.height(48.dp)
                                ) { Text("Reset") }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("WEATHER & ATMOSPHERE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WeatherType.entries) { w ->
                                FilterChip(
                                    selected = activePreset.weather == w,
                                    onClick = { onUpdatePreset { it.copy(weather = w) } },
                                    label = { Text(w.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Atmospheric Lighting (${(activePreset.lightingIntensity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = activePreset.lightingIntensity,
                            onValueChange = { v -> onUpdatePreset { it.copy(lightingIntensity = v) } },
                            valueRange = 0.25f..1.35f
                        )
                    }
                }
            }
            else -> {
                // UI STUDIO
                item {
                    GlassCard {
                        Text("UI ACCENT COLOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            colorSwatches.forEach { hex ->
                                val selected = activePreset.uiAccentHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (selected) 3.dp else 1.dp, Color.White, CircleShape)
                                        .clickable { onUpdatePreset { it.copy(uiAccentHex = hex) } }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("GAME HUD LAYOUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudLayoutStyle.entries.forEach { hud ->
                                FilterChip(
                                    selected = activePreset.hudLayout == hud,
                                    onClick = { onUpdatePreset { it.copy(hudLayout = hud) } },
                                    label = { Text(hud.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("TYPOGRAPHY FAMILY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Space Grotesk", "Plus Jakarta Sans", "JetBrains Mono", "System")) { font ->
                                FilterChip(
                                    selected = activePreset.fontPreset == font,
                                    onClick = { onUpdatePreset { it.copy(fontPreset = font) } },
                                    label = { Text(font) }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Interface Scale (${"%.2f".format(activePreset.uiScale)}x)", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = activePreset.uiScale,
                            onValueChange = { v -> onUpdatePreset { it.copy(uiScale = v) } },
                            valueRange = 0.85f..1.20f
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        HudDesignerSection(
                            hudConfig = activePreset.hudConfig,
                            onUpdateHud = { transform ->
                                onUpdatePreset { it.copy(hudConfig = transform(it.hudConfig)) }
                            },
                            onResetHud = {
                                onUpdatePreset { it.copy(hudConfig = HudConfig()) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showNewPresetDialog) {
        AlertDialog(
            onDismissRequest = { showNewPresetDialog = false },
            title = { Text("Save Customization Preset") },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveNewPreset(newPresetName)
                    newPresetName = ""
                    showNewPresetDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showNewPresetDialog = false }) { Text("Cancel") }
            }
        )
    }
}
