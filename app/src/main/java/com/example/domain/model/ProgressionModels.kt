package com.example.domain.model

data class PlayerProfile(
    val profileId: String = "default",
    val playerName: String = "Pilot-56",
    val avatarId: String = "aero_56",
    val customAvatarPath: String? = null,
    val totalScore: Long = 0L,
    val bestScore: Int = 0,
    val totalGamesPlayed: Int = 0,
    val totalObstaclesPassed: Int = 0,
    val totalFlightTimeSec: Long = 0L,
    val totalDistanceMeters: Long = 0L,
    val bestCombo: Int = 0,
    val totalCoins: Int = 0,
    val xp: Long = 0L,
    val level: Int = 1,
    val dailyStreak: Int = 1,
    val lastPlayedDate: String = "",
    val favoriteModeId: String = GameMode.CLASSIC.id,
    val unlockedBirdIds: Set<String> = setOf("aero_56", "pixel_pip"),
    val favoriteBirdIds: Set<String> = setOf("aero_56"),
    val birdXpMap: Map<String, Int> = emptyMap(),
    val unlockedWorldIds: Set<String> = setOf(HoloWorld.HOLOGRAPHIC_TUNNEL.id, HoloWorld.GALAXY.id, HoloWorld.CYBER_CITY.id),
    val totalPerfectPasses: Int = 0,
    val totalNearMisses: Int = 0,
    val bossDefeats: Int = 0,
    val totalPortalsEntered: Int = 0,
    val totalAbilitiesUsed: Int = 0,
    val totalCustomAudioUploaded: Int = 0,
    val totalLevelsCreated: Int = 0,
    val totalReplaysSaved: Int = 0,
    val totalBackupsCreated: Int = 0,
    val redeemedCodeIds: Set<String> = emptySet(),
    val unlockedShopItemIds: Set<String> = emptySet(),
    val completedAcademyMissionIds: Set<String> = emptySet(),
    val totalTreasuresFound: Int = 0
) {
    val xpForNextLevel: Long get() = (level * 250L) + 150L
    val levelProgress: Float get() = (xp.toFloat() / xpForNextLevel.coerceAtLeast(1L)).coerceIn(0f, 1f)

    fun birdEvolutionStage(birdId: String): Int {
        val bxp = birdXpMap[birdId] ?: 0
        return when {
            bxp >= 600 -> 4
            bxp >= 280 -> 3
            bxp >= 100 -> 2
            else -> 1
        }
    }

    fun birdEvolutionTitle(birdId: String): String = when (birdEvolutionStage(birdId)) {
        4 -> "Stage IV • Mythic Sovereign"
        3 -> "Stage III • Apex Form"
        2 -> "Stage II • Striker Form"
        else -> "Stage I • Spark Form"
    }
}

enum class AchievementCategory(val label: String) {
    FLIGHT("Flight"),
    PRECISION("Precision"),
    MODES("Modes"),
    COLLECTION("Collection"),
    STUDIO("Studio"),
    ENDURANCE("Endurance"),
    HIDDEN("Hidden")
}

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val isHidden: Boolean = false,
    val targetValue: Int,
    val rewardXp: Int,
    val rewardCoins: Int,
    val evaluator: (PlayerProfile, Map<String, Int>, Int) -> Int
)

enum class MissionFrequency(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    LONG_TERM("Long-Term")
}

data class Mission(
    val id: String,
    val title: String,
    val description: String,
    val frequency: MissionFrequency,
    val target: Int,
    val metricKey: String,
    val rewardXp: Int,
    val rewardCoins: Int
)

data class MissionProgress(
    val missionId: String,
    val progress: Int = 0,
    val claimed: Boolean = false
)

object AchievementCatalog {
    val allAchievements: List<Achievement> by lazy { buildCatalog() }

