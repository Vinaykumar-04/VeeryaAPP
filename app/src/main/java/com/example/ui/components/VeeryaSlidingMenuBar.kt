package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ModuleName
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class VeeryaDockTab(
    val label: String,
    val icon: ImageVector,
    val module: ModuleName
) {
    Home("Home", Icons.Filled.Home, ModuleName.Home),
    Charya("Charya", Icons.Filled.LocalFireDepartment, ModuleName.Charya),
    Train("Train", Icons.Filled.FitnessCenter, ModuleName.Train),
    Fuel("Fuel", Icons.Filled.Restaurant, ModuleName.Nutrition),
    Wellness("Wellness", Icons.Filled.Favorite, ModuleName.Wellness)
}

/**
 * Gesture-driven, theme-reactive floating pill bottom navigation bar with:
 * - Press-and-hold (~160ms) + slide to smoothly move across tabs with haptic ticks
 * - Instant horizontal slide/scrub with 1:1 HorizontalPager sync
 * - Crisp tap-to-switch spring animation
 * - Full theme color adaptation (dock tint, border rim, vivid active pill, and contrast icons/labels)
 */
@Composable
fun VeeryaSlidingMenuBar(
    pagerState: PagerState,
    tabs: List<VeeryaDockTab> = VeeryaDockTab.entries,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return

    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val animatedAccent by animateColorAsState(
        targetValue = vc.accent,
        animationSpec = tween(260),
        label = "dock_theme_accent"
    )
    val animatedOnAccent by animateColorAsState(
        targetValue = vc.onAccent,
        animationSpec = tween(260),
        label = "dock_theme_on_accent"
    )

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFloatIndex by remember { mutableFloatStateOf(pagerState.currentPage.toFloat()) }
    var lastHapticTabIndex by remember { mutableIntStateOf(pagerState.currentPage) }

    val dockShape = RoundedCornerShape(999.dp)
    val specularLight = if (vc.isDark) vc.foreground else vc.onAccent
    val deepGlossBase = if (vc.isDark) vc.background else vc.surfaceElevated

    // High-gloss rich theme surface base (no frosted blur, zero hardcoded colors)
    val dockSurfaceBrush = remember(vc.surfaceElevated, deepGlossBase, animatedAccent, vc.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(vc.surfaceElevated, animatedAccent, if (vc.isDark) 0.16f else 0.08f),
                lerp(deepGlossBase, animatedAccent, if (vc.isDark) 0.10f else 0.14f)
            )
        )
    }

    // Crisp 1.dp top specular reflection border (horizontal glossy highlight)
    val dockSpecularBorderBrush = remember(animatedAccent, specularLight, isScrubbing, vc.isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                animatedAccent.copy(alpha = if (isScrubbing) 0.55f else 0.28f),
                specularLight.copy(alpha = if (vc.isDark) 0.52f else 0.78f),
                animatedAccent.copy(alpha = if (isScrubbing) 0.85f else 0.50f),
                specularLight.copy(alpha = if (vc.isDark) 0.52f else 0.78f),
                animatedAccent.copy(alpha = if (isScrubbing) 0.55f else 0.28f)
            )
        )
    }

    // Subtle top-to-bottom glossy sheen overlay across the top half of the pill
    val dockGlossSheenBrush = remember(specularLight, vc.background, vc.isDark) {
        Brush.verticalGradient(
            0.0f to specularLight.copy(alpha = if (vc.isDark) 0.14f else 0.36f),
            0.46f to specularLight.copy(alpha = if (vc.isDark) 0.04f else 0.10f),
            0.50f to vc.background.copy(alpha = 0f),
            1.0f to vc.background.copy(alpha = if (vc.isDark) 0.12f else 0.04f)
        )
    }

    // High-gloss active tab capsule in accentFill
    val activeCapsuleBrush = remember(animatedAccent, specularLight, deepGlossBase, isScrubbing) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(animatedAccent, specularLight, if (isScrubbing) 0.26f else 0.16f),
                animatedAccent,
                lerp(animatedAccent, deepGlossBase, 0.18f)
            )
        )
    }

    val activeCapsuleRim = remember(animatedAccent, specularLight, isScrubbing) {
        Brush.horizontalGradient(
            colors = listOf(
                animatedAccent.copy(alpha = 0.80f),
                specularLight.copy(alpha = if (isScrubbing) 0.72f else 0.45f),
                animatedAccent.copy(alpha = 0.80f)
            )
        )
    }

    val pillScaleX by animateFloatAsState(
        targetValue = if (isScrubbing) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMedium),
        label = "sliding_pill_scale_x"
    )
    val pillScaleY by animateFloatAsState(
        targetValue = if (isScrubbing) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "sliding_pill_scale_y"
    )
    val dockLiftScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "dock_hold_lift"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .graphicsLayer {
                    scaleX = dockLiftScale
                    scaleY = dockLiftScale
                }
                .shadow(
                    elevation = if (isScrubbing) 16.dp else 10.dp,
                    shape = dockShape,
                    ambientColor = animatedAccent.copy(alpha = 0.45f),
                    spotColor = animatedAccent.copy(alpha = 0.45f)
                )
                .clip(dockShape)
                .background(dockSurfaceBrush)
                .background(dockGlossSheenBrush)
                .border(BorderStroke(1.dp, dockSpecularBorderBrush), dockShape)
                .testTag("liquid_glass_bottom_nav")
        ) {
            // Crisp 1.dp top specular reflection hairline inside the high-gloss capsule
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.84f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                vc.background.copy(alpha = 0f),
                                specularLight.copy(alpha = if (vc.isDark) 0.42f else 0.72f),
                                vc.background.copy(alpha = 0f)
                            )
                        )
                    )
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val tabCount = tabs.size
                val maxIndex = (tabCount - 1).coerceAtLeast(0)
                val tabWidthDp = maxWidth / tabCount
                val tabWidthPx = with(density) { tabWidthDp.toPx() }.coerceAtLeast(1f)

                val pagerContinuousIndex = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    .coerceIn(0f, maxIndex.toFloat())
                val livePosition = if (isScrubbing) {
                    scrubFloatIndex.coerceIn(0f, maxIndex.toFloat())
                } else {
                    pagerContinuousIndex
                }
                val highlightedIndex = livePosition.roundToInt().coerceIn(0, maxIndex)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("veerya_sliding_menu_bar")
                        .pointerInput(tabCount, tabWidthPx) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startX = down.position.x
                                var currentPos = ((startX / tabWidthPx) - 0.5f)
                                    .coerceIn(0f, maxIndex.toFloat())
                                var holdEngaged = false
                                var dragEngaged = false

                                fun syncPagerTo(pos: Float) {
                                    coroutineScope.launch {
                                        val clampedPos = pos.coerceIn(0f, maxIndex.toFloat())
                                        val nearestPage = clampedPos.roundToInt().coerceIn(0, maxIndex)
                                        val rawFrac = clampedPos - nearestPage
                                        // PagerState.scrollToPage requires pageOffsetFraction in -0.5f..0.5f
                                        val safeFrac = when {
                                            maxIndex <= 0 -> 0f
                                            nearestPage == 0 -> rawFrac.coerceIn(0f, 0.49f)
                                            nearestPage == maxIndex -> rawFrac.coerceIn(-0.49f, 0f)
                                            else -> rawFrac.coerceIn(-0.49f, 0.49f)
                                        }
                                        runCatching {
                                            pagerState.scrollToPage(
                                                page = nearestPage,
                                                pageOffsetFraction = safeFrac
                                            )
                                        }
                                    }
                                }

                                // Hold-to-Move activation: holding ~160ms grabs the pill with haptic pulse
                                // Never triggers popBackStack() or Activity.finish() on top-level tabs.
                                val holdJob = coroutineScope.launch {
                                    delay(160L)
                                    holdEngaged = true
                                    isScrubbing = true
                                    scrubFloatIndex = currentPos
                                    val targetIdx = currentPos.roundToInt().coerceIn(0, maxIndex)
                                    lastHapticTabIndex = targetIdx
                                    runCatching {
                                        platformHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    runCatching { haptics.tap() }
                                    syncPagerTo(currentPos)
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                            ?: break

                                        if (!change.pressed) {
                                            holdJob.cancel()
                                            change.consume()
                                            if (holdEngaged || dragEngaged) {
                                                val snapIdx = currentPos.roundToInt().coerceIn(0, maxIndex)
                                                isScrubbing = false
                                                runCatching { haptics.select() }
                                                onTabSelected(snapIdx)
                                            } else {
                                                val tapIdx = floor(down.position.x / tabWidthPx)
                                                    .toInt()
                                                    .coerceIn(0, maxIndex)
                                                runCatching { haptics.tap() }
                                                onTabSelected(tapIdx)
                                            }
                                            break
                                        }

                                        val dx = abs(change.position.x - startX)
                                        if (!dragEngaged && !holdEngaged && dx > touchSlop) {
                                            holdJob.cancel()
                                            dragEngaged = true
                                            isScrubbing = true
                                            currentPos = ((change.position.x / tabWidthPx) - 0.5f)
                                                .coerceIn(0f, maxIndex.toFloat())
                                            scrubFloatIndex = currentPos
                                            lastHapticTabIndex = currentPos.roundToInt().coerceIn(0, maxIndex)
                                            runCatching {
                                                platformHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            syncPagerTo(currentPos)
                                        }

                                        if (dragEngaged || holdEngaged) {
                                            change.consume()
                                            currentPos = ((change.position.x / tabWidthPx) - 0.5f)
                                                .coerceIn(0f, maxIndex.toFloat())
                                            scrubFloatIndex = currentPos
                                            val hoveredIdx = currentPos.roundToInt().coerceIn(0, maxIndex)
                                            if (hoveredIdx != lastHapticTabIndex) {
                                                lastHapticTabIndex = hoveredIdx
                                                runCatching {
                                                    platformHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                runCatching { haptics.tap() }
                                            }
                                            syncPagerTo(currentPos)
                                        }
                                    }
                                } catch (e: kotlinx.coroutines.CancellationException) {
                                    // Cleanly unwind coroutine scope cancellation without exiting app
                                    throw e
                                } catch (_: Throwable) {
                                    // Swallow stray gesture, tooltip, or long-press exceptions so app never exits
                                } finally {
                                    holdJob.cancel()
                                    isScrubbing = false
                                }
                            }
                        }
                ) {
                    // Vivid theme-colored sliding pill synced 1:1 with pager & hold-to-move scrubbing
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(x = (livePosition * tabWidthPx).roundToInt(), y = 0)
                            }
                            .width(tabWidthDp)
                            .height(50.dp)
                            .graphicsLayer {
                                scaleX = pillScaleX
                                scaleY = pillScaleY
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(activeCapsuleBrush)
                            .border(BorderStroke(1.dp, activeCapsuleRim), RoundedCornerShape(999.dp))
                            .testTag("dock_sliding_crimson_pill")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isSelected = index == highlightedIndex
                            val inactiveTint = lerp(
                                vc.muted,
                                animatedAccent,
                                if (vc.isDark) 0.22f else 0.18f
                            )
                            val tintColor by animateColorAsState(
                                targetValue = if (isSelected) animatedOnAccent else inactiveTint,
                                animationSpec = tween(150),
                                label = "dock_pill_tint_$index"
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected) (if (isScrubbing) 1.18f else 1.10f) else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.62f,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "dock_icon_scale_$index"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .testTag("bottom_nav_${tab.label.lowercase()}")
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                        onClick(label = tab.label) {
                                            haptics.tap()
                                            onTabSelected(index)
                                            true
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tintColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = tintColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
