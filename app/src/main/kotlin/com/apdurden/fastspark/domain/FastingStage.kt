package com.apdurden.fastspark.domain

enum class FastingStage(
    val id: String,
    val startHour: Int,
    val title: String,
    val shortTitle: String,
    val tagline: String,
    val encouragement: String,
    val accentHex: Long,
) {
    DIGESTING(
        id = "digesting",
        startHour = 0,
        title = "Digesting",
        shortTitle = "Digest",
        tagline = "Settling in as your body finishes absorbing your last meal.",
        encouragement = "Great start! Sip some water or herbal tea to cruise smoothly.",
        accentHex = 0xFFFF8A50,
    ),
    BLOOD_SUGAR_DROP(
        id = "blood_sugar_drop",
        startHour = 4,
        title = "Blood Sugar Drop",
        shortTitle = "Steady",
        tagline = "Blood sugar and insulin are easing down toward baseline.",
        encouragement = "Steady energy incoming — your spark is warming up nicely!",
        accentHex = 0xFFFFB300,
    ),
    FAT_BURNING(
        id = "fat_burning",
        startHour = 12,
        title = "Fat Burning",
        shortTitle = "Fat Burn",
        tagline = "Glycogen is tapering off and your body switches toward fat fuel.",
        encouragement = "Fuel switch activated! You're in the fat-burning groove.",
        accentHex = 0xFFFF5E5B,
    ),
    KETOSIS(
        id = "ketosis",
        startHour = 16,
        title = "Ketosis",
        shortTitle = "Ketosis",
        tagline = "Ketone production rises, supporting crisp focus and clean energy.",
        encouragement = "Clarity zone unlocked! Stay hydrated and enjoy the momentum.",
        accentHex = 0xFF8E54E9,
    ),
    AUTOPHAGY(
        id = "autophagy",
        startHour = 24,
        title = "Autophagy",
        shortTitle = "Autophagy",
        tagline = "Deep cellular renewal and clean-up pathways ramp up.",
        encouragement = "24+ hours! Cellular renewal mode unlocked — listen to your body.",
        accentHex = 0xFF00B894,
    );

    val startMillis: Long
        get() = startHour * MILLIS_PER_HOUR

    fun nextStage(): FastingStage? {
        val nextIndex = ordinal + 1
        return entries.getOrNull(nextIndex)
    }

    fun millisUntilNextStage(elapsedMillis: Long): Long? {
        val next = nextStage() ?: return null
        return (next.startMillis - elapsedMillis).coerceAtLeast(0L)
    }

    fun progressWithinStage(elapsedMillis: Long): Float {
        val next = nextStage() ?: return 1f
        val span = (next.startMillis - startMillis).coerceAtLeast(1L)
        return ((elapsedMillis - startMillis).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    companion object {
        const val MILLIS_PER_HOUR: Long = 3_600_000L

        fun forElapsedMillis(elapsedMillis: Long): FastingStage {
            val safeElapsed = elapsedMillis.coerceAtLeast(0L)
            return entries.lastOrNull { safeElapsed >= it.startMillis } ?: DIGESTING
        }
    }
}
