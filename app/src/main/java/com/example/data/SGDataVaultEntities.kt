package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val json: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "mode_scores")
data class ModeScoreEntity(
    @PrimaryKey val modeId: String,
    val bestScore: Int,
    val gamesPlayed: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_levels")
data class CustomLevelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val json: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "replays")
data class ReplayEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modeId: String,
    val score: Int,
    val isFavorite: Boolean,
    val json: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "audio_profiles")
data class AudioProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val json: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "customization_presets")
data class CustomizationPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val json: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievement_states")
data class AchievementStateEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAtMs: Long,
    val progress: Int
)

@Entity(tableName = "mission_states")
data class MissionStateEntity(
    @PrimaryKey val missionId: String,
    val progress: Int,
    val claimed: Boolean,
    val periodKey: String
)

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntity(
    @PrimaryKey val id: String,
    val playerName: String,
    val modeId: String,
    val birdId: String,
    val score: Int,
    val combo: Int,
    val timestampMs: Long
)

@Entity(tableName = "vault_backups")
data class VaultBackupEntity(
    @PrimaryKey val id: String,
    val label: String,
    val isAuto: Boolean,
    val payloadJson: String,
    val sizeBytes: Long,
    val createdAtMs: Long
)

@Entity(tableName = "local_profiles")
data class LocalProfileSlotEntity(
    @PrimaryKey val profileId: String,
    val displayName: String,
    val profileJson: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "redeemed_codes",
    primaryKeys = ["profileId", "codeId"]
)
data class RedeemedCodeEntity(
    val profileId: String,
    val codeId: String,
    val coinsAwarded: Int,
    val redeemedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "reward_codes")
data class RewardCodeEntity(
    @PrimaryKey val codeId: String,
    val normalizedCode: String,
    val coinsReward: Int,
    val bannerMessage: String,
    val active: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "coin_transactions")
data class CoinTransactionEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val deltaCoins: Int,
    val balanceAfter: Int,
    val reason: String,
    val category: String
)

@Entity(tableName = "run_history")
data class RunHistoryEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val modeId: String,
    val worldId: String,
    val birdId: String,
    val dimensionId: String,
    val score: Int,
    val distanceMeters: Float,
    val durationSec: Float,
    val coinsEarned: Int,
    val treasuresFound: Int
)
