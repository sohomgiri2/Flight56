package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.example.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

private val Context.flightPrefs: DataStore<Preferences> by preferencesDataStore(name = "flight56_sg_prefs")

data class StorageUsageReport(
    val databaseBytes: Long,
    val audioFilesBytes: Long,
    val imageFilesBytes: Long,
    val backupBytes: Long
) {
    val totalBytes: Long get() = databaseBytes + audioFilesBytes + imageFilesBytes + backupBytes
}

class SGDataVaultRepository(private val context: Context) {
    private val db = SGDataVaultDatabase.getInstance(context)
    private val dao = db.dao()
    private val redeemMutex = Mutex()

    private val KEY_SETTINGS = stringPreferencesKey("settings_json")
    private val KEY_ACTIVE_PRESET_ID = stringPreferencesKey("active_preset_id")
    private val KEY_ACTIVE_AUDIO_PROFILE_ID = stringPreferencesKey("active_audio_profile_id")
    private val KEY_ACTIVE_AUDIO_2D_ID = stringPreferencesKey("active_audio_2d_id")
    private val KEY_ACTIVE_AUDIO_3D_ID = stringPreferencesKey("active_audio_3d_id")
    private val KEY_FLIGHT_LAB_JSON = stringPreferencesKey("flight_lab_json")
    private val KEY_LEVEL_DRAFT_JSON = stringPreferencesKey("level_draft_json")
    private val KEY_RECOVERY_STATUS = stringPreferencesKey("recovery_status")

    private val vaultRootDir = File(context.filesDir, "sg_datavault").apply { mkdirs() }
    private val audioVaultDir = File(vaultRootDir, "audio").apply { mkdirs() }
    private val imageVaultDir = File(vaultRootDir, "images").apply { mkdirs() }

    val profileFlow: Flow<PlayerProfile> = dao.observeProfile().map { entity ->
        if (entity == null) PlayerProfile()
        else runCatching { SGDataVaultSerializer.deserializeProfile(entity.json) }.getOrElse { PlayerProfile() }
    }

    val modeScoresFlow: Flow<Map<String, Int>> = dao.observeModeScores().map { list ->
        list.associate { it.modeId to it.bestScore }
    }

    val customLevelsFlow: Flow<List<CustomLevel>> = dao.observeCustomLevels().map { list ->
        list.mapNotNull { runCatching { SGDataVaultSerializer.deserializeLevel(it.json) }.getOrNull() }
    }

    val replaysFlow: Flow<List<ReplayRecord>> = dao.observeReplays().map { list ->
        list.mapNotNull { runCatching { SGDataVaultSerializer.deserializeReplay(it.json) }.getOrNull() }
    }

    val audioProfilesFlow: Flow<List<AudioProfile>> = dao.observeAudioProfiles().map { list ->
        val parsed = list.mapNotNull { runCatching { SGDataVaultSerializer.deserializeAudioProfile(it.json) }.getOrNull() }
        parsed.ifEmpty { AudioProfile.builtInPresets() }
    }

    val customizationPresetsFlow: Flow<List<CustomizationPreset>> = dao.observeCustomizationPresets().map { list ->
        val parsed = list.mapNotNull { runCatching { SGDataVaultSerializer.deserializeCustomization(it.json) }.getOrNull() }
        parsed.ifEmpty { listOf(defaultCustomizationPreset()) }
    }

    val unlockedAchievementsFlow: Flow<Map<String, Long>> = dao.observeAchievementStates().map { list ->
        list.associate { it.achievementId to it.unlockedAtMs }
    }

    val missionStatesFlow: Flow<Map<String, MissionProgress>> = dao.observeMissionStates().map { list ->
        list.associate { it.missionId to MissionProgress(it.missionId, it.progress, it.claimed) }
    }

    val leaderboardFlow: Flow<List<LocalLeaderboardEntry>> = dao.observeLeaderboard().map { list ->
        list.map {
            LocalLeaderboardEntry(
                id = it.id,
                playerName = it.playerName,
                modeId = it.modeId,
                birdId = it.birdId,
                score = it.score,
                combo = it.combo,
                timestampMs = it.timestampMs
            )
        }
    }

    val backupsFlow: Flow<List<VaultBackupEntity>> = dao.observeBackups()

