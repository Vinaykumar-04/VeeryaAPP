package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppCustomization
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaTheme
import kotlin.math.roundToInt

enum class CoachmarkStep(
    val index: Int,
    val tag: String,
    val title: String,
    val spotlightFractionTop: Float,
    val spotlightFractionHeight: Float,
    val tryItLabel: String
) {
    TRAIN(0, "MISSION 1 OF 4 · TRAIN", "Pick a muscle", 0.14f, 0.22f, "Open Train"),
    FUEL(1, "MISSION 2 OF 4 · FUEL", "Log a sample meal", 0.26f, 0.22f, "Open Fuel"),
    CHARYA(2, "MISSION 3 OF 4 · CHARYA", "Close a ring", 0.36f, 0.24f, "Open Charya"),
    SHARE(3, "MISSION 4 OF 4 · SHARE", "Frame your card", 0.18f, 0.22f, "Share Studio")
}

private enum class VMarkMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
    ACCENT("Accent")
}

private fun acharyaMissionPrompt(step: CoachmarkStep, quoteTone: String): String {
    val isRoast = quoteTone == AppCustomization.QUOTE_TONE_ROAST
    val isFriendly = quoteTone == AppCustomization.QUOTE_TONE_FRIENDLY
    return when (step) {
        CoachmarkStep.TRAIN -> when {
            isRoast -> "Check recovery before you ego-lift."
            isFriendly -> "Tap Front/Back and pick a muscle."
            else -> "Switch view and select a muscle."
        }
        CoachmarkStep.FUEL -> when {
            isRoast -> "Tap a meal. No macro excuses."
            isFriendly -> "Tap a chip to compare instant estimates."
            else -> "Select a sample meal to preview parsing."
        }
        CoachmarkStep.CHARYA -> when {
            isRoast -> "Tap a toggle. Actually close a ring."
            isFriendly -> "Complete one ritual to fill the ring."
            else -> "Toggle one pillar to update the ring."
        }
        CoachmarkStep.SHARE -> when {
            isRoast -> "Drag the pill, earn the post."
            isFriendly -> "Drag the pill or switch the V tint."
            else -> "Reposition the HUD and preview contrast."
        }
    }
}

/**
 * Hands-on mini-mission interactive tutorial overlay rendered above the live UI.
 * Keeps copy strictly to a punchy title + 1-line action prompt per mission, with
 * measured live widget spotlight cutouts and instant mission-done check bursts.
 */
