package com.example.ui.screens

import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.components.BirdPreviewCanvas
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.SolarAmber

@Composable
fun BirdsScreen(
    profile: PlayerProfile,
    activePreset: CustomizationPreset,
    onSelectBird: (BirdCharacter) -> Unit,
    onUnlockBird: (BirdCharacter) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectCompanion: (CompanionType) -> Unit
) {
    var rarityFilter by remember { mutableStateOf<BirdRarity?>(null) }
    val filtered = BirdCatalog.allBirds.filter { rarityFilter == null || it.rarity == rarityFilter }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Bird Hangar & Companions",
                subtitle = "${profile.unlockedBirdIds.size}/${BirdCatalog.allBirds.size} Unlocked • Coins: ${profile.totalCoins}"
            )
        }

        // Flying Companion Selector Card
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("FLYING COMPANION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(activePreset.companion.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CompanionType.entries) { comp ->
                        val unlocked = profile.level >= comp.unlockLevel || comp.unlockLevel <= 1
                        FilterChip(
                            selected = activePreset.companion == comp,
                            enabled = unlocked,
                            onClick = { onSelectCompanion(comp) },
                            label = {
                                Text(if (unlocked) comp.label else "${comp.label} (L${comp.unlockLevel})")
                            }
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = rarityFilter == null,
                        onClick = { rarityFilter = null },
                        label = { Text("All (${BirdCatalog.allBirds.size})") }
                    )
                }
                items(BirdRarity.entries) { rarity ->
                    FilterChip(
                        selected = rarityFilter == rarity,
                        onClick = { rarityFilter = rarity },
                        label = { Text(rarity.label) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { bird ->
            val unlocked = bird.id in profile.unlockedBirdIds
            val equipped = bird.id == activePreset.birdId
            val isFav = bird.id in profile.favoriteBirdIds
            val rarityCol = Color(bird.rarity.colorHex)
            val birdXp = profile.birdXpMap[bird.id] ?: 0
            val evoStage = profile.birdEvolutionStage(bird.id)
            val evoTitle = profile.birdEvolutionTitle(bird.id)

            GlassCard(
                accentColor = if (equipped) MaterialTheme.colorScheme.primary else rarityCol.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bird_card_${bird.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BirdPreviewCanvas(bird = bird, size = 72.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(bird.name, style = MaterialTheme.typography.titleLarge)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = rarityCol.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    bird.rarity.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rarityCol,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(bird.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ability: ${bird.ability.title} — ${bird.ability.description}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "$evoTitle ($birdXp XP) • Weight ${bird.weightMultiplier}x • Lift ${bird.impulseMultiplier}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (evoStage >= 2) EmeraldBoost else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(bird.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite bird",
                            tint = if (isFav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(bird.unlockConditionText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    when {
                        equipped -> {
                            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.height(44.dp)) {
                                Icon(Icons.Default.Check, contentDescription = "Equipped")
                                Spacer(Modifier.width(4.dp))
                                Text("EQUIPPED")
                            }
                        }
                        unlocked -> {
                            Button(onClick = { onSelectBird(bird) }, modifier = Modifier.height(44.dp)) {
                                Text("EQUIP")
                            }
                        }
                        else -> {
                            Button(
                                onClick = { onUnlockBird(bird) },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = Color(0xFF0B0E14)),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = "Unlock")
                                Spacer(Modifier.width(6.dp))
                                Text("UNLOCK (${bird.unlockCostCoins} COINS)")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorldsScreen(
    profile: PlayerProfile,
    activeWorld: HoloWorld,
    activeWeather: WeatherType,
    onSelectWorld: (HoloWorld) -> Unit,
    onSelectWeather: (WeatherType) -> Unit,
    onLaunchInWorld: (EngineDimension) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "holo_portal")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "portal_pulse"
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
                title = "HoloSpace Worlds",
                subtitle = "${HoloWorld.entries.size} dimensions with 2D/3D portals & dynamic weather",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onLaunchInWorld(EngineDimension.MODE_2D) }, modifier = Modifier.height(44.dp)) {
                            Text("2D")
                        }
                        Button(onClick = { onLaunchInWorld(EngineDimension.MODE_3D) }, modifier = Modifier.height(44.dp)) {
                            Text("3D")
                        }
                    }
                }
            )
        }

        item {
            GlassCard {
                Text("ATMOSPHERE & WEATHER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WeatherType.entries) { weather ->
                        FilterChip(
                            selected = weather == activeWeather,
                            onClick = { onSelectWeather(weather) },
                            label = { Text(weather.label) }
                        )
                    }
                }
            }
        }

        items(HoloWorld.entries, key = { it.id }) { world ->
            val unlocked = world.id in profile.unlockedWorldIds || profile.level >= world.unlockLevel
            val selected = world == activeWorld
            GlassCard(
                accentColor = if (selected) Color(world.portalHex) else null,
                onClick = { onSelectWorld(world) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("world_card_${world.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        drawRect(
                            Brush.verticalGradient(
                                listOf(Color(world.skyTopHex), Color(world.skyBottomHex))
                            )
                        )
                        for (ring in 1..3) {
                            drawCircle(
                                color = Color(if (ring % 2 == 0) world.accentHex else world.portalHex).copy(alpha = 0.7f / ring),
                                radius = (size.minDimension * 0.14f * ring) * (if (selected) pulse else 1f),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                style = Stroke(width = 3f)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(world.title, style = MaterialTheme.typography.titleLarge)
                        Text(world.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Pattern: ${world.obstaclePattern} • Audio: ${world.ambientProfile}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(world.portalHex)
                        )
                    }

                    if (selected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Active world", tint = Color(world.portalHex))
                    } else if (!unlocked) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                            Text("LVL ${world.unlockLevel}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp))
                        }
                    }
                }
            }
        }
    }
}
