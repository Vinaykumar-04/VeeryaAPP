package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleWittyQuotesTest {

    private val defaultSchedule = UserScheduleContext(
        activeStartHour = 8,
        activeEndHour = 21,
        foodReminderHour = 13,
        foodRemindersEnabled = false,
        stepReminderHour = 19,
        stepAlertsEnabled = false,
        wakeTimeMinutes = 6 * 60 + 30,
        bedtimeMinutes = 22 * 60 + 30,
        use24HourClock = false
    )

    @Test
    fun `resolveSlot maps every daily window accurately`() {
        assertEquals(ScheduleSlot.EARLY_DAWN, ScheduleWittyQuotes.resolveSlot(5, 15, defaultSchedule))
        assertEquals(ScheduleSlot.MORNING, ScheduleWittyQuotes.resolveSlot(8, 30, defaultSchedule))
        assertEquals(ScheduleSlot.LATE_MORNING, ScheduleWittyQuotes.resolveSlot(11, 0, defaultSchedule))
        assertEquals(ScheduleSlot.MIDDAY, ScheduleWittyQuotes.resolveSlot(12, 30, defaultSchedule))
        assertEquals(ScheduleSlot.AFTERNOON, ScheduleWittyQuotes.resolveSlot(15, 0, defaultSchedule))
        assertEquals(ScheduleSlot.EVENING, ScheduleWittyQuotes.resolveSlot(18, 0, defaultSchedule))
        assertEquals(ScheduleSlot.WIND_DOWN, ScheduleWittyQuotes.resolveSlot(21, 30, defaultSchedule))
        assertEquals(ScheduleSlot.LATE_NIGHT, ScheduleWittyQuotes.resolveSlot(23, 30, defaultSchedule))
        assertEquals(ScheduleSlot.LATE_NIGHT, ScheduleWittyQuotes.resolveSlot(2, 0, defaultSchedule))
    }

    @Test
    fun `resolveSlot adapts to user personal food, step, and bedtime schedule overrides`() {
        val customSchedule = defaultSchedule.copy(
            foodReminderHour = 10,
            foodRemindersEnabled = true,
            stepReminderHour = 19,
            stepAlertsEnabled = true,
            bedtimeMinutes = 21 * 60 + 30
        )
        assertEquals(
            ScheduleSlot.MIDDAY,
            ScheduleWittyQuotes.resolveSlot(10, 15, customSchedule, QuoteScreenContext.FUEL)
        )
        assertEquals(
            ScheduleSlot.EVENING,
            ScheduleWittyQuotes.resolveSlot(19, 10, customSchedule, QuoteScreenContext.STEPS)
        )
        assertEquals(
            ScheduleSlot.LATE_NIGHT,
            ScheduleWittyQuotes.resolveSlot(21, 45, customSchedule, QuoteScreenContext.HOME)
        )
    }

    @Test
    fun `every screen context and schedule slot yields non-empty friendly witty quotes`() {
        val aggressiveMarkers = listOf("loser", "pathetic", "lazy", "idiot", "stupid", "shut up", "weak")
        for (context in QuoteScreenContext.entries) {
            for (slot in ScheduleSlot.entries) {
                val sampleHour = when (slot) {
                    ScheduleSlot.EARLY_DAWN -> 5
                    ScheduleSlot.MORNING -> 8
                    ScheduleSlot.LATE_MORNING -> 11
                    ScheduleSlot.MIDDAY -> 13
                    ScheduleSlot.AFTERNOON -> 15
                    ScheduleSlot.EVENING -> 18
                    ScheduleSlot.WIND_DOWN -> 21
                    ScheduleSlot.LATE_NIGHT -> 23
                }
                val q0 = ScheduleWittyQuotes.quoteFor(
                    context = context,
                    hourOfDay = sampleHour,
                    minuteOfDay = 15,
                    dateKey = "2026-12-14",
                    schedule = defaultSchedule,
                    cycleOffset = 0
                )
                val q1 = ScheduleWittyQuotes.quoteFor(
                    context = context,
                    hourOfDay = sampleHour,
                    minuteOfDay = 15,
                    dateKey = "2026-12-14",
                    schedule = defaultSchedule,
                    cycleOffset = 1
                )
                assertTrue("Quote blank for $context / $slot", q0.text.isNotBlank())
                assertTrue("Schedule badge blank for $context / $slot", q0.scheduleBadge.isNotBlank())
                assertNotEquals("Cycle offset should advance quote for $context / $slot", q0.text, q1.text)
                val lowered = q0.text.lowercase()
                aggressiveMarkers.forEach { bad ->
                    val pattern = Regex("\\b${Regex.escape(bad)}\\b")
                    assertFalse("Aggressive marker '$bad' found in quote: ${q0.text}", pattern.containsMatchIn(lowered))
                }
            }
        }
    }

    @Test
    fun `heroMottoFor stays compact and varies across schedule windows`() {
        val dawn = ScheduleWittyQuotes.heroMottoFor(5, 15, "2026-12-14", defaultSchedule)
        val lunch = ScheduleWittyQuotes.heroMottoFor(13, 0, "2026-12-14", defaultSchedule)
        val night = ScheduleWittyQuotes.heroMottoFor(23, 20, "2026-12-14", defaultSchedule)
        assertTrue(dawn.isNotBlank() && dawn.length <= 72)
        assertTrue(lunch.isNotBlank() && lunch.length <= 72)
        assertTrue(night.isNotBlank() && night.length <= 72)
        assertNotEquals(dawn, night)
    }
}
