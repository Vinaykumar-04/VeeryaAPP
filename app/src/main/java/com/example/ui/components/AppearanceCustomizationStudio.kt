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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization
import com.example.data.CustomThemeSlot
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.PaperLightBackground
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.colorToHexString
import com.example.ui.theme.contrastOnAccent
import com.example.ui.theme.parseHexColorOrNull
import kotlin.math.roundToInt

private data class ThemePresetSpec(
    val key: String,
    val title: String,
    val subtitle: String,
    val darkTheme: Boolean,
    val previewSurface: Color,
    val previewAccent: Color,
    val accentKey: String,
    val customHex: String,
    val glassStyle: String,
    val glassRefraction: Float,
    val glassDepth: Float,
    val glassDispersion: Float,
    val glassFrost: Float,
    val cornerStyle: String,
    val ambientGlowEnabled: Boolean
)

private val BUILTIN_THEME_PRESETS = listOf(
    ThemePresetSpec(
        key = AppCustomization.PRESET_OBSIDIAN_VOID,
        title = "Obsidian Void",
        subtitle = "Pure OLED · Platinum",
        darkTheme = true,
        previewSurface = com.example.ui.theme.SwatchObsidianSurface,
        previewAccent = com.example.ui.theme.SwatchPlatinum,
        accentKey = AppCustomization.ACCENT_PLATINUM,
        customHex = "#E4E4EC",
        glassStyle = AppCustomization.GLASS_MINIMAL,
        glassRefraction = 0.24f,
        glassDepth = 0.12f,
        glassDispersion = 0.06f,
        glassFrost = 0.14f,
        cornerStyle = AppCustomization.CORNER_BALANCED,
        ambientGlowEnabled = false
    ),
    ThemePresetSpec(
        key = AppCustomization.PRESET_CRIMSON_WARRIOR,
        title = "Crimson Warrior",
        subtitle = "Signature · Liquid Glass",
        darkTheme = true,
        previewSurface = com.example.ui.theme.SwatchCrimsonSurface,
        previewAccent = CrimsonAccent,
        accentKey = AppCustomization.ACCENT_CRIMSON,
        customHex = "#E81C25",
        glassStyle = AppCustomization.GLASS_LIQUID,
        glassRefraction = 0.50f,
        glassDepth = 0.20f,
        glassDispersion = 0.19f,
        glassFrost = 0.0f,
        cornerStyle = AppCustomization.CORNER_BALANCED,
        ambientGlowEnabled = true
    ),
    ThemePresetSpec(
        key = AppCustomization.PRESET_MONOCHROME_PAPER,
        title = "Monochrome Paper",
        subtitle = "Warm Light · Ink",
        darkTheme = false,
        previewSurface = PaperLightBackground,
        previewAccent = com.example.ui.theme.SwatchInkDark,
        accentKey = AppCustomization.ACCENT_PLATINUM,
        customHex = "#18181F",
        glassStyle = AppCustomization.GLASS_MINIMAL,
        glassRefraction = 0.18f,
        glassDepth = 0.08f,
        glassDispersion = 0.04f,
        glassFrost = 0.22f,
        cornerStyle = AppCustomization.CORNER_BALANCED,
        ambientGlowEnabled = false
    ),
    ThemePresetSpec(
        key = AppCustomization.PRESET_CYBER_EMERALD,
        title = "Cyber Emerald",
        subtitle = "Crystal · Sharp",
        darkTheme = true,
        previewSurface = com.example.ui.theme.SwatchEmeraldSurface,
        previewAccent = com.example.ui.theme.SwatchEmerald,
        accentKey = AppCustomization.ACCENT_EMERALD,
        customHex = "#10B981",
        glassStyle = AppCustomization.GLASS_CRYSTAL,
        glassRefraction = 0.60f,
        glassDepth = 0.24f,
        glassDispersion = 0.22f,
        glassFrost = 0.10f,
        cornerStyle = AppCustomization.CORNER_BRUTAL,
        ambientGlowEnabled = true
    )
)

/**
 * One-tap Theme Presets (4) + 3 User-Savable Custom Theme Slots (#HEX, frost, corners, font scale).
 */