@Composable
fun InteractiveCoachmarkOverlay(
    quoteTone: String,
    readinessScore: Int,
    onTryStep: (CoachmarkStep) -> Unit,
    onFinish: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val density = LocalDensity.current
    val targetRegistry = LocalCoachmarkTargets.current

    var stepIndex by remember { mutableIntStateOf(0) }
    val step = CoachmarkStep.entries[stepIndex]

    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var overlayRootOffset by remember { mutableStateOf(Offset.Zero) }

    // Mission completion booleans
    var trainDone by remember { mutableStateOf(false) }
    var fuelDone by remember { mutableStateOf(false) }
    var charyaDone by remember { mutableStateOf(false) }
    var shareDone by remember { mutableStateOf(false) }

    val currentDone = when (step) {
        CoachmarkStep.TRAIN -> trainDone
        CoachmarkStep.FUEL -> fuelDone
        CoachmarkStep.CHARYA -> charyaDone
        CoachmarkStep.SHARE -> shareDone
    }

    // Mission 1 state: Front/Back + muscle
    var isBackView by remember { mutableStateOf(false) }
    var previewMuscle by remember { mutableStateOf("Chest") }
    val previewRecovery = remember(previewMuscle) {
        when (previewMuscle) {
            "Chest" -> 86
            "Back" -> 62
            "Legs" -> 34
            "Glutes" -> 78
            else -> 92
        }
    }

    // Mission 2 state: sample meal chip -> Offline vs Acharya badge
    var pickedSampleMeal by remember { mutableStateOf<String?>(null) }
    val isAcharyaSample = pickedSampleMeal == "Chicken biryani bowl"

    // Mission 3 state: ring fill animation
    var ringTrain by remember { mutableFloatStateOf(0.55f) }
    var ringFuel by remember { mutableFloatStateOf(0.45f) }
    var ringHabit by remember { mutableFloatStateOf(0.60f) }

    val animTrain by animateFloatAsState(ringTrain, tween(420, easing = FastOutSlowInEasing), label = "tut_train")
    val animFuel by animateFloatAsState(ringFuel, tween(420, easing = FastOutSlowInEasing), label = "tut_fuel")
    val animHabit by animateFloatAsState(ringHabit, tween(420, easing = FastOutSlowInEasing), label = "tut_habit")

    // Mission 4 state: draggable HUD + adaptive real Veerya V emblem (measured bounds)
    var hudOffsetX by remember { mutableFloatStateOf(0f) }
    var hudOffsetY by remember { mutableFloatStateOf(0f) }
    var shareBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var hudPillSize by remember { mutableStateOf(IntSize.Zero) }
    var vMarkMode by remember { mutableStateOf(VMarkMode.AUTO) }

    val padPx = with(density) { 8.dp.toPx() }
    val defaultMarginPx = with(density) { 20.dp.toPx() }
    val targetRect: Rect = remember(step, overlaySize, overlayRootOffset, targetRegistry?.rectFor(step)) {
        val w = overlaySize.width.toFloat()
        val h = overlaySize.height.toFloat()
        if (w < 120f || h < 160f) return@remember Rect.Zero
        val safeMargin = defaultMarginPx.coerceAtMost((w - 24f) / 2f).coerceAtLeast(0f)
        val fallbackRect = Rect(
            left = safeMargin,
            top = h * step.spotlightFractionTop,
            right = (w - safeMargin).coerceAtLeast(safeMargin + 24f),
            bottom = (h * (step.spotlightFractionTop + step.spotlightFractionHeight))
                .coerceAtLeast(h * step.spotlightFractionTop + 24f)
        )
        val measured = targetRegistry?.rectFor(step)
        if (measured != null && measured.width > 12f && measured.height > 12f) {
            val rawLeft = measured.left - overlayRootOffset.x - padPx
            val rawTop = measured.top - overlayRootOffset.y - padPx
            val rawRight = measured.right - overlayRootOffset.x + padPx
            val rawBottom = measured.bottom - overlayRootOffset.y + padPx
            if (rawBottom <= 0f || rawTop >= h * 0.85f || rawRight <= 0f || rawLeft >= w) {
                fallbackRect
            } else {
                val maxLeft = (w - 48f).coerceAtLeast(6f)
                val maxTop = (h - 64f).coerceAtLeast(6f)
                val localLeft = rawLeft.coerceIn(6f, maxLeft)
                val localTop = rawTop.coerceIn(6f, maxTop)
                val minRight = (localLeft + 36f).coerceAtMost(w - 6f)
                val maxRight = (w - 6f).coerceAtLeast(minRight)
                val minBottom = (localTop + 36f).coerceAtMost(h - 6f)
                val maxBottom = (h - 6f).coerceAtLeast(minBottom)
                Rect(localLeft, localTop, rawRight.coerceIn(minRight, maxRight), rawBottom.coerceIn(minBottom, maxBottom))
            }
        } else {
            fallbackRect
        }
    }

    val animLeft by animateFloatAsState(targetRect.left, tween(280), label = "spot_left")
    val animTop by animateFloatAsState(targetRect.top, tween(280), label = "spot_top")
    val animWidth by animateFloatAsState(targetRect.width, tween(280), label = "spot_width")
    val animHeight by animateFloatAsState(targetRect.height, tween(280), label = "spot_height")

    BackHandler {
        haptics.tap()
        if (stepIndex > 0) stepIndex -= 1 else onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { overlaySize = it }
            .onGloballyPositioned { overlayRootOffset = it.positionInRoot() }
            .testTag("interactive_coachmark_overlay")
    ) {
        // Dimmed scrim with transparent live spotlight cutout
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = vc.background.copy(alpha = 0.80f))
            if (animWidth > 4f && animHeight > 4f) {
                val corner = 24.dp.toPx()
                val cutPos = Offset(animLeft, animTop)
                val cutSize = Size(animWidth, animHeight)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = cutPos,
                    size = cutSize,
                    cornerRadius = CornerRadius(corner, corner),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = if (currentDone) vc.green else vc.accent.copy(alpha = 0.92f),
                    topLeft = cutPos,
                    size = cutSize,
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Top progress dots & Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoachmarkStep.entries.forEach { s ->
                    val isStepDone = when (s) {
                        CoachmarkStep.TRAIN -> trainDone
                        CoachmarkStep.FUEL -> fuelDone
                        CoachmarkStep.CHARYA -> charyaDone
                        CoachmarkStep.SHARE -> shareDone
                    }
                    val dotColor = when {
                        isStepDone -> vc.green
                        s.index <= stepIndex -> vc.accent
                        else -> vc.border
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Tab,
                                onClickLabel = "Go to step ${s.index + 1}"
                            ) {
                                haptics.select()
                                stepIndex = s.index
                            }
                            .padding(horizontal = 3.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(
                                    width = if (s.index == stepIndex) 26.dp else 10.dp,
                                    height = 7.dp
                                )
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
            TextButton(
                onClick = {
                    haptics.tap()
                    onFinish()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("coachmark_skip_button")
            ) {
                Text("Skip", color = vc.foreground, fontWeight = FontWeight.SemiBold)
            }
        }

        // Minimal hands-on mission card docked cleanly at bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(vc.surfaceElevated)
                .border(BorderStroke(1.dp, if (currentDone) vc.green.copy(alpha = 0.6f) else vc.border), RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = step.tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentDone) vc.green else vc.accent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                AnimatedVisibility(
                    visible = currentDone,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vc.green.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, vc.green.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = "Mission done", tint = vc.green, modifier = Modifier.size(12.dp))
                            Text("Done", style = MaterialTheme.typography.labelSmall, color = vc.green, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = step.title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 22.sp,
                    color = vc.foreground,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = acharyaMissionPrompt(step, quoteTone),
                    style = MaterialTheme.typography.bodyMedium,
                    color = vc.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Hands-on mini sandbox per mission
            when (step) {
                CoachmarkStep.TRAIN -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(vc.background)
                            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    isBackView = !isBackView
                                    previewMuscle = if (isBackView) "Back" else "Chest"
                                    if (!trainDone) {
                                        trainDone = true
                                        haptics.success()
                                    } else {
                                        haptics.select()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = vc.accentSoft,
                                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(if (isBackView) "BACK" else "FRONT", style = MaterialTheme.typography.labelSmall, color = vc.accent, fontWeight = FontWeight.Bold)
                                }
                            }
                            val choices = if (isBackView) listOf("Back", "Glutes") else listOf("Chest", "Legs")
                            choices.forEach { m ->
                                val selected = previewMuscle == m
                                Surface(
                                    onClick = {
                                        previewMuscle = m
                                        if (!trainDone) {
                                            trainDone = true
                                            haptics.success()
                                        } else {
                                            haptics.select()
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) vc.accent else vc.surfaceElevated,
                                    border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(m, style = MaterialTheme.typography.labelMedium, color = if (selected) vc.onAccent else vc.foreground, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        val bandColor = when {
                            previewRecovery >= 80 -> vc.green
                            previewRecovery >= 40 -> vc.amber
                            else -> vc.red
                        }
                        val animRecovery by animateFloatAsState(
                            targetValue = previewRecovery / 100f,
                            animationSpec = tween(360, easing = FastOutSlowInEasing),
                            label = "tut_recovery_bar"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$previewMuscle · $previewRecovery% ready",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = bandColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (previewRecovery >= 80) "Peak" else if (previewRecovery >= 40) "Moderate" else "Recover",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vc.muted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(vc.surfaceElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animRecovery)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(bandColor)
                                )
                            }
                        }
                    }
                }

                CoachmarkStep.FUEL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("3 eggs + toast", "Chicken biryani bowl").forEach { meal ->
                                val selected = pickedSampleMeal == meal
                                Surface(
                                    onClick = {
                                        pickedSampleMeal = meal
                                        if (!fuelDone) {
                                            fuelDone = true
                                            haptics.success()
                                        } else {
                                            haptics.select()
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) vc.accentSoft else vc.background,
                                    border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = meal,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vc.foreground,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (pickedSampleMeal != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAcharyaSample) vc.accentSoft else vc.green.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, if (isAcharyaSample) vc.accent.copy(alpha = 0.5f) else vc.green.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAcharyaSample) Icons.Filled.AutoAwesome else Icons.Filled.OfflineBolt,
                                        contentDescription = null,
                                        tint = if (isAcharyaSample) vc.accent else vc.green,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isAcharyaSample) "Acharya Estimate · ~540 kcal" else "Offline Estimate · ~310 kcal",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = vc.foreground,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isAcharyaSample) "P 34g · C 58g · F 18g" else "P 21g · C 26g · F 14g",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vc.muted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                CoachmarkStep.CHARYA -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(vc.background)
                            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val tColor = vc.accent
                        val fColor = vc.green
                        val hColor = vc.amber
                        Canvas(modifier = Modifier.size(62.dp)) {
                            val strokeW = 6.dp.toPx()
                            drawArc(tColor.copy(alpha = 0.2f), 0f, 360f, false, style = Stroke(strokeW, cap = StrokeCap.Round))
                            drawArc(tColor, -90f, animTrain * 360f, false, style = Stroke(strokeW, cap = StrokeCap.Round))
                            val inset1 = strokeW * 1.45f
                            drawArc(fColor.copy(alpha = 0.2f), 0f, 360f, false, topLeft = Offset(inset1, inset1), size = Size(size.width - inset1 * 2, size.height - inset1 * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                            drawArc(fColor, -90f, animFuel * 360f, false, topLeft = Offset(inset1, inset1), size = Size(size.width - inset1 * 2, size.height - inset1 * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                            val inset2 = strokeW * 2.9f
                            drawArc(hColor.copy(alpha = 0.2f), 0f, 360f, false, topLeft = Offset(inset2, inset2), size = Size(size.width - inset2 * 2, size.height - inset2 * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                            drawArc(hColor, -90f, animHabit * 360f, false, topLeft = Offset(inset2, inset2), size = Size(size.width - inset2 * 2, size.height - inset2 * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniToggleChip("Train", vc.accent) {
                                ringTrain = if (ringTrain >= 0.99f) 0.55f else 1f
                                if (!charyaDone) { charyaDone = true; haptics.success() } else haptics.select()
                            }
                            MiniToggleChip("Fuel", vc.green) {
                                ringFuel = if (ringFuel >= 0.99f) 0.45f else 1f
                                if (!charyaDone) { charyaDone = true; haptics.success() } else haptics.select()
                            }
                            MiniToggleChip("Habit", vc.amber) {
                                ringHabit = if (ringHabit >= 0.99f) 0.60f else 1f
                                if (!charyaDone) { charyaDone = true; haptics.success() } else haptics.select()
                            }
                        }
                    }
                }

                CoachmarkStep.SHARE -> {
                    val vColor by animateColorAsState(
                        when (vMarkMode) {
                            VMarkMode.AUTO -> vc.accent
                            VMarkMode.LIGHT -> vc.onMedia
                            VMarkMode.DARK -> vc.mediaScrim
                            VMarkMode.ACCENT -> vc.red
                        },
                        label = "v_mark_color"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val padPxBox = with(density) { 10.dp.toPx() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(94.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            vc.accent.copy(alpha = 0.28f),
                                            vc.surfaceField,
                                            vc.foreground.copy(alpha = 0.22f)
                                        )
                                    )
                                )
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                                .onSizeChanged { shareBoxSize = it }
                                .padding(10.dp)
                        ) {
                            // Subtle frosted backing behind V mark so Dark tint stays visible
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (vMarkMode == VMarkMode.DARK) vc.foreground.copy(alpha = 0.72f)
                                        else vc.background.copy(alpha = 0.35f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.veerya_brand_app_icon_transparent),
                                    contentDescription = "Veerya V Emblem preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                        .drawWithCache {
                                            val tint = Brush.linearGradient(listOf(vColor, vColor.copy(alpha = 0.85f)))
                                            onDrawWithContent {
                                                drawContent()
                                                drawRect(brush = tint, blendMode = BlendMode.SrcIn)
                                            }
                                        }
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = vc.surfaceElevated.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .onSizeChanged { hudPillSize = it }
                                    .offset { IntOffset(hudOffsetX.roundToInt(), hudOffsetY.roundToInt()) }
                                    .align(Alignment.CenterStart)
                                    .pointerInput(shareBoxSize, hudPillSize) {
                                        val innerW = (shareBoxSize.width - padPxBox * 2f).coerceAtLeast(1f)
                                        val innerH = (shareBoxSize.height - padPxBox * 2f).coerceAtLeast(1f)
                                        val maxX = (innerW - hudPillSize.width).coerceAtLeast(0f)
                                        val maxY = ((innerH - hudPillSize.height) / 2f).coerceAtLeast(0f)
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            hudOffsetX = (hudOffsetX + dragAmount.x).coerceIn(0f, maxX)
                                            hudOffsetY = (hudOffsetY + dragAmount.y).coerceIn(-maxY, maxY)
                                            if (!shareDone) {
                                                shareDone = true
                                                haptics.success()
                                            }
                                        }
                                    }
                            ) {
                                Text(
                                    text = "READINESS $readinessScore · Drag me",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vc.foreground,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VMarkMode.entries.forEach { mode ->
                                val selected = vMarkMode == mode
                                Surface(
                                    onClick = {
                                        vMarkMode = mode
                                        if (!shareDone) { shareDone = true; haptics.success() } else haptics.select()
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) vc.accentSoft else vc.background,
                                    border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(mode.label, style = MaterialTheme.typography.labelSmall, color = if (selected) vc.accent else vc.muted, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (stepIndex > 0) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            stepIndex -= 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = vc.background,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("coachmark_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous mission",
                                tint = vc.foreground,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onTryStep(step)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("coachmark_try_it_button")
                ) {
                    Text(step.tryItLabel, color = vc.accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = {
                        if (stepIndex < CoachmarkStep.entries.lastIndex) {
                            haptics.select()
                            stepIndex += 1
                        } else {
                            haptics.success()
                            onFinish()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (currentDone) vc.green else vc.accent,
                        contentColor = vc.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("coachmark_next_button")
                ) {
                    Text(
                        text = if (stepIndex < CoachmarkStep.entries.lastIndex) "Next" else "Finish Tour",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniToggleChip(label: String, tint: Color, onClick: () -> Unit) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = vc.foreground, fontWeight = FontWeight.Bold)
        }
    }
}
