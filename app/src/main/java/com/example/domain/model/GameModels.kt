package com.example.domain.model

enum class NavDestination(val route: String, val label: String) {
    Home("home", "Home"),
    Play("play", "Play"),
    Birds("birds", "Birds"),
    Worlds("worlds", "Worlds"),
    Customization("customization", "Customize"),
    AudioStudio("audio_studio", "Audio"),
    LevelCreator("level_creator", "Levels"),
    FlightLab("flight_lab", "Flight Lab"),
    FlightAcademy("academy", "Academy"),
    Shop("shop", "Shop"),
    ReplayStudio("replay_studio", "Replays"),
    Achievements("achievements", "Trophies"),
    Statistics("statistics", "Stats"),
    Settings("settings", "Settings"),
    About("about", "About"),
    DeveloperRoom("developer_room", "Dev Lab")
}

enum class EngineDimension(val id: String, val label: String) {
    MODE_2D("2d", "2D Arcade"),
    MODE_3D("3d", "3D Universe")
}

enum class Camera3DMode(val id: String, val label: String, val description: String) {
    CLASSIC_SIDE("classic_side", "Classic Side", "Side-view 3D depth parallax"),
    THIRD_PERSON_FOLLOW("third_person", "Third-Person Chase", "Behind-bird corridor pursuit"),
    FIRST_PERSON_FLIGHT("first_person", "First-Person Cockpit", "Visor perspective inside flight"),
    CINEMATIC_CAMERA("cinematic", "Cinematic", "Sweeping angled orbital view"),
    DYNAMIC_CAMERA("dynamic", "Dynamic", "Adapts to speed, boosts & bosses"),
    CUSTOM_CAMERA("custom", "Custom", "User distance, pitch & FOV")
}

enum class Graphics3DQuality(val id: String, val label: String, val particleScale: Float, val shadows: Boolean) {
    LOW("low", "Low", 0.35f, false),
    MEDIUM("medium", "Medium", 0.65f, true),
    HIGH("high", "High", 1.0f, true),
    ULTRA("ultra", "Ultra", 1.4f, true),
    AUTOMATIC("auto", "Automatic", 0.9f, true)
}

