package com.example.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ProgressionEngine
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.SessionCompleteReport
import java.util.Locale

/**
 * Post-session completion screen displaying total volume, working sets (3-6/exercise),
 * NEW PR badges (excluding warm-up W sets), informational MET calories synced to Fuel,
 * and 3-in-1 Unified Heatmap update + Share Story trigger.
 * Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@Composable
fun SessionCompleteScreen(
    report: SessionCompleteReport,
    weightUnit: String,
    streakDays: Int = 0,
    onStatusMessage: (String) -> Unit = {},
    onShareStory: () -> Unit = {},
    onDone: () -> Unit
) {
    var showShareCardOverlay by remember { mutableStateOf(false) }
    BackHandler {
        if (showShareCardOverlay) {
            showShareCardOverlay = false
        } else {
            onDone()
        }
    }
    val vc = VeeryaTheme.colors
    val volumeDisplay = ProgressionEngine.kgToDisplayWeight(report.totalVolumeKg, weightUnit).toInt()
    val unitUpper = weightUnit.uppercase(Locale.US)
    val shareCardData = remember(report, weightUnit, streakDays) {
        TrainShareCardData.fromSessionReport(
            report = report,
            weightUnit = weightUnit,
            streakDays = streakDays
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = CircleShape,
            color = vc.accentSoft,
            border = BorderStroke(1.5.dp, vc.accent),
            modifier = Modifier.size(74.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Session complete trophy",
                    tint = vc.accent,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "SESSION COMPLETE",
                color = vc.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp
            )
            Text(
                text = report.title,
                color = vc.foreground,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${report.durationMinutes} min · ${report.splitType}",
                color = vc.muted,
                fontSize = 13.sp
            )
        }

        // Core Metrics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompleteStatCard(
                label = "VOLUME",
                value = "$volumeDisplay $unitUpper",
                highlight = true,
                modifier = Modifier.weight(1f)
            )
            CompleteStatCard(
                label = "WORKING SETS",
                value = "${report.totalWorkingSets}",
                subLabel = if (report.totalWarmUpSets > 0) "+${report.totalWarmUpSets} warm-up" else null,
                highlight = false,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompleteStatCard(
                label = "MET CALORIES",
                value = "${report.estimatedCaloriesBurned} kcal",
                subLabel = "Informational · Synced to Fuel",
                highlight = true,
                modifier = Modifier.weight(1f)
            )
            CompleteStatCard(
                label = "NEW PRs",
                value = "${report.prCount}",
                subLabel = if (report.prCount > 0) "New 1RM milestone" else "Solid stimulus",
                highlight = report.prCount > 0,
                modifier = Modifier.weight(1f)
            )
        }

        // NEW PR Badges list
        if (report.prExerciseNames.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = vc.accentSoft,
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_complete_pr_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "NEW PR BADGES",
                        color = vc.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    report.prExerciseNames.forEach { prName ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Personal record achieved",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = prName,
                                color = vc.foreground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Cross-Module Sync Verification (Fuel + 3-in-1 Unified Heatmap)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "3-IN-1 ECOSYSTEM SYNC",
                    color = vc.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                SyncConfirmationRow(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = "Fuel Calorie Burn Updated",
                    subtitle = "+${report.estimatedCaloriesBurned} MET kcal added to today's Fuel ledger"
                )
                SyncConfirmationRow(
                    icon = Icons.Rounded.GridView,
                    title = "3-in-1 Unified Heatmap Lit Up",
                    subtitle = "Train pillar logged for today's discipline streak"
                )
                if (report.workedMuscles.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        report.workedMuscles.forEach { muscle ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vc.surfaceField,
                                border = BorderStroke(1.dp, vc.border)
                            ) {
                                Text(
                                    text = muscle.label,
                                    color = vc.foreground,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Action CTAs
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { showShareCardOverlay = true },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, vc.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("session_complete_share_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share to Instagram or download workout card",
                    tint = vc.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = vc.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share to Instagram / Save Card",
                    color = vc.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onDone,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vc.accent,
                    contentColor = vc.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("session_complete_done_button")
            ) {
                Text(
                    text = "Back to Train",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    AnimatedVisibility(
        visible = showShareCardOverlay,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize()
    ) {
        TrainShareCardOverlay(
            data = shareCardData,
            onDismiss = { showShareCardOverlay = false },
            onStatusMessage = onStatusMessage
        )
    }
    }
}

@Composable
private fun CompleteStatCard(
    label: String,
    value: String,
    subLabel: String? = null,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vc.surfaceElevated,
        border = BorderStroke(1.dp, if (highlight) vc.accent.copy(alpha = 0.50f) else vc.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = vc.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = value,
                color = if (highlight) vc.accent else vc.foreground,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    color = vc.muted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun SyncConfirmationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val vc = VeeryaTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = vc.accent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = vc.foreground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = vc.muted, fontSize = 11.sp)
        }
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Synced",
            tint = vc.accent,
            modifier = Modifier.size(18.dp)
        )
    }
}
