package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppCustomization
import com.example.data.DateUtils
import com.example.data.QuoteScreenContext
import com.example.data.ScheduleWittyQuotes
import com.example.data.UserScheduleContext
import com.example.data.WellnessLog
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldSunlit
import com.example.ui.theme.TapasyaGold
import com.example.ui.theme.VeeryaTheme
import java.util.Calendar

/**
 * Luxury metallic gold gradient palette reserved for active Veerya Pro Pass profile rings.
 */
object ProGoldRingTokens {
    val ChampagneHighlight = GoldHighlight
    val SunlitGold = GoldSunlit
    val RoyalGold = TapasyaGold
    val BurnishedGold = GoldBurnished
    val DeepGoldText = GoldDeepText

    fun sweepBrush(): Brush = Brush.sweepGradient(
        0.00f to ChampagneHighlight,
        0.22f to SunlitGold,
        0.46f to BurnishedGold,
        0.72f to RoyalGold,
        0.88f to SunlitGold,
        1.00f to ChampagneHighlight
    )

    fun linearBrush(): Brush = Brush.linearGradient(
        colors = listOf(ChampagneHighlight, SunlitGold, RoyalGold, BurnishedGold)
    )
}

/**
 * Wraps any circular profile avatar/button content with a layered metallic gold ring and soft halo
 * when [isPro] is true; otherwise renders a clean theme-bound hairline border.
 */
