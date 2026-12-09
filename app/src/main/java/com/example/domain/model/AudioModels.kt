package com.example.domain.model

enum class AudioCategory(val id: String, val label: String) {
    BIRD("bird", "Bird Events"),
    GAMEPLAY("gameplay", "Gameplay Events"),
    STATES("states", "Game States"),
    INTERFACE("interface", "Interface"),
    ENVIRONMENT("environment", "Environment"),
    MUSIC("music", "Music")
}

enum class AudioSlot(
    val id: String,
    val label: String,
    val category: AudioCategory,
    val defaultLoop: Boolean = false,
    val priority: Int = 5
) {
    // BIRD EVENTS (11)
    BIRD_TAP("bird_tap", "Bird Tap Sound", AudioCategory.BIRD, priority = 8),
    BIRD_FLAP("bird_flap", "Bird Flap Sound", AudioCategory.BIRD, priority = 7),
    SECOND_TAP("second_tap", "Second Tap Sound", AudioCategory.BIRD, priority = 8),
    FLYING("flying", "Flying Sound", AudioCategory.BIRD, defaultLoop = false, priority = 3),
    COLLISION("collision", "Collision Sound", AudioCategory.BIRD, priority = 10),
    OBSTACLE_TOUCH("obstacle_touch", "Obstacle Touch Sound", AudioCategory.BIRD, priority = 9),
    FALLING("falling", "Falling Sound", AudioCategory.BIRD, priority = 6),
    LANDING("landing", "Landing Sound", AudioCategory.BIRD, priority = 7),
    BOOST("boost", "Boost Sound", AudioCategory.BIRD, priority = 9),
    SHIELD("shield", "Shield Sound", AudioCategory.BIRD, priority = 9),
    SPECIAL_ABILITY("special_ability", "Special Ability Sound", AudioCategory.BIRD, priority = 9),

    // GAMEPLAY EVENTS (12)
    GAME_START("game_start", "Game Start", AudioCategory.GAMEPLAY, priority = 9),
    COUNTDOWN("countdown", "Countdown", AudioCategory.GAMEPLAY, priority = 8),
    SCORE_INCREASE("score_increase", "Score Increase", AudioCategory.GAMEPLAY, priority = 8),
    PERFECT_PASS("perfect_pass", "Perfect Pass", AudioCategory.GAMEPLAY, priority = 9),
    COMBO("combo", "Combo", AudioCategory.GAMEPLAY, priority = 8),
    COIN_COLLECTION("coin_collection", "Coin Collection", AudioCategory.GAMEPLAY, priority = 8),
    BONUS_REWARD("bonus_reward", "Bonus Reward", AudioCategory.GAMEPLAY, priority = 8),
    NEW_HIGH_SCORE("new_high_score", "New High Score", AudioCategory.GAMEPLAY, priority = 10),
    ACHIEVEMENT_UNLOCK("achievement_unlock", "Achievement Unlock", AudioCategory.GAMEPLAY, priority = 10),
    MISSION_COMPLETE("mission_complete", "Mission Complete", AudioCategory.GAMEPLAY, priority = 9),
    LEVEL_COMPLETE("level_complete", "Level Complete", AudioCategory.GAMEPLAY, priority = 10),
    CHECKPOINT("checkpoint", "Checkpoint", AudioCategory.GAMEPLAY, priority = 8),
    PORTAL_TRANSITION("portal_transition", "Portal Transition", AudioCategory.GAMEPLAY, priority = 9),

    // GAME STATES (7)
    GAME_OVER("game_over", "Game Over", AudioCategory.STATES, priority = 10),
    RESTART("restart", "Restart", AudioCategory.STATES, priority = 8),
    PAUSE("pause", "Pause", AudioCategory.STATES, priority = 7),
    RESUME("resume", "Resume", AudioCategory.STATES, priority = 7),
    VICTORY("victory", "Victory", AudioCategory.STATES, priority = 10),
    DEFEAT("defeat", "Defeat", AudioCategory.STATES, priority = 10),
    BOSS_ENCOUNTER("boss_encounter", "Boss Encounter", AudioCategory.STATES, priority = 10),

    // INTERFACE (9)
    UI_BUTTON_CLICK("ui_click", "Button Click", AudioCategory.INTERFACE, priority = 4),
    UI_BUTTON_HOVER("ui_hover", "Button Hover", AudioCategory.INTERFACE, priority = 2),
    UI_MENU_OPEN("ui_menu_open", "Menu Open", AudioCategory.INTERFACE, priority = 5),
    UI_MENU_CLOSE("ui_menu_close", "Menu Close", AudioCategory.INTERFACE, priority = 5),
    UI_TAB_SWITCH("ui_tab_switch", "Tab Switch", AudioCategory.INTERFACE, priority = 4),
    UI_POPUP("ui_popup", "Popup", AudioCategory.INTERFACE, priority = 6),
    UI_NOTIFICATION("ui_notification", "Notification", AudioCategory.INTERFACE, priority = 6),
    UI_TOGGLE("ui_toggle", "Toggle", AudioCategory.INTERFACE, priority = 4),
    UI_ERROR("ui_error", "Error", AudioCategory.INTERFACE, priority = 7),

    // ENVIRONMENT (8)
    ENV_WIND("env_wind", "Wind", AudioCategory.ENVIRONMENT, defaultLoop = true, priority = 2),
    ENV_RAIN("env_rain", "Rain", AudioCategory.ENVIRONMENT, defaultLoop = true, priority = 2),
    ENV_THUNDER("env_thunder", "Thunder", AudioCategory.ENVIRONMENT, priority = 7),
    ENV_FOREST("env_forest", "Forest", AudioCategory.ENVIRONMENT, defaultLoop = true, priority = 2),
    ENV_NIGHT("env_night", "Night", AudioCategory.ENVIRONMENT, defaultLoop = true, priority = 2),
    ENV_WATER("env_water", "Water", AudioCategory.ENVIRONMENT, defaultLoop = true, priority = 2),
    ENV_SPACE("env_space", "Space", AudioCategory.ENVIRONMENT, defaultLoop = true, priority = 2),
    ENV_AMBIENT("env_ambient", "Ambient Effects", AudioCategory.ENVIRONMENT, defaultLoop = true, priority = 2),

    // MUSIC (7)
    MUSIC_MENU("music_menu", "Main Menu Music", AudioCategory.MUSIC, defaultLoop = true, priority = 1),
    MUSIC_CLASSIC("music_classic", "Classic Mode Music", AudioCategory.MUSIC, defaultLoop = true, priority = 1),
    MUSIC_ENDLESS("music_endless", "Endless Mode Music", AudioCategory.MUSIC, defaultLoop = true, priority = 1),
    MUSIC_BOSS("music_boss", "Boss Music", AudioCategory.MUSIC, defaultLoop = true, priority = 1),
    MUSIC_GAME_OVER("music_game_over", "Game Over Music", AudioCategory.MUSIC, defaultLoop = false, priority = 1),
    MUSIC_VICTORY("music_victory", "Victory Music", AudioCategory.MUSIC, defaultLoop = false, priority = 1),
    MUSIC_CUSTOM("music_custom", "Custom Background Music", AudioCategory.MUSIC, defaultLoop = true, priority = 1)
}

