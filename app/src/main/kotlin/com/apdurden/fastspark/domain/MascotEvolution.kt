package com.apdurden.fastspark.domain

enum class MascotEvolution(
    val minStreakDays: Int,
    val displayName: String,
    val tagline: String,
    val bodyHex: Long,
    val coreHex: Long,
    val auraHex: Long,
) {
    TINY_SPARK(
        minStreakDays = 0,
        displayName = "Tiny Spark",
        tagline = "A curious little ember ready to catch fire!",
        bodyHex = 0xFFFF7A59,
        coreHex = 0xFFFFE082,
        auraHex = 0xFFFFB74D,
    ),
    COZY_FLAME(
        minStreakDays = 3,
        displayName = "Cozy Flame",
        tagline = "3-day streak unlocked — glowing bright and steady!",
        bodyHex = 0xFFFF5E5B,
        coreHex = 0xFFFFEA70,
        auraHex = 0xFFFF9A76,
    ),
    SUNBEAM_BUDDY(
        minStreakDays = 7,
        displayName = "Sunbeam Buddy",
        tagline = "7-day streak unlocked — radiating pure solar energy!",
        bodyHex = 0xFFFF9800,
        coreHex = 0xFFFFF59D,
        auraHex = 0xFFFFD54F,
    ),
    STARLIGHT_GUARDIAN(
        minStreakDays = 14,
        displayName = "Starlight Guardian",
        tagline = "14-day streak unlocked — crowned in aurora light!",
        bodyHex = 0xFF7C4DFF,
        coreHex = 0xFFB3E5FC,
        auraHex = 0xFFE040FB,
    ),
    COSMIC_PHOENIX(
        minStreakDays = 30,
        displayName = "Cosmic Phoenix",
        tagline = "30-day streak unlocked — legendary winged radiance!",
        bodyHex = 0xFF00BFA5,
        coreHex = 0xFFFFF176,
        auraHex = 0xFFFF4081,
    );

    fun nextEvolution(): MascotEvolution? = entries.getOrNull(ordinal + 1)

    companion object {
        fun forStreak(streakDays: Int): MascotEvolution {
            val safeStreak = streakDays.coerceAtLeast(0)
            return entries.lastOrNull { safeStreak >= it.minStreakDays } ?: TINY_SPARK
        }
    }
}

enum class MascotMood {
    RESTING,
    FASTING_CALM,
    FASTING_ENERGIZED,
    FASTING_RADIANT,
    CELEBRATING,
    GRACE_SHIELD,
}