    val settingsFlow: Flow<GameSettings> = context.flightPrefs.data.map { prefs ->
        prefs[KEY_SETTINGS]?.let { json ->
            runCatching { SGDataVaultSerializer.deserializeSettings(json) }.getOrNull()
        } ?: GameSettings()
    }

    val activePresetIdFlow: Flow<String> = context.flightPrefs.data.map { prefs ->
        prefs[KEY_ACTIVE_PRESET_ID] ?: "default_cyber"
    }

    val activeAudioProfileIdFlow: Flow<String> = context.flightPrefs.data.map { prefs ->
        prefs[KEY_ACTIVE_AUDIO_PROFILE_ID] ?: AudioPresetId.ORIGINAL_ARCADE.id
    }

    val activeAudio2DProfileIdFlow: Flow<String> = context.flightPrefs.data.map { prefs ->
        prefs[KEY_ACTIVE_AUDIO_2D_ID] ?: (prefs[KEY_ACTIVE_AUDIO_PROFILE_ID] ?: AudioPresetId.ORIGINAL_ARCADE.id)
    }

    val activeAudio3DProfileIdFlow: Flow<String> = context.flightPrefs.data.map { prefs ->
        prefs[KEY_ACTIVE_AUDIO_3D_ID] ?: AudioPresetId.FUTURISTIC.id
    }

    val flightLabFlow: Flow<FlightLabConfig> = context.flightPrefs.data.map { prefs ->
        prefs[KEY_FLIGHT_LAB_JSON]?.let { json ->
            runCatching { SGDataVaultSerializer.deserializeFlightLab(json) }.getOrNull()
        } ?: FlightLabConfig()
    }

    val levelDraftFlow: Flow<CustomLevel?> = context.flightPrefs.data.map { prefs ->
        prefs[KEY_LEVEL_DRAFT_JSON]?.let { json ->
            runCatching { SGDataVaultSerializer.deserializeLevel(json) }.getOrNull()
        }
    }

    val localProfilesFlow: Flow<List<PlayerProfile>> = dao.observeLocalProfiles().map { list ->
        list.mapNotNull { runCatching { SGDataVaultSerializer.deserializeProfile(it.profileJson) }.getOrNull() }
    }

    val developerRewardCodesFlow: Flow<List<RewardCodeConfig>> = dao.observeRewardCodes().map { list ->
        list.map { e ->
            RewardCodeConfig(
                codeId = e.codeId,
                normalizedCode = e.normalizedCode,
                coinsReward = e.coinsReward,
                bannerMessage = e.bannerMessage,
                active = e.active,
                isBuiltIn = false
            )
        }
    }

    val coinTransactionsFlow: Flow<List<CoinTransaction>> = dao.observeCoinTransactions().map { list ->
        list.map { e ->
            CoinTransaction(
                id = e.id,
                timestampMs = e.timestampMs,
                deltaCoins = e.deltaCoins,
                balanceAfter = e.balanceAfter,
                reason = e.reason,
                category = e.category
            )
        }
    }

    val runHistoryFlow: Flow<List<RunHistoryEntry>> = dao.observeRunHistory().map { list ->
        list.map { e ->
            RunHistoryEntry(
                id = e.id,
                timestampMs = e.timestampMs,
                modeId = e.modeId,
                worldId = e.worldId,
                birdId = e.birdId,
                dimensionId = e.dimensionId,
                score = e.score,
                distanceMeters = e.distanceMeters,
                durationSec = e.durationSec,
                coinsEarned = e.coinsEarned,
                treasuresFound = e.treasuresFound
            )
        }
    }

