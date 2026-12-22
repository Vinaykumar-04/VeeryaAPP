package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonAccentBright
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sign

enum class VeeryaFinishMode(val label: String) {
    FORGED("FORGED"),
    CRIMSON("CRIMSON"),
    STEALTH("STEALTH")
}

private val BrutalSlamEasing = CubicBezierEasing(0.12f, 0.96f, 0.22f, 1.0f)
private val BrutalSnapEasing = CubicBezierEasing(0.18f, 0.95f, 0.25f, 1.0f)

/**
 * Razor-sharp, brutalist, CNC-machined 3D Veerya Charya Logo Stage:
 * - Impact slam entrance with crisp crimson shockwave + hardware haptic thud
 * - Laser-bar slice reveal of wide-tracked "VEERYA CHARYA" lockup
 * - Precision split-facet metallic lighting on the exact V + Leaf monogram
 * - Full 3D drag-to-rotate interactive inspection with live YAW / PITCH telemetry
 * - Interactive finish switcher (FORGED / CRIMSON / STEALTH)
 */
@Composable
fun VeeryaLogo3DStage(
    replayKey: Int,
    onRevealComplete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    var finishMode by remember { mutableStateOf(VeeryaFinishMode.FORGED) }

    // Brutalist mechanical choreography animatables
    val slamProgress = remember { Animatable(0f) }
    val shockwaveProgress = remember { Animatable(0f) }
    val lockupShift = remember { Animatable(0f) }
    val laserReveal = remember { Animatable(0f) }

    // Interactive 3D drag physics
    var dragRotY by remember { mutableFloatStateOf(0f) }
    var dragRotX by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSignY by remember { mutableFloatStateOf(0f) }
    val springRotY = remember { Animatable(0f) }
    val springRotX = remember { Animatable(0f) }

    LaunchedEffect(replayKey) {
        slamProgress.snapTo(0f)
        shockwaveProgress.snapTo(0f)
        lockupShift.snapTo(0f)
        laserReveal.snapTo(0f)

        // 1. BRUTAL SLAM IMPACT (0ms -> 380ms)
        slamProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 380, easing = BrutalSlamEasing)
        )
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)

        // Shockwave burst right on impact
        launch {
            shockwaveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = BrutalSlamEasing)
            )
        }

        delay(220)

        // 2. PRECISION SNAP TO LOCKUP + LASER SLICE WORDMARK REVEAL
        launch {
            lockupShift.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 440, easing = BrutalSnapEasing)
            )
        }
        delay(100)
        laserReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = BrutalSnapEasing)
        )
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onRevealComplete()
    }

    // Crisp razor metallic light sweep (mechanical, sharp, not floaty)
    val infinite = rememberInfiniteTransition(label = "veerya_brutal_sweep")
    val sheenSweep by infinite.animateFloat(
        initialValue = -0.7f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "metallic_sheen"
    )
    val microBreath by infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micro_yaw"
    )

    val liveRotY = ((if (isDragging) 0f else microBreath) + dragRotY + springRotY.value).coerceIn(-38f, 38f)
    val liveRotX = (dragRotX + springRotX.value + (1f - slamProgress.value) * 24f).coerceIn(-26f, 26f)
    val slamScale = 1.52f - (0.52f * slamProgress.value)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ARCHITECTURAL 3D MONOLITH FRAME
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(272.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(com.example.ui.theme.StudioPalette.StageMonolith)
                .border(BorderStroke(1.dp, com.example.ui.theme.StudioPalette.WhiteAlpha13), RoundedCornerShape(18.dp))
                .clipToBounds()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            lastSignY = sign(dragRotY)
                        },
                        onDragEnd = {
                            isDragging = false
                            val startY = dragRotY
                            val startX = dragRotX
                            dragRotY = 0f
                            dragRotX = 0f
                            scope.launch {
                                springRotY.snapTo(startY)
                                springRotY.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                            scope.launch {
                                springRotX.snapTo(startX)
                                springRotX.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            dragRotY = 0f
                            dragRotX = 0f
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        val nextY = (dragRotY + dragAmount.x * 0.28f).coerceIn(-34f, 34f)
                        val nextX = (dragRotX - dragAmount.y * 0.22f).coerceIn(-22f, 22f)
                        // Tactile haptic detent tick when crossing 0-degree center axis
                        val newSign = sign(nextY)
                        if (lastSignY != 0f && newSign != 0f && newSign != lastSignY) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        if (abs(nextY) > 1.5f) lastSignY = newSign
                        dragRotY = nextY
                        dragRotX = nextX
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val compactStage = maxWidth < 350.dp
            val emblemSize: Dp = if (compactStage) 84.dp else 98.dp
            val wordmarkFontSize = if (compactStage) 14.sp else 17.sp

            // Layer 1: Brutalist Architectural Grid, Corner Registration Brackets & Impact Shockwave
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawBrutalArchitecturalGrid(
                    rotY = liveRotY,
                    rotX = liveRotX,
                    shockwave = shockwaveProgress.value,
                    isCrimsonMode = finishMode == VeeryaFinishMode.CRIMSON
                )
            }

            // Top-left & Bottom-right live mechanical HUD telemetry
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "01 // FORGED MONOLITH",
                    style = MaterialTheme.typography.labelMedium,
                    color = com.example.ui.theme.StudioPalette.TextMutedZinc
                )
                Text(
                    text = if (isDragging) "ACTIVE INSPECT" else finishMode.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDragging) CrimsonAccentBright else com.example.ui.theme.StudioPalette.TextMutedZinc
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val yawFmt = String.format(Locale.US, "%+05.1f°", liveRotY)
                val pitchFmt = String.format(Locale.US, "%+05.1f°", liveRotX)
                Text(
                    text = "YAW $yawFmt   PITCH $pitchFmt",
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.StudioPalette.TextMutedZinc,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "DRAG 360°",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrimsonAccent
                )
            }

            // Layer 2: Forged 3D Veerya V + Leaf Crest & Laser-Sliced Wordmark Lockup
            val centerShiftDp = if (compactStage) 86.dp else 104.dp
            val emblemShiftX = centerShiftDp * (1f - lockupShift.value)

            Row(
                modifier = Modifier
                    .graphicsLayer {
                        cameraDistance = 12f * density.density
                        rotationY = liveRotY
                        rotationX = liveRotX
                        scaleX = slamScale
                        scaleY = slamScale
                        alpha = slamProgress.value.coerceIn(0f, 1f)
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                ForgedVeeryaEmblem3D(
                    rotY = liveRotY,
                    rotX = liveRotX,
                    sheenProgress = sheenSweep,
                    finishMode = finishMode,
                    modifier = Modifier
                        .offset(x = emblemShiftX)
                        .size(emblemSize)
                )

                Spacer(modifier = Modifier.width(if (compactStage) 8.dp else 12.dp))

                // Razor laser-sliced wordmark reveal
                Box(contentAlignment = Alignment.CenterStart) {
                    Text(
                        text = "VEERYA CHARYA",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = wordmarkFontSize,
                        letterSpacing = if (compactStage) 4.2.sp else 5.4.sp,
                        color = when (finishMode) {
                            VeeryaFinishMode.STEALTH -> com.example.ui.theme.StudioPalette.StageZincLight
                            else -> com.example.ui.theme.ObsidianForeground
                        },
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            clip = true
                            alpha = if (laserReveal.value > 0.02f) 1f else 0f
                            translationX = (1f - laserReveal.value) * -18f
                        }
                    )

                    // Crisp crimson laser scanner bar sweeping across during reveal
                    if (laserReveal.value in 0.01f..0.98f) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                        ) {
                            val beamX = size.width * laserReveal.value
                            // Mask unrevealed right portion cleanly
                            drawRect(
                                color = com.example.ui.theme.StudioPalette.StageMonolith,
                                topLeft = Offset(beamX, -6.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(size.width - beamX + 8.dp.toPx(), size.height + 12.dp.toPx())
                            )
                            // Sharp glowing crimson laser cut line
                            drawLine(
                                color = CrimsonAccentBright,
                                start = Offset(beamX, -4.dp.toPx()),
                                end = Offset(beamX, size.height + 4.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Square
                            )
                        }
                    }
                }
            }
        }

        // INTERACTIVE FINISH MODE SELECTOR BAR (FORGED / CRIMSON / STEALTH)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VeeryaFinishMode.entries.forEach { mode ->
                val selected = mode == finishMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) CrimsonAccent else com.example.ui.theme.StudioPalette.StageCardDark)
                        .border(
                            BorderStroke(1.dp, if (selected) CrimsonAccent else com.example.ui.theme.StudioPalette.WhiteAlpha12),
                            RoundedCornerShape(10.dp)
                        )
                        .testTag("welcome_finish_${mode.name.lowercase()}")
                        .clickable {
                            finishMode = mode
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.StageMutedCool,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * CNC-machined, split-facet 3D Veerya V + Leaf Crest.
 * Uses razor-sharp geometric lines, tight directional 12-layer metallic extrusion,
 * dynamic facet lighting driven by live 3D pitch/yaw angles, and sharp bevel specular edges.
 */
@Composable
fun ForgedVeeryaEmblem3D(
    rotY: Float,
    rotX: Float,
    sheenProgress: Float,
    finishMode: VeeryaFinishMode,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Exact precision vector silhouettes matching reference video
        val vPath = buildSharpVeeryaVPath(w, h)
        val vRightFacet = buildSharpVeeryaVRightFacet(w, h)
        val leafFullPath = buildSharpVeeryaLeafPath(w, h)
        val leafLowerFacet = buildSharpLeafLowerFacet(w, h)

        // Dynamic directional light factor driven by real-time 3D rotation
        val lightBias = (rotY / 36f).coerceIn(-1f, 1f)

        // 1. Grounded brutal drop-cast shadow
        val shadowDropY = 7.dp.toPx()
        withTransform({ translate(left = -rotY * 0.25f, top = shadowDropY + rotX * 0.15f) }) {
            drawPath(vPath, color = com.example.ui.theme.PureOledBlack.copy(alpha = 0.72f))
            drawPath(leafFullPath, color = com.example.ui.theme.PureOledBlack.copy(alpha = 0.72f))
        }

        // 2. Precision 12-layer CNC metallic extrusion stack
        val layers = 12
        val stepX = (-rotY / 32f) * 0.95.dp.toPx() - 0.18.dp.toPx()
        val stepY = (rotX / 24f) * 0.75.dp.toPx() + 0.36.dp.toPx()

        val vExtrudeBase = when (finishMode) {
            VeeryaFinishMode.FORGED -> com.example.ui.theme.StudioPalette.StageForgedExtrude
            VeeryaFinishMode.CRIMSON -> com.example.ui.theme.StudioPalette.EmberForgedExtrude
            VeeryaFinishMode.STEALTH -> com.example.ui.theme.StudioPalette.StageStealthBase
        }
        val leafExtrudeBase = when (finishMode) {
            VeeryaFinishMode.FORGED -> com.example.ui.theme.StudioPalette.EmberForgedLeaf
            VeeryaFinishMode.CRIMSON -> com.example.ui.theme.StudioPalette.EmberCrimsonLeaf
            VeeryaFinishMode.STEALTH -> com.example.ui.theme.StudioPalette.EmberStealthLeaf
        }

        for (i in layers downTo 1) {
            val depthRatio = i.toFloat() / layers.toFloat()
            withTransform({ translate(left = stepX * i, top = stepY * i) }) {
                drawPath(
                    path = vPath,
                    color = vExtrudeBase.copy(alpha = (1f - depthRatio * 0.45f))
                )
                drawPath(
                    path = leafFullPath,
                    color = leafExtrudeBase.copy(alpha = (1f - depthRatio * 0.40f))
                )
            }
        }

        // 3. Front Chiseled V Face (2-tone brushed metallic bevel shading)
        val vPrimaryBrush = when (finishMode) {
            VeeryaFinishMode.FORGED -> Brush.linearGradient(
                colors = listOf(
                    com.example.ui.theme.ObsidianForeground,
                    com.example.ui.theme.StudioPalette.StageForgedMid,
                    com.example.ui.theme.StudioPalette.StageForgedPeak
                ),
                start = Offset(w * (0.1f + lightBias * 0.25f), 0f),
                end = Offset(w * 0.65f, h)
            )
            VeeryaFinishMode.CRIMSON -> Brush.linearGradient(
                colors = listOf(CrimsonAccentBright, CrimsonAccent, com.example.ui.theme.StudioPalette.EmberCrimsonDark),
                start = Offset(w * (0.1f + lightBias * 0.25f), 0f),
                end = Offset(w * 0.65f, h)
            )
            VeeryaFinishMode.STEALTH -> Brush.linearGradient(
                colors = listOf(
                    com.example.ui.theme.StudioPalette.StageStealthLit,
                    com.example.ui.theme.StudioPalette.TextDarkAlt,
                    com.example.ui.theme.StudioPalette.StageStealthMid
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.65f, h)
            )
        }
        drawPath(path = vPath, brush = vPrimaryBrush)

        // Subtle chiseled inner-right shadow bevel on the V stem for hyper-realistic 3D knife-edge depth
        clipPath(vPath) {
            drawPath(
                path = vRightFacet,
                color = com.example.ui.theme.PureOledBlack.copy(alpha = (0.18f - lightBias * 0.08f).coerceIn(0.06f, 0.28f))
            )
        }

        // Crisp machined edge highlight on V perimeter
        drawPath(
            path = vPath,
            color = when (finishMode) {
                VeeryaFinishMode.STEALTH -> CrimsonAccent.copy(alpha = 0.65f)
                else -> com.example.ui.theme.ObsidianForeground.copy(alpha = 0.52f)
            },
            style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Miter)
        )

        // 4. Front Sculpted Leaf Face with SPLIT-FACET CENTRAL SPINE LIGHTING (Photorealistic 3D Relief!)
        val upperLeafBrush = when (finishMode) {
            VeeryaFinishMode.STEALTH -> Brush.linearGradient(
                colors = listOf(CrimsonAccentBright, CrimsonAccent),
                start = Offset(w * 0.94f, h * 0.12f),
                end = Offset(w * 0.52f, h * 0.60f)
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    com.example.ui.theme.StudioPalette.EmberLeafHighlight,
                    CrimsonAccent,
                    com.example.ui.theme.StudioPalette.EmberCrimsonEdge
                ),
                start = Offset(w * (0.94f + lightBias * 0.12f), h * 0.10f),
                end = Offset(w * 0.50f, h * 0.60f)
            )
        }
        val lowerLeafBrush = Brush.linearGradient(
            colors = listOf(
                com.example.ui.theme.StudioPalette.EmberLeafMid,
                com.example.ui.theme.StudioPalette.EmberLeafShadow
            ),
            start = Offset(w * 0.92f, h * 0.16f),
            end = Offset(w * 0.54f, h * 0.62f)
        )

        drawPath(path = leafFullPath, brush = upperLeafBrush)
        clipPath(leafFullPath) {
            drawPath(path = leafLowerFacet, brush = lowerLeafBrush)
            // Razor-sharp bright specular midrib ridge line down the leaf spine
            drawLine(
                color = com.example.ui.theme.ObsidianForeground.copy(alpha = (0.45f + lightBias * 0.20f).coerceIn(0.20f, 0.72f)),
                start = Offset(w * 0.545f, h * 0.585f),
                end = Offset(w * 0.925f, h * 0.145f),
                strokeWidth = 1.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        drawPath(
            path = leafFullPath,
            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.34f),
            style = Stroke(width = 0.85.dp.toPx(), join = StrokeJoin.Miter)
        )

        // 5. Sharp Diagonal Brushed-Steel Specular Glint Sweep (tight razor band!)
        val beamCenter = sheenProgress * (w + h)
        val glintBrush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                com.example.ui.theme.ObsidianForeground.copy(alpha = 0.08f),
                com.example.ui.theme.ObsidianForeground.copy(alpha = 0.62f),
                com.example.ui.theme.ObsidianForeground.copy(alpha = 0.08f),
                Color.Transparent
            ),
            start = Offset(beamCenter - w * 0.14f, 0f),
            end = Offset(beamCenter + w * 0.14f, h)
        )
        clipPath(vPath) { drawRect(brush = glintBrush) }
        clipPath(leafFullPath) { drawRect(brush = glintBrush) }
    }
}