enum class GameMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val baseGravity: Float,
    val baseSpeed: Float,
    val gapRatio: Float,
    val scoreMultiplier: Float,
    val timeLimitSec: Float = 0f,
    val isZenNoDeath: Boolean = false,
    val isReverseGravity: Boolean = false,
    val isInvisibleObstacles: Boolean = false,
    val isMovingObstacles: Boolean = false,
    val isBossMode: Boolean = false,
    val isCoinRush: Boolean = false,
    val isPerfectPassOnly: Boolean = false,
    val isTrainingGuides: Boolean = false,
    val prefers3D: Boolean = false
) {
    CLASSIC("classic", "Classic Mode", "Pure arcade tap-to-fly", "Balanced gravity, crisp obstacles, combo & perfect-pass scoring.", 1350f, 290f, 0.27f, 1.0f),
    ENDLESS("endless", "Endless Mode", "Progressive escalation", "Speed and obstacle density ramp continuously as your score climbs.", 1380f, 300f, 0.26f, 1.15f),
    HARDCORE("hardcore", "Hardcore Mode", "Tight gaps, zero mercy", "High gravity, narrow corridors, faster scroll, double XP & score.", 1650f, 360f, 0.20f, 2.0f),
    TIME_ATTACK("time_attack", "Time Attack", "60-second sprint", "Score as many passes and coins as possible before the 60s timer expires.", 1360f, 340f, 0.26f, 1.3f, timeLimitSec = 60f),
    SPEED_RUSH("speed_rush", "Speed Rush", "Hyper-velocity ascent", "Continuous turbo acceleration with motion trails and boost rings.", 1480f, 400f, 0.25f, 1.6f),
    SURVIVAL("survival", "Survival Mode", "3-shield endurance", "Start with 3 integrity shields; weather & wind intensify every 10 points.", 1400f, 310f, 0.24f, 1.4f),
    ZEN("zen", "Zen Mode", "Flow state, no game over", "Collision phases softly through obstacles so you can practice rhythm & relax.", 1150f, 250f, 0.31f, 0.5f, isZenNoDeath = true),
    NIGHTMARE("nightmare", "Nightmare Mode", "Storm, moving & tight gaps", "Dark storm atmosphere, moving barriers, strong wind gusts, 2.5x rewards.", 1720f, 390f, 0.19f, 2.5f, isMovingObstacles = true),
    REVERSE_GRAVITY("reverse_gravity", "Reverse Gravity", "Inverted ceiling flight", "Gravity pulls upward; tap to dive downward through inverted sky gates.", -1320f, 295f, 0.27f, 1.5f, isReverseGravity = true),
    INVISIBLE_OBSTACLES("invisible_obstacles", "Invisible Obstacles", "Sonar pulse reveal", "Pillars cloak as they approach; tap emits a short sonar pulse outline.", 1350f, 290f, 0.27f, 1.75f, isInvisibleObstacles = true),
    MOVING_OBSTACLES("moving_obstacles", "Moving Obstacles", "Oscillating cyber gates", "Every obstacle gate glides vertically with rhythmic sine patterns.", 1360f, 300f, 0.26f, 1.5f, isMovingObstacles = true),
    BOSS_CHALLENGE("boss_challenge", "Boss Challenge", "Defeat the Dread Sentinel", "Survive waves & pass energy rings to damage the Sentinel boss across 3 phases.", 1350f, 315f, 0.27f, 2.2f, isBossMode = true),
    MISSION_MODE("mission_mode", "Mission Mode", "Targeted flight objectives", "Complete active mission targets (combos, coins, near misses) for bonus XP.", 1350f, 295f, 0.27f, 1.35f),
    DAILY_CHALLENGE("daily_challenge", "Daily Seed Challenge", "Deterministic daily run", "Fixed daily seed with locked weather & obstacles. Beat the daily par!", 1420f, 320f, 0.25f, 1.8f),
    WEEKLY_CHALLENGE("weekly_challenge", "Weekly Challenge", "Elite weekly gauntlet", "Deterministic weekly seed combining moving gates and wind currents.", 1500f, 345f, 0.23f, 2.1f, isMovingObstacles = true),
    PRACTICE("practice", "Practice Mode", "Checkpoints & forgiving hitboxes", "Generous gaps, checkpoint respawns, and relaxed speed for mastery.", 1220f, 250f, 0.32f, 0.6f, isTrainingGuides = true),
    TRAINING("training", "Training Mode", "Trajectory arc & timing cues", "Live ballistic trajectory arc and optimal gap center markers.", 1300f, 265f, 0.29f, 0.75f, isTrainingGuides = true),
    COIN_RUSH("coin_rush", "Coin Rush", "Golden streams & multipliers", "Dense coin arcs inside every corridor. Build coin chains for massive payouts.", 1340f, 325f, 0.29f, 1.25f, isCoinRush = true),
    PERFECT_PASS("perfect_pass", "Perfect Pass Mode", "Center-gate precision", "Only clean center passes advance your streak multiplier; edge scrapes reset combo.", 1360f, 305f, 0.25f, 1.9f, isPerfectPassOnly = true),
    CUSTOM_CHALLENGE("custom_challenge", "Custom Challenge", "User rules & custom levels", "Play imported challenges or your own custom Level Creator stages.", 1350f, 300f, 0.27f, 1.5f),

    // Infinite Universe Expansion Modes
    INFINITY_MODE("infinity_mode", "Infinity Mode", "Endless procedural universe", "Procedural obstacle patterns, weather shifts, rare gems & Dimension Shift portals.", 1370f, 310f, 0.26f, 1.75f),
    BOSS_RUSH("boss_rush", "Boss Rush", "3-Boss sequential gauntlet", "Battle Dread Sentinel, Inferno Colossus & Chrono Sovereign back-to-back.", 1390f, 325f, 0.26f, 3.0f, isBossMode = true),
    DIMENSION_CHALLENGE("dimension_challenge", "Dimension Challenge", "2D ↔ 3D Portal Shift", "Frequent portals shift worlds and dimensions mid-flight while preserving state.", 1360f, 305f, 0.27f, 1.85f),
    WORLD_TOUR("world_tour", "World Tour", "Traverse all 15 worlds", "Every 5 gates warp smoothly into the next world across the 15-world universe.", 1350f, 300f, 0.27f, 1.65f),
    GHOST_RIVAL("ghost_rival", "Ghost Rival", "Race your best ghost", "Compete head-to-head against a live ghost trajectory from Replay Studio.", 1350f, 295f, 0.27f, 1.4f),
    TOURNAMENT("tournament", "Tournament Mode", "Bracket & round showdown", "Multi-round local bracket tournament with live leaderboard scoring.", 1360f, 305f, 0.26f, 1.6f),
    ONE_LIFE_CHALLENGE("one_life", "One-Life Challenge", "Zero shields, 3x payout", "Pure hardcore survival with zero shields or respawns for elite rewards.", 1520f, 350f, 0.22f, 3.0f),
    RHYTHM_FLIGHT("rhythm_flight", "Rhythm Flight", "Beat-synced gate waves", "Obstacles & coin chains align to rhythmic pulse waves.", 1340f, 310f, 0.27f, 1.55f),
    TIME_TRAVEL("time_travel", "Time Travel", "Chrono & Turbo anomalies", "Alternating slow-motion and hyper-warp time zones test your adaptability.", 1350f, 315f, 0.26f, 1.7f),
    SURVIVAL_EXTREME("survival_extreme", "Survival Extreme", "Storms, moving gates, 1 shield", "High winds, shifting pillars and extreme escalation.", 1620f, 365f, 0.21f, 2.6f, isMovingObstacles = true),
    EXPLORATION_MODE("exploration_mode", "Exploration Mode", "Discover portals & shards", "Relaxed soaring through 15 worlds collecting rare universe shards.", 1160f, 265f, 0.31f, 1.1f, isZenNoDeath = true),
    FLIGHT_SIMULATOR_3D("flight_sim_3d", "3D Flight Simulator", "Full 3D Chase perspective", "Native 3D perspective corridor flight with Flight Lab aerodynamics.", 1340f, 310f, 0.27f, 1.6f, prefers3D = true),
    SANDBOX_MODE("sandbox_mode", "Sandbox Mode", "Flight Lab zero-risk playground", "Uses your exact Flight Lab physics with no death so you can experiment freely.", 1350f, 290f, 0.28f, 0.5f, isZenNoDeath = true),
    TREASURE_HUNT("treasure_hunt", "Treasure Hunt", "Seek rare chests & cosmic shards", "Golden treasure caches spawn between barriers. Recover chests for huge coin & score payouts.", 1340f, 305f, 0.28f, 1.8f, isCoinRush = true),
    PORTAL_RACE("portal_race", "Portal Race", "75s high-speed 3D portal sprint", "Hit rapid speed portals across 3D corridors to chain multipliers before time expires.", 1370f, 335f, 0.27f, 2.0f, timeLimitSec = 75f, prefers3D = true)
}

