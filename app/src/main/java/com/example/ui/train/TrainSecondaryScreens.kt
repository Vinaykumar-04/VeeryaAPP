package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomWorkoutSplit
import com.example.data.WorkoutLog
import com.example.domain.ProgramBlueprint
import com.example.domain.ProgressionEngine
import com.example.domain.WizardSplit
import com.example.ui.theme.VeeryaTheme

/**
 * Splits & Customizer destination launched from TrainExpandableMenu.
 * Allows switching between PPL, Bro Split, Hybrid, Upper/Lower/PPL, Fat Loss Circuit,
 * HIIT Protocol, or Custom splits, launching saved custom splits, or opening Session Builder.
 * Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@Composable
fun SplitsCustomizerScreen(
    activeProgram: ProgramBlueprint?,
    customSplits: List<CustomWorkoutSplit>,
    onActivateSplitPreset: (WizardSplit) -> Unit,
    onStartCustomSplit: (CustomWorkoutSplit) -> Unit,
    onDeleteCustomSplit: (String) -> Unit,
    onOpenSessionBuilder: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val vc = VeeryaTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("splits_customizer_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Train Hub",
                    tint = vc.foreground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Splits & Customizer",
                    color = vc.foreground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Switch formations or launch a saved custom split",
                    color = vc.muted,
                    fontSize = 12.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Button(
                    onClick = onOpenSessionBuilder,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = vc.accent,
                        contentColor = vc.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("splits_open_wizard_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Launch 10-question Session Builder",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Customize with 10-Question Builder",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item {
                Text(
                    text = "TRAINING FORMATIONS",
                    color = vc.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(WizardSplit.entries, key = { it.key }) { split ->
                val isActive = activeProgram?.splitKey == split.key
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isActive) vc.accentSoft else vc.surfaceElevated,
                    border = BorderStroke(1.dp, if (isActive) vc.accent else vc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onActivateSplitPreset(split) }
                        .testTag("split_preset_${split.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = split.label,
                                color = if (isActive) vc.accent else vc.foreground,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = split.subtitle,
                                color = vc.muted,
                                fontSize = 12.sp
                            )
                        }
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Active split",
                                tint = vc.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (customSplits.isNotEmpty()) {
                item {
                    Text(
                        text = "SAVED CUSTOM SPLITS",
                        color = vc.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(customSplits, key = { it.id }) { split ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = split.name,
                                    color = vc.foreground,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${split.focusLabel} · ${split.exercises.size} movements",
                                    color = vc.muted,
                                    fontSize = 12.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = { onDeleteCustomSplit(split.id) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete custom split",
                                        tint = vc.dangerText
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = vc.accent,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onStartCustomSplit(split) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Start custom split",
                                            tint = vc.onAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Workout History destination launched from TrainExpandableMenu.
 * Groups completed workouts by date with volume, sets, and estimated 1RM stats in Settings weightUnit.
 * Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@Composable
fun WorkoutHistoryScreen(
    workouts: List<WorkoutLog>,
    weightUnit: String,
    streakDays: Int = 0,
    onStatusMessage: (String) -> Unit = {},
    onBack: () -> Unit
) {
    var shareCardData by remember { mutableStateOf<TrainShareCardData?>(null) }
    BackHandler {
        if (shareCardData != null) {
            shareCardData = null
        } else {
            onBack()
        }
    }
    val vc = VeeryaTheme.colors
    val grouped = remember(workouts) {
        workouts.sortedByDescending { it.date }.groupBy { it.date }.entries.toList()
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("workout_history_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Train Hub",
                    tint = vc.foreground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Workout History",
                    color = vc.foreground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${workouts.size} logged movements · ${grouped.size} training days",
                    color = vc.muted,
                    fontSize = 12.sp
                )
            }
        }

        if (grouped.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = "No workouts logged yet",
                        tint = vc.muted,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "No Completed Sessions Yet",
                        color = vc.foreground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Finish your first session to populate PRs & volume logs.",
                        color = vc.muted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(grouped, key = { it.key }) { (dateKey, logs) ->
                    val dayVolumeKg = logs.sumOf { it.weight * it.sets * it.reps }
                    val daySets = logs.sumOf { it.sets }
                    Surface(
                        shape = RoundedCornerShape(vc.cardCornerRadius),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dateKey,
                                        color = vc.accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "$daySets sets · ${ProgressionEngine.formatWeight(dayVolumeKg, weightUnit)} vol",
                                        color = vc.muted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        shareCardData = TrainShareCardData.fromWorkoutDay(
                                            dateKey = dateKey,
                                            logs = logs,
                                            weightUnit = weightUnit,
                                            streakDays = streakDays
                                        )
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("history_share_card_$dateKey")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share or download workout card for $dateKey",
                                        tint = vc.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            logs.forEach { log ->
                                val e1rm = ProgressionEngine.estimatedOneRepMaxKg(log.weight, log.reps)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(vc.surfaceField)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = log.exercise,
                                            color = vc.foreground,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${log.sets} sets × ${log.reps} reps @ ${ProgressionEngine.formatWeight(log.weight, weightUnit)}",
                                            color = vc.muted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (e1rm > 0.0) {
                                        Text(
                                            text = "1RM ${ProgressionEngine.formatWeight(e1rm, weightUnit)}",
                                            color = vc.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeShareData = shareCardData
    AnimatedVisibility(
        visible = activeShareData != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize()
    ) {
        if (activeShareData != null) {
            TrainShareCardOverlay(
                data = activeShareData,
                onDismiss = { shareCardData = null },
                onStatusMessage = onStatusMessage
            )
        }
    }
    }
}
