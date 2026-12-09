package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SGDataVaultDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(entity: ProfileEntity)

    @Query("SELECT * FROM mode_scores")
    fun observeModeScores(): Flow<List<ModeScoreEntity>>

    @Query("SELECT * FROM mode_scores")
    suspend fun getModeScoresOnce(): List<ModeScoreEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveModeScore(entity: ModeScoreEntity)

    @Query("SELECT * FROM custom_levels ORDER BY updatedAtMs DESC")
    fun observeCustomLevels(): Flow<List<CustomLevelEntity>>

    @Query("SELECT * FROM custom_levels ORDER BY updatedAtMs DESC")
    suspend fun getCustomLevelsOnce(): List<CustomLevelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCustomLevel(entity: CustomLevelEntity)

    @Query("DELETE FROM custom_levels WHERE id = :id")
    suspend fun deleteCustomLevel(id: String)

    @Query("SELECT * FROM replays ORDER BY createdAtMs DESC")
    fun observeReplays(): Flow<List<ReplayEntity>>

    @Query("SELECT * FROM replays ORDER BY createdAtMs DESC")
    suspend fun getReplaysOnce(): List<ReplayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReplay(entity: ReplayEntity)

    @Query("DELETE FROM replays WHERE id = :id")
    suspend fun deleteReplay(id: String)

    @Query("SELECT * FROM audio_profiles ORDER BY updatedAtMs DESC")
    fun observeAudioProfiles(): Flow<List<AudioProfileEntity>>

    @Query("SELECT * FROM audio_profiles")
    suspend fun getAudioProfilesOnce(): List<AudioProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAudioProfile(entity: AudioProfileEntity)

    @Query("DELETE FROM audio_profiles WHERE id = :id")
    suspend fun deleteAudioProfile(id: String)

    @Query("SELECT * FROM customization_presets ORDER BY updatedAtMs DESC")
    fun observeCustomizationPresets(): Flow<List<CustomizationPresetEntity>>

    @Query("SELECT * FROM customization_presets")
    suspend fun getCustomizationPresetsOnce(): List<CustomizationPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCustomizationPreset(entity: CustomizationPresetEntity)

    @Query("DELETE FROM customization_presets WHERE id = :id")
    suspend fun deleteCustomizationPreset(id: String)

    @Query("SELECT * FROM achievement_states")
    fun observeAchievementStates(): Flow<List<AchievementStateEntity>>

    @Query("SELECT * FROM achievement_states")
    suspend fun getAchievementStatesOnce(): List<AchievementStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAchievementState(entity: AchievementStateEntity)

    @Query("SELECT * FROM mission_states")
    fun observeMissionStates(): Flow<List<MissionStateEntity>>

    @Query("SELECT * FROM mission_states")
    suspend fun getMissionStatesOnce(): List<MissionStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMissionState(entity: MissionStateEntity)

    @Query("SELECT * FROM leaderboard_entries ORDER BY score DESC, timestampMs DESC LIMIT 100")
    fun observeLeaderboard(): Flow<List<LeaderboardEntity>>

    @Query("SELECT * FROM leaderboard_entries ORDER BY score DESC")
    suspend fun getLeaderboardOnce(): List<LeaderboardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardEntry(entity: LeaderboardEntity)

    @Query("SELECT * FROM vault_backups ORDER BY createdAtMs DESC")
    fun observeBackups(): Flow<List<VaultBackupEntity>>

    @Query("SELECT * FROM vault_backups WHERE id = :id")
    suspend fun getBackupById(id: String): VaultBackupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBackup(entity: VaultBackupEntity)

    @Query("DELETE FROM vault_backups WHERE id = :id")
    suspend fun deleteBackup(id: String)

    @Query("DELETE FROM mode_scores")
    suspend fun clearModeScores()

    @Query("DELETE FROM custom_levels")
    suspend fun clearCustomLevels()

    @Query("DELETE FROM replays")
    suspend fun clearReplays()

    @Query("DELETE FROM audio_profiles")
    suspend fun clearAudioProfiles()

    @Query("DELETE FROM customization_presets")
    suspend fun clearCustomizationPresets()

    @Query("DELETE FROM achievement_states")
    suspend fun clearAchievementStates()

    @Query("DELETE FROM mission_states")
    suspend fun clearMissionStates()

    @Query("DELETE FROM leaderboard_entries")
    suspend fun clearLeaderboard()

    @Query("SELECT * FROM local_profiles ORDER BY updatedAtMs DESC")
    fun observeLocalProfiles(): Flow<List<LocalProfileSlotEntity>>

    @Query("SELECT * FROM local_profiles ORDER BY updatedAtMs DESC")
    suspend fun getLocalProfilesOnce(): List<LocalProfileSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLocalProfileSlot(entity: LocalProfileSlotEntity)

    @Query("DELETE FROM local_profiles WHERE profileId = :profileId")
    suspend fun deleteLocalProfileSlot(profileId: String)

    @Query("SELECT * FROM redeemed_codes WHERE profileId = :profileId ORDER BY redeemedAtMs DESC")
    fun observeRedeemedCodes(profileId: String): Flow<List<RedeemedCodeEntity>>

    @Query("SELECT * FROM redeemed_codes WHERE profileId = :profileId")
    suspend fun getRedeemedCodesOnce(profileId: String): List<RedeemedCodeEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRedeemedCodeIgnore(entity: RedeemedCodeEntity): Long

    @Query("DELETE FROM redeemed_codes")
    suspend fun clearRedeemedCodes()

    @Query("SELECT * FROM reward_codes ORDER BY createdAtMs DESC")
    fun observeRewardCodes(): Flow<List<RewardCodeEntity>>

    @Query("SELECT * FROM reward_codes")
    suspend fun getRewardCodesOnce(): List<RewardCodeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRewardCode(entity: RewardCodeEntity)

    @Query("DELETE FROM reward_codes WHERE codeId = :codeId")
    suspend fun deleteRewardCode(codeId: String)

    @Query("SELECT * FROM coin_transactions ORDER BY timestampMs DESC LIMIT 100")
    fun observeCoinTransactions(): Flow<List<CoinTransactionEntity>>

    @Query("SELECT * FROM coin_transactions ORDER BY timestampMs DESC LIMIT 100")
    suspend fun getCoinTransactionsOnce(): List<CoinTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoinTransaction(entity: CoinTransactionEntity)

    @Query("DELETE FROM coin_transactions")
    suspend fun clearCoinTransactions()

    @Query("SELECT * FROM run_history ORDER BY timestampMs DESC LIMIT 100")
    fun observeRunHistory(): Flow<List<RunHistoryEntity>>

    @Query("SELECT * FROM run_history ORDER BY timestampMs DESC LIMIT 100")
    suspend fun getRunHistoryOnce(): List<RunHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRunHistory(entity: RunHistoryEntity)

    @Query("DELETE FROM run_history")
    suspend fun clearRunHistory()
}
