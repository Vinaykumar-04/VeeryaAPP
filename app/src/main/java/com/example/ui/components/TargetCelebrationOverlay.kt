package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CelebrationBadge {
    CHECK,
    TROPHY,
    WATER,
    SLEEP,
    FLAME,
    STEPS,
    NUTRITION,
    WORKOUT,
    GOAL
}

data class TargetCelebrationEvent(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String,
    val section: String = "Target Complete",
    val badge: CelebrationBadge = CelebrationBadge.CHECK,
    val showShareStoryCta: Boolean = false
)

private data class CelebrationSpark(
    val angleRad: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val colorSlot: Int,
    val isDiamond: Boolean
)

@Composable
fun TargetCelebrationOverlay(
    event: TargetCelebrationEvent?,
    onDismiss: () -> Unit,
    onShareStory: (() -> Unit)? = null,
    suppressPresentation: Boolean = false,
    queuedCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val ringSweep = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0.6f) }

    val sparks = remember {
        List(26) { i ->
            val angle = ((i.toFloat() / 26f) * 2f * PI.toFloat()) + ((i % 3) * 0.08f)
            val speed = 0.65f + ((i * 37) % 10) * 0.055f
            val size = 2.6f + ((i * 19) % 5) * 0.85f
            CelebrationSpark(
                angleRad = angle,
                speedFactor = speed,
                radiusDp = size,
                colorSlot = i % 5,
                isDiamond = i % 3 == 0
            )
        }
    }

    val shouldShow = event != null && !suppressPresentation

    LaunchedEffect(event?.id, suppressPresentation) {
        if (event != null && !suppressPresentation) {
            haptics.milestone()
            ringSweep.snapTo(0f)
            checkProgress.snapTo(0f)
            burstProgress.snapTo(0f)
            badgeScale.snapTo(0.55f)

            launch {
                badgeScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                ringSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            launch {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 980, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                delay(180L)
                checkProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
            delay(if (event.showShareStoryCta && onShareStory != null) 6500L else 2400L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = shouldShow,
        enter = fadeIn(tween(200)) + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
        ),
        exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.94f, animationSpec = tween(220)),
        modifier = modifier.fillMaxSize()
    ) {
        val current = event ?: return@AnimatedVisibility
        val accentTint = when (current.badge) {
            CelebrationBadge.WATER -> vc.cyan
            CelebrationBadge.SLEEP -> vc.accent
            CelebrationBadge.TROPHY, CelebrationBadge.GOAL -> vc.amber
            CelebrationBadge.FLAME -> vc.rose
            CelebrationBadge.STEPS, CelebrationBadge.NUTRITION, CelebrationBadge.WORKOUT, CelebrationBadge.CHECK -> vc.green
        }
        val sectionIcon = when (current.badge) {
            CelebrationBadge.TROPHY, CelebrationBadge.GOAL -> Icons.Filled.EmojiEvents
            CelebrationBadge.WATER -> Icons.Filled.WaterDrop
            CelebrationBadge.SLEEP -> Icons.Filled.Bedtime
            CelebrationBadge.FLAME -> Icons.Filled.LocalFireDepartment
            CelebrationBadge.STEPS -> Icons.AutoMirrored.Filled.DirectionsWalk
            CelebrationBadge.NUTRITION -> Icons.Filled.Restaurant
            CelebrationBadge.WORKOUT -> Icons.Filled.FitnessCenter
            CelebrationBadge.CHECK -> Icons.Filled.Check
        }

        val palette = listOf(accentTint, vc.accent, vc.cyan, vc.amber, vc.onMedia)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(vc.mediaScrim.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("target_celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Radial caustic shockwave & prismatic spark burst
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = minOf(size.width, size.height) * 0.44f
                val t = burstProgress.value

                if (t > 0.01f && t < 1f) {
                    val ringAlpha = (1f - t).coerceIn(0f, 1f)
                    // Primary dispersion shockwave
                    drawCircle(
                        color = accentTint.copy(alpha = ringAlpha * 0.42f),
                        radius = maxRadius * (0.28f + t * 0.72f),
                        center = center,
                        style = Stroke(width = (3.5.dp.toPx() * (1f - t * 0.65f)).coerceAtLeast(1f))
                    )
                    // Secondary cyan refraction echo
                    drawCircle(
                        color = vc.cyan.copy(alpha = ringAlpha * 0.24f),
                        radius = maxRadius * (0.22f + t * 0.84f),
                        center = center,
                        style = Stroke(width = (2.dp.toPx() * (1f - t * 0.5f)).coerceAtLeast(0.8f))
                    )
                }

                val sparkAlpha = (1f - ((t - 0.55f).coerceAtLeast(0f) / 0.45f)).coerceIn(0f, 1f)
                if (sparkAlpha > 0.01f) {
                    sparks.forEach { spark ->
                        val dist = maxRadius * (0.24f + t * 0.82f * spark.speedFactor)
                        val px = center.x + cos(spark.angleRad) * dist
                        val py = center.y + sin(spark.angleRad) * dist
                        val color = palette[spark.colorSlot].copy(alpha = sparkAlpha * 0.92f)
                        val r = spark.radiusDp.dp.toPx() * (1f - t * 0.35f)
                        if (spark.isDiamond) {
                            val diamond = Path().apply {
                                moveTo(px, py - r * 1.45f)
                                lineTo(px + r * 1.05f, py)
                                lineTo(px, py + r * 1.45f)
                                lineTo(px - r * 1.05f, py)
                                close()
                            }
                            drawPath(diamond, color = color)
                        } else {
                            drawCircle(color = color, radius = r, center = Offset(px, py))
                        }
                    }
                }
            }

            // Floating frosted-glass completion pop-up card
            FrostedGlassPopupSurface(
                accentColor = accentTint,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 26.dp),
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 316.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val s = 0.94f + (badgeScale.value - 0.55f).coerceIn(0f, 0.45f) * 0.133f
                        scaleX = s
                        scaleY = s
                    }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Section chip
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentTint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accentTint.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = sectionIcon,
                                contentDescription = null,
                                tint = accentTint,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = current.section.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentTint
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Animated glossy ring + self-drawing checkmark medallion
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .graphicsLayer {
                                scaleX = badgeScale.value
                                scaleY = badgeScale.value
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accentTint.copy(alpha = 0.28f),
                                            accentTint.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                        )

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 4.dp.toPx()
                            val inset = strokeW / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

                            // Subtle track
                            drawArc(
                                color = accentTint.copy(alpha = 0.18f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )

                            // Animated luminous sweep
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(accentTint, vc.cyan, accentTint)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * ringSweep.value,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )

                            // Self-drawing checkmark
                            val p = checkProgress.value
                            if (p > 0.01f) {
                                val fullCheck = Path().apply {
                                    moveTo(size.width * 0.30f, size.height * 0.52f)
                                    lineTo(size.width * 0.44f, size.height * 0.65f)
                                    lineTo(size.width * 0.71f, size.height * 0.37f)
                                }
                                val measure = PathMeasure()
                                measure.setPath(fullCheck, false)
                                val segment = Path()
                                measure.getSegment(0f, measure.length * p, segment, true)
                                drawPath(
                                    path = segment,
                                    color = accentTint,
                                    style = Stroke(
                                        width = 4.5.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = ClaudeSerifFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = vc.foreground,
                        textAlign = TextAlign.Center
                    )

                    if (current.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = current.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (queuedCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier.testTag("celebration_queued_badge")
                        ) {
                            Text(
                                text = "+$queuedCount more queued · tap to continue",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (current.showShareStoryCta && onShareStory != null) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Surface(
                            onClick = {
                                haptics.select()
                                onDismiss()
                                onShareStory()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("celebration_share_story_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share to Instagram Story",
                                    tint = vc.onAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Share Today's Win",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = vc.onAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
