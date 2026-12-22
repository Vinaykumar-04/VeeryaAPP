package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ModuleName
import com.example.ui.components.AmbientBackground
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.LumaSegmentedProgressBar
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.theme.LumaEditorialFont
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.launch

private data class InAppTutorialStep(
    val code: String,
    val shortTab: String,
    val eyebrow: String,
    val title: String,
    val description: String,
    val proTip: String,
    val targetModule: ModuleName,
    val jumpLabel: String,
    val icon: ImageVector,
    val highlights: List<String>
)

private val inAppTutorialSteps = listOf(
    InAppTutorialStep(
        code = "01",
        shortTab = "Charya",
        eyebrow = "IN-APP GUIDE · 01 / 05",
        title = "Daily Charya & Focus",
        description = "Track core discipline rituals, daily streaks, and your live Home Readiness score from one unified command deck.",
        proTip = "Tap any ritual checkbox on Home or open the Charya tab to customize daily, weekly, or weekday schedules.",
        targetModule = ModuleName.Charya,
        jumpLabel = "Open Charya Rituals",
        icon = Icons.Filled.LocalFireDepartment,
        highlights = listOf(
            "Daily, weekly-target, or custom weekday habit schedules",
            "Live 240° Readiness gauge and 7-day consistency rhythm",
            "Instant completion streaks persisted to your workspace"
        )
    ),
    InAppTutorialStep(
        code = "02",
        shortTab = "Train",
        eyebrow = "IN-APP GUIDE · 02 / 05",
        title = "Strength Coaching",
        description = "Generate tailored workouts based on your available equipment, experience level, and recent lifts.",
        proTip = "Use the Train tab to generate a complete session, then log individual sets or the entire workout in a single tap.",
        targetModule = ModuleName.Train,
        jumpLabel = "Open Train Coach",
        icon = Icons.Filled.FitnessCenter,
        highlights = listOf(
            "On-demand workout plans matched to your gear & goals",
            "Built-in barbell plate calculator with symmetric sleeve graphic",
            "Rest countdown ring & full set, rep, and volume history"
        )
    ),
    InAppTutorialStep(
        code = "03",
        shortTab = "Fuel",
        eyebrow = "IN-APP GUIDE · 03 / 05",
        title = "Natural Meal Macros",
        description = "Describe what you ate in plain language to calculate calories, protein, carbs, and fats against your target plan.",
        proTip = "Use Copy Yesterday or tap the bookmark icon on any meal row to pin it into your one-tap favorites strip.",
        targetModule = ModuleName.Nutrition,
        jumpLabel = "Open Meal Fuel",
        icon = Icons.Filled.Restaurant,
        highlights = listOf(
            "Instant offline & natural-language calorie estimation",
            "One-tap Copy Yesterday & pinned meal favorites strip",
            "Daily macro rings synced directly to your Home screen"
        )
    ),
    InAppTutorialStep(
        code = "04",
        shortTab = "Steps",
        eyebrow = "IN-APP GUIDE · 04 / 05",
        title = "Steps & Body Weight",
        description = "Track live movement from your Android pedometer alongside sleep, hydration, and your target-weight trend curve.",
        proTip = "Tap Weigh In on Home to log daily weight on the tactile vertical measuring tape and watch your progress curve update.",
        targetModule = ModuleName.Steps,
        jumpLabel = "Open Live Steps",
        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
        highlights = listOf(
            "Direct Android hardware step counter integration",
            "Quick Weigh-In tape with live target trend chart on Home",
            "Sleep, water, and recovery check-ins in one view"
        )
    ),
    InAppTutorialStep(
        code = "05",
        shortTab = "Style",
        eyebrow = "IN-APP GUIDE · 05 / 05",
        title = "Customize & Share",
        description = "Personalize your obsidian accent theme, layout density, goals, and drag-zoom photo Share Cards with matched colors.",
        proTip = "Drop any gallery photo into the Share Card studio—pan, pinch-zoom, and watch the card adapt to your photo's palette.",
        targetModule = ModuleName.Settings,
        jumpLabel = "Open Customization",
        icon = Icons.Filled.Tune,
        highlights = listOf(
            "5 signature accent palettes & Dark/Light appearance",
            "Share Cards with draggable photo crop & auto-matched hues",
            "Profile metrics, units, reminders & portable JSON backups"
        )
    )
)