enum class VisualStyle(
    val id: String,
    val title: String,
    val tagline: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val bgTopHex: Long,
    val bgBottomHex: Long
) {
    CLASSIC_PIXEL("pixel", "Classic Pixel Art", "Crisp 8-bit retro sprites", 0xFF56FF9F, 0xFFFFD166, 0xFF1A1C2C, 0xFF333C57),
    MODERN_CARTOON("cartoon", "Modern Cartoon", "Bold outlines & vibrant cel shading", 0xFF38BDF8, 0xFFFB7185, 0xFF0EA5E9, 0xFFBAE6FD),
    NEON_CYBERPUNK("cyberpunk", "Neon Cyberpunk", "Laser grids & electric magenta", 0xFF00E5FF, 0xFFFF2A85, 0xFF090818, 0xFF1E1038),
    FANTASY_ADVENTURE("fantasy", "Fantasy Adventure", "Golden spires & enchanted mist", 0xFFFBBF24, 0xFF34D399, 0xFF1E1B4B, 0xFF4C1D95),
    MINIMAL_NOTHING("nothing", "Minimal Nothing-Inspired", "Monochrome dot-matrix & red accent", 0xFFFFFFFF, 0xFFFF3D57, 0xFF0B0E14, 0xFF141820),
    FUTURISTIC_HOLO("holo", "Futuristic Holographic", "Translucent cyan HUD vectors", 0xFF22D3EE, 0xFFA855F7, 0xFF030B17, 0xFF0C2340),
    SPACE_GALAXY("space", "Space Galaxy", "Deep nebula & starfield warp", 0xFF818CF8, 0xFFF472B6, 0xFF030014, 0xFF1A0B2E),
    RETRO_ARCADE("arcade", "Retro Arcade", "CRT scanlines & phosphor glow", 0xFF00FF66, 0xFFFFAA00, 0xFF050A05, 0xFF0F2414),
    DREAM_WORLD("dream", "Dream World", "Pastel aurora & floating clouds", 0xFFF9A8D4, 0xFFA5F3FC, 0xFF2E1065, 0xFF701A75),
    CINEMATIC_HYBRID("cinematic", "Cinematic Hybrid", "Volumetric light & deep contrast", 0xFF00E5FF, 0xFFFFB300, 0xFF0B0E14, 0xFF1B263B)
}

