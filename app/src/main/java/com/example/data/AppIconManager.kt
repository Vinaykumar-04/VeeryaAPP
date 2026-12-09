package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.util.Log
import com.example.BuildConfig

private const val ICON_TAG = "AppIconManager"

enum class AppIconBackground(
    val key: String,
    val displayName: String,
    val subtitle: String,
    val aliasClassName: String,
    val backgroundHex: String,
    val foregroundTintHex: String?,
    val requiresProOrRank: Boolean = false
) {
    OBSIDIAN(
        key = "OBSIDIAN",
        displayName = "Obsidian",
        subtitle = "Pitch black",
        aliasClassName = "com.example.AliasDefault",
        backgroundHex = "#000000",
        foregroundTintHex = null,
        requiresProOrRank = false
    ),
    CRIMSON(
        key = "CRIMSON",
        displayName = "Crimson",
        subtitle = "White mark",
        aliasClassName = "com.example.AliasCrimson",
        backgroundHex = "#D11A2A",
        foregroundTintHex = "#FFFFFF",
        requiresProOrRank = false
    ),
    EMERALD(
        key = "EMERALD",
        displayName = "Emerald",
        subtitle = "Forest depth",
        aliasClassName = "com.example.AliasEmerald",
        backgroundHex = "#064E3B",
        foregroundTintHex = null,
        requiresProOrRank = false
    ),
    ROYAL_GOLD(
        key = "ROYAL_GOLD",
        displayName = "Royal Gold",
        subtitle = "Pro or Maharathi",
        aliasClassName = "com.example.AliasRoyalGold",
        backgroundHex = "#F59E0B",
        foregroundTintHex = "#000000",
        requiresProOrRank = true
    );

    companion object {
        fun fromKey(raw: String?): AppIconBackground {
            val cleaned = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == cleaned } ?: OBSIDIAN
        }

        fun matchForTheme(
            customization: AppCustomization,
            isRoyalGoldUnlocked: Boolean
        ): AppIconBackground {
            return when (customization.accentKey) {
                AppCustomization.ACCENT_EMERALD -> EMERALD
                AppCustomization.ACCENT_AMBER -> if (isRoyalGoldUnlocked) ROYAL_GOLD else OBSIDIAN
                AppCustomization.ACCENT_CRIMSON -> {
                    if (customization.themePresetKey == AppCustomization.PRESET_OBSIDIAN_VOID) {
                        OBSIDIAN
                    } else {
                        CRIMSON
                    }
                }
                AppCustomization.ACCENT_CUSTOM -> matchHexToIcon(
                    hex = customization.customAccentHex,
                    isRoyalGoldUnlocked = isRoyalGoldUnlocked
                )
                AppCustomization.ACCENT_PLATINUM,
                AppCustomization.ACCENT_CYAN -> OBSIDIAN
                else -> OBSIDIAN
            }
        }

        private fun matchHexToIcon(hex: String, isRoyalGoldUnlocked: Boolean): AppIconBackground {
            val parsed = runCatching { Color.parseColor(AppCustomization.normalizeHexOrDefault(hex)) }
                .getOrNull() ?: return OBSIDIAN
            val hsv = FloatArray(3)
            Color.colorToHSV(parsed, hsv)
            val hue = hsv[0]
            val saturation = hsv[1]
            val value = hsv[2]
            if (saturation < 0.22f || value < 0.22f) return OBSIDIAN
            return when {
                hue in 28f..66f && isRoyalGoldUnlocked -> ROYAL_GOLD
                hue in 85f..175f -> EMERALD
                hue <= 27f || hue >= 330f -> CRIMSON
                else -> OBSIDIAN
            }
        }
    }
}

object AppIconManager {
    const val ROYAL_GOLD_MIN_XP = 350 // Maharathi rank or Veerya Pro

    fun isRoyalGoldUnlocked(isPro: Boolean, todoXp: Int): Boolean {
        return isPro || todoXp >= ROYAL_GOLD_MIN_XP
    }

    /**
     * Switches the active launcher icon background by enabling the chosen `<activity-alias>`
     * first and disabling all other launcher aliases using [PackageManager.DONT_KILL_APP].
     *
     * Uses `context.applicationContext.packageName` (applicationId) together with the manifest
     * alias class name (`com.example.Alias*`) so it works identically across build variants.
     */
    fun setAppIconBackground(context: Context, selected: AppIconBackground): Boolean {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkgName = appContext.packageName

        return try {
            val targetComponent = ComponentName(pkgName, selected.aliasClassName)
            val currentTargetState = pm.getComponentEnabledSetting(targetComponent)
            val targetAlreadyActive = if (selected == AppIconBackground.OBSIDIAN) {
                currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            } else {
                currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }

            // Enable target FIRST so the launcher never sees zero MAIN/LAUNCHER components.
            if (!targetAlreadyActive) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            // Disable every other launcher alias cleanly.
            AppIconBackground.entries
                .filter { it != selected }
                .forEach { other ->
                    val otherComponent = ComponentName(pkgName, other.aliasClassName)
                    val otherState = pm.getComponentEnabledSetting(otherComponent)
                    val shouldDisable = if (other == AppIconBackground.OBSIDIAN) {
                        otherState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    } else {
                        otherState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    }
                    if (shouldDisable) {
                        pm.setComponentEnabledSetting(
                            otherComponent,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            true
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(ICON_TAG, "Failed to switch app icon background to ${selected.key}: ${e.message}")
            }
            false
        }
    }

    fun getActiveAppIconBackground(context: Context): AppIconBackground {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkgName = appContext.packageName

        return try {
            val explicitlyEnabled = AppIconBackground.entries.firstOrNull { bg ->
                val state = pm.getComponentEnabledSetting(ComponentName(pkgName, bg.aliasClassName))
                state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
            explicitlyEnabled ?: AppIconBackground.OBSIDIAN
        } catch (_: Exception) {
            AppIconBackground.OBSIDIAN
        }
    }
}
