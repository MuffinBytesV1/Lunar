package com.example.data.preferences

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class LunarOrbStyle(
    val id: String,
    val label: String,
    val emoji: String,
    val accentColor: Color,
    val subtitle: String,
) {
    STAR("star", "Blazing Star", "⭐", Color(0xFFFFB74D), "Solar plasma star with flare spikes"),
    EARTH("earth", "Earth", "🌍", Color(0xFF4FC3F7), "Ocean blue globe with clouds"),
    SATURN("saturn", "Saturn", "🪐", Color(0xFFE6C88A), "Golden gas giant with 3D rings"),
    MARS("mars", "Mars", "🔴", Color(0xFFE5734E), "Rust-red canyon planet & ice cap"),
    JUPITER("jupiter", "Jupiter", "🟠", Color(0xFFD89B6C), "Banded giant with Great Red Spot"),
    NEPTUNE("neptune", "Neptune", "🔵", Color(0xFF5C8DF6), "Deep sapphire ice giant"),
    MOON("moon", "Amber Moon", "🌕", Color(0xFFFFCC80), "Glowing cratered moon"),
    EXOPLANET("exoplanet", "Lava World", "🌋", Color(0xFFFF6D3B), "Obsidian exoplanet with magma veins"),
    CHRISTMAS_MOON("christmas_moon", "Santa Moon", "🎅", Color(0xFF9BE7FF), "Detailed moon wearing a festive Santa hat");

    companion object {
        fun fromId(id: String?): LunarOrbStyle =
            entries.firstOrNull { it.id == id } ?: STAR
    }
}

enum class LunarBackdropTheme(
    val id: String,
    val label: String,
    val emoji: String,
    val previewTop: Color,
    val previewBottom: Color,
) {
    ANDROMEDA("andromeda", "Andromeda Galaxy", "🌌", Color(0xFF141028), Color(0xFF04050B)),
    MILKY_WAY("milky_way", "Milky Way", "✨", Color(0xFF0B1633), Color(0xFF04060E)),
    EXOPLANET_HORIZON("exoplanet", "Exoplanet Horizon", "🪐", Color(0xFF281326), Color(0xFF070912)),
    RAINY_NIGHT("rainy_night", "Rainy Night", "🌧️", Color(0xFF132230), Color(0xFF060A11)),
    AURORA("aurora", "Aurora Sky", "🌿", Color(0xFF072329), Color(0xFF050810)),
    CRIMSON_NEBULA("nebula", "Sunset Nebula", "🌠", Color(0xFF2B1018), Color(0xFF07050A)),
    PURE_OBSIDIAN("obsidian", "OLED Black", "🌑", Color(0xFF08080A), Color(0xFF000000)),
    CHRISTMAS_GALAXIES("christmas_galaxies", "Milky Way & Andromeda", "❄️", Color(0xFF0E1D3D), Color(0xFF040712));

    companion object {
        fun fromId(id: String?): LunarBackdropTheme =
            entries.firstOrNull { it.id == id } ?: ANDROMEDA
    }
}

enum class LunarVfxPreset(
    val id: String,
    val label: String,
    val emoji: String,
) {
    SHOOTING_STARS("meteors", "Shooting Stars", "🌠"),
    WARP_STARS("warp", "Warp Stars", "⚡"),
    COSMIC_FIRE("fire", "Solar Embers", "🔥"),
    RAIN("rain", "Falling Rain", "💧"),
    FIREFLIES("fireflies", "Aura Fireflies", "✨"),
    SNOWFLAKES("snowflakes", "Snowflakes", "❄️"),
    MINIMAL("minimal", "Clean (Low Power)", "🔋");

    companion object {
        fun fromId(id: String?): LunarVfxPreset =
            entries.firstOrNull { it.id == id } ?: SHOOTING_STARS
    }
}

enum class LunarVoiceProfile(
    val id: String,
    val label: String,
    val subtitle: String,
    val rate: Float,
    val pitch: Float,
) {
    CLAUDE_WARM("claude_warm", "Calm & Warm", "Soft, poised conversational cadence", 0.93f, 0.94f),
    BRIGHT_CRISP("bright_crisp", "Bright & Crisp", "Upbeat, articulate & energetic", 1.02f, 1.03f),
    DEEP_STEADY("deep_steady", "Deep & Steady", "Grounded, measured & clear", 0.90f, 0.84f);

    companion object {
        fun fromId(id: String?): LunarVoiceProfile =
            entries.firstOrNull { it.id == id } ?: CLAUDE_WARM
    }
}

@Immutable
data class LunarVisualState(
    val orbStyle: LunarOrbStyle = LunarOrbStyle.STAR,
    val backdropTheme: LunarBackdropTheme = LunarBackdropTheme.ANDROMEDA,
    val vfxPreset: LunarVfxPreset = LunarVfxPreset.SHOOTING_STARS,
    val desktopWindowMode: Boolean = false,
)
