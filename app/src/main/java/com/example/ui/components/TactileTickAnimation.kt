package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.haptics.VeeryaHapticEngine
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.launch

@Stable
data class TactileTickMotion(
    val rowScale: Float,
    val contentAlpha: Float,
    val badgeScale: Float,
    val checkAlpha: Float,
    val checkScale: Float,
    val haloScale: Float,
    val haloAlpha: Float
)

/**
 * Fires synchronized custom waveform + platform haptic feedback when ticking a daily habit,
 * ritual, checklist task, exercise, or goal milestone.
 */
fun triggerTactileTickHaptic(
    haptics: VeeryaHapticEngine,
    platformHaptics: HapticFeedback,
    nowChecked: Boolean,
    isMilestone: Boolean = false
) {
    if (nowChecked) {
        if (isMilestone) {
            platformHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            haptics.milestone()
        } else {
            platformHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            haptics.success()
        }
    } else {
        platformHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        haptics.tap()
    }
}

/**
 * Coordinates a smooth spring scale recoil, soft fade, checkmark pop, and concentric halo burst
 * whenever an item transitions between unchecked and checked states.
 *
 * Initial composition never fires a spurious burst animation.
 */
@Composable
fun rememberTactileTickMotion(
    checked: Boolean,
    dimmedAlpha: Float = 0.62f,
    label: String = "tactile_tick"
): TactileTickMotion {
    var previousChecked by remember { mutableStateOf(checked) }
    val rowScaleAnim = remember { Animatable(1f) }
    val badgeScaleAnim = remember { Animatable(1f) }
    val haloScaleAnim = remember { Animatable(0.85f) }
    val haloAlphaAnim = remember { Animatable(0f) }

    val contentAlpha by animateFloatAsState(
        targetValue = if (checked) dimmedAlpha else 1f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "${label}_content_alpha"
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "${label}_check_alpha"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.45f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "${label}_check_scale"
    )

    LaunchedEffect(checked) {
        if (checked == previousChecked) return@LaunchedEffect
        previousChecked = checked
        if (checked) {
            // Tactile scale-down recoil -> crisp spring pop + expanding halo fade-out
            launch {
                rowScaleAnim.snapTo(0.975f)
                rowScaleAnim.animateTo(
                    targetValue = 1.012f,
                    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                )
                rowScaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                badgeScaleAnim.snapTo(0.76f)
                badgeScaleAnim.animateTo(
                    targetValue = 1.16f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                badgeScaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                haloScaleAnim.snapTo(0.84f)
                haloAlphaAnim.snapTo(0.46f)
                launch {
                    haloScaleAnim.animateTo(
                        targetValue = 1.52f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
                haloAlphaAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        } else {
            // Smooth reverse scale & fade when unchecking
            launch {
                rowScaleAnim.animateTo(
                    targetValue = 0.985f,
                    animationSpec = tween(durationMillis = 90)
                )
                rowScaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
            }
            launch {
                badgeScaleAnim.animateTo(
                    targetValue = 0.92f,
                    animationSpec = tween(durationMillis = 90)
                )
                badgeScaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
            haloAlphaAnim.snapTo(0f)
        }
    }

    return TactileTickMotion(
        rowScale = rowScaleAnim.value,
        contentAlpha = contentAlpha,
        badgeScale = badgeScaleAnim.value,
        checkAlpha = checkAlpha,
        checkScale = checkScale,
        haloScale = haloScaleAnim.value,
        haloAlpha = haloAlphaAnim.value
    )
}

/**
 * Animated check badge featuring a concentric expanding halo, spring-pop container,
 * and smooth scale+fade crossfade between the optional unchecked icon and checkmark.
 */
@Composable
fun TactileTickBadge(
    checked: Boolean,
    motion: TactileTickMotion,
    checkedContainerColor: Color,
    uncheckedContainerColor: Color,
    checkedBorderColor: Color,
    uncheckedBorderColor: Color,
    checkedIconTint: Color = Color.Unspecified,
    uncheckedIcon: ImageVector? = null,
    uncheckedIconTint: Color = Color.Unspecified,
    showCheckWhenUnchecked: Boolean = false,
    badgeSize: Dp = 32.dp,
    haloContainerSize: Dp = 46.dp,
    iconSize: Dp = 17.dp,
    borderWidth: Dp = 1.5.dp,
    shape: Shape = CircleShape,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val resolvedCheckedIconTint = if (checkedIconTint == Color.Unspecified) vc.onMedia else checkedIconTint
    val resolvedUncheckedIconTint = if (uncheckedIconTint == Color.Unspecified) vc.foreground.copy(alpha = 0.65f) else uncheckedIconTint
    val containerColor by animateColorAsState(
        targetValue = if (checked) checkedContainerColor else uncheckedContainerColor,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "tactile_badge_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) checkedBorderColor else uncheckedBorderColor,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "tactile_badge_border"
    )
    val restingHaloAlpha by animateFloatAsState(
        targetValue = if (checked) 0.22f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "tactile_badge_rest_halo"
    )

    Box(
        modifier = modifier.size(haloContainerSize),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient glow halo while checked
        if (restingHaloAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .size(haloContainerSize)
                    .graphicsLayer { alpha = restingHaloAlpha }
                    .clip(shape)
                    .background(checkedContainerColor)
            )
        }

        // Expanding ripple halo burst on fresh check-off
        if (motion.haloAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .graphicsLayer {
                        scaleX = motion.haloScale
                        scaleY = motion.haloScale
                        alpha = motion.haloAlpha
                    }
                    .clip(shape)
                    .border(BorderStroke(1.5.dp, checkedContainerColor), shape)
                    .background(checkedContainerColor.copy(alpha = 0.28f))
            )
        }

        // Main tactile check circle / rounded square
        Box(
            modifier = Modifier
                .size(badgeSize)
                .graphicsLayer {
                    scaleX = motion.badgeScale
                    scaleY = motion.badgeScale
                }
                .clip(shape)
                .background(containerColor)
                .border(BorderStroke(borderWidth, borderColor), shape),
            contentAlignment = Alignment.Center
        ) {
            // Optional unchecked icon crossfades smoothly out as checkmark fades & scales in
            if (uncheckedIcon != null && motion.checkAlpha < 0.99f) {
                Icon(
                    imageVector = uncheckedIcon,
                    contentDescription = if (!checked) contentDescription else null,
                    tint = resolvedUncheckedIconTint,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            val inv = (1f - motion.checkAlpha).coerceIn(0f, 1f)
                            alpha = inv
                            scaleX = 0.72f + (0.28f * inv)
                            scaleY = 0.72f + (0.28f * inv)
                        }
                )
            } else if (showCheckWhenUnchecked && motion.checkAlpha < 0.99f) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = if (!checked) contentDescription else null,
                    tint = resolvedUncheckedIconTint,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            alpha = (1f - motion.checkAlpha).coerceIn(0f, 1f)
                        }
                )
            }

            // Checked checkmark scales & fades in cleanly
            if (motion.checkAlpha > 0.01f) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = if (checked) contentDescription else null,
                    tint = resolvedCheckedIconTint,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            alpha = motion.checkAlpha
                            scaleX = motion.checkScale
                            scaleY = motion.checkScale
                        }
                )
            }
        }
    }
}
