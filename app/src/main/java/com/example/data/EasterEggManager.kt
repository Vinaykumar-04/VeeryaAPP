package com.example.data

import android.content.Context
import kotlin.math.roundToInt

enum class EasterEggSeal(
    val id: Int,
    val screenLabel: String,
    val title: String,
    val discoveryMessage: String
) {
    HOME_EMBLEM(
        id = 1,
        screenLabel = "Home",
        title = "Seal 1/5 • Tapasya Origin",
        discoveryMessage = "Seal 1/5 Found — v1.1 Teaser: Structured Exercise Library with form cues is forging."
    ),
    TRAIN_HEATMAP(
        id = 2,
        screenLabel = "Train",
        title = "Seal 2/5 • Iron Anatomy",
        discoveryMessage = "Seal 2/5 Found — v1.1 Teaser: One-Tap Backup Exercise Swaps & Barbell Plate Math incoming."
    ),
    CHARYA_STREAK(
        id = 3,
        screenLabel = "Charya",
        title = "Seal 3/5 • Unbroken Order",
        discoveryMessage = "Seal 3/5 Found — v1.1 Teaser: Superset Brackets & RIR/RPE Effort Tagging are on the way."
    ),
    FUEL_MACROS(
        id = 4,
        screenLabel = "Fuel",
        title = "Seal 4/5 • Precision Fuel",
        discoveryMessage = "Seal 4/5 Found — v1.1 Teaser: Deeper Macro Intelligence & Seamless Sync ahead."
    ),
    SETTINGS_VERSION(
        id = 5,
        screenLabel = "Settings",
        title = "Seal 5/5 • Vault Architect",
        discoveryMessage = "Seal 5/5 Found — v1.1 Teaser: One-Tap Full JSON/CSV Vault Backup unlocks next. All five seals broken!"
    );

    companion object {
        fun fromId(id: Int): EasterEggSeal? = entries.firstOrNull { it.id == id }
    }
}

data class EasterEggDiscoveryResult(
    val seal: EasterEggSeal,
    val isNewSeal: Boolean,
    val discoveredSeals: Set<Int>,
    val discoveredCount: Int,
    val totalSeals: Int,
    val shouldGrantProReward: Boolean,
    val showCelebrationModal: Boolean,
    val statusMessage: String
)

/**
 * Coordinates discovery of the 5 hidden v1.1 teaser Easter eggs and enforces the
 * one-time 15-day Veerya Pro reward with local + backup replay protection.
 */
object EasterEggManager {
    const val TOTAL_SEALS = 5
    const val PRO_REWARD_DAYS = 15
    const val PRO_REWARD_MILLIS = 15L * 24L * 60L * 60L * 1000L
    const val CELEBRATION_MODAL_TITLE =
        "ALL 5 SEALS BROKEN: 15 DAYS OF PRO + v1.1 SNEAK PEEK UNLOCKED"

    fun sanitizeDiscoveredSeals(raw: Collection<Int>): Set<Int> {
        return raw.filter { it in 1..TOTAL_SEALS }.toSet()
    }

    fun evaluateDiscovery(
        currentSeals: Set<Int>,
        seal: EasterEggSeal,
        easterEggClaimed: Boolean
    ): EasterEggDiscoveryResult {
        val cleanCurrent = sanitizeDiscoveredSeals(currentSeals)
        val isNew = seal.id !in cleanCurrent
        val updated = (cleanCurrent + seal.id).toSortedSet()
        val count = updated.size
        val allFiveFound = count >= TOTAL_SEALS
        val shouldGrant = allFiveFound && !easterEggClaimed
        val message = if (isNew) {
            seal.discoveryMessage
        } else {
            "Seal ${seal.id}/$TOTAL_SEALS already broken ($count/$TOTAL_SEALS Seals Found)."
        }
        return EasterEggDiscoveryResult(
            seal = seal,
            isNewSeal = isNew,
            discoveredSeals = updated,
            discoveredCount = count,
            totalSeals = TOTAL_SEALS,
            shouldGrantProReward = shouldGrant,
            showCelebrationModal = shouldGrant,
            statusMessage = message
        )
    }