/**
 * Razor-sharp geometric Veerya Serif V silhouette matching the reference video emblem precisely.
 */
private fun buildSharpVeeryaVPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.055f, h * 0.14f)
    lineTo(w * 0.425f, h * 0.14f)
    lineTo(w * 0.425f, h * 0.168f)
    // Crisp architectural serif bracket
    cubicTo(
        w * 0.355f, h * 0.175f,
        w * 0.335f, h * 0.205f,
        w * 0.365f, h * 0.275f
    )
    // Razor-straight inner left leg into the exact cleft
    lineTo(w * 0.535f, h * 0.665f)
    // Sharp inner-right diagonal tip before the negative-space leaf split
    lineTo(w * 0.588f, h * 0.555f)
    // Needle-sharp bottom apex of the V
    lineTo(w * 0.478f, h * 0.895f)
    // Razor-straight outer left edge ascending into the top-left serif
    lineTo(w * 0.165f, h * 0.235f)
    cubicTo(
        w * 0.142f, h * 0.185f,
        w * 0.112f, h * 0.172f,
        w * 0.055f, h * 0.168f
    )
    close()
}

private fun buildSharpVeeryaVRightFacet(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.245f, h * 0.14f)
    lineTo(w * 0.43f, h * 0.14f)
    lineTo(w * 0.60f, h * 0.56f)
    lineTo(w * 0.478f, h * 0.895f)
    close()
}