    private fun buildCatalog(): List<Achievement> {
        val list = mutableListOf<Achievement>()

        // 1. Flight Milestones (Score in a run or total obstacles) - 18 achievements
        val singleRunTargets = listOf(1, 3, 5, 10, 15, 25, 35, 50, 75, 100, 150, 200)
        singleRunTargets.forEachIndexed { idx, target ->
            list += Achievement(
                id = "run_score_$target",
                title = "Skyline Tier ${idx + 1}",
                description = "Reach a single-run score of $target.",
                category = AchievementCategory.FLIGHT,
                targetValue = target,
                rewardXp = 40 + target * 2,
                rewardCoins = 10 + target,
                evaluator = { p, _, _ -> p.bestScore }
            )
        }
        val totalObstaclesTargets = listOf(10, 50, 100, 250, 500, 1000)
        totalObstaclesTargets.forEachIndexed { idx, target ->
            list += Achievement(
                id = "total_obs_$target",
                title = "Gate Breaker ${idx + 1}",
                description = "Pass $target total obstacles across all runs.",
                category = AchievementCategory.FLIGHT,
                targetValue = target,
                rewardXp = 50 + target / 2,
                rewardCoins = 15 + target / 5,
                evaluator = { p, _, _ -> p.totalObstaclesPassed }
            )
        }

        // 2. Precision: Combos, Perfect Passes, Near Misses - 18 achievements
        listOf(3, 5, 8, 12, 18, 25).forEachIndexed { idx, target ->
            list += Achievement(
                id = "combo_$target",
                title = "Flow Chain ${idx + 1}",
                description = "Achieve a $target-pass combo streak.",
                category = AchievementCategory.PRECISION,
                targetValue = target,
                rewardXp = 60 + target * 5,
                rewardCoins = 15 + target * 2,
                evaluator = { p, _, _ -> p.bestCombo }
            )
        }
        listOf(5, 15, 40, 80, 150, 300).forEachIndexed { idx, target ->
            list += Achievement(
                id = "perfect_$target",
                title = "Centerline Ace ${idx + 1}",
                description = "Score $target Perfect Center Passes.",
                category = AchievementCategory.PRECISION,
                targetValue = target,
                rewardXp = 55 + target,
                rewardCoins = 12 + target / 3,
                evaluator = { p, _, _ -> p.totalPerfectPasses }
            )
        }
        listOf(3, 10, 25, 60, 120, 250).forEachIndexed { idx, target ->
            list += Achievement(
                id = "nearmiss_$target",
                title = "Razor Edge ${idx + 1}",
                description = "Trigger $target Near-Miss bonuses.",
                category = AchievementCategory.PRECISION,
                targetValue = target,
                rewardXp = 50 + target,
                rewardCoins = 10 + target / 2,
                evaluator = { p, _, _ -> p.totalNearMisses }
            )
        }

        // 3. Modes Mastery (All 20 modes played/scored + specific high scores) - 24 achievements
        GameMode.entries.forEach { mode ->
            list += Achievement(
                id = "mode_play_${mode.id}",
                title = "${mode.title} Initiate",
                description = "Score at least 3 in ${mode.title}.",
                category = AchievementCategory.MODES,
                targetValue = 3,
                rewardXp = 75,
                rewardCoins = 20,
                evaluator = { _, modeScores, _ -> modeScores[mode.id] ?: 0 }
            )
        }
        listOf(1, 3, 5, 10).forEachIndexed { idx, target ->
            list += Achievement(
                id = "boss_slayer_$target",
                title = "Sentinel Slayer ${idx + 1}",
                description = "Defeat the Dread Sentinel boss $target time(s).",
                category = AchievementCategory.MODES,
                targetValue = target,
                rewardXp = 150 * (idx + 1),
                rewardCoins = 60 * (idx + 1),
                evaluator = { p, _, _ -> p.bossDefeats }
            )
        }

        // 4. Collection & Economy (Coins, Birds, Worlds, Levels) - 18 achievements
        listOf(25, 100, 250, 500, 1000, 2500).forEachIndexed { idx, target ->
            list += Achievement(
                id = "coins_$target",
                title = "Vault Collector ${idx + 1}",
                description = "Accumulate $target total coins.",
                category = AchievementCategory.COLLECTION,
                targetValue = target,
                rewardXp = 60 + target / 10,
                rewardCoins = 20 + target / 20,
                evaluator = { p, _, _ -> p.totalCoins }
            )
        }
        listOf(3, 6, 10, 14, 16).forEachIndexed { idx, target ->
            list += Achievement(
                id = "birds_$target",
                title = "Hangar Wing ${idx + 1}",
                description = "Unlock $target different birds.",
                category = AchievementCategory.COLLECTION,
                targetValue = target,
                rewardXp = 90 + target * 15,
                rewardCoins = 30 + target * 5,
                evaluator = { p, _, _ -> p.unlockedBirdIds.size }
            )
        }
        listOf(3, 5, 8, 10).forEachIndexed { idx, target ->
            list += Achievement(
                id = "worlds_$target",
                title = "Holo Voyager ${idx + 1}",
                description = "Unlock $target HoloSpace worlds.",
                category = AchievementCategory.COLLECTION,
                targetValue = target,
                rewardXp = 100 + target * 20,
                rewardCoins = 35 + target * 8,
                evaluator = { p, _, _ -> p.unlockedWorldIds.size }
            )
        }
        listOf(2, 5, 10).forEach { target ->
            list += Achievement(
                id = "player_lvl_$target",
                title = "Pilot Rank $target",
                description = "Reach Player Level $target.",
                category = AchievementCategory.COLLECTION,
                targetValue = target,
                rewardXp = target * 50,
                rewardCoins = target * 25,
                evaluator = { p, _, _ -> p.level }
            )
        }

        // 5. Studio & Engineering (Audio, Levels, Replays, DataVault, Abilities) - 12 achievements
        listOf(1, 3, 5).forEach { target ->
            list += Achievement(
                id = "audio_upload_$target",
                title = "Sound Architect $target",
                description = "Upload $target custom audio file(s) in Audio Studio.",
                category = AchievementCategory.STUDIO,
                targetValue = target,
                rewardXp = 90 * target,
                rewardCoins = 35 * target,
                evaluator = { p, _, _ -> p.totalCustomAudioUploaded }
            )
        }
        listOf(1, 3, 5).forEach { target ->
            list += Achievement(
                id = "levels_created_$target",
                title = "World Builder $target",
                description = "Create and save $target custom level(s) in Level Creator.",
                category = AchievementCategory.STUDIO,
                targetValue = target,
                rewardXp = 85 * target,
                rewardCoins = 30 * target,
                evaluator = { p, _, _ -> p.totalLevelsCreated }
            )
        }
        listOf(1, 3, 5).forEach { target ->
            list += Achievement(
                id = "replays_saved_$target",
                title = "Cinema Director $target",
                description = "Save $target flight replay(s) to Replay Studio.",
                category = Achievement(
                    id = "tmp", title = "", description = "", category = AchievementCategory.STUDIO,
                    targetValue = 1, rewardXp = 1, rewardCoins = 1, evaluator = { _, _, _ -> 0 }
                ).category,
                targetValue = target,
                rewardXp = 70 * target,
                rewardCoins = 25 * target,
                evaluator = { p, _, _ -> p.totalReplaysSaved }
            )
        }
        listOf(1, 3).forEach { target ->
            list += Achievement(
                id = "vault_backup_$target",
                title = "DataVault Guardian $target",
                description = "Create $target SG DataVault backup(s).",
                category = AchievementCategory.STUDIO,
                targetValue = target,
                rewardXp = 80 * target,
                rewardCoins = 30 * target,
                evaluator = { p, _, _ -> p.totalBackupsCreated }
            )
        }
        list += Achievement(
            id = "ability_master_25",
            title = "Kinetic Specialist",
            description = "Activate bird special abilities 25 times.",
            category = AchievementCategory.STUDIO,
            targetValue = 25,
            rewardXp = 140,
            rewardCoins = 50,
            evaluator = { p, _, _ -> p.totalAbilitiesUsed }
        )

        // 6. Endurance (Games played, Flight time, Daily streak) - 10 achievements
        listOf(1, 5, 15, 30, 60, 100).forEachIndexed { idx, target ->
            list += Achievement(
                id = "games_$target",
                title = "Sortie Veteran ${idx + 1}",
                description = "Complete $target flight sorties.",
                category = AchievementCategory.ENDURANCE,
                targetValue = target,
                rewardXp = 45 + target * 3,
                rewardCoins = 15 + target,
                evaluator = { p, _, _ -> p.totalGamesPlayed }
            )
        }
        listOf(60, 300, 900, 1800).forEachIndexed { idx, sec ->
            list += Achievement(
                id = "airtime_$sec",
                title = "Airborne Hours ${idx + 1}",
                description = "Accumulate ${sec / 60} minute(s) of total flight time.",
                category = AchievementCategory.ENDURANCE,
                targetValue = sec,
                rewardXp = 75 + sec / 10,
                rewardCoins = 25 + sec / 20,
                evaluator = { p, _, _ -> p.totalFlightTimeSec.toInt() }
            )
        }

        // 7. Hidden Achievements - 8 achievements (Total = 18+18+24+18+12+10+8 = 108!)
        list += Achievement(
            id = "hidden_reverse_ace",
            title = "Ceiling Walker",
            description = "Score 10 in Reverse Gravity mode.",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 10,
            rewardXp = 200,
            rewardCoins = 75,
            evaluator = { _, modeScores, _ -> modeScores[GameMode.REVERSE_GRAVITY.id] ?: 0 }
        )
        list += Achievement(
            id = "hidden_sonar_bat",
            title = "Echolocation",
            description = "Score 10 in Invisible Obstacles mode.",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 10,
            rewardXp = 220,
            rewardCoins = 80,
            evaluator = { _, modeScores, _ -> modeScores[GameMode.INVISIBLE_OBSTACLES.id] ?: 0 }
        )
        list += Achievement(
            id = "hidden_nightmare_survivor",
            title = "Storm Tamer",
            description = "Score 12 in Nightmare mode.",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 12,
            rewardXp = 260,
            rewardCoins = 100,
            evaluator = { _, modeScores, _ -> modeScores[GameMode.NIGHTMARE.id] ?: 0 }
        )
        list += Achievement(
            id = "hidden_zen_pacifist",
            title = "Pure Meditation",
            description = "Score 25 in Zen Mode.",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 25,
            rewardXp = 150,
            rewardCoins = 50,
            evaluator = { _, modeScores, _ -> modeScores[GameMode.ZEN.id] ?: 0 }
        )
        list += Achievement(
            id = "hidden_zero_point",
            title = "Gravity Check",
            description = "Complete a run with score 0 (classic rite of passage).",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 1,
            rewardXp = 56,
            rewardCoins = 15,
            evaluator = { p, _, lastScore -> if (p.totalGamesPlayed > 0 && lastScore == 0) 1 else 0 }
        )
        list += Achievement(
            id = "hidden_flight56_magic",
            title = "Protocol 56",
            description = "Reach total score of 56 or higher.",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 56,
            rewardXp = 256,
            rewardCoins = 56,
            evaluator = { p, _, _ -> p.totalScore.toInt().coerceAtMost(56) }
        )
        list += Achievement(
            id = "hidden_all_modes_touched",
            title = "Platform Explorer",
            description = "Score at least 1 in 10 different game modes.",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 10,
            rewardXp = 300,
            rewardCoins = 120,
            evaluator = { _, modeScores, _ -> modeScores.count { it.value >= 1 } }
        )
        list += Achievement(
            id = "hidden_studio_pro",
            title = "Independent Creator",
            description = "Save a level, upload custom audio, and save a replay.",
            category = AchievementCategory.HIDDEN,
            isHidden = true,
            targetValue = 3,
            rewardXp = 350,
            rewardCoins = 150,
            evaluator = { p, _, _ ->
                (if (p.totalLevelsCreated > 0) 1 else 0) +
                    (if (p.totalCustomAudioUploaded > 0) 1 else 0) +
                    (if (p.totalReplaysSaved > 0) 1 else 0)
            }
        )

        return list
    }
}