@Composable
fun ThemePresetsAndSlotsSection(
    theme: String,
    customization: AppCustomization,
    onThemeChange: (String) -> Unit,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val resolvedAccentHex = colorToHexString(vc.accent)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "THEME PRESETS",
            style = MaterialTheme.typography.labelMedium,
            color = vc.muted
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BUILTIN_THEME_PRESETS.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPresets.forEach { preset ->
                        val isSelected = customization.themePresetKey == preset.key &&
                            (theme == "dark") == preset.darkTheme
                        Surface(
                            onClick = {
                                haptics.select()
                                onThemeChange(if (preset.darkTheme) "dark" else "light")
                                onUpdateCustomization { cur ->
                                    cur.copy(
                                        themePresetKey = preset.key,
                                        accentKey = preset.accentKey,
                                        customAccentHex = preset.customHex,
                                        glassStyle = preset.glassStyle,
                                        glassRefraction = preset.glassRefraction,
                                        glassDepth = preset.glassDepth,
                                        glassDispersion = preset.glassDispersion,
                                        glassFrost = preset.glassFrost,
                                        cornerStyle = preset.cornerStyle,
                                        ambientGlowEnabled = preset.ambientGlowEnabled,
                                        zenMode = false
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) vc.accentSoft else vc.surfaceField,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) vc.accent else vc.border
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 68.dp)
                                .testTag("settings_preset_${preset.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(preset.previewSurface)
                                        .border(
                                            BorderStroke(2.dp, preset.previewAccent),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "${preset.title} active",
                                            tint = preset.previewAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(preset.previewAccent)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = vc.foreground,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vc.muted,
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

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CUSTOM THEME SLOTS",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted
            )
            Text(
                text = "HEX · Frost · Corners · Scale",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val slots = customization.sanitized().customThemeSlots
            slots.forEach { slot ->
                CustomThemeSlotRow(
                    slot = slot,
                    onApply = {
                        haptics.success()
                        onThemeChange(if (slot.darkTheme) "dark" else "light")
                        onUpdateCustomization { cur ->
                            cur.copy(
                                themePresetKey = AppCustomization.PRESET_CUSTOM,
                                accentKey = AppCustomization.ACCENT_CUSTOM,
                                customAccentHex = slot.accentHex,
                                glassFrost = slot.glassFrost,
                                cornerStyle = slot.cornerStyle,
                                textScaleKey = slot.textScaleKey,
                                zenMode = slot.zenMode
                            )
                        }
                    },
                    onSaveCurrent = {
                        haptics.success()
                        val updatedSlot = CustomThemeSlot(
                            slotIndex = slot.slotIndex,
                            name = "Slot ${slot.slotIndex}",
                            isSaved = true,
                            darkTheme = theme == "dark",
                            accentHex = resolvedAccentHex,
                            glassFrost = customization.glassFrost,
                            cornerStyle = customization.cornerStyle,
                            textScaleKey = customization.textScaleKey,
                            zenMode = customization.zenMode
                        )
                        onUpdateCustomization { cur ->
                            val nextSlots = cur.sanitized().customThemeSlots.map { existing ->
                                if (existing.slotIndex == slot.slotIndex) updatedSlot else existing
                            }
                            cur.copy(
                                themePresetKey = AppCustomization.PRESET_CUSTOM,
                                customThemeSlots = nextSlots
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CustomThemeSlotRow(
    slot: CustomThemeSlot,
    onApply: () -> Unit,
    onSaveCurrent: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val swatchColor = parseHexColorOrNull(slot.accentHex) ?: vc.accent
    val cornerLabel = when (slot.cornerStyle) {
        AppCustomization.CORNER_BRUTAL -> "Sharp"
        AppCustomization.CORNER_FLUID -> "Fluid"
        else -> "Balanced"
    }
    val scaleLabel = when (slot.textScaleKey) {
        AppCustomization.TEXT_SCALE_COMPACT -> "Compact"
        AppCustomization.TEXT_SCALE_EDITORIAL -> "Editorial"
        else -> "Standard"
    }
    val detailLine = if (slot.isSaved) {
        buildString {
            append(slot.accentHex)
            append(" · ")
            append(if (slot.darkTheme) "Dark" else "Light")
            append(" · ")
            append("Frost ${(slot.glassFrost * 100).roundToInt()}%")
            append(" · ")
            append(cornerLabel)
            append(" · ")
            append(scaleLabel)
            if (slot.zenMode) append(" · Zen")
        }
    } else {
        "Empty slot · Tap Save to store current look"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(vc.surfaceField)
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (slot.isSaved) swatchColor else Color.Transparent)
                .border(
                    BorderStroke(1.5.dp, if (slot.isSaved) vc.onMedia.copy(alpha = 0.35f) else vc.border),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (slot.isSaved) {
                Text(
                    text = "${slot.slotIndex}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contrastOnAccent(swatchColor),
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "${slot.slotIndex}",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = slot.name,
                style = MaterialTheme.typography.titleSmall,
                color = vc.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detailLine,
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (slot.isSaved) {
            Surface(
                onClick = onApply,
                shape = RoundedCornerShape(12.dp),
                color = vc.accentSoft,
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("settings_theme_slot_apply_${slot.slotIndex}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "Apply",
                        style = MaterialTheme.typography.labelLarge,
                        color = vc.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            onClick = onSaveCurrent,
            shape = RoundedCornerShape(12.dp),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .testTag("settings_theme_slot_save_${slot.slotIndex}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BookmarkAdd,
                    contentDescription = "Save current theme to ${slot.name}",
                    tint = vc.foreground,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.labelLarge,
                    color = vc.foreground
                )
            }
        }
    }
}

/**
 * Zen Mode toggle + Custom Workspace Title & Motto editor.
 */
@Composable
fun ZenModeAndWorkspaceCard(
    customization: AppCustomization,
    defaultTitle: String,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val hasCustomHeader = customization.customHomeTitle.isNotBlank() || customization.customHomeMotto.isNotBlank()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeading(
            title = "Workspace & Focus",
            trailing = if (customization.zenMode) "Zen Active" else null
        )
        LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(vc.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SelfImprovement,
                            contentDescription = "Zen Mode",
                            tint = vc.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Zen Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = vc.foreground
                        )
                        Text(
                            text = "Hides XP bars, rank badges & heavy glass",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }
                Switch(
                    checked = customization.zenMode,
                    onCheckedChange = { enabled ->
                        haptics.select()
                        onUpdateCustomization { it.copy(zenMode = enabled) }
                    },
                    modifier = Modifier.testTag("settings_zen_mode_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = vc.onAccent,
                        checkedTrackColor = vc.accent,
                        uncheckedThumbColor = vc.onMedia,
                        uncheckedTrackColor = vc.surfaceField,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            IosHairlineDivider()
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HOME WORKSPACE HEADER",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                if (hasCustomHeader) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        color = vc.accent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                haptics.tap()
                                onUpdateCustomization {
                                    it.copy(customHomeTitle = "", customHomeMotto = "")
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("settings_home_header_reset")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            StyledTextField(
                value = customization.customHomeTitle,
                onValueChange = { raw ->
                    onUpdateCustomization { it.copy(customHomeTitle = raw.take(40)) }
                },
                label = "Workspace Title",
                placeholder = defaultTitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_home_title_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            StyledTextField(
                value = customization.customHomeMotto,
                onValueChange = { raw ->
                    onUpdateCustomization { it.copy(customHomeMotto = raw.take(64)) }
                },
                label = "Subtitle Motto",
                placeholder = "e.g. Steady mind, strong body",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_home_motto_input")
            )
        }
    }
}

private data class HomeBentoCardMeta(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private fun homeCardMeta(key: String): HomeBentoCardMeta = when (key) {
    AppCustomization.HOME_CARD_READINESS -> HomeBentoCardMeta(
        key = key,
        title = "Readiness",
        subtitle = "Daily score & sleep summary",
        icon = Icons.Filled.Favorite
    )
    AppCustomization.HOME_CARD_STEPS -> HomeBentoCardMeta(
        key = key,
        title = "Step Curve",
        subtitle = "Step counter & daily pace",
        icon = Icons.AutoMirrored.Filled.DirectionsWalk
    )
    AppCustomization.HOME_CARD_FUEL -> HomeBentoCardMeta(
        key = key,
        title = "Fuel",
        subtitle = "Calories & protein intake",
        icon = Icons.Filled.LocalFireDepartment
    )
    AppCustomization.HOME_CARD_RECOVERY -> HomeBentoCardMeta(
        key = key,
        title = "Recovery",
        subtitle = "Sleep duration & HRV vitals",
        icon = Icons.Filled.Hotel
    )
    else -> HomeBentoCardMeta(
        key = AppCustomization.HOME_CARD_CHARYA,
        title = "Rituals",
        subtitle = "Daily Charya habit checklist",
        icon = Icons.Filled.CheckCircle
    )
}

/**
 * Reorderable & toggleable Home Hub Bento card manager with 48dp Up/Down controls.
 */
@Composable
fun HomeBentoReorderCard(
    customization: AppCustomization,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val orderedKeys = customization.orderedHomeCards()
    val isModified = orderedKeys != AppCustomization.DEFAULT_HOME_CARD_ORDER ||
        customization.hiddenHomeCards.any { it in AppCustomization.DEFAULT_HOME_CARD_ORDER }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeading(title = "Home Bento Layout", modifier = Modifier.weight(1f))
            if (isModified) {
                Surface(
                    onClick = {
                        haptics.select()
                        onUpdateCustomization { cur ->
                            cur.copy(
                                homeCardOrder = AppCustomization.DEFAULT_HOME_CARD_ORDER,
                                hiddenHomeCards = cur.hiddenHomeCards.filterNot {
                                    it in AppCustomization.DEFAULT_HOME_CARD_ORDER
                                }
                            )
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.surfaceField,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier.testTag("settings_home_layout_reset")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset Home Layout",
                            tint = vc.muted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.foreground
                        )
                    }
                }
            }
        }

        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            orderedKeys.forEachIndexed { index, cardKey ->
                val meta = homeCardMeta(cardKey)
                val visible = customization.isHomeCardVisible(cardKey)
                val canMoveUp = index > 0
                val canMoveDown = index < orderedKeys.lastIndex

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(start = 14.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (visible) vc.accentSoft else vc.surfaceField),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = meta.icon,
                            contentDescription = null,
                            tint = if (visible) vc.accent else vc.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = meta.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (visible) vc.foreground else vc.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (visible) meta.subtitle else "Hidden from Home",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            if (canMoveUp) {
                                haptics.tap()
                                onUpdateCustomization { cur ->
                                    val mutable = cur.orderedHomeCards().toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index - 1, moved)
                                    cur.copy(homeCardOrder = mutable)
                                }
                            }
                        },
                        enabled = canMoveUp,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_home_up_$cardKey")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = "Move ${meta.title} up",
                            tint = if (canMoveUp) vc.foreground else vc.muted.copy(alpha = 0.28f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (canMoveDown) {
                                haptics.tap()
                                onUpdateCustomization { cur ->
                                    val mutable = cur.orderedHomeCards().toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index + 1, moved)
                                    cur.copy(homeCardOrder = mutable)
                                }
                            }
                        },
                        enabled = canMoveDown,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_home_down_$cardKey")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Move ${meta.title} down",
                            tint = if (canMoveDown) vc.foreground else vc.muted.copy(alpha = 0.28f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Switch(
                        checked = visible,
                        onCheckedChange = { show ->
                            haptics.select()
                            onUpdateCustomization { cur ->
                                val nextHidden = if (show) {
                                    cur.hiddenHomeCards - cardKey
                                } else {
                                    (cur.hiddenHomeCards + cardKey).distinct()
                                }
                                cur.copy(hiddenHomeCards = nextHidden)
                            }
                        },
                        modifier = Modifier.testTag("settings_home_toggle_$cardKey"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent,
                            uncheckedThumbColor = vc.onMedia,
                            uncheckedTrackColor = vc.surfaceField,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }

                if (index < orderedKeys.lastIndex) {
                    IosHairlineDivider(insetStart = 58.dp)
                }
            }
        }
    }
}