enum class HoloWorld(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val portalHex: Long,
    val accentHex: Long,
    val obstaclePattern: String,
    val ambientProfile: String,
    val defaultWeather: WeatherType = WeatherType.CLEAR
) {
    CYBER_CITY("cyber_city", "Cyber City", "Neon skyscrapers & rain reflections", 1, 0xFF08091A, 0xFF26123E, 0xFFFF2A85, 0xFF00E5FF, "Laser Towers", "Rain", WeatherType.RAIN),
    GALAXY("galaxy", "Galaxy Universe", "Nebula clouds & warp starfields", 1, 0xFF050114, 0xFF240B4C, 0xFFA855F7, 0xFFF472B6, "Orbit Gates", "Space"),
    FLOATING_ISLANDS("floating_islands", "Floating Islands", "Sky monoliths & wind currents", 2, 0xFF0F2942, 0xFF38769C, 0xFF34D399, 0xFFFBBF24, "Sky Pillars", "Wind"),
    HOLOGRAPHIC_TUNNEL("holo_tunnel", "Neon Tunnel", "Quantum rings & laser corridors", 1, 0xFF040D1A, 0xFF0E294B, 0xFF00E5FF, 0xFF38BDF8, "Pulse Rings", "Space"),
    UNDERWATER("underwater", "Underwater World", "Bioluminescent trench & bubble streams", 3, 0xFF021626, 0xFF084B66, 0xFF2DD4BF, 0xFF38BDF8, "Coral Arches", "Water"),
    FANTASY_KINGDOM("fantasy_kingdom", "Ancient Fantasy", "Citadel towers & arcane runes", 4, 0xFF171333, 0xFF3F235E, 0xFFFBBF24, 0xFFC084FC, "Rune Obelisks", "Forest"),
    SNOW_KINGDOM("snow_kingdom", "Snow Kingdom", "Frozen glaciers & aurora snowfall", 4, 0xFF0B1F3A, 0xFF3A6B9C, 0xFFE0F2FE, 0xFF38BDF8, "Ice Spires", "Wind", WeatherType.SNOW),
    VOLCANO_WORLD("volcano_world", "Volcano World", "Obsidian calderas & ember storms", 5, 0xFF1A0605, 0xFF5C1509, 0xFFFF5722, 0xFFFFB300, "Magma Columns", "Thunder", WeatherType.STORM),
    DREAM_WORLD("dream_world", "Dream Dimension", "Soft aurora & drifting lanterns", 5, 0xFF1F1147, 0xFF6B2168, 0xFFF9A8D4, 0xFFA5F3FC, "Prism Gates", "Forest"),
    NEON_UNIVERSE("neon_universe", "Holographic Space", "Hypergrid vectors & synth horizons", 6, 0xFF050214, 0xFF2A0845, 0xFF00FFCC, 0xFFFF007F, "Synth Beams", "Space"),
    DIGITAL_MATRIX("digital_matrix", "Digital Matrix", "Emerald code streams & data gates", 7, 0xFF020C06, 0xFF082E18, 0xFF00FF66, 0xFF22D3EE, "Cipher Walls", "Space"),
    SUNSET_SKY("sunset_sky", "Sunset Sky", "Golden dusk & warm horizon clouds", 7, 0xFF2B1035, 0xFFDB5A42, 0xFFFFB300, 0xFFF472B6, "Cloud Arches", "Wind", WeatherType.SUNSET),
    DARK_DIMENSION("dark_dimension", "Dark Nightmare", "Shadow void & crimson lightning", 8, 0xFF050507, 0xFF1F070E, 0xFFFF3D57, 0xFFFF9100, "Void Rifts", "Thunder", WeatherType.STORM),
    CRYSTAL_WORLD("crystal_world", "Crystal World", "Refractive shards & prism snow", 9, 0xFF0A1B2E, 0xFF1D4E6E, 0xFF7DD3FC, 0xFFE0F2FE, "Quartz Spires", "Wind", WeatherType.SNOW),
    INFINITE_UNIVERSE("infinite_universe", "Infinite Universe", "Shifting cosmic anomalies & portals", 10, 0xFF040312, 0xFF1A1042, 0xFF00E5FF, 0xFFFFB300, "Quantum Rifts", "Space")
}

enum class WeatherType(val id: String, val label: String) {
    CLEAR("clear", "Clear Sky"),
    DAY_NIGHT_CYCLE("day_night", "Day/Night Cycle"),
    SUNSET("sunset", "Sunset"),
    RAIN("rain", "Rain"),
    STORM("storm", "Storm"),
    SNOW("snow", "Snow"),
    FOG("fog", "Fog")
}