@Composable
fun TutorialScreen(
    primaryFinishLabel: String = "Start Using Veerya",
    onBack: () -> Unit,
    onComplete: () -> Unit,
    onJumpToModule: ((ModuleName) -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val pagerState = rememberPagerState(pageCount = { inAppTutorialSteps.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == inAppTutorialSteps.lastIndex
    val glassRim = Brush.linearGradient(colors = listOf(vc.glassRimStart, vc.border, vc.glassRimEnd))

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Top Liquid Glass In-App Guide Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(999.dp),
                        color = vc.glassTop,
                        border = BorderStroke(1.dp, glassRim),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tutorial_back_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Close tutorial",
                                tint = vc.foreground,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Close",
                                style = MaterialTheme.typography.titleSmall,
                                color = vc.foreground
                            )
                        }
                    }

                    PillBadge(
                        text = "IN-APP GUIDE · ${pagerState.currentPage + 1}/${inAppTutorialSteps.size}",
                        accentColor = vc.accent
                    )

                    Surface(
                        onClick = onComplete,
                        shape = RoundedCornerShape(999.dp),
                        color = vc.glassTop,
                        border = BorderStroke(1.dp, glassRim),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tutorial_skip_button")
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.titleSmall,
                            color = vc.accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Tappable Step Switcher Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(vc.glassTop, vc.glassBottom)))
                        .border(BorderStroke(1.dp, glassRim), RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    inAppTutorialSteps.forEachIndexed { idx, step ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) vc.accent else Color.Transparent)
                                .testTag("tutorial_step_tab_$idx")
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = step.shortTab,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) vc.onAccent else vc.muted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LumaSegmentedProgressBar(
                    completed = pagerState.currentPage + 1,
                    total = inAppTutorialSteps.size,
                    activeColor = vc.accent
                )

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val step = inAppTutorialSteps[page]
                    val accentTint = when (page) {
                        0 -> vc.accent
                        1 -> vc.orange
                        2 -> vc.green
                        3 -> vc.cyan
                        else -> vc.accent
                    }
                    InAppTutorialSlideCard(
                        step = step,
                        tintColor = accentTint,
                        onJump = if (onJumpToModule != null) {
                            { onJumpToModule(step.targetModule) }
                        } else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Page Indicator Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(inAppTutorialSteps.size) { index ->
                        val selected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 26.dp else 8.dp,
                            label = "tutorial_dot_width"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) vc.accent else vc.muted.copy(alpha = 0.30f),
                            label = "tutorial_dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        IosSecondaryButton(
                            text = "Back",
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier.testTag("tutorial_previous_button")
                        )
                    }

                    PrimaryAccentButton(
                        text = if (isLastPage) primaryFinishLabel else "Next Step",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = {
                            if (isLastPage) {
                                onComplete()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(if (isLastPage) "tutorial_finish_button" else "tutorial_next_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun InAppTutorialSlideCard(
    step: InAppTutorialStep,
    tintColor: Color,
    onJump: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Liquid Glass Double-Halo Emblem
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(tintColor.copy(alpha = 0.24f), Color.Transparent)
                    )
                )
                .border(BorderStroke(1.dp, tintColor.copy(alpha = 0.34f)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            IosIconTile(
                icon = step.icon,
                backgroundColor = tintColor,
                size = 66.dp,
                iconSize = 32.dp
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillBadge(text = step.eyebrow, accentColor = tintColor)

            Text(
                text = step.title,
                fontFamily = LumaEditorialFont,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                color = vc.foreground,
                textAlign = TextAlign.Center
            )

            Text(
                text = step.description,
                style = MaterialTheme.typography.bodyMedium,
                color = vc.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        // Highlights Liquid Glass Card
        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(0.dp)
        ) {
            step.highlights.forEachIndexed { idx, bullet ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = tintColor,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = vc.foreground
                    )
                }
                if (idx < step.highlights.lastIndex) {
                    IosHairlineDivider(insetStart = 48.dp)
                }
            }
        }

        // In-App Pro Tip & Direct Jump Action Card
        LumaBentoCard(
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = "QUICK TIP",
                style = MaterialTheme.typography.labelMedium,
                color = tintColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = step.proTip,
                style = MaterialTheme.typography.bodySmall,
                color = vc.muted
            )
            if (onJump != null) {
                Spacer(modifier = Modifier.height(12.dp))
                IosSecondaryButton(
                    text = step.jumpLabel,
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    onClick = onJump,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tutorial_jump_${step.targetModule.name.lowercase()}")
                )
            }
        }
    }
}
