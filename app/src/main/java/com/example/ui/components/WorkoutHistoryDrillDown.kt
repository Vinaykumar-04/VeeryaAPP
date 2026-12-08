package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutLog
import com.example.data.WorkoutSessionSummary
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlin.math.roundToInt

/**
 * Compact Apple-style clickable menu row placed on TrainScreen to keep
 * Today's Split uncluttered while offering instant access to past sessions.
 */
@Composable
fun WorkoutHistoryMenuRow(
    sessionCount: Int,
    totalLoggedExercises: Int,
    latestSessionSummary: WorkoutSessionSummary?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    LumaBentoCard(
        modifier = modifier,
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable {
                    haptics.tap()
                    onClick()
                }
                .testTag("train_workout_history_row")
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(vc.accent.copy(alpha = 0.16f))
                    .border(
                        BorderStroke(1.dp, vc.accent.copy(alpha = 0.35f)),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = "Workout History",
                    tint = vc.accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Workout History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (latestSessionSummary != null) {
                        "Last: ${latestSessionSummary.formattedDate} · ${latestSessionSummary.splitName}"
                    } else {
                        "View completed sessions & exercise logs"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (sessionCount > 0) vc.accentSoft else vc.surfaceField,
                border = BorderStroke(
                    1.dp,
                    if (sessionCount > 0) vc.accent.copy(alpha = 0.35f) else vc.border
                )
            ) {
                Text(
                    text = if (sessionCount == 1) "1 session" else "$sessionCount sessions",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sessionCount > 0) vc.accent else vc.muted,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open Workout History ($totalLoggedExercises exercises)",
                tint = vc.muted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Dedicated drill-down view listing completed workout sessions chronologically.
 * Tapping any session expands its complete exercise, sets, reps, and weight/variation breakdown.
 */
@Composable
fun WorkoutHistoryDrillDownContent(
    sessions: List<WorkoutSessionSummary>,
    weightUnit: String,
    onBack: () -> Unit,
    onLogFirstWorkout: () -> Unit,
    onTryExercise: (WorkoutLog) -> Unit,
    onDeleteWorkout: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"

    var expandedDateKey by remember(sessions.firstOrNull()?.dateKey) {
        mutableStateOf(sessions.firstOrNull()?.dateKey)
    }

    fun formatWeightFromKg(kg: Double): String {
        val display = if (isLbs) kotlin.math.round(kg * 2.20462 * 10.0) / 10.0 else kg
        val txt = if (display % 1.0 == 0.0) display.toInt().toString() else display.toString()
        return "$txt $weightUnit"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Workout History",
            backLabel = "Train",
            onBack = {
                haptics.tap()
                onBack()
            },
            trailing = {
                PillBadge(
                    text = if (sessions.size == 1) "1 Session" else "${sessions.size} Sessions",
                    accentColor = vc.accent
                )
            }
        )

        if (sessions.isEmpty()) {
            MinimalEmptyStateCard(
                icon = Icons.Filled.FitnessCenter,
                title = "No Sessions Logged Yet",
                subtitle = "Complete your first strength, hypertrophy, or calisthenics workout to build your training log.",
                actionLabel = "Log First Workout",
                onAction = {
                    haptics.tap()
                    onLogFirstWorkout()
                },
                actionTestTag = "history_empty_log_button"
            )
        } else {
            val totalSetsAll = remember(sessions) { sessions.sumOf { it.totalSets } }
            val avgDurationMin = remember(sessions) {
                (sessions.sumOf { it.estimatedMinutes }.toDouble() / sessions.size).roundToInt()
            }

            // Compact career summary bar
            LumaBentoCard(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.testTag("workout_history_summary_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HistoryMetricItem(
                        label = "SESSIONS",
                        value = "${sessions.size}",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryMetricItem(
                        label = "TOTAL SETS",
                        value = "$totalSetsAll",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryMetricItem(
                        label = "AVG DURATION",
                        value = "${avgDurationMin}m",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Chronological session list
            sessions.forEach { session ->
                val isExpanded = expandedDateKey == session.dateKey
                val disciplineLabel = when (session.discipline) {
                    TrainingDiscipline.CALISTHENICS -> "Calisthenics"
                    TrainingDiscipline.STRENGTH -> "Strength"
                    else -> "Hypertrophy"
                }
                val disciplineTint = when (session.discipline) {
                    TrainingDiscipline.CALISTHENICS -> vc.cyan
                    TrainingDiscipline.STRENGTH -> vc.accent
                    else -> vc.amber
                }

                LumaBentoCard(
                    accentHighlight = isExpanded,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.testTag("workout_session_card_${session.dateKey}")
                ) {
                    // Clickable session header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp)
                            .clickable {
                                haptics.select()
                                expandedDateKey = if (isExpanded) null else session.dateKey
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = session.formattedDate,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = vc.accent
                                )
                                PillBadge(
                                    text = disciplineLabel,
                                    accentColor = disciplineTint
                                )
                            }
                            Text(
                                text = session.splitName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = vc.muted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "~${session.estimatedMinutes} min",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.muted
                                    )
                                }
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                                Text(
                                    text = "${session.totalSets} sets",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = vc.foreground.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                                Text(
                                    text = if (session.exercises.size == 1) "1 exercise" else "${session.exercises.size} exercises",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(vc.surfaceField),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Collapse session details" else "Expand session details",
                                tint = vc.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Expandable exercise breakdown
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            IosHairlineDivider(insetStart = 0.dp)

                            if (session.totalVolumeKg > 0.0) {
                                val volDisplay = if (isLbs) {
                                    "${(session.totalVolumeKg * 2.20462).roundToInt()} lbs"
                                } else {
                                    "${session.totalVolumeKg.roundToInt()} kg"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(vc.surfaceField.copy(alpha = 0.45f))
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SESSION VOLUME",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vc.muted
                                    )
                                    Text(
                                        text = "$volDisplay · ${session.totalReps} total reps",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = vc.foreground
                                    )
                                }
                                IosHairlineDivider(insetStart = 0.dp)
                            }

                            session.exercises.forEachIndexed { idx, workout ->
                                val matched = remember(workout.exercise) {
                                    WorkoutCatalog.resolveMatch(workout.exercise)
                                }
                                val primaryMuscles = matched.variation.primaryOverride ?: matched.guide.primaryMuscles
                                val secondaryMuscles = matched.variation.secondaryOverride ?: matched.guide.secondaryMuscles

                                val detailLine = when {
                                    workout.holdSeconds > 0 ->
                                        "${workout.sets} sets × ${workout.holdSeconds}s hold"
                                    workout.weight > 0.0 -> {
                                        val e1rmKg = TrainingIntelligence.epleyOneRepMax(workout.weight, workout.reps)
                                        val e1rmVal = if (isLbs) (e1rmKg * 2.20462).roundToInt() else e1rmKg.roundToInt()
                                        "${workout.sets} × ${workout.reps} · ${formatWeightFromKg(workout.weight)} (e1RM $e1rmVal $weightUnit)"
                                    }
                                    else ->
                                        "${workout.sets} sets × ${workout.reps} reps · Bodyweight"
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 66.dp)
                                        .clickable {
                                            haptics.select()
                                            onTryExercise(workout)
                                        }
                                        .testTag("workout_card_${workout.id}")
                                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MuscleSilhouetteDiagram(
                                        primaryMuscles = primaryMuscles,
                                        secondaryMuscles = secondaryMuscles,
                                        showViewLabel = false,
                                        modifier = Modifier.size(width = 38.dp, height = 52.dp)
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = workout.exercise,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = vc.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = detailLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = vc.muted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            haptics.select()
                                            onTryExercise(workout)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("retry_workout_${workout.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Log ${workout.exercise} again",
                                            tint = vc.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            haptics.warning()
                                            onDeleteWorkout(workout.id)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("delete_workout_${workout.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete ${workout.exercise}",
                                            tint = vc.muted,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                if (idx < session.exercises.lastIndex) {
                                    IosHairlineDivider(insetStart = 62.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryMetricItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = vc.foreground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
    }
}
