package com.example.ui.train

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSessionDraft
import com.example.data.AnatomicalMuscle
import com.example.data.AppCustomization
import com.example.data.DateUtils
import com.example.data.QuoteScreenContext
import com.example.data.ScheduleWittyQuotes
import com.example.data.UserScheduleContext
import com.example.data.WorkoutLog
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgramBlueprint
import com.example.domain.ProgressionEngine
import com.example.ui.components.rememberLiveClockSnapshot
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlin.math.roundToInt

/**
 * Sketch-Matched Train Hub:
 * - No KG/LBS toggle (reads weightUnit strictly from global Settings).
 * - Top Header: Bold "Train." + rotating witty quote + compact top-right "Library" pill.
 * - Optional IN PROGRESS banner (Resume / Discard) switching primary CTA to "Resume Active Session".
 * - TODAY'S SESSION primary focal card: 3 numbered preview exercises with "+N" overflow badge on row 3
 *   and full-width glossy accent CTA ("Start The Session" / "Resume Active Session").
 * - OTHER MENUS section: clean "Session Builder" row with curved-arrow icon + "Splits & Customizer" & "Workout History".
 * - HEATMAP card: "Muscle Readiness" with live 3D AnatomyFigureCanvas preview opening MuscleAnatomyHeatmapScreen.
 * - Strictly bound to VeeryaTheme.colors (zero hardcoded colors).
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
    onOpenWorkoutHistory: () -> Unit,
    customization: AppCustomization = AppCustomization()
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val clock = rememberLiveClockSnapshot()
    var quoteCycle by remember(clock.hourOfDay, clock.dateKey) { mutableIntStateOf(0) }

    val todayKey = clock.dateKey
    val todayCompletedWorkouts = remember(workouts, todayKey) {
        workouts.filter { it.date == todayKey }
    }
    val isDoneForToday = activeSession == null && todayCompletedWorkouts.isNotEmpty()

    val scheduleContext = remember(customization) { UserScheduleContext.from(customization) }
    val dailyQuote = remember(clock, workouts.size, scheduleContext, quoteCycle) {
        ScheduleWittyQuotes.quoteFor(
            context = QuoteScreenContext.TRAIN,
            hourOfDay = clock.hourOfDay,
            minuteOfDay = clock.minuteOfDay,
            dateKey = clock.dateKey,
            schedule = scheduleContext,
            cycleOffset = quoteCycle + workouts.size
        ).text
    }

    val autoRec = remember(workouts, activeProgram?.activityLevelKey) {
        val fatigue = ProgressionEngine.compute72HourMuscleFatigue(
            workouts = workouts,
            activityLevelKey = activeProgram?.activityLevelKey ?: "moderately_active"
        )
        ProgressionEngine.generateRecoveryAwareAutoSplit(workouts, fatigue)
    }

    val sessionTitle = activeSession?.title ?: activeProgram?.name ?: autoRec.title
    val allMovements: List<Pair<String, String>> = remember(activeSession, activeProgram, autoRec) {
        when {
            activeSession != null && activeSession.exercises.isNotEmpty() -> {
                activeSession.exercises.map { ex ->
                    val muscleLabel = runCatching { AnatomicalMuscle.valueOf(ex.primaryMuscleKey).label }
                        .getOrDefault("Target")
                    ex.displayName to muscleLabel
                }
            }
            activeProgram != null && activeProgram.exercises.isNotEmpty() -> {
                activeProgram.exercises.map { spec ->
                    val muscleLabel = runCatching { AnatomicalMuscle.valueOf(spec.primaryMuscleKey).label }
                        .getOrDefault("Target")
                    spec.displayName to muscleLabel
                }
            }
            else -> {
                autoRec.exercises.map { ex -> ex.name to ex.primaryMuscle.label }
            }
        }
    }
    val previewThree = remember(allMovements) { allMovements.take(3) }
    val overflowCount = (allMovements.size - 3).coerceAtLeast(0)

    val avgFreshness = remember(muscleReadiness, activeProgram, autoRec) {
        val targetMuscles = if (activeProgram != null) {
            activeProgram.exercises.mapNotNull { runCatching { AnatomicalMuscle.valueOf(it.primaryMuscleKey) }.getOrNull() }
        } else {
            autoRec.recoveredMuscles
        }
        if (targetMuscles.isEmpty()) 100
        else targetMuscles.map { muscleReadiness[it]?.freshnessPercent ?: 100 }.average().roundToInt().coerceIn(0, 100)
    }

    val topReadyMuscles = remember(muscleReadiness) {
        muscleReadiness.values
            .sortedByDescending { it.freshnessPercent }
            .take(3)
    }
    val highlightMuscle = topReadyMuscles.firstOrNull()?.muscle ?: AnatomicalMuscle.MID_CHEST

    val glossyAccentBrush = remember(vc.onAccent, vc.accent, vc.foreground) {
        Brush.verticalGradient(
            colors = listOf(
                vc.onAccent.copy(alpha = 0.22f),
                vc.accent.copy(alpha = 0f),
                vc.foreground.copy(alpha = 0.14f)
            )
        )
    }
    val glossyTopRimBrush = remember(vc.onAccent) {
        Brush.horizontalGradient(
            colors = listOf(
                vc.onAccent.copy(alpha = 0.10f),
                vc.onAccent.copy(alpha = 0.45f),
                vc.onAccent.copy(alpha = 0.10f)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ═══ TOP HEADER: Bold "Train." + Witty Quote + Top-Right "Library" Pill ═══
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Train.",
                    color = vc.foreground,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                    modifier = Modifier.testTag("train_header_title")
                )
                Text(
                    text = dailyQuote,
                    color = vc.muted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.tap()
                            quoteCycle += 1
                        }
                        .testTag("train_witty_quote")
                )
                if (todayCaloriesBurned > 0) {
                    Text(
                        text = "$todayCaloriesBurned kcal burned today",
                        color = vc.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenExerciseLibrary)
                    .testTag("train_open_library_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = "Open Exercise Library",
                        tint = vc.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Library",
                        color = vc.foreground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ═══ IN PROGRESS BANNER (Resume / Discard) ═══
        if (activeSession != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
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
                            shape = RoundedCornerShape(12.dp),
                            color = vc.surfaceElevated,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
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
                            shape = RoundedCornerShape(12.dp),
                            color = vc.accent,
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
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

        // ═══ TODAY'S SESSION — MINIMIZED DONE CARD OR PRIMARY FOCAL CARD ═══
        if (isDoneForToday) {
            Surface(
                shape = RoundedCornerShape(vc.cardCornerRadius),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.40f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("train_todays_session_done_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.40f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Today's session completed",
                                tint = vc.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "TODAY'S SESSION",
                            color = vc.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Done for today",
                            color = vc.foreground,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Ready for tomorrow",
                            color = vc.muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
        Surface(
            shape = RoundedCornerShape(vc.cardCornerRadius),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("train_todays_session_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (activeSession != null) "ACTIVE SESSION" else "TODAY'S SESSION",
                        color = vc.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = if (activeProgram?.isHiitMode == true) {
                                "${activeProgram.hiitWorkSeconds}s/${activeProgram.hiitRestSeconds}s HIIT"
                            } else {
                                "$avgFreshness% Ready · ~${activeProgram?.sessionMinutes ?: autoRec.estimatedMinutes}m"
                            },
                            color = vc.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("train_readiness_summary")
                        )
                    }
                }

                Text(
                    text = sessionTitle,
                    color = vc.foreground,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Exactly 3 numbered preview rows with "+N" overflow pill on row 3
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    previewThree.forEachIndexed { idx, (name, muscle) ->
                        val isThirdWithOverflow = idx == 2 && overflowCount > 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(vc.surfaceField)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name,
                                        color = vc.foreground,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = muscle,
                                        color = vc.muted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isThirdWithOverflow) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = vc.accentSoft,
                                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("train_session_overflow_badge")
                                ) {
                                    Text(
                                        text = "+$overflowCount",
                                        color = vc.accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Glossy accentFill CTA ("Start The Session" or "Resume Active Session")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.accent)
                        .background(glossyAccentBrush)
                        .clickable {
                            if (activeSession != null) onResumeActiveSession() else onStartTodaySession()
                        }
                        .testTag("train_primary_session_cta"),
                    contentAlignment = Alignment.Center
                ) {
                    // Top specular reflection hairline
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(glossyTopRimBrush)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = if (activeSession != null) "Resume active session" else "Start the session",
                            tint = vc.onAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activeSession != null) "Resume Active Session" else "Start The Session",
                            color = vc.onAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        }

        // ═══ OTHER MENUS SECTION ═══
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "OTHER MENUS",
                color = vc.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Primary curved-arrow Session Builder row
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSessionBuilder)
                    .testTag("train_menu_session_builder")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.35f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Open Session Builder",
                                tint = vc.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Session Builder",
                            color = vc.foreground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "11-question wizard · Build custom splits & variations",
                            color = vc.muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Launch Session Builder",
                        tint = vc.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Quick-access pair: Splits & Customizer + Workout History
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrainQuickMenuCard(
                    icon = Icons.Rounded.Tune,
                    title = "Splits & Customizer",
                    subtitle = "PPL, Hybrid, HIIT & Custom",
                    testTag = "train_menu_splits_customizer",
                    onClick = onOpenSplitsCustomizer,
                    modifier = Modifier.weight(1f)
                )
                TrainQuickMenuCard(
                    icon = Icons.Rounded.History,
                    title = "Workout History",
                    subtitle = "${workouts.size} logged entries",
                    testTag = "train_menu_workout_history",
                    onClick = onOpenWorkoutHistory,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ═══ HEATMAP — MUSCLE READINESS CARD WITH LIVE 3D ANATOMY PREVIEW ═══
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "HEATMAP",
                color = vc.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(vc.cardCornerRadius),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(vc.cardCornerRadius))
                    .clickable(onClick = onOpenAnatomyHeatmap)
                    .testTag("train_heatmap_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vc.accentSoft,
                            border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "$avgFreshness% RECOVERED",
                                color = vc.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = "Muscle Readiness",
                            color = vc.foreground,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = "Inspect 3D anatomy fatigue & tap any muscle to train.",
                            color = vc.muted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            topReadyMuscles.take(2).forEach { snap ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = vc.surfaceField,
                                    border = BorderStroke(1.dp, vc.border)
                                ) {
                                    Text(
                                        text = "${snap.muscle.label} ${snap.freshnessPercent}%",
                                        color = vc.foreground,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Live 3D anatomy preview
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .width(92.dp)
                            .height(140.dp)
                    ) {
                        AnatomyFigureCanvas(
                            isBackView = false,
                            muscleReadiness = muscleReadiness,
                            selectedMuscle = highlightMuscle,
                            onSelectMuscle = {},
                            interactive = false,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainQuickMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vc.surfaceElevated,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = vc.accentSoft,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = vc.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = vc.foreground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = vc.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
