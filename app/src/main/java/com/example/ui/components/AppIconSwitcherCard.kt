package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppIconBackground
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.IconBgCrimson
import com.example.ui.theme.IconBgEmerald
import com.example.ui.theme.IconBgObsidian
import com.example.ui.theme.IconBgRoyalGold
import com.example.ui.theme.VeeryaTheme

private fun AppIconBackground.toComposeBgColor(): Color = when (this) {
    AppIconBackground.OBSIDIAN -> IconBgObsidian
    AppIconBackground.CRIMSON -> IconBgCrimson
    AppIconBackground.EMERALD -> IconBgEmerald
    AppIconBackground.ROYAL_GOLD -> IconBgRoyalGold
}

private fun AppIconBackground.toComposeFgTint(onMedia: Color, onBright: Color): Color? = when (this) {
    AppIconBackground.OBSIDIAN -> null
    AppIconBackground.CRIMSON -> onMedia
    AppIconBackground.EMERALD -> null
    AppIconBackground.ROYAL_GOLD -> onBright
}

@Composable
fun AppIconSwitcherCard(
    selectedIcon: AppIconBackground,
    matchThemeColor: Boolean,
    isRoyalGoldUnlocked: Boolean,
    onSelectIcon: (AppIconBackground) -> Unit,
    onToggleMatchThemeColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val animatedPreviewBg by animateColorAsState(
        targetValue = selectedIcon.toComposeBgColor(),
        animationSpec = tween(durationMillis = 220),
        label = "app_icon_preview_bg"
    )

    LumaBentoCard(
        modifier = modifier.testTag("settings_app_icon_switcher_card"),
        accentHighlight = true,
        contentPadding = PaddingValues(0.dp)
    ) {
        // Live Adaptive Icon Preview Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(animatedPreviewBg)
                    .border(
                        BorderStroke(1.dp, vc.border),
                        RoundedCornerShape(15.dp)
                    )
                    .testTag("settings_app_icon_live_preview"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.veerya_brand_app_icon_transparent),
                    contentDescription = "Active Veerya Charya app icon preview: ${selectedIcon.displayName}",
                    contentScale = ContentScale.Fit,
                    colorFilter = selectedIcon.toComposeFgTint(vc.onMedia, vc.onBrightSemantic)?.let { ColorFilter.tint(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "App Icon Background",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${selectedIcon.displayName} · ${selectedIcon.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.foreground.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (matchThemeColor) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "AUTO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 4 Circular Adaptive Background Swatches
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            AppIconBackground.entries.forEach { bg ->
                val isSelected = selectedIcon == bg
                val isLocked = bg.requiresProOrRank && !isRoyalGoldUnlocked
                val bgColor = bg.toComposeBgColor()
                val fgTint = bg.toComposeFgTint(vc.onMedia, vc.onBrightSemantic)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(54.dp)
                            .clip(CircleShape)
                            .border(
                                BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) vc.foreground else vc.border
                                ),
                                CircleShape
                            )
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(bgColor)
                            .testTag("settings_app_icon_${bg.key.lowercase()}")
                            .clickable {
                                haptics.select()
                                onSelectIcon(bg)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.veerya_brand_app_icon_transparent),
                            contentDescription = "${bg.displayName} app icon background",
                            contentScale = ContentScale.Fit,
                            colorFilter = fgTint?.let { ColorFilter.tint(it) },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp)
                        )

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(2.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(vc.foreground),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "${bg.displayName} selected",
                                    tint = vc.background,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        } else if (isLocked) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(2.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(vc.mediaScrim.copy(alpha = 0.78f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Unlock Royal Gold via Veerya Pro or Maharathi rank",
                                    tint = vc.amber,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = bg.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) vc.foreground else vc.foreground.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        IosHairlineDivider(insetStart = 16.dp)

        // 1-Tap "Match Theme Color" Toggle
        IosListRow(
            title = "Match Theme Color",
            subtitle = "Auto-sync launcher icon to your accent",
            leadingIcon = Icons.Filled.AutoAwesome,
            leadingTint = vc.accent,
            trailingContent = {
                Switch(
                    checked = matchThemeColor,
                    onCheckedChange = { enabled ->
                        haptics.select()
                        onToggleMatchThemeColor(enabled)
                    },
                    modifier = Modifier.testTag("settings_app_icon_match_theme_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = vc.onAccent,
                        checkedTrackColor = vc.accent,
                        uncheckedThumbColor = vc.onMedia,
                        uncheckedTrackColor = vc.surfaceField,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        )
    }
}