enum class BirdRarity(val label: String, val colorHex: Long) {
    COMMON("Common", 0xFF94A3B8),
    RARE("Rare", 0xFF38BDF8),
    EPIC("Epic", 0xFFA855F7),
    LEGENDARY("Legendary", 0xFFFFB300)
}

enum class BirdAbility(val id: String, val title: String, val description: String, val cooldownSec: Float) {
    NONE("none", "Pure Flight", "Classic balanced aerodynamics", 0f),
    DASH("dash", "Hyper Dash", "Surge forward briefly with phase invulnerability", 6f),
    GLIDE("glide", "Aero Glide", "Slows descent smoothly for precision corridors", 4f),
    SHIELD("shield", "Aegis Shield", "Absorbs one obstacle collision automatically", 12f),
    SLOW_MO("slow_mo", "Chrono Field", "Slows obstacle speed to 50% for 3.5 seconds", 10f),
    DOUBLE_TAP("double_tap", "Twin Impulse", "Grants an extra mid-air burst boost", 5f),
    FLIGHT_BOOST("flight_boost", "Turbo Lift", "Instant upward stabilization + coin magnet", 7f),
    GRAVITY_INVERT("gravity_invert", "Flux Flip", "Temporarily invert gravity for 3 seconds", 8f)
}

enum class CompanionType(
    val id: String,
    val label: String,
    val description: String,
    val defaultHex: Long,
    val accentHex: Long,
    val unlockLevel: Int
) {
    NONE("none", "No Companion", "Fly solo without a wingman", 0xFF64748B, 0xFF64748B, 1),
    MINI_ROBOT("mini_robot", "Mini Robot", "Telemetry bot with cyan thruster", 0xFF38BDF8, 0xFF00E5FF, 1),
    MINI_BIRD("mini_bird", "Mini Bird", "Agile fledgling mirroring your arcs", 0xFFFFB300, 0xFFFF3D57, 1),
    FAIRY("fairy", "Fairy", "Luminous dust trails & soft chime", 0xFFF9A8D4, 0xFFA5F3FC, 2),
    HOLO_COMPANION("holo_companion", "Holographic Core", "Orbiting quantum wireframe prism", 0xFF00E5FF, 0xFFA855F7, 3),
    SPACE_DRONE("space_drone", "Space Drone", "Dual-rotor orbital escort unit", 0xFF818CF8, 0xFF22D3EE, 4),
    FANTASY_SPIRIT("fantasy_spirit", "Fantasy Spirit", "Arcane flame wisp with emerald glow", 0xFF34D399, 0xFFFBBF24, 5)
}

enum class WingStyle(val label: String) {
    CYBER_FIN("Cyber Fin"),
    FEATHER_ARC("Feather Arc"),
    JET_THRUSTER("Jet Thruster"),
    ORIGAMI("Origami Delta"),
    ENERGY_WISP("Energy Wisp")
}

enum class EyeStyle(val label: String) {
    VISOR("Cyber Visor"),
    SHARP("Arcade Sharp"),
    DOT_MATRIX("Nothing Dot"),
    STAR_GLOW("Starlight"),
    CLASSIC("Classic Round")
}

enum class AccessoryStyle(val label: String) {
    NONE("None"),
    HALO("Holo Halo"),
    CROWN("Apex Crown"),
    ANTENNA("Telemetry Antenna"),
    SCARF("Neon Scarf"),
    SHADES("Synth Shades")
}

enum class TrailStyle(val label: String) {
    CYAN_RIBBON("Cyan Ribbon"),
    STARDUST("Stardust"),
    DOT_PULSE("Dot Matrix"),
    PLASMA_FIRE("Plasma Fire"),
    RAINBOW_PRISM("Prism Spectrum")
}

enum class ObstacleDesign(val id: String, val label: String) {
    CYBER_PILLAR("cyber_pillar", "Cyber Pillar"),
    LASER_GATE("laser_gate", "Laser Gate"),
    CRYSTAL_SPIRE("crystal_spire", "Crystal Spire"),
    PIXEL_PIPE("pixel_pipe", "Pixel Pipe"),
    MONOLITH("monolith", "Obsidian Monolith")
}

enum class HudLayoutStyle(val id: String, val label: String) {
    MINIMAL_CORNER("minimal", "Minimal Corner"),
    ARCADE_CENTER("arcade", "Arcade Center"),
    TACTICAL_PRO("tactical", "Tactical Pro")
}

enum class HudScorePosition(val id: String, val label: String) {
    TOP_LEFT("left", "Top Left"),
    TOP_CENTER("center", "Top Center"),
    TOP_RIGHT("right", "Top Right")
}

