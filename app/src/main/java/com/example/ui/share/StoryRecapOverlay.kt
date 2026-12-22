package com.example.ui.share

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay

data class StoryRecapStats(
    val streakDays: Int,
    val caloriesBurned: Int,
    val workoutMinutes: Int,
    val proteinGrams: Int,
    val proteinTargetGrams: Int,
    val foodCalories: Int,
    val calorieTarget: Int,
    val steps: Int,
    val sessionsToday: Int,
    val readinessScore: Int
)

private fun pluralize(value: Int, singular: String, plural: String = "${singular}s"): String =
    "$value ${if (value == 1) singular else plural}"

/**
 * Interactive 3-slide Story Recap with segmented 5-second progress bars, tap left/right navigation,
 * hold-to-pause, swipe-down dismiss, real stats, and final-slide handoff to the 9:16 Share Canvas.
 */
@Composable
fun StoryRecapOverlay(
    stats: StoryRecapStats,
    onOpenShareCanvas: () -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val slideCount = 3
    var currentSlide by remember { mutableIntStateOf(0) }
    var slideProgress by remember { mutableFloatStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(currentSlide, isPaused) {
        if (isPaused) return@LaunchedEffect
        val stepMs = 50L
        val durationMs = 5000L
        while (slideProgress < 1f && !isPaused) {
            delay(stepMs)
            slideProgress = (slideProgress + stepMs.toFloat() / durationMs.toFloat()).coerceAtMost(1f)
        }
        if (slideProgress >= 1f && !isPaused && currentSlide < slideCount - 1) {
            currentSlide += 1
            slideProgress = 0f
        }
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        vc.background,
                        vc.accent.copy(alpha = 0.20f),
                        vc.background
                    )
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragAccumulated > 140f) onDismiss()
                        dragAccumulated = 0f
                    },
                    onDragCancel = { dragAccumulated = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) dragAccumulated += dragAmount
                    }
                )
            }
            .pointerInput(currentSlide) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.35f) {
                            if (currentSlide > 0) {
                                currentSlide -= 1
                                slideProgress = 0f
                            } else {
                                slideProgress = 0f
                            }
                        } else if (offset.x > size.width * 0.65f) {
                            if (currentSlide < slideCount - 1) {
                                currentSlide += 1
                                slideProgress = 0f
                            }
                        }
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("story_recap_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Segmented top progress bars + close
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(slideCount) { idx ->
                        val target = when {
                            idx < currentSlide -> 1f
                            idx == currentSlide -> slideProgress
                            else -> 0f
                        }
                        val animated by animateFloatAsState(target, animationSpec = tween(50), label = "seg_$idx")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(vc.foreground.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animated)
                                    .clip(CircleShape)
                                    .background(vc.accent)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPaused) "PAUSED" else "TODAY'S RECAP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.muted,
                        letterSpacing = 1.2.sp
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("story_recap_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close story recap", tint = vc.foreground)
                    }
                }
            }

            // Center slide content
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                when (currentSlide) {
                    0 -> {
                        Text(
                            text = "DISCIPLINE",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = pluralize(stats.streakDays, "Day"),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Black,
                            color = vc.foreground
                        )
                        Text(
                            text = "Active streak holding strong.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = vc.muted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RecapStatCard("SESSIONS", pluralize(stats.sessionsToday, "session"), Modifier.weight(1f))
                            RecapStatCard("STEPS", "${stats.steps}", Modifier.weight(1f))
                        }
                    }

                    1 -> {
                        Text(
                            text = "OUTPUT & FUEL",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "${stats.caloriesBurned} kcal",
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Black,
                            color = vc.foreground
                        )
                        Text(
                            text = "Burned across ${pluralize(stats.workoutMinutes, "min")} of work.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = vc.muted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RecapStatCard("PROTEIN", "${stats.proteinGrams}g / ${stats.proteinTargetGrams}g", Modifier.weight(1f))
                            RecapStatCard("READINESS", "${stats.readinessScore}/100", Modifier.weight(1f))
                        }
                    }

                    else -> {
                        Text(
                            text = "VEERYACHARYA",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "Proof over promises.",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${stats.foodCalories} / ${stats.calorieTarget} kcal fueled · ${stats.caloriesBurned} kcal burned · ${pluralize(stats.streakDays, "day")} streak.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = vc.muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom area: hint or Share CTA on final slide
            if (currentSlide == slideCount - 1) {
                Button(
                    onClick = onOpenShareCanvas,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = vc.accent, contentColor = vc.onAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("story_recap_share_cta")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Customize & Share 9:16 Card", fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    text = "Tap sides to skip · Hold to pause · Swipe down to close",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun RecapStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated.copy(alpha = 0.85f))
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = vc.foreground,
            fontWeight = FontWeight.Bold
        )
    }
}