object MissionCatalog {
    val allMissions: List<Mission> = listOf(
        // Daily
        Mission("d_passes", "Daily Sortie", "Pass 15 obstacles today", MissionFrequency.DAILY, 15, "obstacles", 120, 40),
        Mission("d_coins", "Coin Sweep", "Collect 12 coins in any mode", MissionFrequency.DAILY, 12, "coins", 100, 50),
        Mission("d_perfect", "Laser Alignment", "Hit 5 Perfect Center Passes", MissionFrequency.DAILY, 5, "perfect", 140, 45),
        Mission("d_challenge", "Daily Seed", "Score 8 in Daily Challenge", MissionFrequency.DAILY, 8, "daily_score", 160, 60),
        // Weekly
        Mission("w_games", "Weekly Endurance", "Complete 15 flights this week", MissionFrequency.WEEKLY, 15, "games", 350, 120),
        Mission("w_nearmiss", "Thrill Seeker", "Trigger 20 Near-Miss bonuses", MissionFrequency.WEEKLY, 20, "nearmiss", 320, 110),
        Mission("w_boss", "Sentinel Takedown", "Defeat the Dread Sentinel Boss", MissionFrequency.WEEKLY, 1, "boss", 500, 180),
        // Long-Term
        Mission("lt_500_obs", "Century Pilot", "Pass 500 lifetime obstacles", MissionFrequency.LONG_TERM, 500, "total_obstacles", 800, 300),
        Mission("lt_1000_coins", "Gold Reserve", "Collect 1,000 lifetime coins", MissionFrequency.LONG_TERM, 1000, "total_coins", 900, 350),
        Mission("lt_studio", "Creator Suite", "Create 3 custom levels", MissionFrequency.LONG_TERM, 3, "levels", 600, 220)
    )
}