data class HudConfig(
    val scorePosition: HudScorePosition = HudScorePosition.TOP_LEFT,
    val showAbilityButton: Boolean = true,
    val showHealthShieldBar: Boolean = true,
    val showProgressBar: Boolean = true,
    val showTimer: Boolean = true,
    val showMiniMap: Boolean = true,
    val showTelemetryInfo: Boolean = true,
    val transparency: Float = 0.85f,
    val scale: Float = 1.0f,
    val layoutPreset: HudLayoutStyle = HudLayoutStyle.ARCADE_CENTER
)

enum class GraphicsQuality(val id: String, val label: String, val particleMultiplier: Float, val glowEnabled: Boolean) {
    LOW("low", "Low (Battery)", 0.3f, false),
    MEDIUM("medium", "Medium", 0.65f, true),
    HIGH("high", "High", 1.0f, true),
    ULTRA("ultra", "Ultra", 1.5f, true)
}

enum class PhotoFilter(val id: String, val label: String) {
    NONE("none", "Natural"),
    CYBER_NOIR("cyber_noir", "Cyber Noir"),
    SYNTHWAVE("synthwave", "Synthwave"),
    GOLDEN_HOUR("golden_hour", "Golden Hour"),
    BLUEPRINT("blueprint", "Blueprint")
}

enum class BirdPose(val id: String, val label: String, val angleDeg: Float, val flapPhase: Float) {
    SOARING("soaring", "Soaring", -8f, 0.45f),
    DIVE("dive", "Power Dive", 32f, 0.1f),
    CLIMB("climb", "Sky Climb", -32f, 0.9f),
    HOVER("hover", "Hover", 0f, 0.6f)
}

data class FlightLabConfig(
    val enabled: Boolean = false,
    val gravity: Float = 1350f,
    val flightSpeed: Float = 290f,
    val airResistance: Float = 0.35f,
    val wind: Float = 0f,
    val characterWeight: Float = 1.0f,
    val jumpImpulse: Float = 490f,
    val responsiveness: Float = 1.0f,
    val obstacleSpeed: Float = 290f,
    val difficultyMultiplier: Float = 1.0f
)

data class BirdCharacter(
    val id: String,
    val name: String,
    val title: String,
    val rarity: BirdRarity,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val wingStyle: WingStyle,
    val eyeStyle: EyeStyle,
    val accessory: AccessoryStyle,
    val trailStyle: TrailStyle,
    val ability: BirdAbility,
    val weightMultiplier: Float = 1.0f,
    val impulseMultiplier: Float = 1.0f,
    val unlockConditionText: String,
    val unlockLevel: Int = 1,
    val unlockCostCoins: Int = 0,
    val soundProfileId: String = "original_arcade"
)

data class CustomizationPreset(
    val id: String,
    val name: String,
    val birdId: String = "aero_56",
    val birdPrimaryHex: Long = 0xFF00E5FF,
    val birdAccentHex: Long = 0xFFFF3D57,
    val customBirdImagePath: String? = null,
    val wingStyle: WingStyle = WingStyle.CYBER_FIN,
    val eyeStyle: EyeStyle = EyeStyle.VISOR,
    val accessory: AccessoryStyle = AccessoryStyle.NONE,
    val trailStyle: TrailStyle = TrailStyle.CYAN_RIBBON,
    val companion: CompanionType = CompanionType.MINI_ROBOT,
    val companionColorHex: Long = 0xFF00E5FF,
    val companionChimeEnabled: Boolean = true,
    val obstacleDesign: ObstacleDesign = ObstacleDesign.CYBER_PILLAR,
    val obstacleColorHex: Long = 0xFF00E5FF,
    val obstacleGlow: Float = 0.8f,
    val obstacleScale: Float = 1.0f,
    val obstacleAnimated: Boolean = true,
    val visualStyle: VisualStyle = VisualStyle.CINEMATIC_HYBRID,
    val world: HoloWorld = HoloWorld.HOLOGRAPHIC_TUNNEL,
    val weather: WeatherType = WeatherType.CLEAR,
    val customBgImagePath: String? = null,
    val lightingIntensity: Float = 0.85f,
    val uiAccentHex: Long = 0xFF00E5FF,
    val uiSecondaryHex: Long = 0xFFFF3D57,
    val hudLayout: HudLayoutStyle = HudLayoutStyle.ARCADE_CENTER,
    val hudConfig: HudConfig = HudConfig(),
    val fontPreset: String = "Space Grotesk",
    val uiScale: Float = 1.0f,
    val wingAnimSpeed: Float = 1.0f,
    val wingAnimAmplitude: Float = 1.0f,
    val trailDensity: Float = 1.0f
)

