package com.example.data

import com.example.domain.model.*
import org.json.JSONArray
import org.json.JSONObject

data class SGDataVaultSnapshot(
    val schemaVersion: Int = 3,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val profile: PlayerProfile,
    val modeScores: Map<String, Int>,
    val customLevels: List<CustomLevel>,
    val replays: List<ReplayRecord>,
    val audioProfiles: List<AudioProfile>,
    val customizationPresets: List<CustomizationPreset>,
    val unlockedAchievements: Map<String, Long>,
    val leaderboard: List<LocalLeaderboardEntry>,
    val settings: GameSettings,
    val flightLab: FlightLabConfig = FlightLabConfig(),
    val localProfiles: List<PlayerProfile> = emptyList(),
    val rewardCodes: List<RewardCodeConfig> = emptyList(),
    val coinTransactions: List<CoinTransaction> = emptyList(),
    val runHistory: List<RunHistoryEntry> = emptyList()
)

object SGDataVaultSerializer {
    private const val CURRENT_SCHEMA_VERSION = 3

    fun serializeProfile(p: PlayerProfile): String = JSONObject().apply {
        put("profileId", p.profileId)
        put("playerName", p.playerName)
        put("avatarId", p.avatarId)
        put("customAvatarPath", p.customAvatarPath ?: "")
        put("totalScore", p.totalScore)
        put("bestScore", p.bestScore)
        put("totalGamesPlayed", p.totalGamesPlayed)
        put("totalObstaclesPassed", p.totalObstaclesPassed)
        put("totalFlightTimeSec", p.totalFlightTimeSec)
        put("totalDistanceMeters", p.totalDistanceMeters)
        put("bestCombo", p.bestCombo)
        put("totalCoins", p.totalCoins)
        put("xp", p.xp)
        put("level", p.level)
        put("dailyStreak", p.dailyStreak)
        put("lastPlayedDate", p.lastPlayedDate)
        put("favoriteModeId", p.favoriteModeId)
        put("unlockedBirdIds", JSONArray(p.unlockedBirdIds.toList()))
        put("favoriteBirdIds", JSONArray(p.favoriteBirdIds.toList()))
        put("birdXpMap", JSONObject().apply { p.birdXpMap.forEach { (k, v) -> put(k, v) } })
        put("unlockedWorldIds", JSONArray(p.unlockedWorldIds.toList()))
        put("totalPerfectPasses", p.totalPerfectPasses)
        put("totalNearMisses", p.totalNearMisses)
        put("bossDefeats", p.bossDefeats)
        put("totalPortalsEntered", p.totalPortalsEntered)
        put("totalAbilitiesUsed", p.totalAbilitiesUsed)
        put("totalCustomAudioUploaded", p.totalCustomAudioUploaded)
        put("totalLevelsCreated", p.totalLevelsCreated)
        put("totalReplaysSaved", p.totalReplaysSaved)
        put("totalBackupsCreated", p.totalBackupsCreated)
        put("redeemedCodeIds", JSONArray(p.redeemedCodeIds.toList()))
        put("unlockedShopItemIds", JSONArray(p.unlockedShopItemIds.toList()))
        put("completedAcademyMissionIds", JSONArray(p.completedAcademyMissionIds.toList()))
        put("totalTreasuresFound", p.totalTreasuresFound)
    }.toString()

