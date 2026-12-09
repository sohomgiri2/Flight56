package com.example.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.example.domain.model.*
import kotlin.math.*

object HybridCanvasRenderer {

    fun DrawScope.renderFlightScene(
        snapshot: FlightSnapshot,
        preset: CustomizationPreset,
        settings: GameSettings,
        customBirdBitmap: ImageBitmap? = null,
        customBgBitmap: ImageBitmap? = null,
        photoFilter: PhotoFilter = PhotoFilter.NONE,
        poseOverride: BirdPose? = null
    ) {
        val scale = size.height / snapshot.worldHeight
        val shakeX = if (snapshot.screenShake > 0f && settings.screenShakeEnabled) {
            sin(snapshot.skyTimeSec * 65f) * snapshot.screenShake
        } else 0f
        val shakeY = if (snapshot.screenShake > 0f && settings.screenShakeEnabled) {
            cos(snapshot.skyTimeSec * 58f) * snapshot.screenShake
        } else 0f

        translate(left = shakeX, top = shakeY) {
            drawWorldSky(snapshot, preset, settings, customBgBitmap)
            drawHoloSpaceParallax(snapshot, preset, settings, scale)
            drawWeatherEffects(snapshot, snapshot.activeWeather, settings)

            if (snapshot.trajectoryPoints.isNotEmpty()) {
                snapshot.trajectoryPoints.forEachIndexed { idx, (tx, ty) ->
                    drawCircle(
                        color = Color(0xFF00E5FF).copy(alpha = 0.7f - idx * 0.06f),
                        radius = (5f - idx * 0.3f) * scale,
                        center = Offset(tx * scale, ty * scale)
                    )
                }
            }

            snapshot.effectZones.forEach { ez ->
                val x = ez.x * scale
                val col = when (ez.type) {
                    "boost" -> Color(0xFF00E5FF)
                    "gravity_flip" -> Color(0xFFF472B6)
                    else -> Color(0xFFA855F7)
                }
                drawRect(
                    color = col.copy(alpha = 0.14f),
                    topLeft = Offset(x - 24f * scale, 0f),
                    size = Size(48f * scale, size.height)
                )
            }

            snapshot.checkpoints.forEach { cp ->
                val x = cp.x * scale
                drawLine(
                    color = if (cp.reached) Color(0xFF00E676) else Color(0xFF38BDF8).copy(alpha = 0.6f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 3f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )
            }

            snapshot.obstacles.forEach { obs ->
                drawStyledObstacle(obs, preset, settings, scale)
            }

            // Dimension Shift Portals
            snapshot.portals.forEach { portal ->
                drawDimensionPortal(portal, scale)
            }

            // Coins & Rare Shards
            snapshot.activeCoins.forEach { coin ->
                val cx = coin.x * scale
                val cy = coin.y * scale
                val pulse = 1f + sin(coin.pulsePhase) * 0.12f
                val r = coin.radius * scale * pulse
                if (coin.isTreasure) {
                    if (settings.graphicsQuality.glowEnabled) {
                        drawCircle(Color(0xFFFFD166).copy(alpha = 0.38f), r * 2.1f, Offset(cx, cy))
                    }
                    drawRoundRect(
                        color = Color(0xFFB45309),
                        topLeft = Offset(cx - r * 0.95f, cy - r * 0.72f),
                        size = Size(r * 1.9f, r * 1.44f),
                        cornerRadius = CornerRadius(4f * scale)
                    )
                    drawRoundRect(
                        color = Color(0xFFFFD166),
                        topLeft = Offset(cx - r * 0.95f, cy - r * 0.72f),
                        size = Size(r * 1.9f, r * 0.52f),
                        cornerRadius = CornerRadius(4f * scale)
                    )
                    drawCircle(Color(0xFF00E5FF), r * 0.28f, Offset(cx, cy))
                } else if (coin.isRare) {
                    if (settings.graphicsQuality.glowEnabled) {
                        drawCircle(Color(0xFF00E5FF).copy(alpha = 0.3f), r * 1.9f, Offset(cx, cy))
                    }
                    rotate(snapshot.skyTimeSec * 90f, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = Color(0xFF00E5FF),
                            topLeft = Offset(cx - r * 0.75f, cy - r * 0.75f),
                            size = Size(r * 1.5f, r * 1.5f)
                        )
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(cx - r * 0.42f, cy - r * 0.42f),
                            size = Size(r * 0.84f, r * 0.84f),
                            style = Stroke(width = 2.5f * scale)
                        )
                    }
                } else {
                    if (settings.graphicsQuality.glowEnabled) {
                        drawCircle(
                            color = Color(0xFFFFB300).copy(alpha = 0.25f * settings.glowIntensity),
                            radius = r * 1.6f,
                            center = Offset(cx, cy)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF3B0), Color(0xFFFFB300), Color(0xFFB45309)),
                            center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                            radius = r * 1.2f
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xFFFEF08A),
                        radius = r * 0.55f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2f * scale)
                    )
                }
            }

            if (snapshot.boss.active) {
                drawBossSentinel(snapshot.boss, scale, snapshot.skyTimeSec)
            }

            snapshot.ghostBirdY?.let { gy ->
                drawBirdAvatar(
                    cx = snapshot.birdX * scale,
                    cy = gy * scale,
                    radius = snapshot.birdRadius * scale,
                    angleDeg = snapshot.ghostBirdAngle,
                    wingFlapPhase = 0.3f,
                    primaryColor = Color(0xFF94A3B8).copy(alpha = 0.45f),
                    accentColor = Color(0xFF00E5FF).copy(alpha = 0.45f),
                    wingStyle = preset.wingStyle,
                    eyeStyle = preset.eyeStyle,
                    accessory = AccessoryStyle.NONE,
                    customBitmap = null,
                    isGhost = true
                )
            }

            if (snapshot.trail.isNotEmpty()) {
                drawBirdTrail(snapshot.trail, preset, scale)
            }

            snapshot.particles.forEach { p ->
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(p.colorHex).copy(alpha = alpha),
                    radius = p.size * scale,
                    center = Offset(p.x * scale, p.y * scale)
                )
            }

            // Flying Companion
            if (preset.companion != CompanionType.NONE) {
                drawCompanion(
                    type = preset.companion,
                    cx = snapshot.companionState.x * scale,
                    cy = snapshot.companionState.y * scale,
                    scale = scale,
                    timeSec = snapshot.skyTimeSec,
                    primaryColor = Color(preset.companionColorHex),
                    accentColor = Color(preset.companion.accentHex)
                )
            }

            // Player Bird + Evolution Stage Aura + Active Shield
            val bx = snapshot.birdX * scale
            val by = snapshot.birdY * scale
            val br = snapshot.birdRadius * scale

            if (snapshot.evolutionStage >= 2) {
                val evoCol = when (snapshot.evolutionStage) {
                    4 -> Color(0xFFFFB300)
                    3 -> Color(0xFFA855F7)
                    else -> Color(0xFF00E5FF)
                }
                drawCircle(
                    color = evoCol.copy(alpha = 0.14f + snapshot.evolutionStage * 0.04f),
                    radius = br * (1.28f + snapshot.evolutionStage * 0.1f),
                    center = Offset(bx, by)
                )
            }

            if (snapshot.shields > 0 || snapshot.dashActive || snapshot.magnetActive) {
                val auraCol = when {
                    snapshot.dashActive -> Color(0xFF00E5FF)
                    snapshot.magnetActive -> Color(0xFFFFB300)
                    else -> Color(0xFF00E676)
                }
                drawCircle(
                    color = auraCol.copy(alpha = 0.24f),
                    radius = br * 1.65f,
                    center = Offset(bx, by)
                )
                drawCircle(
                    color = auraCol.copy(alpha = 0.85f),
                    radius = br * 1.45f,
                    center = Offset(bx, by),
                    style = Stroke(width = 2.5f * scale)
                )
            }

            drawBirdAvatar(
                cx = bx,
                cy = by,
                radius = br,
                angleDeg = poseOverride?.angleDeg ?: snapshot.birdAngleDeg,
                wingFlapPhase = (poseOverride?.flapPhase ?: snapshot.wingFlapPhase) * preset.wingAnimAmplitude.coerceIn(0.4f, 1.6f),
                primaryColor = Color(preset.birdPrimaryHex),
                accentColor = Color(preset.birdAccentHex),
                wingStyle = preset.wingStyle,
                eyeStyle = preset.eyeStyle,
                accessory = preset.accessory,
                customBitmap = customBirdBitmap,
                isGhost = false,
                evolutionStage = snapshot.evolutionStage
            )

            if (preset.visualStyle == VisualStyle.RETRO_ARCADE && settings.graphicsQuality != GraphicsQuality.LOW) {
                var y = 0f
                val step = 6f * scale
                while (y < size.height) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.16f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f
                    )
                    y += step
                }
            }

            // Photo Mode Color Filter Grading
            when (photoFilter) {
                PhotoFilter.CYBER_NOIR -> drawRect(Color(0x38001E38))
                PhotoFilter.SYNTHWAVE -> drawRect(Color(0x38FF007F))
                PhotoFilter.GOLDEN_HOUR -> drawRect(Color(0x30FFB300))
                PhotoFilter.BLUEPRINT -> drawRect(Color(0x450055CC))
                PhotoFilter.NONE -> {}
            }
        }
    }

    private fun DrawScope.drawDimensionPortal(portal: ActiveDimensionPortal, scale: Float) {
        val px = portal.x * scale
        val py = portal.y * scale
        val r = portal.radius * scale
        val portalCol = Color(portal.targetWorld.portalHex)
        val accentCol = Color(portal.targetWorld.accentHex)

        drawCircle(color = portalCol.copy(alpha = 0.22f), radius = r * 1.35f, center = Offset(px, py))
        rotate(degrees = portal.spinPhase * 55f, pivot = Offset(px, py)) {
            drawOval(
                color = portalCol,
                topLeft = Offset(px - r * 0.72f, py - r),
                size = Size(r * 1.44f, r * 2f),
                style = Stroke(width = 4.5f * scale)
            )
            drawOval(
                color = accentCol,
                topLeft = Offset(px - r * 0.45f, py - r * 0.68f),
                size = Size(r * 0.9f, r * 1.36f),
                style = Stroke(width = 3f * scale)
            )
        }
    }

    private fun DrawScope.drawCompanion(
        type: CompanionType,
        cx: Float,
        cy: Float,
        scale: Float,
        timeSec: Float,
        primaryColor: Color,
        accentColor: Color
    ) {
        val r = 11f * scale
        drawCircle(primaryColor.copy(alpha = 0.22f), r * 1.8f, Offset(cx, cy))
        when (type) {
            CompanionType.MINI_ROBOT -> {
                drawRoundRect(primaryColor, Offset(cx - r, cy - r * 0.8f), Size(r * 2f, r * 1.6f), CornerRadius(4f * scale))
                drawLine(Color.White, Offset(cx, cy - r * 0.8f), Offset(cx, cy - r * 1.4f), strokeWidth = 2f * scale)
                drawCircle(accentColor, r * 0.35f, Offset(cx + r * 0.3f, cy - r * 0.1f))
            }
            CompanionType.MINI_BIRD -> {
                drawBirdAvatar(
                    cx = cx, cy = cy, radius = r, angleDeg = -4f, wingFlapPhase = sin(timeSec * 8f) * 0.5f + 0.5f,
                    primaryColor = primaryColor, accentColor = accentColor,
                    wingStyle = WingStyle.FEATHER_ARC, eyeStyle = EyeStyle.CLASSIC,
                    accessory = AccessoryStyle.NONE, customBitmap = null
                )
            }
            CompanionType.HOLO_COMPANION -> {
                rotate(timeSec * 85f, Offset(cx, cy)) {
                    drawRect(primaryColor, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(width = 2.5f * scale))
                }
                drawCircle(accentColor, r * 0.45f, Offset(cx, cy))
            }
            CompanionType.SPACE_DRONE -> {
                drawOval(primaryColor, Offset(cx - r * 1.2f, cy - r * 0.65f), Size(r * 2.4f, r * 1.3f))
                drawLine(accentColor, Offset(cx - r * 1.4f, cy - r * 0.8f), Offset(cx + r * 1.4f, cy - r * 0.8f), strokeWidth = 2.5f * scale)
            }
            else -> {
                // FAIRY / FANTASY_SPIRIT
                drawCircle(primaryColor, r * 0.85f, Offset(cx, cy))
                drawCircle(Color.White, r * 0.4f, Offset(cx, cy))
                val flap = sin(timeSec * 12f) * r * 0.6f
                drawOval(accentColor.copy(alpha = 0.7f), Offset(cx - r * 1.3f, cy - r * 0.9f + flap * 0.3f), Size(r * 0.9f, r * 0.7f))
            }
        }
    }

    private fun DrawScope.drawWorldSky(
        snapshot: FlightSnapshot,
        preset: CustomizationPreset,
        settings: GameSettings,
        customBgBitmap: ImageBitmap?
    ) {
        if (customBgBitmap != null) {
            drawImage(
                image = customBgBitmap,
                dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                alpha = 0.65f * preset.lightingIntensity.coerceIn(0.3f, 1f)
            )
            return
        }

        val world = snapshot.activeWorld
        val style = preset.visualStyle
        var topCol = Color(world.skyTopHex).lerpTowards(Color(style.bgTopHex), 0.3f)
        var botCol = Color(world.skyBottomHex).lerpTowards(Color(style.bgBottomHex), 0.3f)

        when (snapshot.activeWeather) {
            WeatherType.SUNSET -> {
                topCol = Color(0xFF1F1135)
                botCol = Color(0xFFFF6B4A)
            }
            WeatherType.DAY_NIGHT_CYCLE -> {
                val cycle = (sin(snapshot.skyTimeSec * 0.18f) + 1f) * 0.5f
                topCol = Color(0xFF060B16).lerpTowards(Color(0xFF0EA5E9), cycle * 0.65f)
                botCol = Color(0xFF18243A).lerpTowards(Color(0xFF7DD3FC), cycle * 0.65f)
            }
            WeatherType.STORM -> {
                val flash = if (sin(snapshot.skyTimeSec * 7.3f) > 0.96f && !settings.reducedMotion) 0.35f else 0f
                topCol = Color(0xFF070A12).lerpTowards(Color.White, flash)
                botCol = Color(0xFF1B2436).lerpTowards(Color.White, flash * 0.6f)
            }
            else -> {}
        }

        drawRect(brush = Brush.verticalGradient(listOf(topCol, botCol)))
    }

    private fun DrawScope.drawHoloSpaceParallax(
        snapshot: FlightSnapshot,
        preset: CustomizationPreset,
        settings: GameSettings,
        scale: Float
    ) {
        val world = snapshot.activeWorld
        val portalCol = Color(world.portalHex)
        val accentCol = Color(world.accentHex)
        val scroll = snapshot.scrollDistance

        val starCount = if (settings.graphicsQuality == GraphicsQuality.LOW) 14 else 32
        for (i in 0 until starCount) {
            val sx = ((i * 193f - scroll * 0.18f) % (size.width + 80f) + (size.width + 80f)) % (size.width + 80f) - 40f
            val sy = ((i * 137f) % size.height)
            val r = (1.5f + (i % 3) * 1.2f) * scale
            drawCircle(
                color = (if (i % 2 == 0) portalCol else Color.White).copy(alpha = 0.25f + (i % 4) * 0.12f),
                radius = r,
                center = Offset(sx, sy)
            )
        }

        val portalX = size.width * 0.72f
        val portalY = size.height * 0.38f
        val pulse = 1f + sin(snapshot.skyTimeSec * 2.1f) * 0.06f
        for (ring in 1..3) {
            val radius = (55f + ring * 38f) * scale * pulse
            drawCircle(
                color = (if (ring % 2 == 0) accentCol else portalCol).copy(alpha = 0.16f / ring + 0.06f),
                radius = radius,
                center = Offset(portalX, portalY),
                style = Stroke(width = (2.2f * scale))
            )
        }

        val layerSpeed = scroll * 0.35f * scale
        val blockW = 86f * scale
        val count = (size.width / blockW).toInt() + 3
        for (i in 0 until count) {
            val worldIdx = floor(layerSpeed / blockW).toInt() + i
            val x = (i * blockW) - (layerSpeed % blockW)
            val h = (110f + ((abs(worldIdx * 73) % 160))) * scale
            when (world) {
                HoloWorld.CYBER_CITY, HoloWorld.FANTASY_KINGDOM, HoloWorld.DIGITAL_MATRIX -> {
                    drawRect(
                        color = portalCol.copy(alpha = 0.10f),
                        topLeft = Offset(x, size.height - h),
                        size = Size(blockW * 0.82f, h)
                    )
                    drawLine(
                        color = accentCol.copy(alpha = 0.28f),
                        start = Offset(x, size.height - h),
                        end = Offset(x + blockW * 0.82f, size.height - h),
                        strokeWidth = 2f * scale
                    )
                }
                HoloWorld.FLOATING_ISLANDS, HoloWorld.CRYSTAL_WORLD, HoloWorld.SNOW_KINGDOM -> {
                    val iy = size.height * (0.65f + ((worldIdx % 3) * 0.08f))
                    drawRoundRect(
                        color = portalCol.copy(alpha = 0.14f),
                        topLeft = Offset(x, iy),
                        size = Size(blockW * 0.75f, 32f * scale),
                        cornerRadius = CornerRadius(12f * scale)
                    )
                }
                HoloWorld.VOLCANO_WORLD, HoloWorld.DARK_DIMENSION -> {
                    drawRect(
                        color = portalCol.copy(alpha = 0.14f),
                        topLeft = Offset(x, size.height - h * 0.75f),
                        size = Size(blockW * 0.68f, h * 0.75f)
                    )
                }
                else -> {
                    drawRect(
                        color = portalCol.copy(alpha = 0.08f),
                        topLeft = Offset(x, size.height - h * 0.65f),
                        size = Size(blockW * 0.6f, h * 0.65f)
                    )
                }
            }
        }
    }

    private fun DrawScope.drawWeatherEffects(
        snapshot: FlightSnapshot,
        weather: WeatherType,
        settings: GameSettings
    ) {
        if (settings.reducedMotion) return
        val t = snapshot.skyTimeSec
        when (weather) {
            WeatherType.RAIN, WeatherType.STORM -> {
                val drops = if (settings.graphicsQuality == GraphicsQuality.LOW) 16 else 36
                for (i in 0 until drops) {
                    val x = ((i * 97f + t * 220f) % size.width)
                    val y = ((i * 151f + t * 920f) % size.height)
                    drawLine(
                        color = Color(0xFF7DD3FC).copy(alpha = 0.35f),
                        start = Offset(x, y),
                        end = Offset(x - 10f, y + 26f),
                        strokeWidth = 2f
                    )
                }
            }
            WeatherType.SNOW -> {
                val flakes = if (settings.graphicsQuality == GraphicsQuality.LOW) 16 else 34
                for (i in 0 until flakes) {
                    val x = ((i * 89f + sin(t + i) * 35f) % size.width + size.width) % size.width
                    val y = ((i * 131f + t * 140f) % size.height)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = 3.2f,
                        center = Offset(x, y)
                    )
                }
            }
            WeatherType.FOG -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFFCBD5E1).copy(alpha = 0.22f),
                            Color(0xFFE2E8F0).copy(alpha = 0.32f)
                        )
                    )
                )
            }
            else -> {}
        }
    }

    private fun DrawScope.drawStyledObstacle(
        obs: ActiveObstacle,
        preset: CustomizationPreset,
        settings: GameSettings,
        scale: Float
    ) {
        val alpha = obs.sonarAlpha.coerceIn(0.08f, 1f)
        val w = obs.width * preset.obstacleScale * scale
        val xLeft = obs.x * scale - w * 0.5f
        val gapTop = (obs.currentGapCenterY - obs.gapHeight * 0.5f) * scale
        val gapBot = (obs.currentGapCenterY + obs.gapHeight * 0.5f) * scale
        val baseCol = Color(obs.colorHex).copy(alpha = alpha)
        val glowAlpha = (0.35f * preset.obstacleGlow * settings.glowIntensity * alpha).coerceIn(0f, 0.7f)

        fun drawPillar(top: Float, h: Float, isTop: Boolean) {
            if (h <= 0f) return
            when (preset.obstacleDesign) {
                ObstacleDesign.LASER_GATE -> {
                    drawRect(baseCol.copy(alpha = alpha * 0.28f), Offset(xLeft + w * 0.2f, top), Size(w * 0.6f, h))
                    drawRect(Color.White.copy(alpha = alpha * 0.85f), Offset(xLeft + w * 0.42f, top), Size(w * 0.16f, h))
                }
                ObstacleDesign.PIXEL_PIPE -> {
                    drawRect(baseCol.copy(alpha = alpha * 0.85f), Offset(xLeft, top), Size(w, h))
                    drawRect(Color.Black.copy(alpha = alpha * 0.6f), Offset(xLeft, top), Size(w, h), style = Stroke(width = 3f * scale))
                }
                ObstacleDesign.MONOLITH -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090D16))),
                        topLeft = Offset(xLeft, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(8f * scale)
                    )
                    drawRoundRect(
                        color = baseCol,
                        topLeft = Offset(xLeft, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(8f * scale),
                        style = Stroke(width = 2.5f * scale)
                    )
                }
                else -> {
                    if (settings.graphicsQuality.glowEnabled && glowAlpha > 0.05f) {
                        drawRoundRect(
                            color = baseCol.copy(alpha = glowAlpha),
                            topLeft = Offset(xLeft - 5f * scale, top),
                            size = Size(w + 10f * scale, h),
                            cornerRadius = CornerRadius(12f * scale)
                        )
                    }
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                baseCol.copy(alpha = alpha * 0.7f),
                                Color(0xFF0F172A).copy(alpha = alpha * 0.92f),
                                baseCol.copy(alpha = alpha * 0.85f)
                            )
                        ),
                        topLeft = Offset(xLeft, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(10f * scale)
                    )
                    val capY = if (isTop) top + h - 18f * scale else top
                    drawRoundRect(
                        color = baseCol,
                        topLeft = Offset(xLeft - 5f * scale, capY),
                        size = Size(w + 10f * scale, 18f * scale),
                        cornerRadius = CornerRadius(6f * scale)
                    )
                }
            }
        }

        drawPillar(0f, gapTop, isTop = true)
        drawPillar(gapBot, size.height - gapBot, isTop = false)
    }

    private fun DrawScope.drawBossSentinel(boss: BossState, scale: Float, timeSec: Float) {
        val bx = size.width - 78f * scale
        val by = boss.y * scale
        val r = 46f * scale
        val baseBossCol = when (boss.bossIndex) {
            2 -> Color(0xFFFF5722)
            3 -> Color(0xFF00E5FF)
            else -> Color(0xFFA855F7)
        }
        val bodyCol = if (boss.hitFlash > 0f) Color.White else when (boss.phase) {
            3 -> Color(0xFFFF3D57)
            2 -> Color(0xFFFFB300)
            else -> baseBossCol
        }
        drawCircle(color = bodyCol.copy(alpha = 0.25f), radius = r * 1.45f, center = Offset(bx, by))
        rotate(degrees = timeSec * (70f + boss.phase * 25f), pivot = Offset(bx, by)) {
            drawRect(
                color = bodyCol,
                topLeft = Offset(bx - r * 0.75f, by - r * 0.75f),
                size = Size(r * 1.5f, r * 1.5f),
                style = Stroke(width = 4f * scale)
            )
        }
        drawCircle(color = Color(0xFF0B0E14), radius = r * 0.65f, center = Offset(bx, by))
        drawCircle(color = bodyCol, radius = r * 0.35f, center = Offset(bx, by))
    }

    private fun DrawScope.drawBirdTrail(trail: List<TrailPoint>, preset: CustomizationPreset, scale: Float) {
        trail.forEachIndexed { idx, pt ->
            val t = idx.toFloat() / trail.size.coerceAtLeast(1)
            val col = when (preset.trailStyle) {
                TrailStyle.PLASMA_FIRE -> if (idx % 2 == 0) Color(0xFFFF3D57) else Color(0xFFFFB300)
                TrailStyle.RAINBOW_PRISM -> Color.hsv((idx * 22f) % 360f, 0.85f, 1f)
                TrailStyle.STARDUST -> Color.White
                else -> Color(preset.birdPrimaryHex)
            }
            drawCircle(
                color = col.copy(alpha = t * 0.55f),
                radius = (3f + t * 8f) * scale,
                center = Offset(pt.x * scale, pt.y * scale)
            )
        }
    }

    fun DrawScope.drawBirdAvatar(
        cx: Float,
        cy: Float,
        radius: Float,
        angleDeg: Float,
        wingFlapPhase: Float,
        primaryColor: Color,
        accentColor: Color,
        wingStyle: WingStyle,
        eyeStyle: EyeStyle,
        accessory: AccessoryStyle,
        customBitmap: ImageBitmap?,
        isGhost: Boolean = false,
        evolutionStage: Int = 1
    ) {
        rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
            if (customBitmap != null && !isGhost) {
                val d = (radius * 2.2f).toInt().coerceAtLeast(16)
                drawImage(
                    image = customBitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset((cx - d / 2f).toInt(), (cy - d / 2f).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(d, d)
                )
                return@rotate
            }

            drawOval(
                brush = Brush.linearGradient(
                    listOf(primaryColor, accentColor.copy(alpha = primaryColor.alpha)),
                    start = Offset(cx - radius, cy - radius),
                    end = Offset(cx + radius, cy + radius)
                ),
                topLeft = Offset(cx - radius * 1.08f, cy - radius * 0.88f),
                size = Size(radius * 2.16f, radius * 1.76f)
            )
            drawOval(
                color = Color.White.copy(alpha = if (isGhost) 0.25f else 0.7f),
                topLeft = Offset(cx - radius * 1.08f, cy - radius * 0.88f),
                size = Size(radius * 2.16f, radius * 1.76f),
                style = Stroke(width = radius * 0.1f)
            )

            // Evolution stage 3-4 tail crest plume
            if (evolutionStage >= 3 && !isGhost) {
                val crest = Path().apply {
                    moveTo(cx - radius * 0.9f, cy - radius * 0.2f)
                    lineTo(cx - radius * 1.65f, cy - radius * 0.75f)
                    lineTo(cx - radius * 1.2f, cy + radius * 0.1f)
                    close()
                }
                drawPath(crest, color = Color(0xFFFFB300))
            }

            val wingYOffset = sin(wingFlapPhase * PI.toFloat()) * radius * 0.55f
            val wingPath = Path().apply {
                when (wingStyle) {
                    WingStyle.ORIGAMI, WingStyle.CYBER_FIN -> {
                        moveTo(cx - radius * 0.2f, cy)
                        lineTo(cx - radius * 1.15f, cy - radius * 0.6f - wingYOffset)
                        lineTo(cx - radius * 0.65f, cy + radius * 0.35f)
                        close()
                    }
                    WingStyle.JET_THRUSTER -> {
                        moveTo(cx - radius * 0.9f, cy - radius * 0.3f)
                        lineTo(cx - radius * 1.4f, cy)
                        lineTo(cx - radius * 0.9f, cy + radius * 0.3f)
                        close()
                    }
                    else -> {
                        moveTo(cx - radius * 0.1f, cy - radius * 0.1f)
                        lineTo(cx - radius * 1.05f, cy - radius * 0.4f - wingYOffset)
                        lineTo(cx - radius * 0.85f, cy + radius * 0.35f)
                        close()
                    }
                }
            }
            drawPath(wingPath, color = accentColor)

            val beakPath = Path().apply {
                moveTo(cx + radius * 0.95f, cy - radius * 0.22f)
                lineTo(cx + radius * 1.5f, cy + radius * 0.05f)
                lineTo(cx + radius * 0.95f, cy + radius * 0.28f)
                close()
            }
            drawPath(beakPath, color = Color(0xFFFFB300).copy(alpha = primaryColor.alpha))

            when (eyeStyle) {
                EyeStyle.VISOR -> {
                    drawRoundRect(
                        color = Color(0xFF0B0E14),
                        topLeft = Offset(cx + radius * 0.15f, cy - radius * 0.45f),
                        size = Size(radius * 0.75f, radius * 0.38f),
                        cornerRadius = CornerRadius(radius * 0.15f)
                    )
                    drawLine(
                        color = Color(0xFF00E5FF),
                        start = Offset(cx + radius * 0.25f, cy - radius * 0.26f),
                        end = Offset(cx + radius * 0.82f, cy - radius * 0.26f),
                        strokeWidth = radius * 0.12f
                    )
                }
                EyeStyle.DOT_MATRIX -> {
                    drawCircle(Color.White, radius * 0.22f, Offset(cx + radius * 0.45f, cy - radius * 0.22f))
                    drawCircle(Color(0xFFFF3D57), radius * 0.1f, Offset(cx + radius * 0.52f, cy - radius * 0.22f))
                }
                else -> {
                    drawCircle(Color.White, radius * 0.26f, Offset(cx + radius * 0.45f, cy - radius * 0.22f))
                    drawCircle(Color(0xFF0B0E14), radius * 0.12f, Offset(cx + radius * 0.52f, cy - radius * 0.22f))
                }
            }

            when (accessory) {
                AccessoryStyle.HALO -> {
                    drawOval(
                        color = Color(0xFF00E5FF),
                        topLeft = Offset(cx - radius * 0.55f, cy - radius * 1.45f),
                        size = Size(radius * 1.1f, radius * 0.35f),
                        style = Stroke(width = radius * 0.12f)
                    )
                }
                AccessoryStyle.CROWN -> {
                    val crown = Path().apply {
                        moveTo(cx - radius * 0.45f, cy - radius * 0.85f)
                        lineTo(cx - radius * 0.45f, cy - radius * 1.35f)
                        lineTo(cx - radius * 0.15f, cy - radius * 1.05f)
                        lineTo(cx, cy - radius * 1.42f)
                        lineTo(cx + radius * 0.15f, cy - radius * 1.05f)
                        lineTo(cx + radius * 0.45f, cy - radius * 1.35f)
                        lineTo(cx + radius * 0.45f, cy - radius * 0.85f)
                        close()
                    }
                    drawPath(crown, Color(0xFFFFB300))
                }
                AccessoryStyle.ANTENNA -> {
                    drawLine(Color.White, Offset(cx - radius * 0.1f, cy - radius * 0.85f), Offset(cx - radius * 0.25f, cy - radius * 1.4f), strokeWidth = radius * 0.1f)
                    drawCircle(Color(0xFFFF3D57), radius * 0.15f, Offset(cx - radius * 0.25f, cy - radius * 1.42f))
                }
                AccessoryStyle.SHADES -> {
                    drawRoundRect(Color(0xFF05080F), Offset(cx + radius * 0.1f, cy - radius * 0.42f), Size(radius * 0.82f, radius * 0.36f), CornerRadius(4f))
                }
                AccessoryStyle.SCARF -> {
                    drawLine(Color(0xFFFF3D57), Offset(cx - radius * 0.3f, cy + radius * 0.4f), Offset(cx - radius * 1.45f, cy + radius * 0.7f), strokeWidth = radius * 0.26f, cap = StrokeCap.Round)
                }
                AccessoryStyle.NONE -> {}
            }
        }
    }

    private fun Color.lerpTowards(other: Color, fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        return Color(
            red = red + (other.red - red) * f,
            green = green + (other.green - green) * f,
            blue = blue + (other.blue - blue) * f,
            alpha = alpha + (other.alpha - alpha) * f
        )
    }
}
