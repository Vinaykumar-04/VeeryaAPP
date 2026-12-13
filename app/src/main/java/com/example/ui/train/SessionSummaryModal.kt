package com.example.ui.train

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.ProgressionEngine
import com.example.ui.components.FrostedGlassPopupSurface
import com.example.ui.components.VeeryaDataTable
import com.example.ui.components.VeeryaTableCell
import com.example.ui.components.VeeryaTableColumn
import com.example.ui.components.VeeryaTableRowData
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.SessionSummaryPayload
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Post-Session Frosted-Glass Summary Modal (strictly frosted glass on pop-ups only).
 * Features:
 * - MET calories burned (already synced to Fuel + Unified Heatmap), volume, duration, PRs
 * - 3-Pillar Discipline Ring (Train · Fuel · Charya)
 * - Theme-Reactive Summary VeeryaDataTable of completed movements
 * - Primary accent button: "Share Today's Summary" -> launches VeeryaStoryShareScreen
 * - Secondary button: "Done"
 */
@Composable
fun SessionSummaryModal(
    summary: SessionSummaryPayload,
    weightUnit: String,
    onShareStory: () -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val pillarsHit = listOf(summary.trainDone, summary.fuelDone, summary.charyaDone).count { it }
    val ringFraction = (pillarsHit / 3f).coerceIn(0f, 1f)
    val volumeDisplay = ProgressionEngine.kgToDisplayWeight(summary.totalVolumeKg, weightUnit).roundToInt()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedGlassPopupSurface(
                accentColor = vc.accent,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .heightIn(max = 680.dp)
                    .testTag("session_summary_modal")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "WORKOUT COMPLETE",
                        color = vc.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = summary.sessionTitle,
                        color = vc.foreground,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${summary.caloriesBurned} kcal synced to Fuel & Unified Heatmap",
                        color = vc.muted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))

                    // 3-Pillar Discipline Ring + Core Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(86.dp)) {
                                val strokePx = 8.dp.toPx()
                                drawArc(
                                    color = vc.accent.copy(alpha = 0.18f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = vc.accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * ringFraction,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$pillarsHit/3",
                                    color = vc.accent,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "PILLARS",
                                    color = vc.muted,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryMetricBox(
                                    label = "BURN",
                                    value = "${summary.caloriesBurned} kcal",
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricBox(
                                    label = "DURATION",
                                    value = "${summary.durationMinutes} min",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryMetricBox(
                                    label = "VOLUME",
                                    value = "$volumeDisplay ${weightUnit.lowercase(Locale.US)}",
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricBox(
                                    label = "NEW PRs",
                                    value = "${summary.prCount}",
                                    highlight = summary.prCount > 0,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 3-Pillar Pill Row (Train · Fuel · Charya)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillarStatusChip("Train", summary.trainDone, Modifier.weight(1f))
                        PillarStatusChip("Fuel", summary.fuelDone, Modifier.weight(1f))
                        PillarStatusChip("Charya", summary.charyaDone, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(14.dp))

                    // Theme-Reactive Summary Data Table
                    VeeryaDataTable(
                        columns = listOf(
                            VeeryaTableColumn("Exercise", weight = 1.6f),
                            VeeryaTableColumn("Sets", weight = 0.55f, alignment = TextAlign.Center),
                            VeeryaTableColumn("Top Set", weight = 1.05f, alignment = TextAlign.End)
                        ),
                        rows = summary.exerciseRows.mapIndexed { idx, row ->
                            VeeryaTableRowData(
                                id = "sum_$idx",
                                isHighlighted = row.hitPr,
                                cells = listOf(
                                    VeeryaTableCell(
                                        text = row.exerciseName,
                                        subtext = if (row.hitPr) "NEW PR ACHIEVED" else null,
                                        isPrimary = true
                                    ),
                                    VeeryaTableCell(
                                        text = "${row.completedSets}",
                                        isMonospace = true
                                    ),
                                    VeeryaTableCell(
                                        text = "${ProgressionEngine.formatWeight(row.topWeightKg, weightUnit)} × ${row.topReps}",
                                        isMonospace = true
                                    )
                                )
                            )
                        },
                        testTag = "session_summary_table"
                    )

                    Spacer(Modifier.height(16.dp))

                    // Primary Accent CTA -> Launches VeeryaStoryShareScreen
                    Button(
                        onClick = onShareStory,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        shape = RoundedCornerShape(15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("session_summary_share_story_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Share Today's Summary",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_summary_done_button")
                    ) {
                        Text(
                            text = "Done",
                            color = vc.foreground,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlight) vc.accent.copy(alpha = 0.16f)
                else if (vc.isDark) Color(0xFF18181F).copy(alpha = 0.85f)
                else Color(0xFFF3F3F8).copy(alpha = 0.90f)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = vc.muted,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            color = if (highlight) vc.accent else vc.foreground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PillarStatusChip(
    name: String,
    completed: Boolean,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (completed) vc.accent.copy(alpha = 0.18f)
                else if (vc.isDark) Color(0xFF191920) else Color(0xFFECECF2)
            )
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (completed) "$name ✓" else name,
            color = if (completed) vc.accent else vc.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