    suspend fun ensureSeededDefaults() = withContext(Dispatchers.IO) {
        val existingActive = dao.getProfileOnce()
        val activeProfile = if (existingActive == null) {
            PlayerProfile().also {
                dao.saveProfile(ProfileEntity(id = 1, json = SGDataVaultSerializer.serializeProfile(it)))
            }
        } else {
            runCatching { SGDataVaultSerializer.deserializeProfile(existingActive.json) }.getOrElse { PlayerProfile() }
        }
        if (dao.getLocalProfilesOnce().isEmpty()) {
            dao.saveLocalProfileSlot(
                LocalProfileSlotEntity(
                    profileId = activeProfile.profileId,
                    displayName = activeProfile.playerName,
                    profileJson = SGDataVaultSerializer.serializeProfile(activeProfile)
                )
            )
        }
        if (dao.getAudioProfilesOnce().isEmpty()) {
            AudioProfile.builtInPresets().forEach { profile ->
                dao.saveAudioProfile(
                    AudioProfileEntity(
                        id = profile.id,
                        name = profile.name,
                        json = SGDataVaultSerializer.serializeAudioProfile(profile)
                    )
                )
            }
        }
        if (dao.getCustomizationPresetsOnce().isEmpty()) {
            val def = defaultCustomizationPreset()
            dao.saveCustomizationPreset(
                CustomizationPresetEntity(
                    id = def.id,
                    name = def.name,
                    json = SGDataVaultSerializer.serializeCustomization(def)
                )
            )
        }
        if (dao.getCustomLevelsOnce().isEmpty()) {
            val starter = defaultStarterCustomLevel()
            dao.saveCustomLevel(
                CustomLevelEntity(
                    id = starter.id,
                    name = starter.name,
                    json = SGDataVaultSerializer.serializeLevel(starter)
                )
            )
        }
    }

