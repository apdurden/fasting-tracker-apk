package com.apdurden.fastspark.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apdurden.fastspark.domain.BadgeId
import com.apdurden.fastspark.domain.BadgeProgress
import com.apdurden.fastspark.domain.GamificationEngine
import com.apdurden.fastspark.domain.MascotEvolution
import com.apdurden.fastspark.domain.MascotMood
import com.apdurden.fastspark.domain.StreakSummary
import com.apdurden.fastspark.ui.FastSparkUiState
import com.apdurden.fastspark.ui.components.MascotCompanion
import com.apdurden.fastspark.ui.theme.FastSparkTheme
import com.apdurden.fastspark.ui.theme.GraceFrost

@Composable
fun BadgesScreen(
    uiState: FastSparkUiState,
    onOpenGraceDaySheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Companion & Badges",
            style = MaterialTheme.typography.headlineMedium,
        )

        // XP & Level Progress Card
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "LEVEL ${uiState.levelProgress.level}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = uiState.levelProgress.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${uiState.levelProgress.totalXp} XP",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { uiState.levelProgress.progressFraction },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                )

                Text(
                    text = "${uiState.levelProgress.xpIntoLevel} / ${uiState.levelProgress.xpForNextLevel} XP to Level ${uiState.levelProgress.level + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }
        }

        // Companion Evolution Track Card
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MascotCompanion(
                        evolution = uiState.mascotEvolution,
                        mood = uiState.mascotMood,
                        size = 86.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = uiState.mascotEvolution.displayName,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = uiState.mascotEvolution.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val nextEvo = uiState.mascotEvolution.nextEvolution()
                        if (nextEvo != null) {
                            val daysLeft = (nextEvo.minStreakDays - uiState.streakSummary.currentStreakDays).coerceAtLeast(1)
                            Text(
                                text = "$daysLeft more streak day${if (daysLeft == 1) "" else "s"} to evolve into ${nextEvo.displayName}!",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Text(
                                text = "Max evolution reached — legendary!",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                // Horizontal Evolution Roadmap
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MascotEvolution.entries.forEach { evo ->
                        val isCurrent = evo == uiState.mascotEvolution
                        val isReached = evo.ordinal <= uiState.highestUnlockedMascot.ordinal
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = if (isCurrent) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null,
                            modifier = Modifier.width(106.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .alpha(if (isReached || isCurrent) 1f else 0.45f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                MascotCompanion(
                                    evolution = evo,
                                    mood = if (isCurrent) MascotMood.FASTING_ENERGIZED else MascotMood.RESTING,
                                    size = 52.dp,
                                )
                                Text(
                                    text = evo.displayName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (evo.minStreakDays == 0) "Start" else "${evo.minStreakDays}d streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Streak Freeze Vault Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GraceFrost.copy(alpha = 0.12f),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onOpenGraceDaySheet),
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(GraceFrost.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = GraceFrost,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Grace Day Vault · ${uiState.availableFreezes}/${GamificationEngine.MAX_STORED_FREEZES}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    val progressToNextShield = uiState.streakSummary.currentStreakDays % GamificationEngine.STREAK_DAYS_PER_EARNED_FREEZE
                    Text(
                        text = if (uiState.availableFreezes >= GamificationEngine.MAX_STORED_FREEZES) {
                            "Shield vault is full!"
                        } else {
                            "${GamificationEngine.STREAK_DAYS_PER_EARNED_FREEZE - progressToNextShield} streak days until your next free shield"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = onOpenGraceDaySheet) {
                    Text("Manage")
                }
            }
        }

        // Badges Header
        val unlockedCount = uiState.badges.count { it.unlocked }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Milestone Badges",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "$unlockedCount / ${uiState.badges.size} unlocked",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // 2-Column Badges Grid
        val rows = uiState.badges.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { badge ->
                    BadgeTile(badge = badge, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun BadgeTile(
    badge: BadgeProgress,
    modifier: Modifier = Modifier,
) {
    val icon = badgeIcon(badge.id)
    val accent = badgeAccent(badge.id)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (badge.unlocked) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        tonalElevation = if (badge.unlocked) 2.dp else 0.dp,
        border = if (badge.unlocked) BorderStroke(1.dp, accent.copy(alpha = 0.4f)) else null,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (badge.unlocked) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (badge.unlocked) icon else Icons.Rounded.Lock,
                    contentDescription = badge.title,
                    tint = if (badge.unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(24.dp),
                )
            }

            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )

            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
            )

            if (badge.unlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Unlocked",
                        tint = accent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Unlocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { badge.progressFraction },
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Text(
                        text = "${badge.currentValue} / ${badge.targetValue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun badgeIcon(id: BadgeId): ImageVector = when (id) {
    BadgeId.FIRST_SPARK -> Icons.Rounded.AutoAwesome
    BadgeId.THREE_DAY_FLAME -> Icons.Rounded.LocalFireDepartment
    BadgeId.WEEK_WARRIOR -> Icons.Rounded.Stars
    BadgeId.FORTNIGHT_STARLIGHT -> Icons.Rounded.WorkspacePremium
    BadgeId.PHOENIX_THIRTY -> Icons.Rounded.EmojiEvents
    BadgeId.FAT_BURNER -> Icons.Rounded.Bolt
    BadgeId.KETOSIS_CLUB -> Icons.Rounded.AutoAwesome
    BadgeId.AUTOPHAGY_ACE -> Icons.Rounded.Shield
    BadgeId.FIFTY_HOURS -> Icons.Rounded.Stars
    BadgeId.CONSISTENCY_PRO -> Icons.Rounded.EmojiEvents
}

private fun badgeAccent(id: BadgeId): Color = when (id) {
    BadgeId.FIRST_SPARK -> Color(0xFFFF7043)
    BadgeId.THREE_DAY_FLAME -> Color(0xFFFF5E5B)
    BadgeId.WEEK_WARRIOR -> Color(0xFFFFA000)
    BadgeId.FORTNIGHT_STARLIGHT -> Color(0xFF7C4DFF)
    BadgeId.PHOENIX_THIRTY -> Color(0xFF00BFA5)
    BadgeId.FAT_BURNER -> Color(0xFFFF6D00)
    BadgeId.KETOSIS_CLUB -> Color(0xFF8E54E9)
    BadgeId.AUTOPHAGY_ACE -> Color(0xFF00B894)
    BadgeId.FIFTY_HOURS -> Color(0xFF29B6F6)
    BadgeId.CONSISTENCY_PRO -> Color(0xFFEC407A)
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BadgesScreenPreview() {
    val streak = StreakSummary(
        currentStreakDays = 7,
        longestStreakDays = 7,
        isTodayCompleted = true,
        isTodayFrozen = false,
        streakAtRisk = false,
        completedDates = emptySet(),
        partialOnlyDates = emptySet(),
        frozenDates = emptySet(),
    )
    FastSparkTheme(dynamicColor = false) {
        BadgesScreen(
            uiState = FastSparkUiState(
                streakSummary = streak,
                availableFreezes = 2,
                levelProgress = GamificationEngine.calculateLevelProgress(490),
                badges = GamificationEngine.evaluateBadges(emptyList(), streak),
                mascotEvolution = MascotEvolution.SUNBEAM_BUDDY,
                highestUnlockedMascot = MascotEvolution.SUNBEAM_BUDDY,
            ),
            onOpenGraceDaySheet = {},
        )
    }
}
