package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBadge
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun FlightAcademyScreen(
    profile: PlayerProfile,
    skillSummary: SkillRatingSummary,
    onStartDrill: (GameMode, EngineDimension) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("flight_academy_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Flight Academy",
                subtitle = "Master 2D/3D flight precision, drills & tiered pilot certifications"
            )
        }

        // Skill Rating & Mastery Progress
        item {
            GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PILOT SKILL EVALUATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Rating ${skillSummary.ratingScore} / 1000",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Avg Score ${"%.1f".format(skillSummary.averageScore)} • Worlds ${skillSummary.worldCompletionPercent}% • Academy ${skillSummary.academyCompletionPercent}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SolarAmber.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("GRADE", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                            Text(
                                skillSummary.rankGrade,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = SolarAmber
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("TRAINING LESSONS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }

        items(AcademyCatalog.lessons, key = { it.id }) { lesson ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    lesson.levelTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(lesson.tip, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(lesson.drillDescription, style = MaterialTheme.typography.labelSmall, color = EmeraldBoost)
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onStartDrill(lesson.mode, lesson.preferredDimension) },
                        modifier = Modifier.height(44.dp).testTag("academy_lesson_${lesson.id}")
                    ) {
                        Text("Drill")
                    }
                }
            }
        }

        item {
            Text(
                "ACADEMY CERTIFICATIONS (${profile.completedAcademyMissionIds.size}/${AcademyCatalog.missions.size})",
                style = MaterialTheme.typography.labelSmall,
                color = SolarAmber
            )
        }

        items(AcademyCatalog.missions, key = { it.id }) { mission ->
            val completed = mission.id in profile.completedAcademyMissionIds
            GlassCard(accentColor = if (completed) EmeraldBoost else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(mission.title, style = MaterialTheme.typography.titleMedium)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (completed) EmeraldBoost.copy(alpha = 0.2f) else SolarAmber.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    if (completed) "CERTIFIED" else mission.tier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (completed) EmeraldBoost else SolarAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(mission.objectiveText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Reward: +${mission.rewardCoins} Coins • +${mission.rewardXp} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarAmber
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = {
                            onStartDrill(
                                mission.mode,
                                if (mission.prefers3D) EngineDimension.MODE_3D else EngineDimension.MODE_2D
                            )
                        },
                        modifier = Modifier.height(44.dp).testTag("academy_mission_${mission.id}")
                    ) {
                        Text(if (completed) "Replay" else "Fly")
                    }
                }
            }
        }
    }
}

@Composable
fun ShopAndEconomyScreen(
    profile: PlayerProfile,
    preset: CustomizationPreset,
    transactions: List<CoinTransaction>,
    onPurchaseOrEquip: (ShopItem) -> Unit,
    onOpenVault: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<ShopCategory?>(null) }
    var pendingConfirmItem by remember { mutableStateOf<ShopItem?>(null) }

    val itemsToShow = remember(selectedCategory) {
        if (selectedCategory == null) ShopCatalog.allItems
        else ShopCatalog.allItems.filter { it.category == selectedCategory }
    }

    val fmt = remember { SimpleDateFormat("MMM dd HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("shop_economy_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
    ) {
        item {
            SectionHeader(
                title = "Armory & Coin Economy",
                subtitle = "Unlock 3D wings, plasma trails, companions & early-access worlds",
                action = {
                    OutlinedButton(onClick = onOpenVault, modifier = Modifier.height(44.dp)) {
                        Text("Vault")
                    }
                }
            )
        }

        // Balance & Treasure Stats Banner
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBadge(
                    label = "COIN BALANCE",
                    value = RedeemCodeRegistry.formatCoins(profile.totalCoins),
                    icon = Icons.Default.MonetizationOn,
                    tint = SolarAmber,
                    modifier = Modifier.weight(1f)
                )
                StatBadge(
                    label = "TREASURES FOUND",
                    value = "${profile.totalTreasuresFound}",
                    icon = Icons.Default.Diamond,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Category Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${ShopCatalog.allItems.size})") }
                    )
                }
                items(ShopCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        // Purchasable Items
        items(itemsToShow, key = { it.id }) { item ->
            val owned = item.id in profile.unlockedShopItemIds ||
                (item.unlockWorld != null && item.unlockWorld.id in profile.unlockedWorldIds)
            val isEquipped = (item.wingStyle != null && preset.wingStyle == item.wingStyle) ||
                (item.trailStyle != null && preset.trailStyle == item.trailStyle) ||
                (item.accessoryStyle != null && preset.accessory == item.accessoryStyle) ||
                (item.companionType != null && preset.companion == item.companionType) ||
                (item.unlockWorld != null && preset.world == item.unlockWorld)
            val affordable = profile.totalCoins >= item.costCoins

            GlassCard(accentColor = if (isEquipped) EmeraldBoost else if (owned) MaterialTheme.colorScheme.primary else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                isEquipped -> "EQUIPPED"
                                owned -> "OWNED"
                                else -> "${item.costCoins} COINS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isEquipped -> EmeraldBoost
                                owned -> MaterialTheme.colorScheme.primary
                                affordable -> SolarAmber
                                else -> MaterialTheme.colorScheme.secondary
                            }
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    when {
                        isEquipped -> {
                            FilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.height(44.dp)) {
                                Text("Active")
                            }
                        }
                        owned -> {
                            OutlinedButton(
                                onClick = { onPurchaseOrEquip(item) },
                                modifier = Modifier.height(44.dp).testTag("equip_${item.id}")
                            ) {
                                Text("Equip")
                            }
                        }
                        else -> {
                            Button(
                                onClick = { pendingConfirmItem = item },
                                enabled = affordable,
                                modifier = Modifier.height(44.dp).testTag("buy_${item.id}")
                            ) {
                                Text("Buy")
                            }
                        }
                    }
                }
            }
        }

        // Coin Transaction Ledger
        item {
            GlassCard {
                Text("COIN TRANSACTION LEDGER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                if (transactions.isEmpty()) {
                    Text(
                        "Fly modes, find Treasures, or clear Missions to record persistent coin transactions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    transactions.take(15).forEach { tx ->
                        val sign = if (tx.deltaCoins >= 0) "+" else ""
                        val deltaColor = if (tx.deltaCoins >= 0) EmeraldBoost else Color(0xFFFF5E73)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.reason, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${tx.category} • ${fmt.format(Date(tx.timestampMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "$sign${RedeemCodeRegistry.formatCoins(tx.deltaCoins)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = deltaColor
                                )
                                Text(
                                    "Bal ${RedeemCodeRegistry.formatCoins(tx.balanceAfter)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    }
                }
            }
        }
    }

    pendingConfirmItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingConfirmItem = null },
            title = { Text("Confirm Purchase") },
            text = {
                Text("Unlock and equip ${item.title} for ${item.costCoins} coins? Your balance will update to ${profile.totalCoins - item.costCoins} coins.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPurchaseOrEquip(item)
                        pendingConfirmItem = null
                    },
                    modifier = Modifier.testTag("confirm_shop_purchase")
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingConfirmItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