    fun deserializeProfile(json: String): PlayerProfile {
        val o = JSONObject(json)
        fun arrayToSet(key: String, defaultSet: Set<String>): Set<String> {
            val arr = o.optJSONArray(key) ?: return defaultSet
            return buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }.ifEmpty { defaultSet }
        }
        val bxpObj = o.optJSONObject("birdXpMap")
        val birdXpMap = buildMap {
            bxpObj?.keys()?.forEach { k -> put(k, bxpObj.optInt(k, 0).coerceAtLeast(0)) }
        }
        return PlayerProfile(
            profileId = o.optString("profileId", "default").ifBlank { "default" },
            playerName = o.optString("playerName", "Pilot-56").take(32).ifBlank { "Pilot-56" },
            avatarId = o.optString("avatarId", "aero_56"),
            customAvatarPath = o.optString("customAvatarPath", "").ifBlank { null },
            totalScore = o.optLong("totalScore", 0L).coerceAtLeast(0L),
            bestScore = o.optInt("bestScore", 0).coerceAtLeast(0),
            totalGamesPlayed = o.optInt("totalGamesPlayed", 0).coerceAtLeast(0),
            totalObstaclesPassed = o.optInt("totalObstaclesPassed", 0).coerceAtLeast(0),
            totalFlightTimeSec = o.optLong("totalFlightTimeSec", 0L).coerceAtLeast(0L),
            totalDistanceMeters = o.optLong("totalDistanceMeters", 0L).coerceAtLeast(0L),
            bestCombo = o.optInt("bestCombo", 0).coerceAtLeast(0),
            totalCoins = o.optInt("totalCoins", 0).coerceAtLeast(0),
            xp = o.optLong("xp", 0L).coerceAtLeast(0L),
            level = o.optInt("level", 1).coerceAtLeast(1),
            dailyStreak = o.optInt("dailyStreak", 1).coerceAtLeast(1),
            lastPlayedDate = o.optString("lastPlayedDate", ""),
            favoriteModeId = o.optString("favoriteModeId", GameMode.CLASSIC.id),
            unlockedBirdIds = arrayToSet("unlockedBirdIds", setOf("aero_56", "pixel_pip")),
            favoriteBirdIds = arrayToSet("favoriteBirdIds", setOf("aero_56")),
            birdXpMap = birdXpMap,
            unlockedWorldIds = arrayToSet("unlockedWorldIds", setOf(HoloWorld.HOLOGRAPHIC_TUNNEL.id, HoloWorld.GALAXY.id, HoloWorld.CYBER_CITY.id)),
            totalPerfectPasses = o.optInt("totalPerfectPasses", 0),
            totalNearMisses = o.optInt("totalNearMisses", 0),
            bossDefeats = o.optInt("bossDefeats", 0),
            totalPortalsEntered = o.optInt("totalPortalsEntered", 0),
            totalAbilitiesUsed = o.optInt("totalAbilitiesUsed", 0),
            totalCustomAudioUploaded = o.optInt("totalCustomAudioUploaded", 0),
            totalLevelsCreated = o.optInt("totalLevelsCreated", 0),
            totalReplaysSaved = o.optInt("totalReplaysSaved", 0),
            totalBackupsCreated = o.optInt("totalBackupsCreated", 0),
            redeemedCodeIds = arrayToSet("redeemedCodeIds", emptySet()),
            unlockedShopItemIds = arrayToSet("unlockedShopItemIds", emptySet()),
            completedAcademyMissionIds = arrayToSet("completedAcademyMissionIds", emptySet()),
            totalTreasuresFound = o.optInt("totalTreasuresFound", 0)
        )
    }

    fun serializeCustomization(c: CustomizationPreset): String = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("birdId", c.birdId)
        put("birdPrimaryHex", c.birdPrimaryHex)
        put("birdAccentHex", c.birdAccentHex)
        put("customBirdImagePath", c.customBirdImagePath ?: "")
        put("wingStyle", c.wingStyle.name)
        put("eyeStyle", c.eyeStyle.name)
        put("accessory", c.accessory.name)
        put("trailStyle", c.trailStyle.name)
        put("companion", c.companion.name)
        put("companionColorHex", c.companionColorHex)
        put("companionChimeEnabled", c.companionChimeEnabled)
        put("obstacleDesign", c.obstacleDesign.name)
        put("obstacleColorHex", c.obstacleColorHex)
        put("obstacleGlow", c.obstacleGlow.toDouble())
        put("obstacleScale", c.obstacleScale.toDouble())
        put("obstacleAnimated", c.obstacleAnimated)
        put("visualStyle", c.visualStyle.name)
        put("world", c.world.name)
        put("weather", c.weather.name)
        put("customBgImagePath", c.customBgImagePath ?: "")
        put("lightingIntensity", c.lightingIntensity.toDouble())
        put("uiAccentHex", c.uiAccentHex)
        put("uiSecondaryHex", c.uiSecondaryHex)
        put("hudLayout", c.hudLayout.name)
        put("hudConfig", JSONObject().apply {
            put("scorePosition", c.hudConfig.scorePosition.name)
            put("showAbilityButton", c.hudConfig.showAbilityButton)
            put("showHealthShieldBar", c.hudConfig.showHealthShieldBar)
            put("showProgressBar", c.hudConfig.showProgressBar)
            put("showTimer", c.hudConfig.showTimer)
            put("showMiniMap", c.hudConfig.showMiniMap)
            put("showTelemetryInfo", c.hudConfig.showTelemetryInfo)
            put("transparency", c.hudConfig.transparency.toDouble())
            put("scale", c.hudConfig.scale.toDouble())
            put("layoutPreset", c.hudConfig.layoutPreset.name)
        })
        put("fontPreset", c.fontPreset)
        put("uiScale", c.uiScale.toDouble())
        put("wingAnimSpeed", c.wingAnimSpeed.toDouble())
        put("wingAnimAmplitude", c.wingAnimAmplitude.toDouble())
        put("trailDensity", c.trailDensity.toDouble())
    }.toString()

    fun deserializeCustomization(json: String): CustomizationPreset {
        val o = JSONObject(json)
        fun <T : Enum<T>> enumOrDefault(obj: JSONObject, key: String, values: Array<T>, def: T): T {
            val raw = obj.optString(key, def.name)
            return values.firstOrNull { it.name == raw } ?: def
        }
        val hcObj = o.optJSONObject("hudConfig")
        val hudCfg = if (hcObj != null) {
            HudConfig(
                scorePosition = enumOrDefault(hcObj, "scorePosition", HudScorePosition.entries.toTypedArray(), HudScorePosition.TOP_LEFT),
                showAbilityButton = hcObj.optBoolean("showAbilityButton", true),
                showHealthShieldBar = hcObj.optBoolean("showHealthShieldBar", true),
                showProgressBar = hcObj.optBoolean("showProgressBar", true),
                showTimer = hcObj.optBoolean("showTimer", true),
                showMiniMap = hcObj.optBoolean("showMiniMap", true),
                showTelemetryInfo = hcObj.optBoolean("showTelemetryInfo", true),
                transparency = hcObj.optDouble("transparency", 0.85).toFloat().coerceIn(0.25f, 1.0f),
                scale = hcObj.optDouble("scale", 1.0).toFloat().coerceIn(0.8f, 1.3f),
                layoutPreset = enumOrDefault(hcObj, "layoutPreset", HudLayoutStyle.entries.toTypedArray(), HudLayoutStyle.ARCADE_CENTER)
            )
        } else HudConfig()

        return CustomizationPreset(
            id = o.optString("id", "default"),
            name = o.optString("name", "Default Cyber").take(32),
            birdId = o.optString("birdId", "aero_56"),
            birdPrimaryHex = o.optLong("birdPrimaryHex", 0xFF00E5FF),
            birdAccentHex = o.optLong("birdAccentHex", 0xFFFF3D57),
            customBirdImagePath = o.optString("customBirdImagePath", "").ifBlank { null },
            wingStyle = enumOrDefault(o, "wingStyle", WingStyle.entries.toTypedArray(), WingStyle.CYBER_FIN),
            eyeStyle = enumOrDefault(o, "eyeStyle", EyeStyle.entries.toTypedArray(), EyeStyle.VISOR),
            accessory = enumOrDefault(o, "accessory", AccessoryStyle.entries.toTypedArray(), AccessoryStyle.NONE),
            trailStyle = enumOrDefault(o, "trailStyle", TrailStyle.entries.toTypedArray(), TrailStyle.CYAN_RIBBON),
            companion = enumOrDefault(o, "companion", CompanionType.entries.toTypedArray(), CompanionType.MINI_ROBOT),
            companionColorHex = o.optLong("companionColorHex", 0xFF00E5FF),
            companionChimeEnabled = o.optBoolean("companionChimeEnabled", true),
            obstacleDesign = enumOrDefault(o, "obstacleDesign", ObstacleDesign.entries.toTypedArray(), ObstacleDesign.CYBER_PILLAR),
            obstacleColorHex = o.optLong("obstacleColorHex", 0xFF00E5FF),
            obstacleGlow = o.optDouble("obstacleGlow", 0.8).toFloat().coerceIn(0f, 1.5f),
            obstacleScale = o.optDouble("obstacleScale", 1.0).toFloat().coerceIn(0.75f, 1.35f),
            obstacleAnimated = o.optBoolean("obstacleAnimated", true),
            visualStyle = enumOrDefault(o, "visualStyle", VisualStyle.entries.toTypedArray(), VisualStyle.CINEMATIC_HYBRID),
            world = enumOrDefault(o, "world", HoloWorld.entries.toTypedArray(), HoloWorld.HOLOGRAPHIC_TUNNEL),
            weather = enumOrDefault(o, "weather", WeatherType.entries.toTypedArray(), WeatherType.CLEAR),
            customBgImagePath = o.optString("customBgImagePath", "").ifBlank { null },
            lightingIntensity = o.optDouble("lightingIntensity", 0.85).toFloat().coerceIn(0.2f, 1.4f),
            uiAccentHex = o.optLong("uiAccentHex", 0xFF00E5FF),
            uiSecondaryHex = o.optLong("uiSecondaryHex", 0xFFFF3D57),
            hudLayout = enumOrDefault(o, "hudLayout", HudLayoutStyle.entries.toTypedArray(), HudLayoutStyle.ARCADE_CENTER),
            hudConfig = hudCfg,
            fontPreset = o.optString("fontPreset", "Space Grotesk"),
            uiScale = o.optDouble("uiScale", 1.0).toFloat().coerceIn(0.85f, 1.25f),
            wingAnimSpeed = o.optDouble("wingAnimSpeed", 1.0).toFloat().coerceIn(0.4f, 2.0f),
            wingAnimAmplitude = o.optDouble("wingAnimAmplitude", 1.0).toFloat().coerceIn(0.4f, 1.8f),
            trailDensity = o.optDouble("trailDensity", 1.0).toFloat().coerceIn(0.3f, 2.0f)
        )
    }

    fun serializeAudioProfile(p: AudioProfile): String = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("basePreset", p.basePreset.name)
        put("masterVolume", p.masterVolume.toDouble())
        put("duckingEnabled", p.duckingEnabled)
        put("overlapPreventionEnabled", p.overlapPreventionEnabled)
        val catObj = JSONObject()
        p.categoryVolumes.forEach { (k, v) -> catObj.put(k, v.toDouble()) }
        put("categoryVolumes", catObj)
        val slotsObj = JSONObject()
        p.slots.forEach { (k, s) ->
            slotsObj.put(k, JSONObject().apply {
                put("slotId", s.slotId)
                put("customFilePath", s.customFilePath ?: "")
                put("customFileName", s.customFileName ?: "")
                put("volume", s.volume.toDouble())
                put("muted", s.muted)
                put("loop", s.loop)
                put("speed", s.speed.toDouble())
                put("pitch", s.pitch.toDouble())
                put("trimStartRatio", s.trimStartRatio.toDouble())
                put("trimEndRatio", s.trimEndRatio.toDouble())
                put("fadeInSec", s.fadeInSec.toDouble())
                put("fadeOutSec", s.fadeOutSec.toDouble())
                put("stereoPan", s.stereoPan.toDouble())
                put("randomVariation", s.randomVariation)
                put("waveformPeaks", JSONArray(s.waveformPeaks.map { it.toDouble() }))
            })
        }
        put("slots", slotsObj)
    }.toString()

    fun deserializeAudioProfile(json: String): AudioProfile {
        val o = JSONObject(json)
        val basePreset = AudioPresetId.entries.firstOrNull { it.name == o.optString("basePreset") }
            ?: AudioPresetId.ORIGINAL_ARCADE
        val catMap = mutableMapOf<String, Float>()
        val catObj = o.optJSONObject("categoryVolumes")
        AudioCategory.entries.forEach { c ->
            catMap[c.id] = (catObj?.optDouble(c.id, 0.9) ?: 0.9).toFloat().coerceIn(0f, 1f)
        }
        val slotMap = mutableMapOf<String, AudioSlotConfig>()
        val slotsObj = o.optJSONObject("slots")
        AudioSlot.entries.forEach { slot ->
            val so = slotsObj?.optJSONObject(slot.id)
            if (so != null) {
                val peaksArr = so.optJSONArray("waveformPeaks")
                val peaks = buildList {
                    if (peaksArr != null) {
                        for (i in 0 until peaksArr.length()) add(peaksArr.optDouble(i, 0.2).toFloat())
                    }
                }
                slotMap[slot.id] = AudioSlotConfig(
                    slotId = slot.id,
                    customFilePath = so.optString("customFilePath", "").ifBlank { null },
                    customFileName = so.optString("customFileName", "").ifBlank { null },
                    volume = so.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1.5f),
                    muted = so.optBoolean("muted", false),
                    loop = so.optBoolean("loop", slot.defaultLoop),
                    speed = so.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    pitch = so.optDouble("pitch", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    trimStartRatio = so.optDouble("trimStartRatio", 0.0).toFloat().coerceIn(0f, 0.95f),
                    trimEndRatio = so.optDouble("trimEndRatio", 1.0).toFloat().coerceIn(0.05f, 1f),
                    fadeInSec = so.optDouble("fadeInSec", 0.0).toFloat().coerceIn(0f, 3f),
                    fadeOutSec = so.optDouble("fadeOutSec", 0.0).toFloat().coerceIn(0f, 3f),
                    stereoPan = so.optDouble("stereoPan", 0.0).toFloat().coerceIn(-1f, 1f),
                    randomVariation = so.optBoolean("randomVariation", false),
                    waveformPeaks = peaks
                )
            } else {
                slotMap[slot.id] = AudioSlotConfig(slotId = slot.id, loop = slot.defaultLoop)
            }
        }
        return AudioProfile(
            id = o.optString("id", basePreset.id),
            name = o.optString("name", basePreset.label).take(40),
            basePreset = basePreset,
            masterVolume = o.optDouble("masterVolume", 0.9).toFloat().coerceIn(0f, 1f),
            categoryVolumes = catMap,
            duckingEnabled = o.optBoolean("duckingEnabled", true),
            overlapPreventionEnabled = o.optBoolean("overlapPreventionEnabled", true),
            slots = slotMap
        )
    }

    fun serializeLevel(l: CustomLevel): String = JSONObject().apply {
        put("id", l.id)
        put("name", l.name)
        put("difficulty", l.difficulty)
        put("gravity", l.gravity.toDouble())
        put("birdSpeed", l.birdSpeed.toDouble())
        put("obstacleSpeed", l.obstacleSpeed.toDouble())
        put("obstacleSpacing", l.obstacleSpacing.toDouble())
        put("worldId", l.worldId)
        put("visualStyleId", l.visualStyleId)
        put("weatherId", l.weatherId)
        put("musicSlotId", l.musicSlotId)
        put("soundProfileId", l.soundProfileId)
        put("is3D", l.is3D)
        put("lightingIntensity", l.lightingIntensity.toDouble())
        put("propTheme", l.propTheme)
        put("propDensity", l.propDensity.toDouble())
        put("updatedAtMs", l.updatedAtMs)
        put("obstacles", JSONArray().apply {
            l.obstacles.forEach { obs ->
                put(JSONObject().apply {
                    put("id", obs.id)
                    put("xPosition", obs.xPosition.toDouble())
                    put("gapCenterY", obs.gapCenterY.toDouble())
                    put("gapHeight", obs.gapHeight.toDouble())
                    put("width", obs.width.toDouble())
                    put("isMoving", obs.isMoving)
                    put("moveAmplitude", obs.moveAmplitude.toDouble())
                    put("moveSpeed", obs.moveSpeed.toDouble())
                    put("colorHex", obs.colorHex)
                })
            }
        })
        put("coins", JSONArray().apply {
            l.coins.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("xPosition", c.xPosition.toDouble())
                    put("yNormalized", c.yNormalized.toDouble())
                    put("value", c.value)
                })
            }
        })
        put("checkpoints", JSONArray().apply {
            l.checkpoints.forEach { cp ->
                put(JSONObject().apply {
                    put("id", cp.id)
                    put("xPosition", cp.xPosition.toDouble())
                    put("label", cp.label)
                })
            }
        })
        put("effectZones", JSONArray().apply {
            l.effectZones.forEach { ez ->
                put(JSONObject().apply {
                    put("id", ez.id)
                    put("xPosition", ez.xPosition.toDouble())
                    put("type", ez.type)
                })
            }
        })
    }.toString()

    fun deserializeLevel(json: String): CustomLevel {
        val o = JSONObject(json)
        val obsArr = o.optJSONArray("obstacles") ?: JSONArray()
        val obstacles = buildList {
            for (i in 0 until obsArr.length()) {
                val item = obsArr.getJSONObject(i)
                add(
                    LevelObstacle(
                        id = item.optString("id", "obs_$i"),
                        xPosition = item.optDouble("xPosition", 400.0 + i * 320.0).toFloat().coerceAtLeast(120f),
                        gapCenterY = item.optDouble("gapCenterY", 0.5).toFloat().coerceIn(0.18f, 0.82f),
                        gapHeight = item.optDouble("gapHeight", 0.27).toFloat().coerceIn(0.15f, 0.45f),
                        width = item.optDouble("width", 72.0).toFloat().coerceIn(40f, 140f),
                        isMoving = item.optBoolean("isMoving", false),
                        moveAmplitude = item.optDouble("moveAmplitude", 0.1).toFloat().coerceIn(0.02f, 0.25f),
                        moveSpeed = item.optDouble("moveSpeed", 1.5).toFloat().coerceIn(0.4f, 4.0f),
                        colorHex = item.optLong("colorHex", 0xFF00E5FF)
                    )
                )
            }
        }
        val coinsArr = o.optJSONArray("coins") ?: JSONArray()
        val coins = buildList {
            for (i in 0 until coinsArr.length()) {
                val item = coinsArr.getJSONObject(i)
                add(
                    LevelCoin(
                        id = item.optString("id", "coin_$i"),
                        xPosition = item.optDouble("xPosition", 400.0).toFloat().coerceAtLeast(80f),
                        yNormalized = item.optDouble("yNormalized", 0.5).toFloat().coerceIn(0.1f, 0.9f),
                        value = item.optInt("value", 1).coerceIn(1, 10)
                    )
                )
            }
        }
        val cpArr = o.optJSONArray("checkpoints") ?: JSONArray()
        val cps = buildList {
            for (i in 0 until cpArr.length()) {
                val item = cpArr.getJSONObject(i)
                add(
                    LevelCheckpoint(
                        id = item.optString("id", "cp_$i"),
                        xPosition = item.optDouble("xPosition", 1000.0).toFloat(),
                        label = item.optString("label", "CP-${i + 1}").take(12)
                    )
                )
            }
        }
        val ezArr = o.optJSONArray("effectZones") ?: JSONArray()
        val ezs = buildList {
            for (i in 0 until ezArr.length()) {
                val item = ezArr.getJSONObject(i)
                add(
                    LevelEffectZone(
                        id = item.optString("id", "ez_$i"),
                        xPosition = item.optDouble("xPosition", 800.0).toFloat(),
                        type = item.optString("type", "boost")
                    )
                )
            }
        }
        return CustomLevel(
            id = o.optString("id", "lvl_${System.currentTimeMillis()}"),
            name = o.optString("name", "Custom Stage").take(40).ifBlank { "Custom Stage" },
            difficulty = o.optString("difficulty", "Balanced"),
            gravity = o.optDouble("gravity", 1350.0).toFloat().coerceIn(-2200f, 2200f),
            birdSpeed = o.optDouble("birdSpeed", 290.0).toFloat().coerceIn(160f, 520f),
            obstacleSpeed = o.optDouble("obstacleSpeed", 290.0).toFloat().coerceIn(160f, 520f),
            obstacleSpacing = o.optDouble("obstacleSpacing", 320.0).toFloat().coerceIn(200f, 560f),
            worldId = o.optString("worldId", HoloWorld.HOLOGRAPHIC_TUNNEL.id),
            visualStyleId = o.optString("visualStyleId", VisualStyle.CINEMATIC_HYBRID.id),
            weatherId = o.optString("weatherId", WeatherType.CLEAR.id),
            musicSlotId = o.optString("musicSlotId", AudioSlot.MUSIC_CLASSIC.id),
            soundProfileId = o.optString("soundProfileId", AudioPresetId.ORIGINAL_ARCADE.id),
            obstacles = obstacles,
            coins = coins,
            checkpoints = cps,
            effectZones = ezs,
            is3D = o.optBoolean("is3D", false),
            lightingIntensity = o.optDouble("lightingIntensity", 0.85).toFloat().coerceIn(0.4f, 1.5f),
            propTheme = o.optString("propTheme", "AUTO").ifBlank { "AUTO" },
            propDensity = o.optDouble("propDensity", 1.0).toFloat().coerceIn(0.4f, 1.6f),
            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }

    fun serializeReplay(r: ReplayRecord): String = JSONObject().apply {
        put("id", r.id)
        put("title", r.title)
        put("modeId", r.modeId)
        put("worldId", r.worldId)
        put("birdId", r.birdId)
        put("seed", r.seed)
        put("score", r.score)
        put("bestCombo", r.bestCombo)
        put("coinsCollected", r.coinsCollected)
        put("durationSec", r.durationSec.toDouble())
        put("isFavorite", r.isFavorite)
        put("screenshotPath", r.screenshotPath ?: "")
        put("createdAtMs", r.createdAtMs)
        put("events", JSONArray().apply {
            r.events.forEach { e ->
                put(JSONObject().apply {
                    put("t", e.timeSec.toDouble())
                    put("k", e.type)
                    put("v", e.value)
                })
            }
        })
        put("highlights", JSONArray().apply {
            r.highlights.forEach { h ->
                put(JSONObject().apply {
                    put("t", h.timeSec.toDouble())
                    put("l", h.label)
                })
            }
        })
    }.toString()

    fun deserializeReplay(json: String): ReplayRecord {
        val o = JSONObject(json)
        val evArr = o.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until evArr.length()) {
                val e = evArr.getJSONObject(i)
                add(ReplayEvent(e.optDouble("t", 0.0).toFloat(), e.optString("k", "flap"), e.optInt("v", 0)))
            }
        }
        val hlArr = o.optJSONArray("highlights") ?: JSONArray()
        val highlights = buildList {
            for (i in 0 until hlArr.length()) {
                val h = hlArr.getJSONObject(i)
                add(ReplayHighlight(h.optDouble("t", 0.0).toFloat(), h.optString("l", "Highlight")))
            }
        }
        return ReplayRecord(
            id = o.optString("id", "rep_${System.currentTimeMillis()}"),
            title = o.optString("title", "Flight Run").take(40),
            modeId = o.optString("modeId", GameMode.CLASSIC.id),
            worldId = o.optString("worldId", HoloWorld.HOLOGRAPHIC_TUNNEL.id),
            birdId = o.optString("birdId", "aero_56"),
            seed = o.optLong("seed", 56L),
            score = o.optInt("score", 0),
            bestCombo = o.optInt("bestCombo", 0),
            coinsCollected = o.optInt("coinsCollected", 0),
            durationSec = o.optDouble("durationSec", 0.0).toFloat(),
            isFavorite = o.optBoolean("isFavorite", false),
            screenshotPath = o.optString("screenshotPath", "").ifBlank { null },
            events = events,
            highlights = highlights,
            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
        )
    }

    fun serializeChallenge(c: ChallengePayload): String = JSONObject().apply {
        put("flight56Challenge", true)
        put("challengeId", c.challengeId)
        put("creatorName", c.creatorName)
        put("modeId", c.modeId)
        put("worldId", c.worldId)
        put("seed", c.seed)
        put("targetScore", c.targetScore)
        put("createdAtMs", c.createdAtMs)
    }.toString()

    fun deserializeChallenge(json: String): Result<ChallengePayload> = runCatching {
        val o = JSONObject(json)
        require(o.optBoolean("flight56Challenge", false)) { "Not a valid FLIGHT56 challenge payload" }
        ChallengePayload(
            challengeId = o.optString("challengeId", "ch_${System.currentTimeMillis()}"),
            creatorName = o.optString("creatorName", "Challenger").take(32),
            modeId = o.optString("modeId", GameMode.CLASSIC.id),
            worldId = o.optString("worldId", HoloWorld.HOLOGRAPHIC_TUNNEL.id),
            seed = o.getLong("seed"),
            targetScore = o.optInt("targetScore", 10).coerceAtLeast(1),
            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
        )
    }

    fun serializeFlightLab(f: FlightLabConfig): String = JSONObject().apply {
        put("enabled", f.enabled)
        put("gravity", f.gravity.toDouble())
        put("flightSpeed", f.flightSpeed.toDouble())
        put("airResistance", f.airResistance.toDouble())
        put("wind", f.wind.toDouble())
        put("characterWeight", f.characterWeight.toDouble())
        put("jumpImpulse", f.jumpImpulse.toDouble())
        put("responsiveness", f.responsiveness.toDouble())
        put("obstacleSpeed", f.obstacleSpeed.toDouble())
        put("difficultyMultiplier", f.difficultyMultiplier.toDouble())
    }.toString()

    fun deserializeFlightLab(json: String): FlightLabConfig {
        val o = JSONObject(json)
        return FlightLabConfig(
            enabled = o.optBoolean("enabled", false),
            gravity = o.optDouble("gravity", 1350.0).toFloat().coerceIn(-2400f, 2400f),
            flightSpeed = o.optDouble("flightSpeed", 290.0).toFloat().coerceIn(140f, 650f),
            airResistance = o.optDouble("airResistance", 0.35).toFloat().coerceIn(0f, 3.0f),
            wind = o.optDouble("wind", 0.0).toFloat().coerceIn(-350f, 350f),
            characterWeight = o.optDouble("characterWeight", 1.0).toFloat().coerceIn(0.4f, 2.0f),
            jumpImpulse = o.optDouble("jumpImpulse", 490.0).toFloat().coerceIn(240f, 900f),
            responsiveness = o.optDouble("responsiveness", 1.0).toFloat().coerceIn(0.5f, 1.8f),
            obstacleSpeed = o.optDouble("obstacleSpeed", 290.0).toFloat().coerceIn(140f, 650f),
            difficultyMultiplier = o.optDouble("difficultyMultiplier", 1.0).toFloat().coerceIn(0.5f, 2.0f)
        )
    }

    fun serializeSettings(s: GameSettings): String = JSONObject().apply {
        put("tapSensitivity", s.tapSensitivity.toDouble())
        put("leftHandedMode", s.leftHandedMode)
        put("difficultyMultiplier", s.difficultyMultiplier.toDouble())
        put("vibrationEnabled", s.vibrationEnabled)
        put("hapticIntensity", s.hapticIntensity.toDouble())
        put("graphicsQuality", s.graphicsQuality.name)
        put("targetFps", s.targetFps)
        put("particleIntensity", s.particleIntensity.toDouble())
        put("glowIntensity", s.glowIntensity.toDouble())
        put("motionBlurEnabled", s.motionBlurEnabled)
        put("screenShakeEnabled", s.screenShakeEnabled)
        put("reducedMotion", s.reducedMotion)
        put("batterySaver", s.batterySaver)
        put("darkTheme", s.darkTheme)
        put("highContrast", s.highContrast)
        put("largeControls", s.largeControls)
        put("visualAudioCues", s.visualAudioCues)
        put("showDebugFps", s.showDebugFps)
        put("fullscreenGameplay", s.fullscreenGameplay)
        put("autoBackupEnabled", s.autoBackupEnabled)
        put("preferredDimension", s.preferredDimension.name)
        put("camera3DMode", s.camera3DMode.name)
        put("camera3DDistance", s.camera3DDistance.toDouble())
        put("camera3DAngleDeg", s.camera3DAngleDeg.toDouble())
        put("camera3DFov", s.camera3DFov.toDouble())
        put("graphics3DQuality", s.graphics3DQuality.name)
        put("shadows3DEnabled", s.shadows3DEnabled)
        put("antiAliasing3DEnabled", s.antiAliasing3DEnabled)
        put("bloom3DEnabled", s.bloom3DEnabled)
        put("depthFog3DEnabled", s.depthFog3DEnabled)
        put("allowDimensionShift2Dto3D", s.allowDimensionShift2Dto3D)
    }.toString()

    fun deserializeSettings(json: String): GameSettings {
        val o = JSONObject(json)
        val gq = GraphicsQuality.entries.firstOrNull { it.name == o.optString("graphicsQuality") }
            ?: GraphicsQuality.HIGH
        val dim = EngineDimension.entries.firstOrNull { it.name == o.optString("preferredDimension") }
            ?: EngineDimension.MODE_2D
        val cam = Camera3DMode.entries.firstOrNull { it.name == o.optString("camera3DMode") }
            ?: Camera3DMode.THIRD_PERSON_FOLLOW
        val g3d = Graphics3DQuality.entries.firstOrNull { it.name == o.optString("graphics3DQuality") }
            ?: Graphics3DQuality.HIGH
        return GameSettings(
            tapSensitivity = o.optDouble("tapSensitivity", 1.0).toFloat().coerceIn(0.6f, 1.5f),
            leftHandedMode = o.optBoolean("leftHandedMode", false),
            difficultyMultiplier = o.optDouble("difficultyMultiplier", 1.0).toFloat().coerceIn(0.75f, 1.5f),
            vibrationEnabled = o.optBoolean("vibrationEnabled", true),
            hapticIntensity = o.optDouble("hapticIntensity", 0.8).toFloat().coerceIn(0.1f, 1.0f),
            graphicsQuality = gq,
            targetFps = o.optInt("targetFps", 60).coerceIn(30, 120),
            particleIntensity = o.optDouble("particleIntensity", 1.0).toFloat().coerceIn(0f, 1.5f),
            glowIntensity = o.optDouble("glowIntensity", 0.85).toFloat().coerceIn(0f, 1.5f),
            motionBlurEnabled = o.optBoolean("motionBlurEnabled", true),
            screenShakeEnabled = o.optBoolean("screenShakeEnabled", true),
            reducedMotion = o.optBoolean("reducedMotion", false),
            batterySaver = o.optBoolean("batterySaver", false),
            darkTheme = o.optBoolean("darkTheme", true),
            highContrast = o.optBoolean("highContrast", false),
            largeControls = o.optBoolean("largeControls", false),
            visualAudioCues = o.optBoolean("visualAudioCues", true),
            showDebugFps = o.optBoolean("showDebugFps", false),
            fullscreenGameplay = o.optBoolean("fullscreenGameplay", true),
            autoBackupEnabled = o.optBoolean("autoBackupEnabled", true),
            preferredDimension = dim,
            camera3DMode = cam,
            camera3DDistance = o.optDouble("camera3DDistance", 1.0).toFloat().coerceIn(0.5f, 2.0f),
            camera3DAngleDeg = o.optDouble("camera3DAngleDeg", 12.0).toFloat().coerceIn(-25f, 45f),
            camera3DFov = o.optDouble("camera3DFov", 62.0).toFloat().coerceIn(45f, 95f),
            graphics3DQuality = g3d,
            shadows3DEnabled = o.optBoolean("shadows3DEnabled", true),
            antiAliasing3DEnabled = o.optBoolean("antiAliasing3DEnabled", true),
            bloom3DEnabled = o.optBoolean("bloom3DEnabled", true),
            depthFog3DEnabled = o.optBoolean("depthFog3DEnabled", true),
            allowDimensionShift2Dto3D = o.optBoolean("allowDimensionShift2Dto3D", true)
        )
    }

    fun serializeVaultSnapshot(s: SGDataVaultSnapshot): String = JSONObject().apply {
        put("vaultBrand", "SG DataVault")
        put("developer", "Sohom Giri")
        put("app", "FLIGHT56")
        put("schemaVersion", s.schemaVersion)
        put("exportedAtMs", s.exportedAtMs)
        put("profile", JSONObject(serializeProfile(s.profile)))
        put("modeScores", JSONObject().apply {
            s.modeScores.forEach { (k, v) -> put(k, v) }
        })
        put("customLevels", JSONArray().apply {
            s.customLevels.forEach { put(JSONObject(serializeLevel(it))) }
        })
        put("replays", JSONArray().apply {
            s.replays.forEach { put(JSONObject(serializeReplay(it))) }
        })
        put("audioProfiles", JSONArray().apply {
            s.audioProfiles.forEach { put(JSONObject(serializeAudioProfile(it))) }
        })
        put("customizationPresets", JSONArray().apply {
            s.customizationPresets.forEach { put(JSONObject(serializeCustomization(it))) }
        })
        put("unlockedAchievements", JSONObject().apply {
            s.unlockedAchievements.forEach { (k, v) -> put(k, v) }
        })
        put("leaderboard", JSONArray().apply {
            s.leaderboard.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("playerName", e.playerName)
                    put("modeId", e.modeId)
                    put("birdId", e.birdId)
                    put("score", e.score)
                    put("combo", e.combo)
                    put("timestampMs", e.timestampMs)
                })
            }
        })
        put("settings", JSONObject(serializeSettings(s.settings)))
        put("flightLab", JSONObject(serializeFlightLab(s.flightLab)))
        put("localProfiles", JSONArray().apply {
            s.localProfiles.forEach { put(JSONObject(serializeProfile(it))) }
        })
        put("rewardCodes", JSONArray().apply {
            s.rewardCodes.forEach { rc ->
                put(JSONObject().apply {
                    put("codeId", rc.codeId)
                    put("normalizedCode", rc.normalizedCode)
                    put("coinsReward", rc.coinsReward)
                    put("bannerMessage", rc.bannerMessage)
                    put("active", rc.active)
                })
            }
        })
        put("coinTransactions", JSONArray().apply {
            s.coinTransactions.forEach { tx ->
                put(JSONObject().apply {
                    put("id", tx.id)
                    put("timestampMs", tx.timestampMs)
                    put("deltaCoins", tx.deltaCoins)
                    put("balanceAfter", tx.balanceAfter)
                    put("reason", tx.reason)
                    put("category", tx.category)
                })
            }
        })
        put("runHistory", JSONArray().apply {
            s.runHistory.forEach { rh ->
                put(JSONObject().apply {
                    put("id", rh.id)
                    put("timestampMs", rh.timestampMs)
                    put("modeId", rh.modeId)
                    put("worldId", rh.worldId)
                    put("birdId", rh.birdId)
                    put("dimensionId", rh.dimensionId)
                    put("score", rh.score)
                    put("distanceMeters", rh.distanceMeters.toDouble())
                    put("durationSec", rh.durationSec.toDouble())
                    put("coinsEarned", rh.coinsEarned)
                    put("treasuresFound", rh.treasuresFound)
                })
            }
        })
    }.toString(2)

    fun validateAndDeserializeVaultSnapshot(rawJson: String): Result<SGDataVaultSnapshot> = runCatching {
        require(rawJson.length <= 10_000_000) { "Backup file exceeds 10MB safety limit" }
        val o = JSONObject(rawJson)
        require(o.optString("vaultBrand") == "SG DataVault" || o.has("profile")) {
            "Invalid SG DataVault backup signature"
        }
        val schemaVersion = o.optInt("schemaVersion", 1)
        require(schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
            "Unsupported vault schema version: $schemaVersion"
        }
        val profile = deserializeProfile(o.getJSONObject("profile").toString())
        val modeScoresObj = o.optJSONObject("modeScores") ?: JSONObject()
        val modeScores = buildMap {
            modeScoresObj.keys().forEach { key ->
                put(key, modeScoresObj.optInt(key, 0).coerceAtLeast(0))
            }
        }
        val levelsArr = o.optJSONArray("customLevels") ?: JSONArray()
        val levels = buildList {
            for (i in 0 until levelsArr.length()) {
                add(deserializeLevel(levelsArr.getJSONObject(i).toString()))
            }
        }
        val replaysArr = o.optJSONArray("replays") ?: JSONArray()
        val replays = buildList {
            for (i in 0 until replaysArr.length()) {
                add(deserializeReplay(replaysArr.getJSONObject(i).toString()))
            }
        }
        val audioArr = o.optJSONArray("audioProfiles") ?: JSONArray()
        val audioProfiles = buildList {
            for (i in 0 until audioArr.length()) {
                add(deserializeAudioProfile(audioArr.getJSONObject(i).toString()))
            }
        }
        val customArr = o.optJSONArray("customizationPresets") ?: JSONArray()
        val customPresets = buildList {
            for (i in 0 until customArr.length()) {
                add(deserializeCustomization(customArr.getJSONObject(i).toString()))
            }
        }
        val achObj = o.optJSONObject("unlockedAchievements") ?: JSONObject()
        val achMap = buildMap {
            achObj.keys().forEach { key -> put(key, achObj.optLong(key, System.currentTimeMillis())) }
        }
        val lbArr = o.optJSONArray("leaderboard") ?: JSONArray()
        val lb = buildList {
            for (i in 0 until lbArr.length()) {
                val e = lbArr.getJSONObject(i)
                add(
                    LocalLeaderboardEntry(
                        id = e.optString("id", "lb_$i"),
                        playerName = e.optString("playerName", "Pilot-56").take(32),
                        modeId = e.optString("modeId", GameMode.CLASSIC.id),
                        birdId = e.optString("birdId", "aero_56"),
                        score = e.optInt("score", 0).coerceAtLeast(0),
                        combo = e.optInt("combo", 0).coerceAtLeast(0),
                        timestampMs = e.optLong("timestampMs", System.currentTimeMillis())
                    )
                )
            }
        }
        val settings = o.optJSONObject("settings")?.let { deserializeSettings(it.toString()) } ?: GameSettings()
        val flightLab = o.optJSONObject("flightLab")?.let { deserializeFlightLab(it.toString()) } ?: FlightLabConfig()
        val lpArr = o.optJSONArray("localProfiles") ?: JSONArray()
        val localProfiles = buildList {
            for (i in 0 until lpArr.length()) {
                add(deserializeProfile(lpArr.getJSONObject(i).toString()))
            }
        }

        val rcArr = o.optJSONArray("rewardCodes") ?: JSONArray()
        val rewardCodes = buildList {
            for (i in 0 until rcArr.length()) {
                val r = rcArr.getJSONObject(i)
                val norm = r.optString("normalizedCode", "").trim().uppercase()
                if (norm.isNotEmpty()) {
                    add(
                        RewardCodeConfig(
                            codeId = r.optString("codeId", norm.lowercase()),
                            normalizedCode = norm,
                            coinsReward = r.optInt("coinsReward", 1000).coerceAtLeast(1),
                            bannerMessage = r.optString("bannerMessage", "Secret Reward Unlocked!"),
                            active = r.optBoolean("active", true),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }

        val txArr = o.optJSONArray("coinTransactions") ?: JSONArray()
        val coinTxs = buildList {
            for (i in 0 until txArr.length()) {
                val t = txArr.getJSONObject(i)
                add(
                    CoinTransaction(
                        id = t.optString("id", "tx_$i"),
                        timestampMs = t.optLong("timestampMs", System.currentTimeMillis()),
                        deltaCoins = t.optInt("deltaCoins", 0),
                        balanceAfter = t.optInt("balanceAfter", 0).coerceAtLeast(0),
                        reason = t.optString("reason", "Coin Update"),
                        category = t.optString("category", "General")
                    )
                )
            }
        }

        val rhArr = o.optJSONArray("runHistory") ?: JSONArray()
        val runHistory = buildList {
            for (i in 0 until rhArr.length()) {
                val r = rhArr.getJSONObject(i)
                add(
                    RunHistoryEntry(
                        id = r.optString("id", "rh_$i"),
                        timestampMs = r.optLong("timestampMs", System.currentTimeMillis()),
                        modeId = r.optString("modeId", GameMode.CLASSIC.id),
                        worldId = r.optString("worldId", HoloWorld.HOLOGRAPHIC_TUNNEL.id),
                        birdId = r.optString("birdId", "aero_56"),
                        dimensionId = r.optString("dimensionId", EngineDimension.MODE_2D.id),
                        score = r.optInt("score", 0).coerceAtLeast(0),
                        distanceMeters = r.optDouble("distanceMeters", 0.0).toFloat(),
                        durationSec = r.optDouble("durationSec", 0.0).toFloat(),
                        coinsEarned = r.optInt("coinsEarned", 0).coerceAtLeast(0),
                        treasuresFound = r.optInt("treasuresFound", 0).coerceAtLeast(0)
                    )
                )
            }
        }

        SGDataVaultSnapshot(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAtMs = o.optLong("exportedAtMs", System.currentTimeMillis()),
            profile = profile,
            modeScores = modeScores,
            customLevels = levels,
            replays = replays,
            audioProfiles = audioProfiles,
            customizationPresets = customPresets,
            unlockedAchievements = achMap,
            leaderboard = lb,
            settings = settings,
            flightLab = flightLab,
            localProfiles = localProfiles,
            rewardCodes = rewardCodes,
            coinTransactions = coinTxs,
            runHistory = runHistory
        )
    }
}
