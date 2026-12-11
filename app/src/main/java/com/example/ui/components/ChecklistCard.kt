package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TodoTask
import com.example.data.WarriorRewardRank
import com.example.notifications.VeeryaNotificationManager
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText

@Composable
fun ChecklistCard(
    tasks: List<TodoTask>,
    totalXp: Int,
    remindersEnabled: Boolean,
    onAddTask: (title: String, note: String) -> Unit,
    onToggleTask: (id: String) -> Unit,
    onDeleteTask: (id: String) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    val context = LocalContext.current

    var showAddSheet by remember { mutableStateOf(false) }
    var pendingTitleToSave by remember { mutableStateOf<Pair<String, String>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingTitleToSave?.let { (t, n) ->
            onAddTask(t, n)
            pendingTitleToSave = null
        }
    }

    val pendingCount = remember(tasks) { tasks.count { !it.completed } }
    val orderedTasks = remember(tasks) {
        tasks.sortedWith(compareBy<TodoTask> { it.completed }.thenByDescending { it.createdAtEpochMs })
    }
    val rank = remember(totalXp) { WarriorRewardRank.rankForXp(totalXp) }
    val nextRankTarget = remember(totalXp) { WarriorRewardRank.nextThreshold(totalXp) }

    LumaBentoCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag("home_checklist_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header row: Title + Rank/XP badge + 2h reminder pill + Add button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Checklist",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ClaudeSerifFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = vc.foreground,
                        maxLines = 1
                    )
                    if (vc.zenMode) {
                        Text(
                            text = if (pendingCount == 0) "All clear" else "$pendingCount open",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            maxLines = 1
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = vc.amber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (nextRankTarget != null) {
                                    "$rank · $totalXp / $nextRankTarget XP"
                                } else {
                                    "$rank · $totalXp XP"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 2-hour recurring reminder toggle chip
                    Surface(
                        onClick = {
                            haptics.tap()
                            val next = !remindersEnabled
                            if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !VeeryaNotificationManager.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onToggleReminders(next)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (remindersEnabled) vc.accent.copy(alpha = 0.14f) else vc.glassTop,
                        border = BorderStroke(
                            1.dp,
                            if (remindersEnabled) vc.accent.copy(alpha = 0.42f) else vc.border
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("todo_reminder_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (remindersEnabled) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Filled.NotificationsOff
                                },
                                contentDescription = if (remindersEnabled) "2h reminders on" else "2h reminders off",
                                tint = if (remindersEnabled) vc.accent else vc.muted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "2h",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (remindersEnabled) readableAccentText(vc.accent, vc.isDark) else vc.muted
                            )
                        }
                    }

                    // Circular Add Task button (48dp touch target)
                    Surface(
                        onClick = {
                            haptics.tap()
                            showAddSheet = true
                        },
                        shape = CircleShape,
                        color = vc.accent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("todo_add_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add checklist task",
                                tint = vc.onAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Task list or clean single-action empty prompt
            if (orderedTasks.isEmpty()) {
                Surface(
                    onClick = {
                        haptics.tap()
                        showAddSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("todo_empty_prompt")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                vc.zenMode && remindersEnabled -> "Note a task · 2h reminder"
                                vc.zenMode -> "Note your first task"
                                remindersEnabled -> "Note a task · 2h reminder & +25 XP"
                                else -> "Note a task · earn +25 XP on done"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = readableAccentText(vc.accent, vc.isDark)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!vc.zenMode && nextRankTarget != null) {
                        LinearAccentProgress(
                            progressFraction = (totalXp.toFloat() / nextRankTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                            color = vc.amber,
                            height = 4.dp
                        )
                    }
                    orderedTasks.forEach { task ->
                        key(task.id) {
                        val debouncedToggle = rememberDebouncedAction(300L) {
                            triggerTactileTickHaptic(
                                haptics = haptics,
                                platformHaptics = platformHaptics,
                                nowChecked = !task.completed,
                                isMilestone = !task.completed && pendingCount <= 1
                            )
                            onToggleTask(task.id)
                        }
                        val debouncedDelete = rememberDebouncedAction(350L) {
                            haptics.tap()
                            onDeleteTask(task.id)
                        }
                        TodoTaskRow(
                            task = task,
                            onToggle = debouncedToggle,
                            onDelete = debouncedDelete
                        )
                        }
                    }
                }

                if (pendingCount > 0 && remindersEnabled) {
                    Text(
                        text = "$pendingCount pending · reminding every 2h",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                } else if (pendingCount == 0) {
                    Text(
                        text = "All tasks complete",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.green
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddTodoTaskSheet(
            remindersEnabled = remindersEnabled,
            onDismiss = { showAddSheet = false },
            onSave = { title, note ->
                showAddSheet = false
                if (remindersEnabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !VeeryaNotificationManager.hasNotificationPermission(context)
                ) {
                    pendingTitleToSave = title to note
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onAddTask(title, note)
                }
            }
        )
    }
}

@Composable
private fun TodoTaskRow(
    task: TodoTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val tickMotion = rememberTactileTickMotion(
        checked = task.completed,
        dimmedAlpha = 0.62f,
        label = "todo_task_${task.id}"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = tickMotion.rowScale
                scaleY = tickMotion.rowScale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (task.completed) vc.glassTop.copy(alpha = 0.35f) else vc.glassTop.copy(alpha = 0.65f)
            )
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag("todo_row_${task.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TactileTickBadge(
            checked = task.completed,
            motion = tickMotion,
            checkedContainerColor = vc.green,
            uncheckedContainerColor = Color.Transparent,
            checkedBorderColor = vc.green,
            uncheckedBorderColor = vc.muted.copy(alpha = 0.55f),
            checkedIconTint = Color.White,
            badgeSize = 28.dp,
            haloContainerSize = 38.dp,
            iconSize = 16.dp,
            borderWidth = 1.5.dp,
            contentDescription = if (task.completed) "Completed" else "Complete ${task.title}",
            modifier = Modifier.testTag("todo_toggle_${task.id}")
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = tickMotion.contentAlpha },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (task.completed) FontWeight.Normal else FontWeight.Medium,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (task.completed) vc.muted else vc.foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (task.note.isNotBlank()) {
                Text(
                    text = task.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedVisibility(
            visible = !task.completed,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.75f)
        ) {
            Text(
                text = "+25",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                ),
                color = vc.amber.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("todo_delete_${task.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Delete task",
                tint = vc.muted.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AddTodoTaskSheet(
    remindersEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, note: String) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "New Task",
        subtitle = if (remindersEnabled) "Reminds every 2h until done · +25 XP" else "Earn +25 XP on completion"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StyledTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = "Task",
                placeholder = "What needs to be done?",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("todo_title_input")
            )
            StyledTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = "Note (optional)",
                placeholder = "Short detail or context",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("todo_note_input")
            )
            Spacer(modifier = Modifier.height(4.dp))
            val debouncedSave = rememberDebouncedAction(350L) {
                haptics.tap()
                onSave(title.trim(), note.trim())
            }
            PrimaryAccentButton(
                text = "Add to Checklist",
                enabled = title.trim().isNotEmpty(),
                onClick = debouncedSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("todo_save_button")
            )
        }
    }
}