    /**
     * Grants 15 days of Veerya Pro exactly once when all 5 seals are broken.
     * Extends an active timed Pro expiry by 15 days, or starts 15 days from [nowMs].
     * Never re-grants if [easterEggClaimed] is already true.
     */
    fun applyFifteenDayProReward(
        currentPro: ProEntitlementState,
        easterEggClaimed: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<ProEntitlementState, Boolean> {
        if (easterEggClaimed) {
            return currentPro to false
        }
        val activeNow = currentPro.isProActiveNow(nowMs)
        val plan = currentPro.effectivePlan
        if (
            activeNow && (
                plan == ProEntitlementState.TIER_LIFETIME ||
                    plan == ProEntitlementState.TIER_FOUNDER_LIFETIME
                )
        ) {
            return currentPro.copy(proWelcomeShown = true) to true
        }
        val baseExpiryMs = if (activeNow) {
            maxOf(nowMs, currentPro.proExpiresAtEpochMs ?: nowMs)
        } else {
            nowMs
        }
        val newExpiryMs = baseExpiryMs + PRO_REWARD_MILLIS
        val nextPlan = if (
            activeNow && (
                plan == ProEntitlementState.TIER_MONTHLY ||
                    plan == ProEntitlementState.TIER_ANNUAL
                )
        ) {
            plan
        } else {
            ProEntitlementState.TIER_PRO_REWARD_15D
        }
        val nextProductId = if (nextPlan == ProEntitlementState.TIER_PRO_REWARD_15D) {
            ProEntitlementState.TIER_PRO_REWARD_15D
        } else {
            currentPro.proProductId
        }
        val updated = currentPro.copy(
            proActive = true,
            proPlan = nextPlan,
            proTier = nextPlan,
            proProductId = nextProductId,
            proExpiresAtEpochMs = newExpiryMs,
            proWelcomeShown = true
        )
        return updated to true
    }

    fun isTrainSetEasterEggTrigger(weightKg: Double, reps: Int): Boolean {
        val roundedWeight = if (weightKg.isFinite()) weightKg.roundToInt() else 0
        return reps == 108 || reps == 1148 || roundedWeight == 108 || roundedWeight == 1148
    }

    fun isFuelMealEasterEggTrigger(
        proteinGrams: Int,
        mealCalories: Int,
        dailyTotalCalories: Int
    ): Boolean {
        val highProteinMeal = proteinGrams >= 108
        val roundMealMilestone = mealCalories in setOf(500, 1000, 1500, 2000)
        val roundDailyMilestone = dailyTotalCalories in setOf(1000, 2000, 3000)
        return highProteinMeal || roundMealMilestone || roundDailyMilestone
    }
}

/**
 * Device-local anti-replay guard stored separately from workspace JSON so clearing
 * workspace data and re-importing a backup cannot re-grant the one-time 15-day reward.
 */
class EasterEggDeviceGuard(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun isClaimedOnDevice(): Boolean = prefs.getBoolean(KEY_CLAIMED, false)

    fun markClaimedOnDevice() {
        prefs.edit().putBoolean(KEY_CLAIMED, true).apply()
    }

    fun loadDiscoveredSealsOnDevice(): Set<Int> {
        val raw = prefs.getStringSet(KEY_SEALS, emptySet()).orEmpty()
        return EasterEggManager.sanitizeDiscoveredSeals(raw.mapNotNull { it.toIntOrNull() })
    }

    fun saveDiscoveredSealsOnDevice(seals: Set<Int>) {
        val clean = EasterEggManager.sanitizeDiscoveredSeals(seals).map { it.toString() }.toSet()
        prefs.edit().putStringSet(KEY_SEALS, clean).apply()
    }

    companion object {
        private const val PREFS_NAME = "veerya_easter_egg_guard"
        private const val KEY_CLAIMED = "easter_egg_claimed"
        private const val KEY_SEALS = "discovered_seals"
    }
}
