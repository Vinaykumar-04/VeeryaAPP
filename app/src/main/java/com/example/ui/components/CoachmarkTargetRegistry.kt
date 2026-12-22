package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Tracks real measured root-space bounds of live UI widgets so
 * InteractiveCoachmarkOverlay can frame exact spotlight cutouts.
 */
@Stable
class CoachmarkTargetRegistry {
    private val targets = mutableStateMapOf<CoachmarkStep, Rect>()

    fun update(step: CoachmarkStep, boundsInRoot: Rect) {
        if (boundsInRoot.width > 1f && boundsInRoot.height > 1f) {
            targets[step] = boundsInRoot
        }
    }

    fun remove(step: CoachmarkStep) {
        targets.remove(step)
    }

    fun rectFor(step: CoachmarkStep): Rect? = targets[step]
}

val LocalCoachmarkTargets = staticCompositionLocalOf<CoachmarkTargetRegistry?> { null }

@Composable
fun rememberCoachmarkTargetRegistry(): CoachmarkTargetRegistry {
    return remember { CoachmarkTargetRegistry() }
}

/**
 * Registers the hosting composable's measured root bounds for a coachmark step.
 */
fun Modifier.coachmarkTarget(step: CoachmarkStep): Modifier = composed {
    val registry = LocalCoachmarkTargets.current
    DisposableEffect(registry, step) {
        onDispose { registry?.remove(step) }
    }
    this.onGloballyPositioned { coords ->
        if (registry != null && coords.isAttached) {
            registry.update(step, coords.boundsInRoot())
        }
    }
}
