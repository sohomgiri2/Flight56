package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.SolarAmber

@Composable
fun HomeScreen(
    profile: PlayerProfile,
    selectedMode: GameMode,
    preset: CustomizationPreset,
    preferredDimension: EngineDimension,
    modeScores: Map<String, Int>,
    unlockedAchCount: Int,
    onNavigate: (NavDestination) -> Unit,
    onQuickPlay: (GameMode) -> Unit
) {
    val activeBird = BirdCatalog.findById(preset.birdId)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        // Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_skyline_1796780349528),
                    contentDescription = "Flight56 Cyber Skyline",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x660B0E14),
                                    Color(0xCC0B0E14),
                                    Color(0xF20B0E14)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Flight56Logo(compact = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = SolarAmber.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (selectedMode.prefers3D || preferredDimension == EngineDimension.MODE_3D) "3D ENGINE" else "2D ENGINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "LVL ${profile.level} • ${profile.dailyStreak}D STREAK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FLY BEYOND LIMITS",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${activeBird.name} • ${preset.world.title} • ${selectedMode.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = { onQuickPlay(selectedMode) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_quick_play_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color(0xFF0B0E14)
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Launch flight")
                            Spacer(Modifier.width(6.dp))
                            Text("FLY NOW", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Player Telemetry Strip
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BirdPreviewCanvas(bird = activeBird, primaryColor = Color(preset.birdPrimaryHex), accentColor = Color(preset.birdAccentHex), size = 50.dp)
                        Column {
                            Text(profile.playerName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "XP ${profile.xp} / ${profile.xpForNextLevel} • Best ${profile.bestScore}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBadge("COINS", "${profile.totalCoins}", Icons.Default.MonetizationOn, SolarAmber)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { profile.levelProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface
                )
            }
        }

        // Daily, Infinity & Boss Spotlight
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onQuickPlay(GameMode.INFINITY_MODE) }
                ) {
                    Text("INFINITE SEED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text("Infinity Mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Best: ${modeScores[GameMode.INFINITY_MODE.id] ?: 0}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassCard(
                    modifier = Modifier.weight(1f),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = { onQuickPlay(GameMode.BOSS_RUSH) }
                ) {
                    Text("3-BOSS ARENA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(4.dp))
                    Text("Boss Rush", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Defeated: ${profile.bossDefeats}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Complete Platform Hub
        item {
            SectionHeader(
                title = "FLIGHT56 Platform",
                subtitle = "15 integrated studios, 2D + 3D modes & SG DataVault"
            )
        }

        val modules = listOf(
            Triple(NavDestination.Play, "${GameMode.entries.size} Game Modes & 2P", Icons.Default.SportsEsports),
            Triple(NavDestination.FlightAcademy, "${profile.completedAcademyMissionIds.size}/${AcademyCatalog.missions.size} Drills & Rank", Icons.Default.School),
            Triple(NavDestination.Shop, "${RedeemCodeRegistry.formatCoins(profile.totalCoins)} Coins & Gear", Icons.Default.Storefront),
            Triple(NavDestination.Birds, "${profile.unlockedBirdIds.size}/${BirdCatalog.allBirds.size} Birds & Companions", Icons.Default.FlutterDash),
            Triple(NavDestination.Worlds, "${profile.unlockedWorldIds.size}/${HoloWorld.entries.size} HoloSpace", Icons.Default.Public),
            Triple(NavDestination.Customization, "Visual & HUD Designer", Icons.Default.Palette),
            Triple(NavDestination.AudioStudio, "${AudioSlot.entries.size}-Slot Audio 2.0", Icons.Default.GraphicEq),
            Triple(NavDestination.LevelCreator, "2D/3D World & Level Builder", Icons.Default.Construction),
            Triple(NavDestination.FlightLab, "Physics & Bird Lab", Icons.Default.Science),
            Triple(NavDestination.ReplayStudio, "Replay & Highlights", Icons.Default.Movie),
            Triple(NavDestination.Achievements, "$unlockedAchCount/${AchievementCatalog.allAchievements.size} Trophies", Icons.Default.EmojiEvents),
            Triple(NavDestination.Statistics, "Analytics & DataVault", Icons.Default.Storage),
            Triple(NavDestination.Settings, "2D/3D Engine & Camera", Icons.Default.Tune),
            Triple(NavDestination.About, "Sohom Giri • Music56", Icons.Default.Info)
        )

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modules.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (dest, desc, icon) ->
                            HubTile(
                                title = dest.label,
                                subtitle = desc,
                                icon = icon,
                                onClick = { onNavigate(dest) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hub_tile_${dest.route}")
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
