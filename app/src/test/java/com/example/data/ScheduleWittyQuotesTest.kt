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

    @Test
    fun `all 7 personas and 3 humor levels produce clean non-empty personalized quotes`() {
        val aggressiveMarkers = listOf("loser", "pathetic", "lazy", "idiot", "stupid", "shut up", "weak")
        val tones = listOf(
            AppCustomization.QUOTE_TONE_GURU,
            AppCustomization.QUOTE_TONE_PROFESSIONAL,
            AppCustomization.QUOTE_TONE_POLITE,
            AppCustomization.QUOTE_TONE_FRIENDLY,
            AppCustomization.QUOTE_TONE_WITTY,
            AppCustomization.QUOTE_TONE_PERSONAL,
            AppCustomization.QUOTE_TONE_ROAST
        )
        val levels = listOf(
            AppCustomization.HUMOR_LEVEL_BASIC,
            AppCustomization.HUMOR_LEVEL_BALANCED,
            AppCustomization.HUMOR_LEVEL_ADVANCED
        )

        for (tone in tones) {
            for (level in levels) {
                val schedule = defaultSchedule.copy(
                    displayName = "Arjun Kumar",
                    quoteTone = tone,
                    humorLevel = level,
                    quoteRoastEnabled = tone == AppCustomization.QUOTE_TONE_ROAST
                )
                val q0 = ScheduleWittyQuotes.quoteFor(
                    context = QuoteScreenContext.HOME,
                    hourOfDay = 9,
                    minuteOfDay = 0,
                    dateKey = "2026-12-14",
                    schedule = schedule,
                    cycleOffset = 0
                )
                val q1 = ScheduleWittyQuotes.quoteFor(
                    context = QuoteScreenContext.TRAIN,
                    hourOfDay = 18,
                    minuteOfDay = 30,
                    dateKey = "2026-12-14",
                    schedule = schedule,
                    cycleOffset = 1
                )
                assertTrue("Blank quote for $tone / $level", q0.text.isNotBlank())
                assertTrue("Blank quote for $tone / $level train", q1.text.isNotBlank())
                assertFalse("Unresolved placeholder in: ${q0.text}", q0.text.contains("{name}"))
                assertFalse("Unresolved placeholder in: ${q1.text}", q1.text.contains("{name}"))
                val motto = ScheduleWittyQuotes.heroMottoFor(9, 0, "2026-12-14", schedule)
                assertTrue("Motto too long for $tone: $motto", motto.isNotBlank() && motto.length <= 72)

                val combinedLower = "${q0.text} ${q1.text} $motto".lowercase()
                aggressiveMarkers.forEach { bad ->
                    val pattern = Regex("\\b${Regex.escape(bad)}\\b")
                    assertFalse("Aggressive marker '$bad' in $tone/$level: $combinedLower", pattern.containsMatchIn(combinedLower))
                }
            }
        }
    }

    @Test
    fun `roast mode and occasional roasts surface playful roasts`() {
        val roastSchedule = defaultSchedule.copy(
            displayName = "Vinay",
            quoteTone = AppCustomization.QUOTE_TONE_ROAST,
            humorLevel = AppCustomization.HUMOR_LEVEL_ADVANCED,
            quoteRoastEnabled = true
        )
        val roastQuote = ScheduleWittyQuotes.quoteFor(
            context = QuoteScreenContext.TRAIN,
            hourOfDay = 17,
            minuteOfDay = 0,
            dateKey = "2026-12-14",
            schedule = roastSchedule,
            cycleOffset = 0
        )
        assertTrue("Roast mode should mark quote as roast", roastQuote.isRoast)

        val personalWithRoast = defaultSchedule.copy(
            displayName = "Vinay",
            quoteTone = AppCustomization.QUOTE_TONE_PERSONAL,
            humorLevel = AppCustomization.HUMOR_LEVEL_ADVANCED,
            quoteRoastEnabled = true
        )
        val samples = (0..9).map { offset ->
            ScheduleWittyQuotes.quoteFor(
                context = QuoteScreenContext.CHARYA,
                hourOfDay = 10,
                minuteOfDay = 0,
                dateKey = "2026-12-14",
                schedule = personalWithRoast,
                cycleOffset = offset
            )
        }
        assertTrue("Occasional roast toggle should mix in at least one roast across 10 samples", samples.any { it.isRoast })
        assertTrue("Personal tone should use user first name", samples.any { it.text.contains("Vinay") })
    }

    @Test
    fun `streak recovery early vs late session quiet hours and off switch are respected`() {
        val tones = listOf(
            AppCustomization.QUOTE_TONE_GURU,
            AppCustomization.QUOTE_TONE_PROFESSIONAL,
            AppCustomization.QUOTE_TONE_POLITE,
            AppCustomization.QUOTE_TONE_FRIENDLY,
            AppCustomization.QUOTE_TONE_WITTY,
            AppCustomization.QUOTE_TONE_PERSONAL,
            AppCustomization.QUOTE_TONE_ROAST
        )

        // 1. Active streak + post-workout recovery resolve placeholders cleanly across all 7 tones and cycle properly
        for (tone in tones) {
            val activeStreakCtx = defaultSchedule.copy(
                displayName = "Vinay",
                quoteTone = tone,
                activeStreakDays = 14,
                trainedToday = true
            )
            val q0 = ScheduleWittyQuotes.quoteFor(
                context = QuoteScreenContext.HOME,
                hourOfDay = 18,
                minuteOfDay = 0,
                dateKey = "2026-12-14",
                schedule = activeStreakCtx,
                cycleOffset = 0
            )
            val q1 = ScheduleWittyQuotes.quoteFor(
                context = QuoteScreenContext.HOME,
                hourOfDay = 18,
                minuteOfDay = 0,
                dateKey = "2026-12-14",
                schedule = activeStreakCtx,
                cycleOffset = 1
            )
            assertTrue(q0.text.isNotBlank())
            assertFalse("Unresolved streak placeholder in: ${q0.text}", q0.text.contains("{streak}"))
            assertFalse("Unresolved name placeholder in: ${q0.text}", q0.text.contains("{name}"))
            assertNotEquals("Tap-to-cycle must produce distinct quotes for $tone", q0.text, q1.text)
        }

        // 2. Early-morning vs late-night training sessions differ cleanly
        val earlyTrain = ScheduleWittyQuotes.quoteFor(
            context = QuoteScreenContext.TRAIN,
            hourOfDay = 6,
            minuteOfDay = 30,
            dateKey = "2026-12-14",
            schedule = defaultSchedule.copy(trainedToday = false)
        )
        val lateTrain = ScheduleWittyQuotes.quoteFor(
            context = QuoteScreenContext.TRAIN,
            hourOfDay = 22,
            minuteOfDay = 45,
            dateKey = "2026-12-14",
            schedule = defaultSchedule.copy(trainedToday = false)
        )
        assertNotEquals(earlyTrain.text, lateTrain.text)

        // 3. Quiet hours suppress occasional roast mix-ins on non-roast personas
        val quietRoastMixSchedule = defaultSchedule.copy(
            activeStartHour = 8,
            activeEndHour = 21,
            quoteTone = AppCustomization.QUOTE_TONE_FRIENDLY,
            quoteRoastEnabled = true
        )
        assertTrue(quietRoastMixSchedule.isInQuietHours(22))
        assertTrue(quietRoastMixSchedule.isInQuietHours(6))
        assertFalse(quietRoastMixSchedule.isInQuietHours(12))
        val quietSamples = (0..9).map { offset ->
            ScheduleWittyQuotes.quoteFor(
                context = QuoteScreenContext.HOME,
                hourOfDay = 22,
                minuteOfDay = 30,
                dateKey = "2026-12-14",
                schedule = quietRoastMixSchedule,
                cycleOffset = offset
            )
        }
        assertTrue("Quiet hours must suppress occasional roasts", quietSamples.none { it.isRoast })

        // 4. Quotes disabled off-switch suppresses roasts and returns calm fallback
        val offSchedule = defaultSchedule.copy(
            quotesEnabled = false,
            quoteTone = AppCustomization.QUOTE_TONE_ROAST,
            quoteRoastEnabled = true
        )
        val offQuote = ScheduleWittyQuotes.quoteFor(
            context = QuoteScreenContext.HOME,
            hourOfDay = 12,
            schedule = offSchedule
        )
        assertFalse(offQuote.isRoast)
        assertEquals("Steady rhythm, clear mind.", offQuote.text)
        assertEquals("Steady rhythm, clear mind.", ScheduleWittyQuotes.heroMottoFor(12, 0, "2026-12-14", offSchedule))
    }

    @Test
    fun `three humor modes polite friendly and complete roast behave distinctly and sanitize cleanly`() {
        val polite = defaultSchedule.copy(
            displayName = "Vinay",
            quoteTone = AppCustomization.QUOTE_TONE_FRIENDLY,
            humorLevel = AppCustomization.HUMOR_LEVEL_POLITE
        )
        val friendly = defaultSchedule.copy(
            displayName = "Vinay",
            quoteTone = AppCustomization.QUOTE_TONE_FRIENDLY,
            humorLevel = AppCustomization.HUMOR_LEVEL_FRIENDLY
        )
        val roast = defaultSchedule.copy(
            displayName = "Vinay",
            quoteTone = AppCustomization.QUOTE_TONE_FRIENDLY,
            humorLevel = AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST
        )

        val politeQuote = ScheduleWittyQuotes.quoteFor(QuoteScreenContext.HOME, 23, 30, "2026-12-14", polite)
        val friendlyQuote = ScheduleWittyQuotes.quoteFor(QuoteScreenContext.HOME, 23, 30, "2026-12-14", friendly)
        val roastQuote = ScheduleWittyQuotes.quoteFor(QuoteScreenContext.HOME, 23, 30, "2026-12-14", roast)

        assertFalse(politeQuote.isRoast)
        assertFalse(friendlyQuote.isRoast)
        assertTrue(roastQuote.isRoast)
        assertNotEquals(politeQuote.text, roastQuote.text)

        assertEquals(
            AppCustomization.HUMOR_LEVEL_POLITE,
            AppCustomization.normalizeHumorLevel(AppCustomization.HUMOR_LEVEL_BASIC)
        )
        assertEquals(
            AppCustomization.HUMOR_LEVEL_FRIENDLY,
            AppCustomization.normalizeHumorLevel(AppCustomization.HUMOR_LEVEL_BALANCED)
        )
        assertEquals(
            AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST,
            AppCustomization.normalizeHumorLevel(AppCustomization.HUMOR_LEVEL_ADVANCED)
        )
    }
}
