package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LearningGoal
import com.example.data.ModuleName
import com.example.data.StepLog
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.contrastOnAccent
import java.text.NumberFormat
import java.util.Locale

/**
 * Reusable Aacharya AI companion emblem displaying the blurred Aacharya silhouette
 * logo inside a circular obsidian glass medallion with a subtle breathing accent
 * aura (disabled in Zen Mode).
 */
@Composable
fun AacharyaEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    accentColor: Color = VeeryaTheme.colors.accent,
    zenMode: Boolean = VeeryaTheme.colors.zenMode,
    showGlow: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aacharya_breathing")
    val breath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aacharya_glow_phase"
    )
    val effectiveBreath = if (zenMode || !showGlow) 0f else breath
    val badgeSize = size * 0.88f
    val borderWidth = if (size >= 64.dp) 1.6.dp else 1.1.dp

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (!zenMode && showGlow) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width * 0.5f
                val cy = this.size.height * 0.5f
                val radius = minOf(this.size.width, this.size.height) * 0.49f
                val glowRadius = radius * (1.02f + 0.08f * effectiveBreath)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.28f + 0.14f * effectiveBreath),
                            accentColor.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(cx, cy)
                )
            }
        }

        val vc = VeeryaTheme.colors
        val rimBrush = Brush.linearGradient(
            colors = if (zenMode) {
                listOf(
                    accentColor.copy(alpha = 0.45f),
                    vc.onMedia.copy(alpha = 0.16f)
                )
            } else {
                listOf(
                    vc.onMedia.copy(alpha = 0.45f),
                    accentColor.copy(alpha = 0.58f + 0.22f * effectiveBreath),
                    vc.onMedia.copy(alpha = 0.18f)
                )
            }
        )

        Box(
            modifier = Modifier
                .size(badgeSize)
                .clip(CircleShape)
                .background(com.example.ui.theme.StudioPalette.StagePanel)
                .border(BorderStroke(borderWidth, rimBrush), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.aacharya_ai_logo_blurred),
                contentDescription = "Aacharya AI logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle obsidian edge vignette to blend seamlessly into the circular medallion
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                vc.mediaScrim.copy(alpha = 0.28f)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Compact header pill for Aacharya positioned beside Explore in the top header bar.
 */
@Composable
fun AacharyaHeaderPill(
    isJoined: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val shape = RoundedCornerShape(999.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (vc.zenMode) vc.surfaceElevated else com.example.ui.theme.StudioPalette.StageSurfaceSoft.copy(alpha = if (vc.isDark) 0.88f else 0.94f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isJoined) vc.accent.copy(alpha = 0.65f) else vc.border
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("home_aacharya_button")
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AacharyaEmblem(
                size = 28.dp,
                accentColor = vc.accent,
                zenMode = vc.zenMode
            )
            Text(
                text = "Aacharya",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (vc.zenMode) vc.foreground else vc.onMedia,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact Explore pill for the top header bar alongside Workspace Title & Aacharya.
 */
@Composable
fun ExploreHeaderPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (vc.zenMode) vc.surfaceElevated else vc.glassTop,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("home_explore_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Explore,
                contentDescription = "Explore",
                tint = vc.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Explore",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = vc.foreground,
                maxLines = 1
            )
        }
    }
}

private data class AacharyaPromptPreview(
    val prompt: String,
    val tag: String,
    val icon: ImageVector
)

private val aacharyaPreviewPrompts = listOf(
    AacharyaPromptPreview(
        prompt = "Adjust today's split based on my Readiness",
        tag = "Training & Recovery",
        icon = Icons.Filled.FitnessCenter
    ),
    AacharyaPromptPreview(
        prompt = "Plan a high-protein Indian meal day",
        tag = "Fuel & Macros",
        icon = Icons.Filled.Restaurant
    ),
    AacharyaPromptPreview(
        prompt = "Audit my 7-day habit drop-offs",
        tag = "Discipline & Charya",
        icon = Icons.Filled.LocalFireDepartment
    )
)

/**
 * Dark-mode Coming Soon modal bottom sheet introducing Aacharya and capturing
 * Early Access waitlist enrollment to Firestore (/users/{uid}) & VeeryaRepository.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AacharyaComingSoonSheet(
    isJoined: Boolean,
    isJoining: Boolean,
    onJoinWaitlist: () -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = vc.accent
    val onAccent = remember(accent) { contrastOnAccent(accent) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = vc.mediaScrim,
        contentColor = vc.onMedia,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        scrimColor = vc.mediaScrim.copy(alpha = 0.78f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(vc.onMedia.copy(alpha = 0.24f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp)
                .testTag("aacharya_coming_soon_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AacharyaEmblem(
                size = 96.dp,
                accentColor = accent,
                zenMode = vc.zenMode
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val readableBadgeTint = com.example.ui.theme.readableAccentText(accent, isDark = true)
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = readableBadgeTint,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "COMING SOON · AI STRATEGIST",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = readableBadgeTint,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Text(
                    text = "Meet Aacharya",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.onMedia
                )

                Text(
                    text = "Your context-aware personal discipline & fitness strategist — built around your readiness, macros, workouts, and Charya streaks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = vc.onMedia.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center
                )
            }

            // 3 Preview Tactical Prompts
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "TACTICAL PREVIEW PROMPTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.onMedia.copy(alpha = 0.52f),
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )

                aacharyaPreviewPrompts.forEachIndexed { idx, item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = com.example.ui.theme.StudioPalette.StageSurfaceMid,
                        border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.09f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aacharya_preview_prompt_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "\"${item.prompt}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = vc.onMedia
                                )
                                Text(
                                    text = item.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vc.onMedia.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Single Waitlist CTA / Confirmed State
            if (isJoined) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("aacharya_waitlist_confirmed")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Joined Early Access",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "You're on the Early Access list",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.onMedia
                        )
                    }
                }
            } else {
                Surface(
                    onClick = {
                        if (!isJoining) {
                            haptics.success()
                            onJoinWaitlist()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("aacharya_join_waitlist_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isJoining) {
                            CircularProgressIndicator(
                                color = onAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Reserving spot…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = onAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = onAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Join Early Access",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = onAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Explore Hub bottom sheet triggered from the top header bar so Steps,
 * Grow, Insights, and Settings are 1 tap away without cluttering the bottom dock.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreHubSheet(
    stepLog: StepLog,
    goals: List<LearningGoal>,
    workoutsCount: Int,
    habitsCount: Int,
    weightUnit: String,
    onNavigate: (ModuleName) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Explore"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_hub_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExploreSheetTile(
                    title = "Steps",
                    metric = numberFmt.format(stepLog.steps),
                    subtitle = "/ ${numberFmt.format(stepLog.target)}",
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    tint = vc.cyan,
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onNavigate(ModuleName.Steps)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_sheet_steps")
                )
                ExploreSheetTile(
                    title = "Grow",
                    metric = "${goals.count { it.completed }}/${goals.size}",
                    subtitle = "Goals",
                    icon = Icons.Filled.Psychology,
                    tint = vc.purple,
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onNavigate(ModuleName.Grow)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_sheet_grow")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExploreSheetTile(
                    title = "Insights",
                    metric = "${workoutsCount + habitsCount}",
                    subtitle = "Trends",
                    icon = Icons.Filled.BarChart,
                    tint = vc.green,
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onNavigate(ModuleName.Insights)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_sheet_insights")
                )
                ExploreSheetTile(
                    title = "Settings",
                    metric = weightUnit.uppercase(),
                    subtitle = "Prefs & Sync",
                    icon = Icons.Filled.Settings,
                    tint = vc.muted,
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onNavigate(ModuleName.Settings)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_sheet_settings")
                )
            }
        }
    }
}

@Composable
private fun ExploreSheetTile(
    title: String,
    metric: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = vc.surfaceElevated,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosIconTile(icon = icon, backgroundColor = tint, size = 34.dp, iconSize = 17.dp)
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = vc.muted.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = vc.foreground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = metric,
                style = MaterialTheme.typography.headlineSmall,
                color = vc.foreground,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = vc.foreground.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