    suspend fun saveProfile(profile: PlayerProfile) {
        val json = SGDataVaultSerializer.serializeProfile(profile)
        dao.saveProfile(ProfileEntity(id = 1, json = json))
        dao.saveLocalProfileSlot(
            LocalProfileSlotEntity(
                profileId = profile.profileId,
                displayName = profile.playerName,
                profileJson = json,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun createLocalProfile(name: String): PlayerProfile {
        val newProfile = PlayerProfile(
            profileId = "prof_${System.currentTimeMillis()}",
            playerName = name.trim().take(28).ifBlank { "Pilot" }
        )
        saveProfile(newProfile)
        return newProfile
    }

    suspend fun switchLocalProfile(profileId: String) {
        val target = dao.getLocalProfilesOnce().find { it.profileId == profileId } ?: return
        dao.saveProfile(ProfileEntity(id = 1, json = target.profileJson))
    }

    suspend fun deleteLocalProfile(profileId: String) {
        val all = dao.getLocalProfilesOnce()
        if (all.size <= 1) return
        dao.deleteLocalProfileSlot(profileId)
        val remaining = dao.getLocalProfilesOnce().firstOrNull() ?: return
        dao.saveProfile(ProfileEntity(id = 1, json = remaining.profileJson))
    }

    suspend fun redeemRewardCodeAtomically(rawInput: String): RedeemAttemptResult =
        redeemMutex.withLock {
            withContext(Dispatchers.IO) {
                db.withTransaction {
                    val activeEntity = dao.getProfileOnce()
                    val profile = if (activeEntity == null) {
                        PlayerProfile()
                    } else {
                        runCatching { SGDataVaultSerializer.deserializeProfile(activeEntity.json) }
                            .getOrElse { PlayerProfile() }
                    }
                    val persistedIds = dao.getRedeemedCodesOnce(profile.profileId)
                        .map { it.codeId }
                        .toSet()
                    val devCodes = dao.getRewardCodesOnce().map { e ->
                        RewardCodeConfig(
                            codeId = e.codeId,
                            normalizedCode = e.normalizedCode,
                            coinsReward = e.coinsReward,
                            bannerMessage = e.bannerMessage,
                            active = e.active,
                            isBuiltIn = false
                        )
                    }

                    val (result, updatedProfile) = RedeemCodeEvaluator.evaluateAndApply(
                        rawInput = rawInput,
                        profile = profile,
                        persistedRedeemedCodeIds = persistedIds,
                        developerCodes = devCodes
                    )

                    if (result is RedeemAttemptResult.Success) {
                        val rowId = dao.insertRedeemedCodeIgnore(
                            RedeemedCodeEntity(
                                profileId = profile.profileId,
                                codeId = result.codeConfig.codeId,
                                coinsAwarded = result.coinsAdded,
                                redeemedAtMs = System.currentTimeMillis()
                            )
                        )
                        if (rowId == -1L) {
                            return@withTransaction RedeemAttemptResult.AlreadyRedeemed()
                        }
                        val updatedJson = SGDataVaultSerializer.serializeProfile(updatedProfile)
                        val now = System.currentTimeMillis()
                        dao.saveProfile(ProfileEntity(id = 1, json = updatedJson, updatedAtMs = now))
                        dao.saveLocalProfileSlot(
                            LocalProfileSlotEntity(
                                profileId = updatedProfile.profileId,
                                displayName = updatedProfile.playerName,
                                profileJson = updatedJson,
                                updatedAtMs = now
                            )
                        )
                        dao.insertCoinTransaction(
                            CoinTransactionEntity(
                                id = "tx_code_${now}_${result.codeConfig.codeId}",
                                timestampMs = now,
                                deltaCoins = result.coinsAdded,
                                balanceAfter = result.newCoinBalance,
                                reason = "Secret Code Redemption",
                                category = "Redeem"
                            )
                        )
                    }
                    result
                }
            }
        }

    suspend fun saveDeveloperRewardCode(
        rawCode: String,
        coinsReward: Int,
        bannerMessage: String
    ): Result<RewardCodeConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val norm = rawCode.trim().uppercase(Locale.US)
            require(norm.length >= 3) { "Code must be at least 3 characters" }
            require(coinsReward in 1..1_000_000) { "Reward must be 1..1,000,000 coins" }
            require(RedeemCodeRegistry.builtInCodes.none { it.normalizedCode == norm }) {
                "Cannot overwrite built-in system code"
            }
            val codeId = "dev_${norm.lowercase(Locale.US)}"
            val msg = bannerMessage.trim().ifBlank {
                "Secret Reward Unlocked! +${RedeemCodeRegistry.formatCoins(coinsReward)} Coins"
            }
            dao.saveRewardCode(
                RewardCodeEntity(
                    codeId = codeId,
                    normalizedCode = norm,
                    coinsReward = coinsReward,
                    bannerMessage = msg,
                    active = true
                )
            )
            RewardCodeConfig(
                codeId = codeId,
                normalizedCode = norm,
                coinsReward = coinsReward,
                bannerMessage = msg,
                active = true,
                isBuiltIn = false
            )
        }
    }

    suspend fun toggleDeveloperRewardCode(codeId: String, active: Boolean) = withContext(Dispatchers.IO) {
        val existing = dao.getRewardCodesOnce().find { it.codeId == codeId } ?: return@withContext
        dao.saveRewardCode(existing.copy(active = active))
    }

    suspend fun deleteDeveloperRewardCode(codeId: String) = withContext(Dispatchers.IO) {
        dao.deleteRewardCode(codeId)
    }

    suspend fun saveModeScore(modeId: String, score: Int) {
        val existing = dao.getModeScoresOnce().find { it.modeId == modeId }
        val best = maxOf(existing?.bestScore ?: 0, score)
        val games = (existing?.gamesPlayed ?: 0) + 1
        dao.saveModeScore(ModeScoreEntity(modeId = modeId, bestScore = best, gamesPlayed = games))
    }

    suspend fun addLeaderboardEntry(entry: LocalLeaderboardEntry) {
        dao.insertLeaderboardEntry(
            LeaderboardEntity(
                id = entry.id,
                playerName = entry.playerName,
                modeId = entry.modeId,
                birdId = entry.birdId,
                score = entry.score,
                combo = entry.combo,
                timestampMs = entry.timestampMs
            )
        )
    }

    suspend fun recordCoinTransaction(tx: CoinTransaction) {
        dao.insertCoinTransaction(
            CoinTransactionEntity(
                id = tx.id,
                timestampMs = tx.timestampMs,
                deltaCoins = tx.deltaCoins,
                balanceAfter = tx.balanceAfter,
                reason = tx.reason,
                category = tx.category
            )
        )
    }

    suspend fun recordRunHistory(entry: RunHistoryEntry) {
        dao.insertRunHistory(
            RunHistoryEntity(
                id = entry.id,
                timestampMs = entry.timestampMs,
                modeId = entry.modeId,
                worldId = entry.worldId,
                birdId = entry.birdId,
                dimensionId = entry.dimensionId,
                score = entry.score,
                distanceMeters = entry.distanceMeters,
                durationSec = entry.durationSec,
                coinsEarned = entry.coinsEarned,
                treasuresFound = entry.treasuresFound
            )
        )
    }

    suspend fun saveCustomLevel(level: CustomLevel) {
        dao.saveCustomLevel(
            CustomLevelEntity(
                id = level.id,
                name = level.name,
                json = SGDataVaultSerializer.serializeLevel(level),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomLevel(id: String) = dao.deleteCustomLevel(id)

    suspend fun saveReplay(replay: ReplayRecord) {
        dao.saveReplay(
            ReplayEntity(
                id = replay.id,
                title = replay.title,
                modeId = replay.modeId,
                score = replay.score,
                isFavorite = replay.isFavorite,
                json = SGDataVaultSerializer.serializeReplay(replay),
                createdAtMs = replay.createdAtMs
            )
        )
    }

    suspend fun deleteReplay(id: String) = dao.deleteReplay(id)

    suspend fun saveAudioProfile(profile: AudioProfile) {
        dao.saveAudioProfile(
            AudioProfileEntity(
                id = profile.id,
                name = profile.name,
                json = SGDataVaultSerializer.serializeAudioProfile(profile),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteAudioProfile(id: String) = dao.deleteAudioProfile(id)

    suspend fun setActiveAudioProfileId(id: String) {
        context.flightPrefs.edit { it[KEY_ACTIVE_AUDIO_PROFILE_ID] = id }
    }

    suspend fun setActiveAudioProfileForDimension(dimension: EngineDimension, id: String) {
        context.flightPrefs.edit {
            if (dimension == EngineDimension.MODE_2D) it[KEY_ACTIVE_AUDIO_2D_ID] = id
            else it[KEY_ACTIVE_AUDIO_3D_ID] = id
        }
    }

    suspend fun saveFlightLabConfig(config: FlightLabConfig) {
        context.flightPrefs.edit { it[KEY_FLIGHT_LAB_JSON] = SGDataVaultSerializer.serializeFlightLab(config) }
    }

    suspend fun saveLevelDraft(level: CustomLevel?) {
        context.flightPrefs.edit {
            if (level == null) it.remove(KEY_LEVEL_DRAFT_JSON)
            else it[KEY_LEVEL_DRAFT_JSON] = SGDataVaultSerializer.serializeLevel(level)
        }
    }

    suspend fun saveCustomizationPreset(preset: CustomizationPreset) {
        dao.saveCustomizationPreset(
            CustomizationPresetEntity(
                id = preset.id,
                name = preset.name,
                json = SGDataVaultSerializer.serializeCustomization(preset),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomizationPreset(id: String) = dao.deleteCustomizationPreset(id)

    suspend fun setActivePresetId(id: String) {
        context.flightPrefs.edit { it[KEY_ACTIVE_PRESET_ID] = id }
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.flightPrefs.edit { it[KEY_SETTINGS] = SGDataVaultSerializer.serializeSettings(settings) }
    }

    suspend fun unlockAchievement(id: String, progress: Int) {
        dao.saveAchievementState(
            AchievementStateEntity(
                achievementId = id,
                unlockedAtMs = System.currentTimeMillis(),
                progress = progress
            )
        )
    }

    suspend fun saveMissionProgress(progress: MissionProgress, periodKey: String) {
        dao.saveMissionState(
            MissionStateEntity(
                missionId = progress.missionId,
                progress = progress.progress,
                claimed = progress.claimed,
                periodKey = periodKey
            )
        )
    }

    suspend fun copyAudioUriToVault(uri: Uri, slotId: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri).orEmpty()
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "custom_$slotId"
            val ext = when {
                mime.contains("wav") || displayName.endsWith(".wav", true) -> "wav"
                mime.contains("ogg") || displayName.endsWith(".ogg", true) -> "ogg"
                mime.contains("m4a") || displayName.endsWith(".m4a", true) -> "m4a"
                else -> "mp3"
            }
            val destFile = File(audioVaultDir, "${slotId}_${UUID.randomUUID().toString().take(8)}.$ext")
            resolver.openInputStream(uri)?.use { input ->
                val bytes = input.readBytes()
                require(bytes.isNotEmpty() && bytes.size <= 15 * 1024 * 1024) {
                    "Audio file must be between 1 byte and 15 MB"
                }
                destFile.writeBytes(bytes)
            } ?: error("Unable to open selected audio stream")
            destFile.absolutePath to displayName
        }
    }

    suspend fun copyImageUriToVault(uri: Uri, prefix: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(imageVaultDir, "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readBytes()
                require(bytes.isNotEmpty() && bytes.size <= 10 * 1024 * 1024) {
                    "Image must be under 10 MB"
                }
                destFile.writeBytes(bytes)
            } ?: error("Unable to read selected image")
            destFile.absolutePath
        }
    }

    suspend fun saveBitmapBytesToVault(bytes: ByteArray, prefix: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(imageVaultDir, "${prefix}_${System.currentTimeMillis()}.png")
            destFile.writeBytes(bytes)
            destFile.absolutePath
        }
    }

    suspend fun exportFullVaultJson(): String = withContext(Dispatchers.IO) {
        val profile = profileFlow.first()
        val modeScores = modeScoresFlow.first()
        val levels = customLevelsFlow.first()
        val replays = replaysFlow.first()
        val audioProfiles = audioProfilesFlow.first()
        val presets = customizationPresetsFlow.first()
        val achievements = unlockedAchievementsFlow.first()
        val leaderboard = leaderboardFlow.first()
        val settings = settingsFlow.first()
        val flightLab = flightLabFlow.first()
        val localProfiles = localProfilesFlow.first()
        val rewardCodes = developerRewardCodesFlow.first()
        val coinTxs = coinTransactionsFlow.first()
        val runHist = runHistoryFlow.first()

        SGDataVaultSerializer.serializeVaultSnapshot(
            SGDataVaultSnapshot(
                profile = profile,
                modeScores = modeScores,
                customLevels = levels,
                replays = replays,
                audioProfiles = audioProfiles,
                customizationPresets = presets,
                unlockedAchievements = achievements,
                leaderboard = leaderboard,
                settings = settings,
                flightLab = flightLab,
                localProfiles = localProfiles,
                rewardCodes = rewardCodes,
                coinTransactions = coinTxs,
                runHistory = runHist
            )
        )
    }

    suspend fun createBackup(label: String, isAuto: Boolean): VaultBackupEntity = withContext(Dispatchers.IO) {
        val payload = exportFullVaultJson()
        val entity = VaultBackupEntity(
            id = "bk_${System.currentTimeMillis()}",
            label = label,
            isAuto = isAuto,
            payloadJson = payload,
            sizeBytes = payload.toByteArray().size.toLong(),
            createdAtMs = System.currentTimeMillis()
        )
        dao.saveBackup(entity)
        entity
    }

    suspend fun restoreFromBackupId(backupId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val backup = dao.getBackupById(backupId) ?: error("Backup not found")
            restoreFromJson(backup.payloadJson).getOrThrow()
        }
    }

    suspend fun restoreFromJson(rawJson: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = SGDataVaultSerializer.validateAndDeserializeVaultSnapshot(rawJson).getOrThrow()
            saveProfile(snapshot.profile)
            dao.clearModeScores()
            snapshot.modeScores.forEach { (mode, score) ->
                dao.saveModeScore(ModeScoreEntity(modeId = mode, bestScore = score))
            }
            dao.clearCustomLevels()
            snapshot.customLevels.forEach { saveCustomLevel(it) }
            dao.clearReplays()
            snapshot.replays.forEach { saveReplay(it) }
            dao.clearAudioProfiles()
            snapshot.audioProfiles.forEach { saveAudioProfile(it) }
            dao.clearCustomizationPresets()
            snapshot.customizationPresets.forEach { saveCustomizationPreset(it) }
            dao.clearAchievementStates()
            snapshot.unlockedAchievements.forEach { (id, ts) ->
                dao.saveAchievementState(AchievementStateEntity(id, ts, 1))
            }
            dao.clearLeaderboard()
            snapshot.leaderboard.forEach { addLeaderboardEntry(it) }
            saveSettings(snapshot.settings)
            saveFlightLabConfig(snapshot.flightLab)
            snapshot.localProfiles.forEach { lp ->
                dao.saveLocalProfileSlot(
                    LocalProfileSlotEntity(lp.profileId, lp.playerName, SGDataVaultSerializer.serializeProfile(lp))
                )
                lp.redeemedCodeIds.forEach { cid ->
                    dao.insertRedeemedCodeIgnore(RedeemedCodeEntity(lp.profileId, cid, 0))
                }
            }
            snapshot.profile.redeemedCodeIds.forEach { cid ->
                dao.insertRedeemedCodeIgnore(RedeemedCodeEntity(snapshot.profile.profileId, cid, 0))
            }
            snapshot.rewardCodes.forEach { rc ->
                dao.saveRewardCode(
                    RewardCodeEntity(rc.codeId, rc.normalizedCode, rc.coinsReward, rc.bannerMessage, rc.active)
                )
            }
            dao.clearCoinTransactions()
            snapshot.coinTransactions.forEach { recordCoinTransaction(it) }
            dao.clearRunHistory()
            snapshot.runHistory.forEach { recordRunHistory(it) }
        }
    }

    suspend fun deleteBackup(id: String) = dao.deleteBackup(id)

    suspend fun runRecoveryRepair(): String = withContext(Dispatchers.IO) {
        var repaired = 0
        if (dao.getProfileOnce() == null) {
            saveProfile(PlayerProfile())
            repaired++
        }
        if (dao.getAudioProfilesOnce().isEmpty()) {
            ensureSeededDefaults()
            repaired++
        }
        val validAudioPaths = dao.getAudioProfilesOnce().flatMap { entity ->
            runCatching { SGDataVaultSerializer.deserializeAudioProfile(entity.json).slots.values.mapNotNull { it.customFilePath } }
                .getOrDefault(emptyList())
        }.toSet()
        audioVaultDir.listFiles()?.forEach { f ->
            if (f.absolutePath !in validAudioPaths) {
                f.delete()
                repaired++
            }
        }
        context.flightPrefs.edit { it[KEY_RECOVERY_STATUS] = "Verified integrity ($repaired repairs)" }
        "SG DataVault integrity verified ($repaired repairs applied)."
    }

    suspend fun computeStorageUsage(): StorageUsageReport = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath("sg_datavault_flight56.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        val audioBytes = audioVaultDir.listFiles()?.sumOf { it.length() } ?: 0L
        val imageBytes = imageVaultDir.listFiles()?.sumOf { it.length() } ?: 0L
        val backupBytes = dao.observeBackups().first().sumOf { it.sizeBytes }
        StorageUsageReport(dbBytes, audioBytes, imageBytes, backupBytes)
    }

    suspend fun clearAllUserData() = withContext(Dispatchers.IO) {
        dao.clearModeScores()
        dao.clearCustomLevels()
        dao.clearReplays()
        dao.clearAudioProfiles()
        dao.clearCustomizationPresets()
        dao.clearAchievementStates()
        dao.clearMissionStates()
        dao.clearLeaderboard()
        dao.clearRedeemedCodes()
        dao.clearCoinTransactions()
        dao.clearRunHistory()
        saveProfile(PlayerProfile())
        saveSettings(GameSettings())
        audioVaultDir.listFiles()?.forEach { it.delete() }
        imageVaultDir.listFiles()?.forEach { it.delete() }
        ensureSeededDefaults()
    }

    companion object {
        fun defaultCustomizationPreset(): CustomizationPreset = CustomizationPreset(
            id = "default_cyber",
            name = "Cyber Horizon"
        )

        fun defaultStarterCustomLevel(): CustomLevel = CustomLevel(
            id = "starter_holo_run",
            name = "Holo Runway 56",
            difficulty = "Balanced",
            obstacles = listOf(
                LevelObstacle("o1", 480f, 0.50f, 0.28f),
                LevelObstacle("o2", 800f, 0.36f, 0.27f),
                LevelObstacle("o3", 1120f, 0.64f, 0.26f, isMoving = true, moveAmplitude = 0.08f),
                LevelObstacle("o4", 1440f, 0.45f, 0.26f),
                LevelObstacle("o5", 1760f, 0.56f, 0.25f, isMoving = true, moveAmplitude = 0.10f)
            ),
            coins = listOf(
                LevelCoin("c1", 480f, 0.50f),
                LevelCoin("c2", 800f, 0.36f),
                LevelCoin("c3", 1120f, 0.64f),
                LevelCoin("c4", 1440f, 0.45f),
                LevelCoin("c5", 1760f, 0.56f)
            ),
            checkpoints = listOf(
                LevelCheckpoint("cp1", 1120f, "MIDPOINT")
            ),
            effectZones = listOf(
                LevelEffectZone("ez1", 1300f, "boost")
            )
        )
    }
}
