package com.example.domain.model

data class LevelObstacle(
    val id: String,
    val xPosition: Float,
    val gapCenterY: Float, // normalized 0.18..0.82
    val gapHeight: Float,  // normalized 0.16..0.40
    val width: Float = 72f,
    val isMoving: Boolean = false,
    val moveAmplitude: Float = 0.10f,
    val moveSpeed: Float = 1.5f,
    val colorHex: Long = 0xFF00E5FF
)

data class LevelCoin(
    val id: String,
    val xPosition: Float,
    val yNormalized: Float,
    val value: Int = 1
)

data class LevelCheckpoint(
    val id: String,
    val xPosition: Float,
    val label: String = "CP"
)

data class LevelEffectZone(
    val id: String,
    val xPosition: Float,
    val type: String // "boost", "slow_mo", "gravity_flip", "wind"
)

data class CustomLevel(
    val id: String,
    val name: String,
    val difficulty: String = "Balanced",
    val gravity: Float = 1350f,
    val birdSpeed: Float = 290f,
    val obstacleSpeed: Float = 290f,
    val obstacleSpacing: Float = 320f,
    val worldId: String = HoloWorld.HOLOGRAPHIC_TUNNEL.id,
    val visualStyleId: String = VisualStyle.CINEMATIC_HYBRID.id,
    val weatherId: String = WeatherType.CLEAR.id,
    val musicSlotId: String = AudioSlot.MUSIC_CLASSIC.id,
    val soundProfileId: String = AudioPresetId.ORIGINAL_ARCADE.id,
    val obstacles: List<LevelObstacle> = emptyList(),
    val coins: List<LevelCoin> = emptyList(),
    val checkpoints: List<LevelCheckpoint> = emptyList(),
    val effectZones: List<LevelEffectZone> = emptyList(),
    val is3D: Boolean = false,
    val lightingIntensity: Float = 0.85f,
    val propTheme: String = "AUTO",
    val propDensity: Float = 1.0f,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class ReplayEvent(
    val timeSec: Float,
    val type: String, // "flap", "ability", "score", "coin", "near_miss", "death"
    val value: Int = 0
)

data class ReplayHighlight(
    val timeSec: Float,
    val label: String
)

data class ReplayRecord(
    val id: String,
    val title: String,
    val modeId: String,
    val worldId: String,
    val birdId: String,
    val seed: Long,
    val score: Int,
    val bestCombo: Int,
    val coinsCollected: Int,
    val durationSec: Float,
    val isFavorite: Boolean = false,
    val screenshotPath: String? = null,
    val events: List<ReplayEvent> = emptyList(),
    val highlights: List<ReplayHighlight> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

data class LocalLeaderboardEntry(
    val id: String,
    val playerName: String,
    val modeId: String,
    val birdId: String,
    val score: Int,
    val combo: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ChallengePayload(
    val challengeId: String,
    val creatorName: String,
    val modeId: String,
    val worldId: String,
    val seed: Long,
    val targetScore: Int,
    val createdAtMs: Long = System.currentTimeMillis()
)