enum class ShopCategory(val label: String) {
    WINGS("Wings"),
    TRAILS("Trails"),
    ACCESSORIES("Accessories"),
    COMPANIONS("Companions"),
    SECRET_WORLDS("Secret Worlds")
}

data class ShopItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ShopCategory,
    val costCoins: Int,
    val wingStyle: WingStyle? = null,
    val trailStyle: TrailStyle? = null,
    val accessoryStyle: AccessoryStyle? = null,
    val companionType: CompanionType? = null,
    val unlockWorld: HoloWorld? = null
)

object ShopCatalog {
    val allItems: List<ShopItem> = listOf(
        ShopItem("shop_wing_jet", "Jet Thruster Wings", "Twin turbine 3D wing fins", ShopCategory.WINGS, 250, wingStyle = WingStyle.JET_THRUSTER),
        ShopItem("shop_wing_wisp", "Energy Wisp Wings", "Harmonic plasma wing blades", ShopCategory.WINGS, 420, wingStyle = WingStyle.ENERGY_WISP),
        ShopItem("shop_trail_fire", "Plasma Fire Trail", "Solar flare particle jet", ShopCategory.TRAILS, 300, trailStyle = TrailStyle.PLASMA_FIRE),
        ShopItem("shop_trail_prism", "Prism Spectrum Trail", "Rainbow holographic ribbon", ShopCategory.TRAILS, 480, trailStyle = TrailStyle.RAINBOW_PRISM),
        ShopItem("shop_acc_halo", "Holo Halo", "Rotating cyan orbital ring", ShopCategory.ACCESSORIES, 320, accessoryStyle = AccessoryStyle.HALO),
        ShopItem("shop_acc_crown", "Apex Crown", "Golden 3D champion crest", ShopCategory.ACCESSORIES, 650, accessoryStyle = AccessoryStyle.CROWN),
        ShopItem("shop_comp_drone", "Space Drone Escort", "Twin-rotor orbital escort", ShopCategory.COMPANIONS, 550, companionType = CompanionType.SPACE_DRONE),
        ShopItem("shop_comp_spirit", "Fantasy Spirit", "Emerald arcane light companion", ShopCategory.COMPANIONS, 700, companionType = CompanionType.FANTASY_SPIRIT),
        ShopItem("shop_world_crystal", "Early Access: Crystal World", "Unlock Crystal World immediately", ShopCategory.SECRET_WORLDS, 900, unlockWorld = HoloWorld.CRYSTAL_WORLD),
        ShopItem("shop_world_infinite", "Early Access: Infinite Universe", "Unlock the Infinite Universe early", ShopCategory.SECRET_WORLDS, 1400, unlockWorld = HoloWorld.INFINITE_UNIVERSE)
    )
}

