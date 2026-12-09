package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.SGDataVaultSerializer
import com.example.domain.model.*
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.SolarAmber
import kotlin.math.abs

object LevelValidator {
    fun validate(level: CustomLevel): List<String> {
        val issues = mutableListOf<String>()
        if (level.obstacles.isEmpty()) {
            issues += "Add at least 1 obstacle gate."
            return issues
        }
        val sorted = level.obstacles.sortedBy { it.xPosition }
        sorted.forEachIndexed { idx, obs ->
            if (obs.gapHeight < 0.16f) {
                issues += "Gate #${idx + 1} gap is too narrow (<16%)."
            }
            if (obs.gapCenterY !in 0.16f..0.84f) {
                issues += "Gate #${idx + 1} center is too close to ceiling/floor."
            }
            if (idx > 0) {
                val prev = sorted[idx - 1]
                val dx = obs.xPosition - prev.xPosition
                if (dx < 140f && abs(obs.gapCenterY - prev.gapCenterY) > 0.35f) {
                    issues += "Gates #${idx} and #${idx + 1} are too close for a sharp vertical jump."
                }
            }
        }
        return issues
    }
}

@Composable
fun LevelCreatorScreen(
    levels: List<CustomLevel>,
    draftLevel: CustomLevel?,
    onSaveLevel: (CustomLevel) -> Unit,
    onAutoSaveDraft: (CustomLevel) -> Unit,
    onDuplicateLevel: (CustomLevel) -> Unit,
    onDeleteLevel: (String) -> Unit,
    onTestPlayLevel: (CustomLevel) -> Unit,
    onImportLevelJson: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    var editingLevel by remember(levels.firstOrNull()?.id) {
        mutableStateOf(
            draftLevel ?: levels.firstOrNull() ?: CustomLevel(
                id = "lvl_${System.currentTimeMillis()}",
                name = "New Holo Course",
                obstacles = listOf(LevelObstacle("o1", 460f, 0.5f, 0.27f))
            )
        )
    }
    val undoStack = remember { mutableStateListOf<CustomLevel>() }
    val redoStack = remember { mutableStateListOf<CustomLevel>() }
    var placementTool by remember { mutableStateOf("obstacle") } // obstacle, coin, checkpoint, effect
    var selectedObsId by remember { mutableStateOf<String?>(editingLevel.obstacles.firstOrNull()?.id) }
    var scrollOffsetX by remember { mutableFloatStateOf(0f) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJson by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    fun commitEdit(next: CustomLevel) {
        if (next != editingLevel) {
            undoStack.add(editingLevel)
            if (undoStack.size > 25) undoStack.removeAt(0)
            redoStack.clear()
            editingLevel = next
            onAutoSaveDraft(next)
        }
    }

    val validationIssues = remember(editingLevel) { LevelValidator.validate(editingLevel) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Advanced Level Creator",
                subtitle = "2D/3D stages • Undo/Redo • Auto-save • Playability validator",
                action = {
                    Button(
                        onClick = {
                            if (validationIssues.isNotEmpty()) {
                                onNotify("Fix layout: ${validationIssues.first()}")
                            } else {
                                onSaveLevel(editingLevel)
                                onTestPlayLevel(editingLevel)
                            }
                        },
                        modifier = Modifier.height(44.dp).testTag("test_play_level_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Test level")
                        Spacer(Modifier.width(4.dp))
                        Text("TEST")
                    }
                }
            )
        }

        // Level Library Strip + Undo/Redo + 2D/3D toggle
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LEVEL LIBRARY (${levels.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row {
                        IconButton(
                            enabled = undoStack.isNotEmpty(),
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(editingLevel)
                                    editingLevel = undoStack.removeAt(undoStack.lastIndex)
                                }
                            },
                            modifier = Modifier.size(40.dp)
                        ) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
                        IconButton(
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(editingLevel)
                                    editingLevel = redoStack.removeAt(redoStack.lastIndex)
                                }
                            },
                            modifier = Modifier.size(40.dp)
                        ) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
                        TextButton(onClick = {
                            val fresh = CustomLevel(
                                id = "lvl_${System.currentTimeMillis()}",
                                name = "Stage ${levels.size + 1}",
                                obstacles = listOf(LevelObstacle("o1", 460f, 0.5f, 0.27f))
                            )
                            undoStack.clear()
                            redoStack.clear()
                            editingLevel = fresh
                            selectedObsId = fresh.obstacles.first().id
                        }) { Text("+ New") }
                        TextButton(onClick = { showImportDialog = true }) { Text("Import") }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(levels, key = { it.id }) { lvl ->
                        FilterChip(
                            selected = lvl.id == editingLevel.id,
                            onClick = {
                                undoStack.clear()
                                redoStack.clear()
                                editingLevel = lvl
                                selectedObsId = lvl.obstacles.firstOrNull()?.id
                            },
                            label = { Text(lvl.name) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = !editingLevel.is3D,
                        onClick = { commitEdit(editingLevel.copy(is3D = false)) },
                        label = { Text("2D Arcade Stage") }
                    )
                    FilterChip(
                        selected = editingLevel.is3D,
                        onClick = { commitEdit(editingLevel.copy(is3D = true)) },
                        label = { Text("3D Universe Stage") }
                    )
                    Text(
                        text = if (validationIssues.isEmpty()) "Valid" else "${validationIssues.size} Issue",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (validationIssues.isEmpty()) EmeraldBoost else SolarAmber
                    )
                }
            }
        }

        // Interactive Canvas Editor
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TOUCH CANVAS (${scrollOffsetX.toInt()}..${(scrollOffsetX + 1200).toInt()}px)", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { scrollOffsetX = (scrollOffsetX - 300f).coerceAtLeast(0f) }) { Text("<") }
                        OutlinedButton(onClick = { scrollOffsetX += 300f }) { Text(">") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
                        .pointerInput(placementTool, scrollOffsetX, editingLevel) {
                            detectTapGestures { offset ->
                                val worldX = scrollOffsetX + (offset.x / size.width) * 1200f
                                val normY = (offset.y / size.height).coerceIn(0.18f, 0.82f)
                                when (placementTool) {
                                    "obstacle" -> {
                                        val hit = editingLevel.obstacles.find { abs(it.xPosition - worldX) < 55f }
                                        if (hit != null) {
                                            selectedObsId = hit.id
                                            commitEdit(
                                                editingLevel.copy(
                                                    obstacles = editingLevel.obstacles.map {
                                                        if (it.id == hit.id) it.copy(gapCenterY = normY) else it
                                                    }
                                                )
                                            )
                                        } else {
                                            val newId = "o_${System.currentTimeMillis()}"
                                            commitEdit(
                                                editingLevel.copy(
                                                    obstacles = (editingLevel.obstacles + LevelObstacle(newId, worldX, normY, 0.27f)).sortedBy { it.xPosition }
                                                )
                                            )
                                            selectedObsId = newId
                                        }
                                    }
                                    "coin" -> {
                                        val c = LevelCoin("c_${System.currentTimeMillis()}", worldX, normY)
                                        commitEdit(editingLevel.copy(coins = editingLevel.coins + c))
                                    }
                                    "checkpoint" -> {
                                        val cp = LevelCheckpoint("cp_${System.currentTimeMillis()}", worldX, "CP-${editingLevel.checkpoints.size + 1}")
                                        commitEdit(editingLevel.copy(checkpoints = editingLevel.checkpoints + cp))
                                    }
                                    "effect" -> {
                                        val ez = LevelEffectZone("ez_${System.currentTimeMillis()}", worldX, "boost")
                                        commitEdit(editingLevel.copy(effectZones = editingLevel.effectZones + ez))
                                    }
                                }
                            }
                        }
                        .testTag("level_editor_canvas")
                ) {
                    drawRect(Color(0xFF0A0F18))
                    for (g in 1..4) {
                        val y = size.height * (g / 5f)
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f)
                    }
                    editingLevel.obstacles.forEach { obs ->
                        val sx = ((obs.xPosition - scrollOffsetX) / 1200f) * size.width
                        if (sx in -40f..(size.width + 40f)) {
                            val gapTop = (obs.gapCenterY - obs.gapHeight * 0.5f) * size.height
                            val gapBot = (obs.gapCenterY + obs.gapHeight * 0.5f) * size.height
                            val col = if (obs.id == selectedObsId) Color(0xFFFF3D57) else Color(0xFF00E5FF)
                            drawRect(col.copy(alpha = 0.8f), Offset(sx - 12f, 0f), Size(24f, gapTop))
                            drawRect(col.copy(alpha = 0.8f), Offset(sx - 12f, gapBot), Size(24f, size.height - gapBot))
                        }
                    }
                    editingLevel.coins.forEach { c ->
                        val sx = ((c.xPosition - scrollOffsetX) / 1200f) * size.width
                        if (sx in 0f..size.width) {
                            drawCircle(SolarAmber, 8f, Offset(sx, c.yNormalized * size.height))
                        }
                    }
                    editingLevel.checkpoints.forEach { cp ->
                        val sx = ((cp.xPosition - scrollOffsetX) / 1200f) * size.width
                        if (sx in 0f..size.width) {
                            drawLine(EmeraldBoost, Offset(sx, 0f), Offset(sx, size.height), 3f)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("obstacle" to "Gate", "coin" to "Coin", "checkpoint" to "CP", "effect" to "Boost").forEach { (id, label) ->
                        FilterChip(
                            selected = placementTool == id,
                            onClick = { placementTool = id },
                            label = { Text(label) }
                        )
                    }
                }

                editingLevel.obstacles.find { it.id == selectedObsId }?.let { sel ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Selected Gate Gap Size (${(sel.gapHeight * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = sel.gapHeight,
                        onValueChange = { h ->
                            commitEdit(
                                editingLevel.copy(
                                    obstacles = editingLevel.obstacles.map { if (it.id == sel.id) it.copy(gapHeight = h) else it }
                                )
                            )
                        },
                        valueRange = 0.16f..0.42f
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = sel.isMoving,
                                onCheckedChange = { m ->
                                    commitEdit(
                                        editingLevel.copy(
                                            obstacles = editingLevel.obstacles.map { if (it.id == sel.id) it.copy(isMoving = m) else it }
                                        )
                                    )
                                }
                            )
                            Text("Moving Gate")
                        }
                        TextButton(onClick = {
                            commitEdit(editingLevel.copy(obstacles = editingLevel.obstacles.filterNot { it.id == sel.id }))
                            selectedObsId = editingLevel.obstacles.firstOrNull()?.id
                        }) {
                            Text("Remove Gate", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // Level Parameters & Actions
        item {
            GlassCard {
                OutlinedTextField(
                    value = editingLevel.name,
                    onValueChange = { commitEdit(editingLevel.copy(name = it)) },
                    label = { Text("Level Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Gravity (${editingLevel.gravity.toInt()})", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = editingLevel.gravity,
                    onValueChange = { commitEdit(editingLevel.copy(gravity = it)) },
                    valueRange = 800f..1900f
                )
                Text("Obstacle Speed (${editingLevel.obstacleSpeed.toInt()})", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = editingLevel.obstacleSpeed,
                    onValueChange = { commitEdit(editingLevel.copy(obstacleSpeed = it, birdSpeed = it)) },
                    valueRange = 180f..480f
                )

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (validationIssues.isNotEmpty()) onNotify(validationIssues.first())
                            else onSaveLevel(editingLevel)
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_level_button")
                    ) { Text("Save Level") }
                    OutlinedButton(
                        onClick = { onDuplicateLevel(editingLevel) },
                        modifier = Modifier.height(48.dp)
                    ) { Text("Dup") }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(SGDataVaultSerializer.serializeLevel(editingLevel)))
                            onNotify("Level JSON copied to clipboard")
                        },
                        modifier = Modifier.height(48.dp)
                    ) { Text("Export") }
                    if (levels.size > 1) {
                        IconButton(onClick = { onDeleteLevel(editingLevel.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete level", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // World Builder 3D Environment & Atmosphere
        item {
            GlassCard(accentColor = SolarAmber) {
                Text("WORLD BUILDER • 3D BIOME & LIGHTING", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                Spacer(Modifier.height(6.dp))
                Text("Environment Theme", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HoloWorld.entries) { w ->
                        FilterChip(
                            selected = editingLevel.worldId == w.id,
                            onClick = { commitEdit(editingLevel.copy(worldId = w.id)) },
                            label = { Text(w.title) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Dynamic Weather", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WeatherType.entries) { wt ->
                        FilterChip(
                            selected = editingLevel.weatherId == wt.id,
                            onClick = { commitEdit(editingLevel.copy(weatherId = wt.id)) },
                            label = { Text(wt.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("World Lighting (${"%.2f".format(editingLevel.lightingIntensity)}x)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = editingLevel.lightingIntensity,
                    onValueChange = { v -> commitEdit(editingLevel.copy(lightingIntensity = v)) },
                    valueRange = 0.4f..1.5f
                )
                Text("3D Scenery Density (${"%.2f".format(editingLevel.propDensity)}x)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = editingLevel.propDensity,
                    onValueChange = { v -> commitEdit(editingLevel.copy(propDensity = v)) },
                    valueRange = 0.4f..1.6f
                )
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Custom Level JSON") },
            text = {
                OutlinedTextField(
                    value = importJson,
                    onValueChange = { importJson = it },
                    label = { Text("Paste Level JSON") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportLevelJson(importJson)
                    importJson = ""
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}