@Composable
fun ProGoldRingFrame(
    isPro: Boolean,
    size: Dp,
    ringWidth: Dp = if (size >= 50.dp) 2.75.dp else 2.25.dp,
    innerGap: Dp = if (size >= 50.dp) 2.dp else 1.5.dp,
    defaultBorderColor: Color? = null,
    showCornerCrest: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val vc = VeeryaTheme.colors
    val goldBrush = remember { ProGoldRingTokens.sweepBrush() }
    val glowAlpha = if (vc.isDark) 0.34f else 0.24f

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (isPro) {
                    Modifier
                        .semantics { contentDescription = "Veerya Pro Pass gold profile ring" }
                        .drawBehind {
                            val haloRadius = this.size.maxDimension * 0.64f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        ProGoldRingTokens.SunlitGold.copy(alpha = glowAlpha),
                                        ProGoldRingTokens.RoyalGold.copy(alpha = glowAlpha * 0.35f),
                                        Color.Transparent
                                    ),
                                    radius = haloRadius
                                ),
                                radius = haloRadius
                            )
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isPro) {
            // Outer metallic gold ring + crisp inner surface separator framing the avatar
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(goldBrush)
                    .padding(ringWidth)
                    .clip(CircleShape)
                    .background(vc.background)
                    .padding(innerGap)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                content()
            }

            if (showCornerCrest && size >= 48.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(19.dp)
                        .clip(CircleShape)
                        .background(ProGoldRingTokens.linearBrush())
                        .border(BorderStroke(1.5.dp, vc.background), CircleShape)
                        .testTag("profile_pro_gold_crest"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = "Pro Pass active",
                        tint = vc.onGold,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(
                        BorderStroke(1.5.dp, defaultBorderColor ?: vc.accent.copy(alpha = 0.45f)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

data class LiveClockSnapshot(
    val hourOfDay: Int,
    val minuteOfDay: Int,
    val dateKey: String
)

/**
 * Lifecycle-aware local clock snapshot that refreshes cleanly whenever the user resumes the app.
 */
@Composable
fun rememberLiveClockSnapshot(): LiveClockSnapshot {
    val lifecycleOwner = LocalLifecycleOwner.current
    var snapshot by remember {
        val now = Calendar.getInstance()
        mutableStateOf(
            LiveClockSnapshot(
                hourOfDay = now.get(Calendar.HOUR_OF_DAY),
                minuteOfDay = now.get(Calendar.MINUTE),
                dateKey = DateUtils.localDateKey(now)
            )
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = Calendar.getInstance()
                val updated = LiveClockSnapshot(
                    hourOfDay = now.get(Calendar.HOUR_OF_DAY),
                    minuteOfDay = now.get(Calendar.MINUTE),
                    dateKey = DateUtils.localDateKey(now)
                )
                if (updated != snapshot) {
                    snapshot = updated
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return snapshot
}

val LocalVeeryaUserName = compositionLocalOf { "" }

data class QuoteRuntimeSignals(
    val activeStreakDays: Int = 0,
    val trainedToday: Boolean = false
)

val LocalVeeryaQuoteSignals = compositionLocalOf { QuoteRuntimeSignals() }

/**
 * Minimal, customizable time-schedule quote strip used across screens.
 * Honors Settings -> Quotes & Persona Studio (enabled toggle, voice persona, humor level, occasional roasts).
 * Adapts to active streaks, early-morning vs. late-night sessions, post-workout recovery, and quiet hours.
 * Tapping gently cycles to another line for the current time window.
 */
@Composable
fun ScheduleQuoteWhisper(
    context: QuoteScreenContext,
    customization: AppCustomization = AppCustomization(),
    todayWellness: WellnessLog? = null,
    isPro: Boolean = false,
    displayName: String = LocalVeeryaUserName.current,
    activeStreakDays: Int = LocalVeeryaQuoteSignals.current.activeStreakDays,
    trainedToday: Boolean = LocalVeeryaQuoteSignals.current.trainedToday,
    modifier: Modifier = Modifier
) {
    if (!customization.quotesEnabled) return

    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val clock = rememberLiveClockSnapshot()
    var cycleOffset by remember(
        context,
        clock.hourOfDay,
        clock.dateKey,
        customization.quoteTone,
        customization.humorLevel,
        customization.quoteRoastEnabled,
        activeStreakDays,
        trainedToday
    ) { mutableIntStateOf(0) }

    val schedule = remember(customization, todayWellness, displayName, activeStreakDays, trainedToday) {
        UserScheduleContext.from(
            customization = customization,
            todayWellness = todayWellness,
            displayName = displayName,
            activeStreakDays = activeStreakDays,
            trainedToday = trainedToday
        )
    }
    val inQuietHours = remember(schedule, clock.hourOfDay) {
        schedule.isInQuietHours(clock.hourOfDay)
    }
    val quote = remember(context, clock, schedule, cycleOffset) {
        ScheduleWittyQuotes.quoteFor(
            context = context,
            hourOfDay = clock.hourOfDay,
            minuteOfDay = clock.minuteOfDay,
            dateKey = clock.dateKey,
            schedule = schedule,
            cycleOffset = cycleOffset
        )
    }

    val barColor = when {
        quote.isRoast -> vc.amber
        isPro -> ProGoldRingTokens.RoyalGold
        else -> vc.accent
    }
    val tagColor = when {
        quote.isRoast -> vc.amber
        isPro -> if (vc.isDark) ProGoldRingTokens.SunlitGold else ProGoldRingTokens.DeepGoldText
        else -> vc.accent
    }
    val containerColor = vc.surfaceElevated.copy(
        alpha = when {
            inQuietHours && !quote.isRoast -> if (vc.isDark) 0.58f else 0.84f
            vc.isDark -> 0.72f
            else -> 0.90f
        }
    )
    val borderColor = when {
        quote.isRoast -> vc.amber.copy(alpha = if (vc.isDark) 0.36f else 0.45f)
        isPro -> ProGoldRingTokens.RoyalGold.copy(alpha = if (vc.isDark) 0.34f else 0.42f)
        else -> vc.border
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(16.dp))
            .clickable {
                haptics.tap()
                cycleOffset += 1
            }
            .testTag("schedule_quote_${context.name.lowercase()}")
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(barColor.copy(alpha = 0.85f))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = tagColor,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = quote.scheduleBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = tagColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedContent(
                targetState = quote.text,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "schedule_quote_text_${context.name}"
            ) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = vc.foreground.copy(alpha = if (vc.isDark) 0.86f else 0.82f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Show another witty quote",
            tint = vc.muted.copy(alpha = 0.55f),
            modifier = Modifier.size(14.dp)
        )
    }
}
