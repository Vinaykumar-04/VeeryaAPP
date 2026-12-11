package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.LearningGoal
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.MinimalEmptyStateCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import androidx.compose.runtime.key
import com.example.ui.components.SectionHeading
import com.example.ui.components.StyledTextField
import com.example.ui.components.rememberDebouncedAction
import com.example.ui.components.rememberTactileTickMotion
import com.example.ui.components.triggerTactileTickHaptic
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import kotlin.math.roundToInt

@Composable
private fun goalCategoryColor(category: String): Color {
    val vc = VeeryaTheme.colors
    return when (category) {
        "Personal Growth" -> vc.orange
        "Fitness" -> vc.red
        "Mental Health" -> vc.green
        "Skills" -> vc.blue
        "Nutrition" -> vc.purple
        else -> vc.muted
    }
}

@Composable
fun GrowScreen(
    goals: List<LearningGoal>,
    onAddGoal: (title: String, category: String) -> Unit,
    onUpdateGoal: (id: String, progress: Int) -> Unit,
    onDeleteGoal: (String) -> Unit,
    backLabel: String = "Back",
    onBack: (() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Personal Growth") }
    var showAddSheet by remember { mutableStateOf(false) }

    val completedCount = goals.count { it.completed }
    val avgProgress = if (goals.isNotEmpty()) (goals.sumOf { it.progress }.toFloat() / goals.size).roundToInt() else 0

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Grow",
            backLabel = backLabel,
            onBack = onBack?.let { back ->
                {
                    haptics.tap()
                    back()
                }
            },
            trailing = {
                Surface(
                    onClick = {
                        haptics.tap()
                        showAddSheet = true
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("grow_toggle_form_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        )

        // MASTERY OVERVIEW HERO CARD
        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MASTERY PULSE",
                        style = MaterialTheme.typography.labelMedium,
                        color = readableAccentText(vc.accent, vc.isDark)
                    )
                    Text(
                        text = "$completedCount of ${goals.size} mastered",
                        style = MaterialTheme.typography.headlineSmall,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (goals.isEmpty()) {
                            "Add a book, course, or discipline to start tracking."
                        } else {
                            "${goals.size - completedCount} active milestone${if (goals.size - completedCount == 1) "" else "s"} in progress"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }

                CircularProgressRing(
                    progressFraction = avgProgress / 100f,
                    ringColor = if (avgProgress >= 100 && goals.isNotEmpty()) vc.green else vc.accent,
                    size = 86.dp,
                    strokeWidth = 8.dp
                ) {
                    Text(
                        text = "$avgProgress%",
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(title = "Learning Goals", trailing = "${goals.size} tracked")

            if (goals.isEmpty()) {
                MinimalEmptyStateCard(
                    icon = Icons.Filled.CheckCircle,
                    title = "No Learning Goals Yet",
                    subtitle = "Track a skill, book, or discipline milestone to build momentum.",
                    actionLabel = "Add First Goal",
                    onAction = { showAddSheet = true },
                    actionTestTag = "grow_empty_add_button"
                )
            } else {
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    goals.forEachIndexed { index, goal ->
                        key(goal.id) {
                        val badgeColor = goalCategoryColor(goal.category)
                        val tickMotion = rememberTactileTickMotion(
                            checked = goal.completed,
                            dimmedAlpha = 0.72f,
                            label = "grow_goal_${goal.id}"
                        )
                        val debouncedDeleteGoal = rememberDebouncedAction(350L) {
                            haptics.warning()
                            onDeleteGoal(goal.id)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = tickMotion.rowScale
                                    scaleY = tickMotion.rowScale
                                }
                                .testTag("goal_card_${goal.id}")
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PillBadge(text = goal.category, accentColor = badgeColor)
                                        AnimatedVisibility(
                                            visible = goal.completed,
                                            enter = fadeIn() + scaleIn(initialScale = 0.75f),
                                            exit = fadeOut() + scaleOut(targetScale = 0.75f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Completed",
                                                    tint = vc.green,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Completed",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = vc.green,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = vc.foreground,
                                        modifier = Modifier.graphicsLayer { alpha = tickMotion.contentAlpha }
                                    )
                                }

                                IconButton(
                                    onClick = debouncedDeleteGoal,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_goal_${goal.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete ${goal.title}",
                                        tint = vc.muted
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Progress", style = MaterialTheme.typography.bodySmall, color = vc.muted)
                                Text(
                                    text = "${goal.progress}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = vc.foreground,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearAccentProgress(
                                progressFraction = goal.progress / 100f,
                                color = if (goal.completed) vc.green else vc.accent,
                                height = 7.dp
                            )

                            if (!goal.completed) {
                                Spacer(modifier = Modifier.height(14.dp))
                                val (nextStep, stepLabel, isFinal) = when {
                                    goal.progress < 25 -> Triple(25, "Advance to 25%", false)
                                    goal.progress < 50 -> Triple(50, "Advance to 50%", false)
                                    goal.progress < 75 -> Triple(75, "Advance to 75%", false)
                                    else -> Triple(100, "Mark Complete (100%)", true)
                                }
                                val debouncedAdvance = rememberDebouncedAction(350L) {
                                    triggerTactileTickHaptic(
                                        haptics = haptics,
                                        platformHaptics = platformHaptics,
                                        nowChecked = true,
                                        isMilestone = isFinal
                                    )
                                    onUpdateGoal(goal.id, nextStep)
                                }
                                if (isFinal) {
                                    PrimaryAccentButton(
                                        text = stepLabel,
                                        onClick = debouncedAdvance,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("advance_goal_${goal.id}")
                                    )
                                } else {
                                    IosSecondaryButton(
                                        text = stepLabel,
                                        onClick = debouncedAdvance,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("advance_goal_${goal.id}")
                                    )
                                }
                            }
                        }
                        if (index < goals.lastIndex) {
                            IosHairlineDivider(insetStart = 18.dp)
                        }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        IosBottomSheet(
            onDismissRequest = { showAddSheet = false },
            title = "New Learning Goal",
            subtitle = "Track skill acquisition and personal growth"
        ) {
            StyledTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = "Goal Title",
                placeholder = "e.g. Learn Jetpack Compose, Read Atomic Habits",
                modifier = Modifier.testTag("grow_title_input")
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "CATEGORY",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppConstants.GOAL_CATEGORIES.forEach { option ->
                    SelectableChip(
                        label = option,
                        selected = category == option,
                        onClick = {
                            haptics.select()
                            category = option
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            val debouncedSaveGoal = rememberDebouncedAction(350L) {
                if (title.trim().isEmpty()) return@rememberDebouncedAction
                haptics.success()
                onAddGoal(title.trim(), category)
                title = ""
                category = "Personal Growth"
                showAddSheet = false
            }
            PrimaryAccentButton(
                text = "Create Learning Goal",
                enabled = title.trim().isNotEmpty(),
                onClick = debouncedSaveGoal,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grow_save_button")
            )
        }
    }
}
