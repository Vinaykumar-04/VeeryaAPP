package com.example.ui.train

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSessionDraft
import com.example.data.AnatomicalMuscle
import com.example.data.WorkoutLog
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgramBlueprint
import com.example.domain.ProgressionEngine
import com.example.ui.theme.VeeryaTheme
import kotlin.math.roundToInt

/**
 * Zero-scroll Train Hub:
 * - No KG/LBS toggle (reads weightUnit strictly from global Settings).
 * - Always-visible Today's Session Card with crisp single-line readiness summary (never truncated).
 * - Compact IN PROGRESS top banner (Resume / Discard) switching primary CTA to "Resume Active Session".
 * - Clean top-bar Menu button expanding TrainExpandableMenu with smooth backdrop scrim.
 * - Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@Composable
fun TrainHomeScreen(
    activeProgram: ProgramBlueprint?,
    activeSession: ActiveSessionDraft?,
    workouts: List<WorkoutLog>,
    muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot>,
    todayCaloriesBurned: Int,
    onStartTodaySession: () -> Unit,
    onResumeActiveSession: () -> Unit,
    onDiscardActiveSession: () -> Unit,
    onOpenSessionBuilder: () -> Unit,
    onOpenAnatomyHeatmap: () -> Unit,
    onOpenExerciseLibrary: () -> Unit,
    onOpenSplitsCustomizer: () -> Unit,
    onOpenWorkoutHistory: () -> Unit
) {
    val vc = VeeryaTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val autoRec = remember(workouts, activeProgram?.activityLevelKey) {
        val fatigue = ProgressionEngine.compute72HourMuscleFatigue(
            workouts = workouts,
            activityLevelKey = activeProgram?.activityLevelKey ?: "moderately_active"
        )
        ProgressionEngine.generateRecoveryAwareAutoSplit(workouts, fatigue)
    }

    val programName = activeProgram?.name ?: autoRec.title
    val previewMovements: List<Triple<String, String, String>> = remember(activeProgram, autoRec) {
        if (activeProgram != null && activeProgram.exercises.isNotEmpty()) {
            activeProgram.exercises.take(5).map { spec ->
                val muscleLabel = runCatching { AnatomicalMuscle.valueOf(spec.primaryMuscleKey).label }
                    .getOrDefault("Target")
                Triple(spec.displayName, muscleLabel, "${spec.setCount}×${spec.minReps}-${spec.maxReps}")
            }
        } else {
            autoRec.exercises.take(5).map { ex ->
                Triple(ex.name, ex.primaryMuscle.label, "${ex.defaultSets}×${ex.repRangeLabel}")
            }
        }
    }

    val avgFreshness = remember(muscleReadiness, activeProgram, autoRec) {
        val targetMuscles = if (activeProgram != null) {
            activeProgram.exercises.mapNotNull { runCatching { AnatomicalMuscle.valueOf(it.primaryMuscleKey) }.getOrNull() }
        } else {
            autoRec.recoveredMuscles
        }
        if (targetMuscles.isEmpty()) 100
        else targetMuscles.map { muscleReadiness[it]?.freshnessPercent ?: 100 }.average().roundToInt().coerceIn(0, 100)
    }
    val readinessWord = when {
        avgFreshness >= 80 -> "Ready"
        avgFreshness >= 50 -> "Primed"
        else -> "Recover"
    }
    val movementCount = activeProgram?.exercises?.size ?: autoRec.exercises.size
    val crispReadinessSummary = "$avgFreshness% recovered · $movementCount movements · $readinessWord"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 104.dp)
            .navigationBarsPadding()
    ) {
        // ZERO-SCROLL PRIMARY HUB COLUMN
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar: Train title + Tap-to-Expand Menu Button (NO KG/LBS pill)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Train",
                        color = vc.foreground,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = if (todayCaloriesBurned > 0) "$todayCaloriesBurned kcal burned today" else "Progressive hypertrophy & readiness",
                        color = vc.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (menuExpanded) vc.accent else vc.surfaceElevated,
                    border = BorderStroke(1.dp, if (menuExpanded) vc.accent else vc.border),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { menuExpanded = !menuExpanded }
                        .testTag("train_menu_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (menuExpanded) Icons.Rounded.Close else Icons.Rounded.Menu,
                            contentDescription = if (menuExpanded) "Close Train menu" else "Open Train menu",
                            tint = if (menuExpanded) vc.onAccent else vc.foreground,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (menuExpanded) "Close" else "Menu",
                            color = if (menuExpanded) vc.onAccent else vc.foreground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Compact IN PROGRESS Top Banner (Resume + Discard)
            if (activeSession != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("train_in_progress_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "IN PROGRESS",
                                color = vc.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${activeSession.title} · ${activeSession.totalCompletedSets} sets logged",
                                color = vc.foreground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = vc.surfaceElevated,
                                border = BorderStroke(1.dp, vc.border),
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onDiscardActiveSession)
                                    .testTag("train_banner_discard_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Discard active session",
                                        tint = vc.dangerText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Discard",
                                        color = vc.dangerText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = vc.accent,
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onResumeActiveSession)
                                    .testTag("train_banner_resume_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = "Resume",
                                        color = vc.onAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // PRIMARY FOCUS — TODAY'S SESSION CARD (Always Visible, fits cleanly with zero scroll)
            Surface(
                shape = RoundedCornerShape(vc.cardCornerRadius),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("train_todays_session_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vc.accentSoft,
                                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.40f))
                            ) {
                                Text(
                                    text = if (activeSession != null) "ACTIVE SESSION" else "TODAY'S SESSION",
                                    color = vc.accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Text(
                                text = if (activeProgram?.isHiitMode == true) {
                                    "${activeProgram.hiitWorkSeconds}s / ${activeProgram.hiitRestSeconds}s HIIT"
                                } else {
                                    "~${activeProgram?.sessionMinutes ?: autoRec.estimatedMinutes} min"
                                },
                                color = vc.muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Active split / program name
                        Text(
                            text = activeSession?.title ?: programName,
                            color = vc.foreground,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Crisp single-line readiness summary (never truncated with ...)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = crispReadinessSummary,
                                color = vc.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("train_readiness_summary")
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Compact movement preview (strictly fits without scrolling)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            previewMovements.forEachIndexed { idx, (name, muscle, prescription) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(vc.surfaceField)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(vc.accentSoft)
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                color = vc.accent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = name,
                                                color = vc.foreground,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = muscle,
                                                color = vc.muted,
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Text(
                                        text = prescription,
                                        color = vc.muted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Primary CTA — switches cleanly to "Resume Active Session" when IN PROGRESS (no duplicate start button)
                    Button(
                        onClick = {
                            if (activeSession != null) onResumeActiveSession() else onStartTodaySession()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("train_primary_session_cta")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = if (activeSession != null) "Resume active session" else "Start today's session",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activeSession != null) "Resume Active Session" else "Start Today's Session",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // TAP-TO-EXPAND MENU OVERLAY + BACKDROP SCRIM (`TrainExpandableMenu`)
        TrainExpandableMenu(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            onOpenSessionBuilder = {
                menuExpanded = false
                onOpenSessionBuilder()
            },
            onOpenAnatomyHeatmap = {
                menuExpanded = false
                onOpenAnatomyHeatmap()
            },
            onOpenExerciseLibrary = {
                menuExpanded = false
                onOpenExerciseLibrary()
            },
            onOpenSplitsCustomizer = {
                menuExpanded = false
                onOpenSplitsCustomizer()
            },
            onOpenWorkoutHistory = {
                menuExpanded = false
                onOpenWorkoutHistory()
            }
        )
    }
}

@Composable
fun TrainExpandableMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpenSessionBuilder: () -> Unit,
    onOpenAnatomyHeatmap: () -> Unit,
    onOpenExerciseLibrary: () -> Unit,
    onOpenSplitsCustomizer: () -> Unit,
    onOpenWorkoutHistory: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(vc.background.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 58.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(vc.cardCornerRadius),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("train_expandable_menu_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TrainMenuRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Session Builder",
                    subtitle = "10-question witty program wizard",
                    testTag = "train_menu_session_builder",
                    onClick = onOpenSessionBuilder
                )
                HorizontalDivider(color = vc.border, thickness = 0.75.dp)
                TrainMenuRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "3D Anatomy Heatmap",
                    subtitle = "Muscle freshness & weekly volume map",
                    testTag = "train_menu_anatomy_heatmap",
                    onClick = onOpenAnatomyHeatmap
                )
                HorizontalDivider(color = vc.border, thickness = 0.75.dp)
                TrainMenuRow(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "Exercise Library",
                    subtitle = "Offline atlas with variation animations",
                    testTag = "train_menu_exercise_library",
                    onClick = onOpenExerciseLibrary
                )
                HorizontalDivider(color = vc.border, thickness = 0.75.dp)
                TrainMenuRow(
                    icon = Icons.Rounded.Tune,
                    title = "Splits & Customizer",
                    subtitle = "PPL, Bro Split, Hybrid, Fat Loss, HIIT & Custom",
                    testTag = "train_menu_splits_customizer",
                    onClick = onOpenSplitsCustomizer
                )
                HorizontalDivider(color = vc.border, thickness = 0.75.dp)
                TrainMenuRow(
                    icon = Icons.Rounded.History,
                    title = "Workout History",
                    subtitle = "Completed sessions, PRs & volume logs",
                    testTag = "train_menu_workout_history",
                    onClick = onOpenWorkoutHistory
                )
            }
        }
    }
}

@Composable
private fun TrainMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = vc.accentSoft,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = vc.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = vc.foreground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = vc.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = vc.muted,
            modifier = Modifier.size(20.dp)
        )
    }
}