data class GameSettings(
    val tapSensitivity: Float = 1.0f,
    val leftHandedMode: Boolean = false,
    val difficultyMultiplier: Float = 1.0f,
    val vibrationEnabled: Boolean = true,
    val hapticIntensity: Float = 0.8f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val particleIntensity: Float = 1.0f,
    val glowIntensity: Float = 0.85f,
    val motionBlurEnabled: Boolean = true,
    val screenShakeEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val batterySaver: Boolean = false,
    val darkTheme: Boolean = true,
    val highContrast: Boolean = false,
    val largeControls: Boolean = false,
    val visualAudioCues: Boolean = true,
    val showDebugFps: Boolean = false,
    val fullscreenGameplay: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    // 3D Engine & Camera Settings
    val preferredDimension: EngineDimension = EngineDimension.MODE_2D,
    val camera3DMode: Camera3DMode = Camera3DMode.THIRD_PERSON_FOLLOW,
    val camera3DDistance: Float = 1.0f,
    val camera3DAngleDeg: Float = 12f,
    val camera3DFov: Float = 62f,
    val graphics3DQuality: Graphics3DQuality = Graphics3DQuality.HIGH,
    val shadows3DEnabled: Boolean = true,
    val antiAliasing3DEnabled: Boolean = true,
    val bloom3DEnabled: Boolean = true,
    val depthFog3DEnabled: Boolean = true,
    val allowDimensionShift2Dto3D: Boolean = true
)

