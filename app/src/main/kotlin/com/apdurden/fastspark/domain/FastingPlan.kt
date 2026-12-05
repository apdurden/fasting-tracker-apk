package com.apdurden.fastspark.domain

data class FastingPlanPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val durationMinutes: Int,
    val isCustom: Boolean = false,
) {
    val durationHours: Int
        get() = durationMinutes / 60
}

object FastingPlans {
    const val CUSTOM_PLAN_ID = "custom"
    const val MIN_CUSTOM_MINUTES = 60
    const val MAX_CUSTOM_MINUTES = 72 * 60

    val presets: List<FastingPlanPreset> = listOf(
        FastingPlanPreset(
            id = "14_10",
            label = "14:10",
            subtitle = "Gentle daily rhythm",
            durationMinutes = 14 * 60,
        ),
        FastingPlanPreset(
            id = "16_8",
            label = "16:8",
            subtitle = "Classic sweet spot",
            durationMinutes = 16 * 60,
        ),
        FastingPlanPreset(
            id = "18_6",
            label = "18:6",
            subtitle = "Deep fat-burn boost",
            durationMinutes = 18 * 60,
        ),
        FastingPlanPreset(
            id = "20_4",
            label = "20:4",
            subtitle = "Warrior focus window",
            durationMinutes = 20 * 60,
        ),
        FastingPlanPreset(
            id = "24_0",
            label = "24h",
            subtitle = "Full-day reset",
            durationMinutes = 24 * 60,
        ),
    )

    fun customPreset(durationMinutes: Int): FastingPlanPreset {
        val clamped = durationMinutes.coerceIn(MIN_CUSTOM_MINUTES, MAX_CUSTOM_MINUTES)
        val hours = clamped / 60
        val mins = clamped % 60
        val label = if (mins == 0) "${hours}h Custom" else "${hours}h ${mins}m"
        return FastingPlanPreset(
            id = CUSTOM_PLAN_ID,
            label = label,
            subtitle = "Tailored to your day",
            durationMinutes = clamped,
            isCustom = true,
        )
    }

    fun resolve(planId: String, customDurationMinutes: Int): FastingPlanPreset {
        if (planId == CUSTOM_PLAN_ID) {
            return customPreset(customDurationMinutes)
        }
        return presets.firstOrNull { it.id == planId } ?: presets[1]
    }
}