data class CoinTransaction(
    val id: String,
    val timestampMs: Long,
    val deltaCoins: Int,
    val balanceAfter: Int,
    val reason: String,
    val category: String
)

data class RunHistoryEntry(
    val id: String,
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

data class AcademyLesson(
    val id: String,
    val title: String,
    val levelTag: String,
    val tip: String,
    val drillDescription: String,
    val mode: GameMode,
    val preferredDimension: EngineDimension
)

data class AcademyMission(
    val id: String,
    val title: String,
    val tier: String,
    val objectiveText: String,
    val mode: GameMode,
    val targetScore: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val prefers3D: Boolean = false
)

object AcademyCatalog {
    val lessons: List<AcademyLesson> = listOf(
        AcademyLesson(
            id = "lesson_rhythm",
            title = "Tap Rhythm & Lift",
            levelTag = "Cadet • 2D",
            tip = "Small rhythmic taps near gap center keep vertical velocity controlled without ceiling stalls.",
            drillDescription = "Use Training Mode trajectory arc to align 5 consecutive mid-gap passes.",
            mode = GameMode.TRAINING,
            preferredDimension = EngineDimension.MODE_2D
        ),
        AcademyLesson(
            id = "lesson_precision",
            title = "Centerline Combos",
            levelTag = "Pilot • 2D",
            tip = "Passing within the inner 22% of a gate builds multipliers and accelerates coin + XP yield.",
            drillDescription = "Practice Perfect Pass spacing using visual horizon landmarks.",
            mode = GameMode.PERFECT_PASS,
            preferredDimension = EngineDimension.MODE_2D
        ),
        AcademyLesson(
            id = "lesson_ability",
            title = "Kinetic Ability Timing",
            levelTag = "Tactical • Hybrid",
            tip = "Trigger Dash (E key / ACT button) just before tight clusters to phase safely with invulnerability.",
            drillDescription = "Trigger your bird ability in Practice Mode with checkpoint protection.",
            mode = GameMode.PRACTICE,
            preferredDimension = EngineDimension.MODE_2D
        ),
        AcademyLesson(
            id = "lesson_3d_depth",
            title = "3D Depth Perception",
            levelTag = "Ace • 3D",
            tip = "Track your bird's floor shadow and the glowing lip ring on obstacles in Third-Person Chase view.",
            drillDescription = "Fly Portal Race in 3D Chase camera to master depth-aligned altitude control.",
            mode = GameMode.FLIGHT_SIMULATOR_3D,
            preferredDimension = EngineDimension.MODE_3D
        )
    )

    val missions: List<AcademyMission> = listOf(
        AcademyMission("ac_1", "Cadet Solo", "Tier I", "Score 3 in Training Mode", GameMode.TRAINING, 3, 60, 120),
        AcademyMission("ac_2", "Checkpoint Cadet", "Tier I", "Score 6 in Practice Mode", GameMode.PRACTICE, 6, 85, 160),
        AcademyMission("ac_3", "Precision Drill", "Tier II", "Score 5 in Perfect Pass Mode", GameMode.PERFECT_PASS, 5, 120, 220),
        AcademyMission("ac_4", "3D Horizon Grad", "Tier II", "Score 5 in 3D Flight Simulator", GameMode.FLIGHT_SIMULATOR_3D, 5, 150, 280, prefers3D = true),
        AcademyMission("ac_5", "Relic Seeker", "Tier III", "Score 8 in Treasure Hunt", GameMode.TREASURE_HUNT, 8, 200, 350),
        AcademyMission("ac_6", "Portal Ace", "Tier III", "Score 8 in Portal Race (3D)", GameMode.PORTAL_RACE, 8, 250, 420, prefers3D = true)
    )
}

data class SkillRatingSummary(
    val rankGrade: String,
    val ratingScore: Int,
    val averageScore: Float,
    val worldCompletionPercent: Int,
    val academyCompletionPercent: Int
)

object SkillEvaluator {
    fun evaluate(profile: PlayerProfile, history: List<RunHistoryEntry>): SkillRatingSummary {
        val avgScore = if (history.isNotEmpty()) {
            history.map { it.score }.average().toFloat()
        } else if (profile.totalGamesPlayed > 0) {
            profile.totalScore.toFloat() / profile.totalGamesPlayed
        } else 0f

        val worldPct = ((profile.unlockedWorldIds.size.toFloat() / HoloWorld.entries.size) * 100f).toInt().coerceIn(0, 100)
        val academyPct = ((profile.completedAcademyMissionIds.size.toFloat() / AcademyCatalog.missions.size) * 100f).toInt().coerceIn(0, 100)
        val rawRating = (profile.bestScore * 6 + profile.bestCombo * 12 + profile.totalPerfectPasses * 2 +
            profile.bossDefeats * 35 + profile.completedAcademyMissionIds.size * 40 + profile.level * 15)
            .coerceIn(0, 1000)

        val grade = when {
            rawRating >= 750 -> "S+"
            rawRating >= 520 -> "S"
            rawRating >= 340 -> "A"
            rawRating >= 180 -> "B"
            rawRating >= 50 -> "C"
            else -> "D"
        }
        return SkillRatingSummary(
            rankGrade = grade,
            ratingScore = rawRating,
            averageScore = avgScore,
            worldCompletionPercent = worldPct,
            academyCompletionPercent = academyPct
        )
    }
}
