package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EasterEggManagerTest {

    @Test
    fun `discovering all five seals tracks progress and triggers one-time reward on fifth seal`() {
        var seals = emptySet<Int>()

        EasterEggSeal.entries.forEachIndexed { idx, seal ->
            val result = EasterEggManager.evaluateDiscovery(
                currentSeals = seals,
                seal = seal,
                easterEggClaimed = false
            )
            seals = result.discoveredSeals
            assertTrue(result.isNewSeal)
            assertEquals(idx + 1, result.discoveredCount)
            assertTrue(result.statusMessage.contains("Seal ${idx + 1}/5 Found"))
            assertTrue(result.statusMessage.contains("v1.1 Teaser"))
            if (idx < 4) {
                assertFalse(result.shouldGrantProReward)
                assertFalse(result.showCelebrationModal)
            } else {
                assertTrue(result.shouldGrantProReward)
                assertTrue(result.showCelebrationModal)
            }
        }
        assertEquals(setOf(1, 2, 3, 4, 5), seals)
    }

    @Test
    fun `rediscovering already claimed seals never re-grants Pro reward`() {
        val allFive = setOf(1, 2, 3, 4, 5)
        val result = EasterEggManager.evaluateDiscovery(
            currentSeals = allFive,
            seal = EasterEggSeal.SETTINGS_VERSION,
            easterEggClaimed = true
        )
        assertFalse(result.isNewSeal)
        assertFalse(result.shouldGrantProReward)
        assertFalse(result.showCelebrationModal)

        val (_, granted) = EasterEggManager.applyFifteenDayProReward(
            currentPro = ProEntitlementState(),
            easterEggClaimed = true,
            nowMs = 1_700_000_000_000L
        )
        assertFalse(granted)
    }

    @Test
    fun `applyFifteenDayProReward grants 15 days from now or extends active expiry`() {
        val nowMs = 1_700_000_000_000L
        val (fromFree, grantedFree) = EasterEggManager.applyFifteenDayProReward(
            currentPro = ProEntitlementState(),
            easterEggClaimed = false,
            nowMs = nowMs
        )
        assertTrue(grantedFree)
        assertTrue(fromFree.proActive)
        assertEquals(ProEntitlementState.TIER_PRO_REWARD_15D, fromFree.effectivePlan)
        assertEquals(nowMs + EasterEggManager.PRO_REWARD_MILLIS, fromFree.proExpiresAtEpochMs)
        assertEquals(15, fromFree.rewardDaysRemaining(nowMs))

        val activeEndMs = nowMs + 5L * 24L * 60L * 60L * 1000L
        val activeMonthly = ProEntitlementState(
            proActive = true,
            proPlan = ProEntitlementState.TIER_MONTHLY,
            proTier = ProEntitlementState.TIER_MONTHLY,
            proExpiresAtEpochMs = activeEndMs
        )
        val (extended, grantedExtend) = EasterEggManager.applyFifteenDayProReward(
            currentPro = activeMonthly,
            easterEggClaimed = false,
            nowMs = nowMs
        )
        assertTrue(grantedExtend)
        assertNotNull(extended.proExpiresAtEpochMs)
        assertEquals(activeEndMs + EasterEggManager.PRO_REWARD_MILLIS, extended.proExpiresAtEpochMs)
        assertEquals(ProEntitlementState.TIER_MONTHLY, extended.effectivePlan)
    }

    @Test
    fun `programmatic triggers detect 108 and 1148 train sets and fuel milestones`() {
        assertTrue(EasterEggManager.isTrainSetEasterEggTrigger(108.0, 5))
        assertTrue(EasterEggManager.isTrainSetEasterEggTrigger(40.0, 108))
        assertTrue(EasterEggManager.isTrainSetEasterEggTrigger(20.0, 1148))
        assertFalse(EasterEggManager.isTrainSetEasterEggTrigger(60.0, 10))

        assertTrue(EasterEggManager.isFuelMealEasterEggTrigger(110, 620, 620))
        assertTrue(EasterEggManager.isFuelMealEasterEggTrigger(40, 1000, 1450))
        assertTrue(EasterEggManager.isFuelMealEasterEggTrigger(30, 450, 2000))
        assertFalse(EasterEggManager.isFuelMealEasterEggTrigger(30, 450, 1450))
    }
}