object BirdCatalog {
    val allBirds: List<BirdCharacter> = listOf(
        BirdCharacter("aero_56", "Aero-56", "Prototype Swift", BirdRarity.COMMON, 0xFF00E5FF, 0xFFFF3D57, WingStyle.CYBER_FIN, EyeStyle.VISOR, AccessoryStyle.NONE, TrailStyle.CYAN_RIBBON, BirdAbility.DASH, 1.0f, 1.0f, "Unlocked by default", 1, 0, "original_arcade"),
        BirdCharacter("pixel_pip", "Pixel Pip", "8-Bit Striker", BirdRarity.COMMON, 0xFF56FF9F, 0xFFFFD166, WingStyle.ORIGAMI, EyeStyle.CLASSIC, AccessoryStyle.NONE, TrailStyle.DOT_PULSE, BirdAbility.DOUBLE_TAP, 0.96f, 1.02f, "Unlocked by default", 1, 0, "original_arcade"),
        BirdCharacter("nothing_dot", "Mono-01", "Dot-Matrix Flyer", BirdRarity.COMMON, 0xFFF5F7FA, 0xFFFF3D57, WingStyle.ORIGAMI, EyeStyle.DOT_MATRIX, AccessoryStyle.ANTENNA, TrailStyle.DOT_PULSE, BirdAbility.GLIDE, 0.94f, 0.98f, "Score 5 in any mode or 25 coins", 1, 25, "minimal"),
        BirdCharacter("bubble_fin", "Bubble Fin", "Trench Glider", BirdRarity.COMMON, 0xFF2DD4BF, 0xFF38BDF8, WingStyle.FEATHER_ARC, EyeStyle.CLASSIC, AccessoryStyle.NONE, TrailStyle.STARDUST, BirdAbility.GLIDE, 0.92f, 0.96f, "50 Coins", 1, 50, "cute"),
        BirdCharacter("crimson_jay", "Crimson Jay", "Turbo Interceptor", BirdRarity.RARE, 0xFFFF3D57, 0xFFFFB300, WingStyle.JET_THRUSTER, EyeStyle.SHARP, AccessoryStyle.SHADES, TrailStyle.PLASMA_FIRE, BirdAbility.FLIGHT_BOOST, 1.05f, 1.06f, "75 Coins", 2, 75, "cinematic"),
        BirdCharacter("neon_spark", "Neon Spark", "Synthwave Runner", BirdRarity.RARE, 0xFFFF2A85, 0xFF00E5FF, WingStyle.CYBER_FIN, EyeStyle.VISOR, AccessoryStyle.SCARF, TrailStyle.CYAN_RIBBON, BirdAbility.DASH, 0.98f, 1.02f, "Reach Level 2 or 100 Coins", 2, 100, "futuristic"),
        BirdCharacter("frost_wing", "Frost Wing", "Prism Glider", BirdRarity.RARE, 0xFF7DD3FC, 0xFFE0F2FE, WingStyle.FEATHER_ARC, EyeStyle.STAR_GLOW, AccessoryStyle.HALO, TrailStyle.STARDUST, BirdAbility.SLOW_MO, 0.95f, 1.0f, "120 Coins", 3, 120, "minimal"),
        BirdCharacter("jester_chirp", "Jester Chirp", "Arcade Trickster", BirdRarity.RARE, 0xFFFBBF24, 0xFFA855F7, WingStyle.FEATHER_ARC, EyeStyle.CLASSIC, AccessoryStyle.CROWN, TrailStyle.RAINBOW_PRISM, BirdAbility.DOUBLE_TAP, 1.0f, 1.03f, "150 Coins", 3, 150, "funny"),
        BirdCharacter("aegis_hawk", "Aegis Hawk", "Bastion Sentinel", BirdRarity.EPIC, 0xFF38BDF8, 0xFF00E676, WingStyle.JET_THRUSTER, EyeStyle.VISOR, AccessoryStyle.ANTENNA, TrailStyle.CYAN_RIBBON, BirdAbility.SHIELD, 1.08f, 1.05f, "Reach Level 4 or 220 Coins", 4, 220, "cinematic"),
        BirdCharacter("chrono_owl", "Chrono Owl", "Timekeeper", BirdRarity.EPIC, 0xFFA855F7, 0xFF22D3EE, WingStyle.ENERGY_WISP, EyeStyle.STAR_GLOW, AccessoryStyle.HALO, TrailStyle.STARDUST, BirdAbility.SLOW_MO, 0.96f, 1.0f, "Reach Level 5 or 260 Coins", 5, 260, "futuristic"),
        BirdCharacter("flux_drifter", "Flux Drifter", "Gravity Weaver", BirdRarity.EPIC, 0xFF818CF8, 0xFFF472B6, WingStyle.ENERGY_WISP, EyeStyle.VISOR, AccessoryStyle.SCARF, TrailStyle.RAINBOW_PRISM, BirdAbility.GRAVITY_INVERT, 0.95f, 1.0f, "Reach Level 6 or 300 Coins", 6, 300, "futuristic"),
        BirdCharacter("phantom_raven", "Phantom Raven", "Shadow Stalker", BirdRarity.EPIC, 0xFF64748B, 0xFFFF3D57, WingStyle.FEATHER_ARC, EyeStyle.SHARP, AccessoryStyle.NONE, TrailStyle.PLASMA_FIRE, BirdAbility.DASH, 1.02f, 1.04f, "340 Coins", 6, 340, "horror"),
        BirdCharacter("solaris_phoenix", "Solaris Phoenix", "Solar Mythic", BirdRarity.LEGENDARY, 0xFFFFB300, 0xFFFF3D57, WingStyle.ENERGY_WISP, EyeStyle.STAR_GLOW, AccessoryStyle.CROWN, TrailStyle.PLASMA_FIRE, BirdAbility.SHIELD, 1.0f, 1.05f, "Reach Level 8 or 500 Coins", 8, 500, "cinematic"),
        BirdCharacter("holo_valkyrie", "Holo Valkyrie", "Quantum Apex", BirdRarity.LEGENDARY, 0xFF00E5FF, 0xFFA855F7, WingStyle.CYBER_FIN, EyeStyle.VISOR, AccessoryStyle.HALO, TrailStyle.RAINBOW_PRISM, BirdAbility.FLIGHT_BOOST, 0.95f, 1.04f, "Reach Level 9 or 600 Coins", 9, 600, "futuristic"),
        BirdCharacter("void_seraph", "Void Seraph", "Dark Dimension Sovereign", BirdRarity.LEGENDARY, 0xFFE11D48, 0xFF00E5FF, WingStyle.ENERGY_WISP, EyeStyle.SHARP, AccessoryStyle.CROWN, TrailStyle.PLASMA_FIRE, BirdAbility.GRAVITY_INVERT, 1.02f, 1.06f, "Reach Level 10 or 750 Coins", 10, 750, "horror"),
        BirdCharacter("studio_56", "Music56 Comet", "Studio Signature", BirdRarity.LEGENDARY, 0xFF00E5FF, 0xFF00E676, WingStyle.JET_THRUSTER, EyeStyle.DOT_MATRIX, AccessoryStyle.SHADES, TrailStyle.RAINBOW_PRISM, BirdAbility.DOUBLE_TAP, 0.98f, 1.03f, "800 Coins or 15 Achievements", 1, 800, "original_arcade")
    )

    fun findById(id: String): BirdCharacter = allBirds.find { it.id == id } ?: allBirds.first()
}
