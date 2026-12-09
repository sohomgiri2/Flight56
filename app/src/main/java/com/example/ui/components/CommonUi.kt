package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.AudioVisualCue
import com.example.domain.model.*
import com.example.engine.HybridCanvasRenderer.drawBirdAvatar
import com.example.ui.SecretRewardCelebration
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = accentColor?.copy(alpha = 0.45f) ?: MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun Flight56Logo(modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 34.dp else 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "56",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0B0E14)
            )
        }
        Column {
            Text(
                text = "FLIGHT56",
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!compact) {
                Text(
                    text = "MUSIC56 DEVELOPMENT STUDIO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun BirdPreviewCanvas(
    bird: BirdCharacter,
    primaryColor: Color = Color(bird.primaryColorHex),
    accentColor: Color = Color(bird.accentColorHex),
    wingStyle: WingStyle = bird.wingStyle,
    eyeStyle: EyeStyle = bird.eyeStyle,
    accessory: AccessoryStyle = bird.accessory,
    size: Dp = 64.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        drawBirdAvatar(
            cx = this.size.width * 0.48f,
            cy = this.size.height * 0.52f,
            radius = this.size.minDimension * 0.28f,
            angleDeg = -8f,
            wingFlapPhase = 0.45f,
            primaryColor = primaryColor,
            accentColor = accentColor,
            wingStyle = wingStyle,
            eyeStyle = eyeStyle,
            accessory = accessory,
            customBitmap = null,
            isGhost = false
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, action: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.width(8.dp))
            action()
        }
    }
}

@Composable
fun StatBadge(label: String, value: String, icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AchievementBannerOverlay(
    achievement: Achievement?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = achievement != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        achievement?.let { ach ->
            Surface(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .clickable { onDismiss() }
                    .testTag("achievement_banner"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF141B29),
                border = BorderStroke(1.5.dp, SolarAmber),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SolarAmber.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Achievement unlocked", tint = SolarAmber)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACHIEVEMENT UNLOCKED", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                        Text(ach.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("+${ach.rewardXp} XP • +${ach.rewardCoins} Coins", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun AudioVisualCueBadge(cue: AudioVisualCue?, enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || cue == null) return
    var visible by remember(cue.timestampMs) { mutableStateOf(true) }
    LaunchedEffect(cue.timestampMs) {
        kotlinx.coroutines.delay(1100L)
        visible = false
    }
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = "Audio cue", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Text(cue.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun ConfirmDestructiveDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.testTag("confirm_destructive_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SecretRewardCelebrationOverlay(
    celebration: SecretRewardCelebration?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = celebration != null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(220)),
        modifier = modifier
    ) {
        celebration?.let { data ->
            val popScale = remember(data) { Animatable(0.7f) }
            val burstProgress = remember(data) { Animatable(0f) }

            LaunchedEffect(data) {
                popScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            LaunchedEffect(data) {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
                )
            }

            val pulseTransition = rememberInfiniteTransition(label = "reward_pulse")
            val glowAlpha by pulseTransition.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "reward_glow"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB050811))
                    .clickable { onDismiss() }
                    .padding(24.dp)
                    .testTag("secret_reward_overlay"),
                contentAlignment = Alignment.Center
            ) {
                // Radial futuristic particle burst
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension * 0.45f
                    val t = burstProgress.value
                    val fade = (1f - t * 0.65f).coerceIn(0f, 1f)
                    val colors = listOf(Color(0xFF00E5FF), SolarAmber, Color(0xFFFF3D7F), EmeraldBoost)
                    for (i in 0 until 28) {
                        val angle = (i * (360f / 28f)) * (Math.PI / 180.0)
                        val dist = maxR * (0.28f + 0.72f * t) * (if (i % 2 == 0) 1f else 0.72f)
                        val px = cx + (cos(angle) * dist).toFloat()
                        val py = cy + (sin(angle) * dist).toFloat()
                        drawCircle(
                            color = colors[i % colors.size].copy(alpha = fade),
                            radius = (11f - 5f * t).coerceAtLeast(3f),
                            center = Offset(px, py)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                        }
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF101726),
                    border = BorderStroke(2.dp, SolarAmber.copy(alpha = glowAlpha)),
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(SolarAmber.copy(alpha = 0.38f), Color(0xFF00E5FF).copy(alpha = 0.14f))
                                    )
                                )
                                .border(1.5.dp, SolarAmber, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = "Secret reward unlocked",
                                tint = SolarAmber,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        Text(
                            text = "FLIGHT56 VAULT BONUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF00E5FF)
                        )

                        Text(
                            text = data.headline,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SolarAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = "Coins", tint = SolarAmber, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "${data.profileName} Balance: ${RedeemCodeRegistry.formatCoins(data.newBalance)} Coins",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SolarAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("secret_reward_dismiss_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SolarAmber,
                                contentColor = Color(0xFF0B0E14)
                            )
                        ) {
                            Text("Collect Reward", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