enum class AudioPresetId(val id: String, val label: String) {
    ORIGINAL_ARCADE("original_arcade", "Original Arcade"),
    FUNNY("funny", "Funny"),
    CUTE("cute", "Cute"),
    HORROR("horror", "Horror"),
    CINEMATIC("cinematic", "Cinematic"),
    FUTURISTIC("futuristic", "Futuristic"),
    MINIMAL("minimal", "Minimal"),
    CUSTOM("custom", "Custom")
}

data class AudioSlotConfig(
    val slotId: String,
    val customFilePath: String? = null,
    val customFileName: String? = null,
    val volume: Float = 1.0f,
    val muted: Boolean = false,
    val loop: Boolean = false,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val trimStartRatio: Float = 0.0f,
    val trimEndRatio: Float = 1.0f,
    val fadeInSec: Float = 0.0f,
    val fadeOutSec: Float = 0.0f,
    val stereoPan: Float = 0.0f,
    val randomVariation: Boolean = false,
    val waveformPeaks: List<Float> = emptyList()
)

data class AudioProfile(
    val id: String,
    val name: String,
    val basePreset: AudioPresetId = AudioPresetId.ORIGINAL_ARCADE,
    val masterVolume: Float = 0.9f,
    val categoryVolumes: Map<String, Float> = AudioCategory.entries.associate { it.id to 0.9f },
    val duckingEnabled: Boolean = true,
    val overlapPreventionEnabled: Boolean = true,
    val slots: Map<String, AudioSlotConfig> = emptyMap()
) {
    companion object {
        fun builtInPresets(): List<AudioProfile> = AudioPresetId.entries.map { preset ->
            AudioProfile(
                id = preset.id,
                name = preset.label,
                basePreset = preset,
                slots = AudioSlot.entries.associate { slot ->
                    slot.id to AudioSlotConfig(
                        slotId = slot.id,
                        loop = slot.defaultLoop
                    )
                }
            )
        }
    }
}
