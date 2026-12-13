package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ModuleName
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.launch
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
 * Gesture-driven floating pill bottom navigation bar with:
 * - Bidirectional HorizontalPager synchronization (tracks swipes & taps smoothly)
 * - Tap-to-slide spring physics
 * - Hold-and-drag live scrubbing with haptic ticks across tab boundaries
 * - 100% dynamic adaptation to VeeryaTheme.colors (zero hardcoded theme accents)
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

    val dockShape = RoundedCornerShape(999.dp)
    val dockGlassBrush = if (vc.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                vc.surfaceElevated.copy(alpha = 0.88f),
                vc.tabBarBackground.copy(alpha = 0.92f),
                vc.background.copy(alpha = 0.94f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                vc.glassTop.copy(alpha = 0.92f),
                vc.tabBarBackground.copy(alpha = 0.96f)
            )
        )
    }

    val dockSpecularBorder = if (vc.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f),
                vc.accent.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                vc.border.copy(alpha = 0.55f)
            )
        )
    }

    val activeCapsuleBrush = if (vc.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                vc.accent.copy(alpha = 0.42f),
                vc.accent.copy(alpha = 0.25f),
                vc.accent.copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                vc.accent.copy(alpha = 0.20f),
                vc.accent.copy(alpha = 0.12f)
            )
        )
    }

    val activeCapsuleRim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (vc.isDark) 0.36f else 0.72f),
            vc.accent.copy(alpha = if (vc.isDark) 0.92f else 0.65f),
            vc.accent.copy(alpha = if (vc.isDark) 0.60f else 0.40f)
        )
    )

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFloatIndex by remember { mutableFloatStateOf(pagerState.currentPage.toFloat()) }
    var lastHapticTabIndex by remember { mutableIntStateOf(pagerState.currentPage) }

    val pillLiftScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.055f else 1f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sliding_pill_drag_lift"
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
                .clip(dockShape)
                .background(dockGlassBrush)
                .border(BorderStroke(1.dp, dockSpecularBorder), dockShape)
                .testTag("liquid_glass_bottom_nav")
        ) {
            if (!vc.zenMode) {
                GlossyGlassOpticalOverlay(
                    cornerRadius = 36.dp,
                    accentHighlight = false,
                    modifier = Modifier.matchParentSize()
                )
            }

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
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    isScrubbing = true
                                    val initialPos = ((startOffset.x / tabWidthPx) - 0.5f)
                                        .coerceIn(0f, maxIndex.toFloat())
                                    scrubFloatIndex = initialPos
                                    val targetIdx = initialPos.roundToInt().coerceIn(0, maxIndex)
                                    lastHapticTabIndex = targetIdx
                                    platformHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    coroutineScope.launch {
                                        val basePage = floor(initialPos).toInt().coerceIn(0, maxIndex)
                                        val frac = (initialPos - basePage).coerceIn(0f, 0.999f)
                                        pagerState.scrollToPage(
                                            page = basePage,
                                            pageOffsetFraction = if (basePage == maxIndex) 0f else frac
                                        )
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val nextPos = (scrubFloatIndex + (dragAmount / tabWidthPx))
                                        .coerceIn(0f, maxIndex.toFloat())
                                    scrubFloatIndex = nextPos
                                    val hoveredIdx = nextPos.roundToInt().coerceIn(0, maxIndex)
                                    if (hoveredIdx != lastHapticTabIndex) {
                                        lastHapticTabIndex = hoveredIdx
                                        platformHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        haptics.tap()
                                    }
                                    coroutineScope.launch {
                                        val basePage = floor(nextPos).toInt().coerceIn(0, maxIndex)
                                        val frac = (nextPos - basePage).coerceIn(0f, 0.999f)
                                        pagerState.scrollToPage(
                                            page = basePage,
                                            pageOffsetFraction = if (basePage == maxIndex) 0f else frac
                                        )
                                    }
                                },
                                onDragEnd = {
                                    val snapIdx = scrubFloatIndex.roundToInt().coerceIn(0, maxIndex)
                                    isScrubbing = false
                                    haptics.select()
                                    onTabSelected(snapIdx)
                                },
                                onDragCancel = {
                                    val snapIdx = scrubFloatIndex.roundToInt().coerceIn(0, maxIndex)
                                    isScrubbing = false
                                    onTabSelected(snapIdx)
                                }
                            )
                        }
                ) {
                    // Sliding theme-aware pill capsule synced 1:1 with pager / finger scrub
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(x = (livePosition * tabWidthPx).roundToInt(), y = 0)
                            }
                            .width(tabWidthDp)
                            .height(50.dp)
                            .graphicsLayer {
                                scaleX = if (isScrubbing) 1.03f else 1f
                                scaleY = pillLiftScale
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
                            val selected = index == highlightedIndex
                            val activeContentColor = if (vc.isDark) Color.White else vc.accent
                            val inactiveContentColor = if (vc.isDark) {
                                vc.muted.copy(alpha = 0.88f)
                            } else {
                                vc.muted
                            }
                            val tintColor by animateColorAsState(
                                targetValue = if (selected) activeContentColor else inactiveContentColor,
                                animationSpec = tween(160),
                                label = "dock_pill_tint_$index"
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.12f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.62f,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "dock_icon_scale_$index"
                            )
                            val interactionSource = remember { MutableInteractionSource() }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .testTag("bottom_nav_${tab.label.lowercase()}")
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = {
                                            haptics.tap()
                                            onTabSelected(index)
                                        }
                                    )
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
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