/**
 * Sharp sculpted botanical leaf with taut knife-edge silhouette matching the reference video.
 */
private fun buildSharpVeeryaLeafPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.538f, h * 0.592f)
    // Taut upper blade curve sweeping into needle-sharp upper-right tip
    cubicTo(
        w * 0.495f, h * 0.355f,
        w * 0.615f, h * 0.145f,
        w * 0.945f, h * 0.125f
    )
    // Sculpted lower blade curve sweeping cleanly back to base
    cubicTo(
        w * 0.845f, h * 0.255f,
        w * 0.835f, h * 0.545f,
        w * 0.538f, h * 0.592f
    )
    close()
}

private fun buildSharpLeafLowerFacet(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.538f, h * 0.592f)
    lineTo(w * 0.945f, h * 0.125f)
    cubicTo(
        w * 0.845f, h * 0.255f,
        w * 0.835f, h * 0.545f,
        w * 0.538f, h * 0.592f
    )
    close()
}

/**
 * Precision Brutalist Architectural Grid + Corner Reticle Brackets + Impact Shockwave Ring.
 */
private fun DrawScope.drawBrutalArchitecturalGrid(
    rotY: Float,
    rotX: Float,
    shockwave: Float,
    isCrimsonMode: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    // Subtle parallax shift on background tactical grid lines as user drags in 3D
    val parallaxX = -rotY * 0.45f
    val parallaxY = rotX * 0.35f

    val gridColor = com.example.ui.theme.StudioPalette.WhiteAlpha05
    val cell = 36.dp.toPx()
    var x = (cx + parallaxX) % cell
    while (x < w) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.75.dp.toPx())
        x += cell
    }
    var y = (cy + parallaxY) % cell
    while (y < h) {
        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.75.dp.toPx())
        y += cell
    }

    // Precision central crosshair axes
    val axisColor = com.example.ui.theme.StudioPalette.WhiteAlpha085
    drawLine(axisColor, Offset(cx + parallaxX * 0.5f, 28.dp.toPx()), Offset(cx + parallaxX * 0.5f, h - 28.dp.toPx()), strokeWidth = 0.8.dp.toPx())
    drawLine(axisColor, Offset(24.dp.toPx(), cy + parallaxY * 0.5f), Offset(w - 24.dp.toPx(), cy + parallaxY * 0.5f), strokeWidth = 0.8.dp.toPx())

    // Razor-sharp crimson directional spotlight tightly focused behind the crest
    val spotCenter = Offset(cx + rotY * 1.4f, cy - rotX * 1.1f)
    val spotRadius = size.minDimension * 0.58f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CrimsonAccent.copy(alpha = if (isCrimsonMode) 0.22f else 0.14f),
                Color.Transparent
            ),
            center = spotCenter,
            radius = spotRadius
        ),
        radius = spotRadius,
        center = spotCenter
    )

    // Sharp corner architectural registration brackets
    val pad = 10.dp.toPx()
    val arm = 12.dp.toPx()
    val bracketColor = CrimsonAccent.copy(alpha = 0.65f)
    val strokeW = 1.5.dp.toPx()
    // Top-left
    drawLine(bracketColor, Offset(pad, pad), Offset(pad + arm, pad), strokeW)
    drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + arm), strokeW)
    // Top-right
    drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad - arm, pad), strokeW)
    drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + arm), strokeW)
    // Bottom-left
    drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + arm, h - pad), strokeW)
    drawLine(bracketColor, Offset(pad, h - pad), Offset(pad, h - pad - arm), strokeW)
    // Bottom-right
    drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad - arm, h - pad), strokeW)
    drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - arm), strokeW)

    // Crisp slam-impact shockwave ring expanding cleanly on entrance
    if (shockwave in 0.01f..0.99f) {
        val ringR = size.minDimension * (0.14f + 0.56f * shockwave)
        val alpha = (1f - shockwave).coerceIn(0f, 1f)
        drawCircle(
            color = CrimsonAccentBright.copy(alpha = alpha * 0.85f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = (2.4f * alpha + 0.5f).dp.toPx())
        )
    }
}
