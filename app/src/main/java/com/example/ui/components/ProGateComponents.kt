package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.monetization.RewardedAdUiState
import com.example.monetization.VeeryaRewardedAdManager
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.VeeryaTheme

@Composable
fun ProBadgeChip(
    text: String = "PRO",
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        CrimsonAccent.copy(alpha = 0.24f),
                        vc.amber.copy(alpha = 0.20f)
                    )
                )
            )
            .border(
                BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.65f)),
                RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = null,
            tint = CrimsonAccent,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = CrimsonAccent
        )
    }
}

@Composable
fun ProTrialPillBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "PRO • 7-Day Trial"
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    Surface(
        onClick = {
            haptics.select()
            onClick()
        },
        shape = RoundedCornerShape(999.dp),
        color = vc.accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.65f)),
        modifier = modifier
            .heightIn(min = 40.dp)
            .testTag("pro_trial_pill_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = vc.accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = vc.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SmartQuotaChip(
    isPro: Boolean,
    remainingToday: Int,
    dailyAllowance: Int,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    unitLabel: String = "left today"
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    if (isPro) {
        ProBadgeChip(text = "PRO · UNLIMITED", modifier = modifier)
        return
    }
    val low = remainingToday == 0
    val tint = if (low) vc.red else vc.accent
    Surface(
        onClick = {
            haptics.tap()
            onUpgradeClick()
        },
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 32.dp)
            .testTag("smart_quota_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (low) "0 / $dailyAllowance · Get Pro" else "$remainingToday / $dailyAllowance $unitLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProLockedFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    ctaLabel: String = "Unlock with Veerya Pro",
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val gradient = Brush.linearGradient(
        colors = listOf(
            if (vc.isDark) vc.surfaceElevated else CrimsonAccent.copy(alpha = 0.08f),
            if (vc.isDark) vc.background else vc.surfaceElevated
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .border(
                BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.50f)),
                RoundedCornerShape(24.dp)
            )
            .clickable {
                haptics.select()
                onUnlockClick()
            }
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CrimsonAccent.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.45f)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = CrimsonAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                ProBadgeChip()
            }

            PrimaryAccentButton(
                text = ctaLabel,
                icon = Icons.Filled.Lock,
                onClick = {
                    haptics.select()
                    onUnlockClick()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SmartLimitRewardSheet(
    sourceLabel: String,
    rewardedAdState: RewardedAdUiState,
    onWatchVideo: () -> Unit,
    onUpgradePro: () -> Unit,
    onDismiss: () -> Unit,
    adsEnabled: Boolean = VeeryaRewardedAdManager.ADS_ENABLED
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Daily Free Limit Reached",
        subtitle = "You've used today's free allowance for $sourceLabel."
    ) {
        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosIconTile(
                    icon = Icons.Filled.WorkspacePremium,
                    backgroundColor = CrimsonAccent,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Go Unlimited with Veerya Pro",
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Unlimited Session Builder & Macro Estimates, Watch Sleep Sync, Readiness, PR Wall & more — starting at ₹42/mo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            PrimaryAccentButton(
                text = "Start 7-Day Trial • ₹10",
                icon = Icons.Filled.AutoAwesome,
                onClick = {
                    haptics.select()
                    onUpgradePro()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_limit_upgrade_pro_button")
            )
        }

        if (adsEnabled) {
            Spacer(modifier = Modifier.height(12.dp))

            val isLoadingAd = rewardedAdState is RewardedAdUiState.Loading
            val videoSubtext = when (rewardedAdState) {
                is RewardedAdUiState.Ready -> "Short opt-in video · Instantly adds +2 uses today"
                is RewardedAdUiState.Loading -> "Preparing short video..."
                is RewardedAdUiState.Unavailable -> rewardedAdState.reason
                RewardedAdUiState.Idle -> "Opt-in video · Earn +2 smart uses today"
            }

            LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircleFilled,
                        contentDescription = null,
                        tint = vc.amber,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Need a few more uses today?",
                            style = MaterialTheme.typography.titleSmall,
                            color = vc.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = videoSubtext,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                    if (isLoadingAd) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = vc.amber
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                IosSecondaryButton(
                    text = if (isLoadingAd) "Loading Video..." else "Watch Short Video (+2 Uses)",
                    icon = Icons.Filled.PlayCircleFilled,
                    enabled = !isLoadingAd,
                    onClick = {
                        haptics.tap()
                        onWatchVideo()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_limit_watch_video_button")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Manual workout logging, Charya habits, sleep bedtime picker, water litres, and steps are always 100% free.",
            style = MaterialTheme.typography.bodySmall,
            color = vc.muted
        )
    }
}
