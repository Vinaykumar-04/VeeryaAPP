package com.example.data

import java.util.Locale
import kotlin.math.abs

enum class QuoteScreenContext {
    HOME,
    TRAIN,
    FUEL,
    CHARYA,
    WELLNESS,
    STEPS,
    GROW,
    PROFILE
}

enum class ScheduleSlot(val label: String) {
    EARLY_DAWN("Early Morning"),
    MORNING("Morning"),
    LATE_MORNING("Mid-Morning"),
    MIDDAY("Midday"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    WIND_DOWN("Wind-Down"),
    LATE_NIGHT("Late Night")
}

data class UserScheduleContext(
    val activeStartHour: Int = 8,
    val activeEndHour: Int = 21,
    val foodReminderHour: Int = 13,
    val foodRemindersEnabled: Boolean = false,
    val stepReminderHour: Int = 19,
    val stepAlertsEnabled: Boolean = false,
    val wakeTimeMinutes: Int? = null,
    val bedtimeMinutes: Int? = null,
    val use24HourClock: Boolean = false,
    val displayName: String = "",
    val quoteTone: String = AppCustomization.QUOTE_TONE_FRIENDLY,
    val humorLevel: String = AppCustomization.HUMOR_LEVEL_FRIENDLY,
    val quoteRoastEnabled: Boolean = false,
    val quotesEnabled: Boolean = true,
    val activeStreakDays: Int = 0,
    val trainedToday: Boolean = false
) {
    fun isInQuietHours(hourOfDay: Int): Boolean {
        val h = hourOfDay.coerceIn(0, 23)
        return h < activeStartHour || h >= activeEndHour
    }

    companion object {
        fun from(
            customization: AppCustomization,
            todayWellness: WellnessLog? = null,
            displayName: String = "",
            activeStreakDays: Int = 0,
            trainedToday: Boolean = false
        ): UserScheduleContext = UserScheduleContext(
            activeStartHour = customization.quietHoursStartHour.coerceIn(4, 12),
            activeEndHour = customization.quietHoursEndHour.coerceIn(18, 23),
            foodReminderHour = customization.foodReminderHour.coerceIn(6, 22),
            foodRemindersEnabled = customization.foodRemindersEnabled,
            stepReminderHour = customization.stepReminderHour.coerceIn(6, 22),
            stepAlertsEnabled = customization.stepAlertsEnabled,
            wakeTimeMinutes = todayWellness?.wakeTimeMinutes,
            bedtimeMinutes = todayWellness?.bedtimeMinutes,
            use24HourClock = customization.use24HourClock,
            displayName = displayName.trim(),
            quoteTone = customization.quoteTone,
            humorLevel = customization.humorLevel,
            quoteRoastEnabled = customization.quoteRoastEnabled,
            quotesEnabled = customization.quotesEnabled,
            activeStreakDays = activeStreakDays.coerceAtLeast(0),
            trainedToday = trainedToday
        )
    }
}

data class ScheduleWittyQuote(
    val slot: ScheduleSlot,
    val scheduleBadge: String,
    val text: String,
    val personaLabel: String = "",
    val isRoast: Boolean = false
)

/**
 * Customizable time-schedule quote engine adapted to the user's daily rhythm,
 * preferred voice persona (Guru Wisdom, Professional, Polite, Friendly, Witty, Personal, Roast Mode),
 * humor/intensity tier (Basic, Balanced, Advanced), and optional occasional roasts.
 */
object ScheduleWittyQuotes {

    fun personaDisplayName(tone: String): String = when (tone) {
        AppCustomization.QUOTE_TONE_GURU -> "Guru Wisdom"
        AppCustomization.QUOTE_TONE_PROFESSIONAL -> "Professional"
        AppCustomization.QUOTE_TONE_POLITE -> "Polite"
        AppCustomization.QUOTE_TONE_FRIENDLY -> "Friendly"
        AppCustomization.QUOTE_TONE_PERSONAL -> "Personal"
        AppCustomization.QUOTE_TONE_ROAST -> "Roast Mode"
        else -> "Witty"
    }

    fun personaDescription(tone: String): String = when (tone) {
        AppCustomization.QUOTE_TONE_GURU -> "Ancient guru counsel, Tapasya wisdom & disciplined daily orders."
        AppCustomization.QUOTE_TONE_PROFESSIONAL -> "Polished, composed executive-grade clarity for structured days."
        AppCustomization.QUOTE_TONE_POLITE -> "Warm, respectful, unhurried encouragement all day long."
        AppCustomization.QUOTE_TONE_FRIENDLY -> "Upbeat, approachable companion check-ins tuned to your clock."
        AppCustomization.QUOTE_TONE_PERSONAL -> "Directly addresses you by name with cues tied to your routine."
        AppCustomization.QUOTE_TONE_ROAST -> "Playful gym-buddy accountability roasting — witty, never mean."
        else -> "Clever, lighthearted everyday observations matched to your schedule."
    }

    fun humorLevelLabel(level: String): String = when (level) {
        AppCustomization.HUMOR_LEVEL_POLITE, AppCustomization.HUMOR_LEVEL_BASIC -> "Polite"
        AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST, AppCustomization.HUMOR_LEVEL_ADVANCED -> "Complete Roast"
        else -> "Friendly"
    }

    fun humorLevelDescription(level: String): String = when (level) {
        AppCustomization.HUMOR_LEVEL_POLITE, AppCustomization.HUMOR_LEVEL_BASIC ->
            "Calm, encouraging, respectful coaching tone."
        AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST, AppCustomization.HUMOR_LEVEL_ADVANCED ->
            "Sharp, humorous gym & discipline roasts for skipped workouts, excuses, or late-night scrolling."
        else ->
            "Upbeat, supportive training-partner tone."
    }

    private fun cleanFirstName(displayName: String, fallback: String): String {
        val raw = displayName.trim().substringBefore(" ").trim()
        if (raw.isEmpty() || raw.equals("Member", ignoreCase = true) || raw.equals("Guest", ignoreCase = true)) {
            return fallback
        }
        return raw.take(18).replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
        }
    }

    private fun personalize(template: String, schedule: UserScheduleContext, fallbackName: String): String {
        val name = cleanFirstName(schedule.displayName, fallbackName)
        val wakeStr = schedule.wakeTimeMinutes?.let {
            formatShortHour(it / 60, it % 60, schedule.use24HourClock)
        } ?: formatShortHour(schedule.activeStartHour, 0, schedule.use24HourClock)
        val windStr = schedule.bedtimeMinutes?.let {
            formatShortHour(it / 60, it % 60, schedule.use24HourClock)
        } ?: formatShortHour(schedule.activeEndHour, 0, schedule.use24HourClock)
        val streakLabel = schedule.activeStreakDays.coerceAtLeast(1).toString()
        return template
            .replace("{name}", name)
            .replace("{wake}", wakeStr)
            .replace("{wind}", windStr)
            .replace("{streak}", streakLabel)
    }

    fun resolveSlot(
        hourOfDay: Int,
        minuteOfDay: Int = 0,
        schedule: UserScheduleContext = UserScheduleContext(),
        context: QuoteScreenContext = QuoteScreenContext.HOME
    ): ScheduleSlot {
        val h = hourOfDay.coerceIn(0, 23)
        val m = minuteOfDay.coerceIn(0, 59)
        val totalMinutes = h * 60 + m

        // Personal meal check-in window on Fuel
        if (context == QuoteScreenContext.FUEL && schedule.foodRemindersEnabled) {
            val mealMin = schedule.foodReminderHour * 60
            if (abs(totalMinutes - mealMin) <= 45) {
                return ScheduleSlot.MIDDAY
            }
        }

        // Personal walk reminder window on Steps
        if (context == QuoteScreenContext.STEPS && schedule.stepAlertsEnabled) {
            val stepMin = schedule.stepReminderHour * 60
            if (abs(totalMinutes - stepMin) <= 45 && h in 16..20) {
                return ScheduleSlot.EVENING
            }
        }

        // Respect logged bedtime / configured wind-down end hour
        val bedtimeStartMin = schedule.bedtimeMinutes?.takeIf { it in (20 * 60)..(23 * 60 + 59) }
            ?: ((schedule.activeEndHour.coerceIn(19, 23) + 1).coerceAtMost(23) * 60)
        val windDownStartMin = (bedtimeStartMin - 90).coerceAtLeast(19 * 60 + 30)

        // Respect logged wake time / configured active start hour
        val wakeAnchorMin = schedule.wakeTimeMinutes?.takeIf { it in (4 * 60)..(10 * 60) }
            ?: (schedule.activeStartHour.coerceIn(5, 10) * 60)
        val earlyCutoffMin = (wakeAnchorMin - 30).coerceIn(5 * 60 + 30, 6 * 60 + 30)

        return when {
            totalMinutes < 4 * 60 -> ScheduleSlot.LATE_NIGHT
            totalMinutes < earlyCutoffMin -> ScheduleSlot.EARLY_DAWN
            totalMinutes < 10 * 60 -> ScheduleSlot.MORNING
            totalMinutes < 12 * 60 -> ScheduleSlot.LATE_MORNING
            totalMinutes < 14 * 60 + 30 -> ScheduleSlot.MIDDAY
            totalMinutes < 17 * 60 -> ScheduleSlot.AFTERNOON
            totalMinutes < windDownStartMin -> ScheduleSlot.EVENING
            totalMinutes < bedtimeStartMin -> ScheduleSlot.WIND_DOWN
            else -> ScheduleSlot.LATE_NIGHT
        }
    }

    fun quoteFor(
        context: QuoteScreenContext,
        hourOfDay: Int,
        minuteOfDay: Int = 0,
        dateKey: String = DateUtils.localDateKey(),
        schedule: UserScheduleContext = UserScheduleContext(),
        cycleOffset: Int = 0
    ): ScheduleWittyQuote {
        val slot = resolveSlot(
            hourOfDay = hourOfDay,
            minuteOfDay = minuteOfDay,
            schedule = schedule,
            context = context
        )
        val rawTone = if (schedule.quoteTone in AppCustomization.ALLOWED_QUOTE_TONES) {
            schedule.quoteTone
        } else {
            AppCustomization.QUOTE_TONE_FRIENDLY
        }
        val tone = when (schedule.humorLevel) {
            AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST -> AppCustomization.QUOTE_TONE_ROAST
            AppCustomization.HUMOR_LEVEL_POLITE ->
                if (rawTone == AppCustomization.QUOTE_TONE_FRIENDLY || rawTone == AppCustomization.QUOTE_TONE_ROAST) AppCustomization.QUOTE_TONE_POLITE else rawTone
            AppCustomization.HUMOR_LEVEL_FRIENDLY ->
                if (rawTone == AppCustomization.QUOTE_TONE_POLITE || rawTone == AppCustomization.QUOTE_TONE_ROAST) AppCustomization.QUOTE_TONE_FRIENDLY else rawTone
            else -> rawTone
        }
        if (!schedule.quotesEnabled) {
            return ScheduleWittyQuote(
                slot = slot,
                scheduleBadge = slot.label.uppercase(Locale.US),
                text = "Steady rhythm, clear mind.",
                personaLabel = personaDisplayName(tone),
                isRoast = false
            )
        }
        val rawLevel = schedule.humorLevel
        val isCompleteRoastMode = rawLevel == AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST ||
            tone == AppCustomization.QUOTE_TONE_ROAST
        val isExplicitPoliteMode = rawLevel == AppCustomization.HUMOR_LEVEL_POLITE
        val isExplicitFriendlyMode = rawLevel == AppCustomization.HUMOR_LEVEL_FRIENDLY
        val level = when (rawLevel) {
            AppCustomization.HUMOR_LEVEL_BASIC, AppCustomization.HUMOR_LEVEL_POLITE -> AppCustomization.HUMOR_LEVEL_BASIC
            AppCustomization.HUMOR_LEVEL_ADVANCED, AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST -> AppCustomization.HUMOR_LEVEL_ADVANCED
            else -> AppCustomization.HUMOR_LEVEL_BALANCED
        }
        val effectiveTone = when {
            isCompleteRoastMode -> AppCustomization.QUOTE_TONE_ROAST
            isExplicitPoliteMode && tone == AppCustomization.QUOTE_TONE_FRIENDLY -> AppCustomization.QUOTE_TONE_POLITE
            isExplicitFriendlyMode && tone == AppCustomization.QUOTE_TONE_POLITE -> AppCustomization.QUOTE_TONE_FRIENDLY
            else -> tone
        }
        val hourBlock = hourOfDay / 2
        val baseIndex = abs(dateKey.hashCode() * 31 + context.ordinal * 17 + slot.ordinal * 13 + hourBlock)
        val effectiveStep = baseIndex + abs(cycleOffset)
        val inQuietHours = schedule.isInQuietHours(hourOfDay)

        val shouldInjectRoast = !isExplicitPoliteMode && (
            isCompleteRoastMode ||
                (!inQuietHours && schedule.quoteRoastEnabled && effectiveStep % 3 == 2)
            )

        val basePool = if (shouldInjectRoast) {
            roastPoolFor(slot, level)
        } else {
            personaPoolFor(effectiveTone, level, context, slot)
        }
        val contextualAdditions = contextualLinesFor(
            tone = if (shouldInjectRoast) AppCustomization.QUOTE_TONE_ROAST else effectiveTone,
            context = context,
            slot = slot,
            schedule = schedule
        )
        val pool = (contextualAdditions + basePool).distinct().ifEmpty { basePool }
        val rawLine = pool[effectiveStep % pool.size]
        val fallbackName = when (effectiveTone) {
            AppCustomization.QUOTE_TONE_GURU -> "Seeker"
            AppCustomization.QUOTE_TONE_POLITE, AppCustomization.QUOTE_TONE_FRIENDLY -> "Friend"
            else -> "Champion"
        }
        val finalLine = personalize(rawLine, schedule, fallbackName)
        val baseBadge = buildScheduleBadge(slot, context, hourOfDay, minuteOfDay, schedule, inQuietHours)
        val personaTag = when {
            shouldInjectRoast -> "ROAST"
            effectiveTone == AppCustomization.QUOTE_TONE_WITTY -> ""
            else -> personaDisplayName(effectiveTone).uppercase(Locale.US)
        }
        val fullBadge = if (personaTag.isNotEmpty()) "$personaTag · $baseBadge" else baseBadge

        return ScheduleWittyQuote(
            slot = slot,
            scheduleBadge = fullBadge,
            text = finalLine,
            personaLabel = personaDisplayName(if (shouldInjectRoast) AppCustomization.QUOTE_TONE_ROAST else effectiveTone),
            isRoast = shouldInjectRoast
        )
    }

    /**
     * Context-aware Easter-egg quote line for active streaks, early-morning vs late-night sessions,
     * and post-workout recovery — strictly honoring the user's quotesEnabled toggle, tone, and quiet hours.
     */
    fun contextualMomentumQuote(
        hourOfDay: Int,
        streakDays: Int,
        postWorkoutRecovery: Boolean,
        quotesEnabled: Boolean,
        quietHoursActive: Boolean,
        quoteTone: String
    ): String? {
        if (!quotesEnabled || quietHoursActive) return null
        val isRoast = quoteTone == AppCustomization.QUOTE_TONE_ROAST
        val isPolite = quoteTone == AppCustomization.QUOTE_TONE_POLITE
        return when {
            postWorkoutRecovery -> when {
                isRoast -> "Session done. Now eat real protein instead of scrolling."
                isPolite -> "Well trained. Let recovery and nourishment lock in the work."
                else -> "Work banked. Hydrate, fuel up, and recover with intent."
            }
            streakDays >= 14 -> when {
                isRoast -> "$streakDays days straight. Don't blow it getting soft now."
                isPolite -> "$streakDays days of quiet consistency. Remarkable composure."
                else -> "$streakDays days strong. Momentum is now on your side."
            }
            streakDays >= 3 -> when {
                isRoast -> "$streakDays days in. Keep showing up before excuses wake up."
                isPolite -> "$streakDays consecutive days completed. Steady progress."
                else -> "$streakDays days running. Protect the chain today."
            }
            hourOfDay in 4..7 -> when {
                isRoast -> "Up before the noise. Good—now earn the morning."
                isPolite -> "An early start sets a calm, disciplined tone for the day."
                else -> "Dawn belongs to the focused. First win starts now."
            }
            hourOfDay >= 21 || hourOfDay < 4 -> when {
                isRoast -> "Late grind? Make sure tomorrow doesn't pay for poor sleep."
                isPolite -> "Late session noted. Wind down gently right after you finish."
                else -> "Quiet hours, sharp reps. Lock in and get straight to rest."
            }
            else -> null
        }
    }

    fun heroMottoFor(
        hourOfDay: Int,
        minuteOfDay: Int = 0,
        dateKey: String = DateUtils.localDateKey(),
        schedule: UserScheduleContext = UserScheduleContext()
    ): String {
        if (!schedule.quotesEnabled) return "Steady rhythm, clear mind."
        val slot = resolveSlot(hourOfDay, minuteOfDay, schedule, QuoteScreenContext.HOME)
        val rawTone = if (schedule.quoteTone in AppCustomization.ALLOWED_QUOTE_TONES) {
            schedule.quoteTone
        } else {
            AppCustomization.QUOTE_TONE_FRIENDLY
        }
        val tone = when (schedule.humorLevel) {
            AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST -> AppCustomization.QUOTE_TONE_ROAST
            AppCustomization.HUMOR_LEVEL_POLITE ->
                if (rawTone == AppCustomization.QUOTE_TONE_FRIENDLY || rawTone == AppCustomization.QUOTE_TONE_ROAST) AppCustomization.QUOTE_TONE_POLITE else rawTone
            AppCustomization.HUMOR_LEVEL_FRIENDLY ->
                if (rawTone == AppCustomization.QUOTE_TONE_POLITE || rawTone == AppCustomization.QUOTE_TONE_ROAST) AppCustomization.QUOTE_TONE_FRIENDLY else rawTone
            else -> rawTone
        }
        val basePool = when (tone) {
            AppCustomization.QUOTE_TONE_GURU -> guruHeroMottos[slot] ?: defaultHeroMottos
            AppCustomization.QUOTE_TONE_PROFESSIONAL -> professionalHeroMottos[slot] ?: defaultHeroMottos
            AppCustomization.QUOTE_TONE_POLITE -> politeHeroMottos[slot] ?: defaultHeroMottos
            AppCustomization.QUOTE_TONE_FRIENDLY -> friendlyHeroMottos[slot] ?: defaultHeroMottos
            AppCustomization.QUOTE_TONE_PERSONAL -> personalHeroMottos[slot] ?: defaultHeroMottos
            AppCustomization.QUOTE_TONE_ROAST -> roastHeroMottos[slot] ?: defaultHeroMottos
            else -> heroMottos[slot] ?: defaultHeroMottos
        }
        val extraMottos = contextualHeroMottos(tone, slot, schedule)
        val pool = (extraMottos + basePool).distinct().ifEmpty { basePool }
        val idx = abs(dateKey.hashCode() + slot.ordinal * 7) % pool.size
        val fallback = if (tone == AppCustomization.QUOTE_TONE_GURU) "Seeker" else "Champion"
        return personalize(pool[idx], schedule, fallback).take(72)
    }

    private fun buildScheduleBadge(
        slot: ScheduleSlot,
        context: QuoteScreenContext,
        hourOfDay: Int,
        minuteOfDay: Int,
        schedule: UserScheduleContext,
        inQuietHours: Boolean = schedule.isInQuietHours(hourOfDay)
    ): String {
        val totalMinutes = hourOfDay.coerceIn(0, 23) * 60 + minuteOfDay.coerceIn(0, 59)
        return when {
            schedule.trainedToday && (context == QuoteScreenContext.TRAIN || context == QuoteScreenContext.WELLNESS || slot == ScheduleSlot.WIND_DOWN) -> {
                "RECOVERY · ${slot.label.uppercase(Locale.US)}"
            }
            context == QuoteScreenContext.FUEL && schedule.foodRemindersEnabled &&
                abs(totalMinutes - schedule.foodReminderHour * 60) <= 60 -> {
                "MEAL CHECK · ${formatShortHour(schedule.foodReminderHour, 0, schedule.use24HourClock)}"
            }
            context == QuoteScreenContext.STEPS && schedule.stepAlertsEnabled &&
                abs(totalMinutes - schedule.stepReminderHour * 60) <= 60 -> {
                "WALK WINDOW · ${formatShortHour(schedule.stepReminderHour, 0, schedule.use24HourClock)}"
            }
            schedule.activeStreakDays >= 3 && (context == QuoteScreenContext.HOME || context == QuoteScreenContext.CHARYA) -> {
                val quietSuffix = if (inQuietHours) " · QUIET" else ""
                "${schedule.activeStreakDays}D STREAK$quietSuffix"
            }
            inQuietHours && slot != ScheduleSlot.LATE_NIGHT && slot != ScheduleSlot.WIND_DOWN -> {
                "QUIET · ${slot.label.uppercase(Locale.US)}"
            }
            slot == ScheduleSlot.WIND_DOWN -> {
                val endMin = schedule.bedtimeMinutes?.takeIf { it in (20 * 60)..(23 * 60 + 59) }
                    ?: (schedule.activeEndHour * 60)
                "WIND-DOWN · ${formatShortHour(endMin / 60, endMin % 60, schedule.use24HourClock)}"
            }
            slot == ScheduleSlot.MORNING && schedule.wakeTimeMinutes != null -> {
                val w = schedule.wakeTimeMinutes
                "MORNING · UP ${formatShortHour(w / 60, w % 60, schedule.use24HourClock)}"
            }
            else -> slot.label.uppercase(Locale.US)
        }
    }

    private fun formatShortHour(hour24: Int, minute: Int, use24Hour: Boolean): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", h, m)
        } else {
            val amPm = if (h < 12) "AM" else "PM"
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            if (m == 0) "$h12 $amPm" else String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
        }
    }

    private val defaultHeroMottos = listOf(
        "Small wins today, smug smile tomorrow.",
        "Steady rhythm beats chaotic sprints."
    )

    private val heroMottos: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Up before the alarm crowd — impressive.",
            "Quiet house, warm drink, head start."
        ),
        ScheduleSlot.MORNING to listOf(
            "Step one: water. Step two: look awake.",
            "Fresh day, clean slate, decent odds."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Peak focus hours — ride the wave.",
            "Still morning, still plenty of momentum."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Halfway check-in: eat something real.",
            "Midday recharge beats afternoon yawns."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Posture check — un-shrimp your shoulders.",
            "Smooth cruise through the afternoon stretch."
        ),
        ScheduleSlot.EVENING to listOf(
            "Golden hour to wrap up the day strong.",
            "Evening rhythm — finish what feels good."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Slowing the gears for a good night's sleep.",
            "Day's almost wrapped — nice work today."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Your pillow misses you — just saying.",
            "Tomorrow's energy starts whenever you sleep."
        )
    )

    private fun poolFor(context: QuoteScreenContext, slot: ScheduleSlot): List<String> {
        return when (context) {
            QuoteScreenContext.HOME -> homeQuotes[slot]
            QuoteScreenContext.TRAIN -> trainQuotes[slot]
            QuoteScreenContext.FUEL -> fuelQuotes[slot]
            QuoteScreenContext.CHARYA -> charyaQuotes[slot]
            QuoteScreenContext.WELLNESS -> wellnessQuotes[slot]
            QuoteScreenContext.STEPS -> stepsQuotes[slot]
            QuoteScreenContext.GROW -> growQuotes[slot]
            QuoteScreenContext.PROFILE -> profileQuotes[slot]
        } ?: homeQuotes[slot] ?: listOf("One calm step at a time works surprisingly well.")
    }

    private val homeQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Up before the birds and the notifications. Quiet flex.",
            "Early riser energy — even the sun is still stretching.",
            "Bonus hours unlocked before the group chats wake up."
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning rule: drink water before deciding how you feel about today.",
            "Fresh morning, full battery (hopefully). Let's keep it simple.",
            "Coffee helps, sunlight helps, ticking one tiny thing off helps most."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning sweet spot — brain's warmed up, lunch isn't distracting yet.",
            "Good time to knock out the one task you've been politely avoiding.",
            "Your 11 AM self is usually the most reliable coworker you have."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday pause: real lunch > three tabs of stress and a biscuit.",
            "Halfway through the day — stretch your neck and grab some water.",
            "Checking in at noon already puts you ahead of most Tuesdays."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon slump is calling. Feel free to send it to voicemail.",
            "3 PM reminder: unclench your jaw and sit up a tiny bit straighter.",
            "A five-minute walk right now works better than a fourth cup of tea."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening check-in: nice moment to wrap up loose ends and breathe.",
            "Workday's fading out — time for movement, dinner, or both.",
            "Even a small evening win makes the whole day feel tidy."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Wind-down hour: lower the brightness, raise the peace.",
            "Future-you tomorrow morning is quietly rooting for an early night.",
            "Today did enough. Wrap up the checklist and coast into rest."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Still awake? Your pillow has been filing a gentle missing-person note.",
            "Late-night scrolling rarely has a plot twist. Sleep usually wins.",
            "Night owl shift — wrap up soon so tomorrow feels effortless."
        )
    )

    private val trainQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Dawn session: your muscles are confused, but they'll thank you by noon.",
            "Training before sunrise means nobody steals your favorite rack.",
            "Warm up gently — your joints just woke up five minutes ago too."
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning workout: get the hard part done before emails multiply.",
            "Gravity is already clocked in. Might as well say hello.",
            "A clean warm-up turns 'too early' into 'actually glad I came.'"
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning lift — peak alertness, zero rush-hour crowd.",
            "Clean reps, steady breathing, no heroics required.",
            "Good form looks cooler than dramatic grunting anyway."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Lunchtime movement: better than staring at a loading bar.",
            "Short midday session? Still counts 100% in the logbook.",
            "Move a little now, feel way sharper at 3 PM."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon training: the polite way to shake off desk posture.",
            "Your body's actually warmed up by now — nice time to lift.",
            "One focused session beats an hour of overthinking the split."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening workout: great place to leave today's meetings behind.",
            "Showing up after a full day deserves quiet bonus points.",
            "Smooth tempo, solid sets, then straight to a well-earned dinner."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Late evening stretch or light mobility? Your back approves.",
            "If you already trained today, relax — recovery is part of the plan.",
            "Keep late sessions breezy so sleep still arrives on schedule."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Midnight PR attempts are bold, though sleep builds more muscle.",
            "Rest day starts now — tomorrow's weights aren't going anywhere.",
            "Muscles grow while you snooze. Easiest set of the day."
        )
    )

    private val fuelQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Early fuel: a glass of water first, breakfast whenever you're ready.",
            "Sunrise kitchen vibes — simple protein starts the day smoothly.",
            "Hydration before caffeine is the calmest power move."
        ),
        ScheduleSlot.MORNING to listOf(
            "Breakfast check: protein first, questionable snacks negotiable later.",
            "Iced coffee is a mood, not quite a full breakfast.",
            "A decent morning meal stops 11 AM snack diplomacy."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Pre-lunch tummy rumble? Fruit or nuts hold the fort nicely.",
            "Hydration check — sometimes 'hungry' is just thirsty in disguise.",
            "Planning lunch early saves the classic 'open fridge, stare, close fridge.'"
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Lunch o'clock — your brain runs noticeably better on actual food.",
            "Balanced plate now = way fewer yawns at 3:30 PM.",
            "Quick log, honest portion, zero food guilt."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon snack hour: protein and crunch beat sugar rollercoasters.",
            "Tea time is sacred. Pairing it with something nourishing is smart.",
            "Top up your water bottle before the afternoon evaporates."
        ),
        ScheduleSlot.EVENING to listOf(
            "Dinner window — bonus points if at least one thing on the plate is green.",
            "Refuel well after the day; your recovery runs on tonight's plate.",
            "Good dinner, simple tracking, calm evening."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Kitchen's gently closing soon — herbal tea or water wraps it up nicely.",
            "If you hit close to your macros today, that's a solid win.",
            "Light evening digestion makes morning wake-ups much kinder."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Late-night fridge visits are mostly just sightseeing.",
            "Grab a sip of water first — midnight snacks are sneaky negotiators.",
            "Kitchen is on standby till morning. Rest up!"
        )
    )

    private val charyaQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Knocking out a habit at dawn feels suspiciously like having life figured out.",
            "Tiny morning routines quietly run the whole day.",
            "One calm checkbox before breakfast sets a lovely tone."
        ),
        ScheduleSlot.MORNING to listOf(
            "Small habits early in the day are the easiest wins to collect.",
            "Don't need perfection — just one honest tick at a time.",
            "Morning momentum is contagious. Start with the smallest habit."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning check: even one checked circle keeps the streak smiling.",
            "Habits work best when they feel boringly doable.",
            "Steady rhythm beats dramatic Monday resolutions."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Halfway through the day — plenty of runway left for your habits.",
            "Quick noon check-in: what's one two-minute habit you can clear now?",
            "Progress doesn't need fanfare; a quiet tap counts."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon reset: finish one tiny habit to wake up your focus.",
            "Streaks love ordinary, unglamorous consistency.",
            "Doing 70% today beats waiting for a mythical 100% day."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening wrap-up: one quick checkbox now saves a 'maybe tomorrow' later.",
            "Tidy up today's habits while the evening is still young.",
            "Your streak appreciates you showing up even on busy days."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Wind-down habits are the friendliest way to close the day.",
            "Check off what you did, leave the rest kindly for tomorrow.",
            "A peaceful night routine is a habit too."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Best habit left tonight? Closing the screen and getting some sleep.",
            "Whatever got done today counts. Fresh board at sunrise.",
            "Streaks survive better when you're actually rested."
        )
    )

    private val wellnessQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Quiet dawn check-in: deep breath in, shoulders down.",
            "Hydrating early is basically sending your body a thank-you note.",
            "Gentle start — no rush to sprint before sunrise."
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning vitals check: drink a glass of water and blink at some daylight.",
            "How's the battery after sleep? Honest logs make smarter days.",
            "Unclench your shoulders — they don't need to be earrings."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Hydration nudge: your water bottle is waiting patiently nearby.",
            "Two slow breaths between tasks reset more than you'd think.",
            "Steady pace keeps afternoon energy from falling off a cliff."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday recovery tip: look away from screens for 20 seconds.",
            "Refill your water glass — your afternoon headache will cancel itself.",
            "A short midday breather counts as maintenance, not laziness."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "3 PM check: water, posture, and one deep exhale.",
            "Feeling foggy? Usually it's hydration, movement, or fresh air.",
            "Small pauses now keep evening energy surprisingly steady."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening shift: let the day's stress clock out too.",
            "Top off your hydration early enough so midnight trips stay minimal.",
            "Gentle stretch + slow breathing = instant nervous-system exhale."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Dim the lights, park the to-do list, let recovery take over.",
            "Sleep is still the most underrated performance upgrade around.",
            "Your watch (and your morning mood) will love an on-time bedtime."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Recovery alert: sleep beats one more episode nine times out of ten.",
            "Tomorrow's readiness score is currently negotiating with your bedtime.",
            "Deep breath, phone down — good night's sleep ahead."
        )
    )

    private val stepsQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Dawn walk: cool air, empty sidewalks, peaceful step count.",
            "Early steps hit different when the streets are still quiet."
        ),
        ScheduleSlot.MORNING to listOf(
            "A 10-minute morning walk wakes up your legs better than alarm snoozes.",
            "Pace around while taking a call — sneaky free steps."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Quick lap around the room counts. Your pedometer isn't snobby.",
            "Short stretch walk between tasks keeps the step curve smiling."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Post-lunch 10-minute stroll is basically a cheat code for digestion.",
            "Take the scenic route to lunch — easy steps in the bank."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon walk: cures mild boredom and desk stiffness in one go.",
            "Step away from the chair for five minutes — your knees will applaud."
        ),
        ScheduleSlot.EVENING to listOf(
            "Golden hour walk — nature's polite way of saying 'close the laptop.'",
            "An evening stroll fixes about 60% of minor annoyances."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Easy post-dinner stroll is a calm way to top off today's target.",
            "Whatever steps you logged today, every walk still counted."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Pacing the hallway at midnight for 200 steps? Respectable, yet please sleep.",
            "Rest those feet — fresh step counter waiting in the morning."
        )
    )

    private val growQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Ten quiet dawn minutes of reading beats an hour of noisy multitasking.",
            "Fresh brain at sunrise absorbs new ideas like a sponge."
        ),
        ScheduleSlot.MORNING to listOf(
            "One page or one small lesson this morning keeps curiosity alive.",
            "Learning a tiny bit daily adds up quietly while nobody's looking."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Sharpest focus window of the day — lovely time to nudge a goal forward.",
            "Small progress bar bump > waiting for a 'free weekend.'"
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Lunchtime read or quick notes review — snack for the brain too.",
            "Five minutes of practice beats zero minutes of planning to practice."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Curious break: swap five minutes of scrolling for five minutes of skill.",
            "Even +5% on a goal today keeps momentum warm."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening reflection: what's one cool thing you learned or tried today?",
            "Unwinding with a book or skill feels way better than doomscrolling."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "A couple calm pages before bed — cozy and productive.",
            "Let today's lessons settle; sleep actually cements memory."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "2 AM Wikipedia rabbit holes technically count as learning, though sleep wins.",
            "Bookmark the thought for tomorrow's fresher brain."
        )
    )

    private val profileQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Checking your profile before sunrise? Organized behavior right there.",
            "Early start looks good on your stats."
        ),
        ScheduleSlot.MORNING to listOf(
            "Fresh morning check-in — consistency looks surprisingly good on you.",
            "Ready for a solid, reasonably calm day."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Admiring your setup mid-morning? Completely normal, mildly satisfying.",
            "Clean stats, steady rhythm — carry on."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday dashboard peek: still on track, still human.",
            "Everything's neatly where you left it."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon check-in: tweaking settings totally counts as productivity (mostly).",
            "Keeping your routine tailored to your actual day."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening stats glance — quietly building a pretty solid streak.",
            "Nice day's work. Your future self sends regards."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Wrapping up the day with tidy stats — very satisfying.",
            "Dark mode on, shoulders relaxed, good night ahead."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Late-night profile visit — don't worry, your progress stays saved while you sleep.",
            "All set here. Go grab some well-earned rest."
        )
    )

    private fun personaPoolFor(
        tone: String,
        level: String,
        context: QuoteScreenContext,
        slot: ScheduleSlot
    ): List<String> = when (tone) {
        AppCustomization.QUOTE_TONE_GURU -> guruPoolFor(slot, level)
        AppCustomization.QUOTE_TONE_PROFESSIONAL -> professionalPoolFor(slot, level)
        AppCustomization.QUOTE_TONE_POLITE -> politePoolFor(slot, level)
        AppCustomization.QUOTE_TONE_FRIENDLY -> friendlyPoolFor(slot, level)
        AppCustomization.QUOTE_TONE_PERSONAL -> personalPoolFor(slot, level)
        AppCustomization.QUOTE_TONE_ROAST -> roastPoolFor(slot, level)
        else -> when (level) {
            AppCustomization.HUMOR_LEVEL_ADVANCED -> advancedWittyQuotes[slot] ?: poolFor(context, slot)
            else -> poolFor(context, slot)
        }
    }

    private fun guruPoolFor(slot: ScheduleSlot, level: String): List<String> = when (level) {
        AppCustomization.HUMOR_LEVEL_BASIC -> guruBasicQuotes[slot] ?: guruBalancedQuotes[slot]!!
        AppCustomization.HUMOR_LEVEL_ADVANCED -> guruOrdersQuotes[slot] ?: guruBalancedQuotes[slot]!!
        else -> guruBalancedQuotes[slot]!!
    }

    private fun professionalPoolFor(slot: ScheduleSlot, level: String): List<String> = when (level) {
        AppCustomization.HUMOR_LEVEL_BASIC -> professionalBasicQuotes[slot]!!
        AppCustomization.HUMOR_LEVEL_ADVANCED -> professionalAdvancedQuotes[slot]!!
        else -> professionalBalancedQuotes[slot]!!
    }

    private fun politePoolFor(slot: ScheduleSlot, level: String): List<String> = when (level) {
        AppCustomization.HUMOR_LEVEL_BASIC -> politeBasicQuotes[slot]!!
        AppCustomization.HUMOR_LEVEL_ADVANCED -> politeAdvancedQuotes[slot]!!
        else -> politeBalancedQuotes[slot]!!
    }

    private fun friendlyPoolFor(slot: ScheduleSlot, level: String): List<String> = when (level) {
        AppCustomization.HUMOR_LEVEL_BASIC -> friendlyBasicQuotes[slot]!!
        AppCustomization.HUMOR_LEVEL_ADVANCED -> friendlyAdvancedQuotes[slot]!!
        else -> friendlyBalancedQuotes[slot]!!
    }

    private fun personalPoolFor(slot: ScheduleSlot, level: String): List<String> = when (level) {
        AppCustomization.HUMOR_LEVEL_BASIC -> personalBasicQuotes[slot]!!
        AppCustomization.HUMOR_LEVEL_ADVANCED -> personalAdvancedQuotes[slot]!!
        else -> personalBalancedQuotes[slot]!!
    }

    private fun roastPoolFor(slot: ScheduleSlot, level: String): List<String> = when (level) {
        AppCustomization.HUMOR_LEVEL_BASIC -> roastBasicQuotes[slot]!!
        AppCustomization.HUMOR_LEVEL_ADVANCED -> roastAdvancedQuotes[slot]!!
        else -> roastBalancedQuotes[slot]!!
    }

    // ─── GURU WISDOM (Basic = Serene Wisdom, Balanced = Counsel, Advanced = Disciplined Orders) ───
    private val guruBasicQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Brahma Muhurta rewards the quiet mind. Breathe deeply before the world wakes.",
            "Still water reflects the dawn clearly; begin your day in calm clarity."
        ),
        ScheduleSlot.MORNING to listOf(
            "One steady step taken at sunrise outweighs ten hurried promises at dusk.",
            "Honor the body with clean water and clear intent this morning."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Where attention rests, energy flows. Protect your finest focus hour.",
            "True mastery is quiet repetition without seeking applause."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Nourish the vessel wisely at noon so the spirit stays steady till evening.",
            "Pause, breathe, and let mindful nourishment restore your center."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "When the sun tilts west, discipline carries what enthusiasm began.",
            "Soften your shoulders, steady your breath, and walk the middle path."
        ),
        ScheduleSlot.EVENING to listOf(
            "Gather the lessons of the day with gratitude rather than haste.",
            "Complete one noble promise before sunset and rest in peace."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Release today's burdens at the threshold of evening; stillness heals.",
            "A peaceful night is the silent foundation of tomorrow's Tapasya."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Silence the mind and welcome sleep; wisdom ripens in deep rest.",
            "The wise know when to strive and when to surrender to night."
        )
    )

    private val guruBalancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Rise with the dawn, {name}. Discipline forged in silence outlasts every storm.",
            "The early hour belongs to those who govern their habits, not their excuses."
        ),
        ScheduleSlot.MORNING to listOf(
            "Set your Sankalpa now: clear breath, clean fuel, and unhurried action.",
            "Do not wait for mood to align; let your morning Charya lead the mind."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Guard this hour like a temple gate — complete your highest craft first.",
            "Focus is a sharpened blade; do not dull it on trivial distractions."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Eat as a steward of strength, not as a hurried passerby.",
            "Half the day is written; command the second half with composed presence."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "When fatigue whispers shortcuts, answer with steady breath and straight spine.",
            "Endurance is built in the quiet afternoon when no one is watching."
        ),
        ScheduleSlot.EVENING to listOf(
            "Close the circle of today's vows before twilight settles.",
            "Move the body, clear the mind, and earn the serenity of dusk."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Lower the lamps and calm the senses; recovery is sacred discipline.",
            "Leave unfinished noise for tomorrow — tonight belongs to restoration."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Step away from the glowing screen, {name}. Guard tomorrow's Prana with sleep.",
            "Even the strongest bow must be unstrung at night to stay true."
        )
    )

    private val guruOrdersQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Order of the Dawn: Drink water, straighten your posture, and begin your Sadhana now.",
            "No hesitation at sunrise, {name}. Command the first hour and the day obeys."
        ),
        ScheduleSlot.MORNING to listOf(
            "Guru's Mandate: Complete your foremost duty before checking idle chatter.",
            "Stand firm in your Charya this morning — consistency is non-negotiable."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Directive: One task, full presence, zero scattered energy until it is finished.",
            "Silence every distraction for the next thirty minutes and deliver clean work."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday Command: Refuel with purpose, hydrate well, and reset your spine.",
            "Do not drift through noon — log your nourishment and prepare the second wave."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Order of Tapasya: Reject the afternoon slump. Breathe deeply and hold the standard.",
            "Move deliberately, {name}. Small compromises now echo tomorrow."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening Decree: Finish your training, complete your steps, and honor your word.",
            "Close today's ledger cleanly before night falls — leave zero loose threads."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Nightfall Order: Put work aside, prepare tomorrow's plan, and enter stillness.",
            "Honor your rest window at {wind}. Discipline includes obeying sleep."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Final Command: Close the app and sleep immediately, {name}. Dawn awaits.",
            "Cease scrolling at once — your strength tomorrow is decided right now."
        )
    )

    // ─── PROFESSIONAL (Polished, Composed, Executive Clarity) ───
    private val professionalBasicQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "An early start gives you a calm margin before the schedule fills.",
            "Quiet morning preparation sets a composed tone for the entire day."
        ),
        ScheduleSlot.MORNING to listOf(
            "Good morning. Clarify your top three priorities and execute cleanly.",
            "A structured morning routine protects your focus all day."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Prime deep-work window — ideal time for your highest-leverage task.",
            "Steady momentum beats rushed sprints. Keep your cadence deliberate."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday checkpoint: refuel well so afternoon clarity stays sharp.",
            "A balanced lunch and brief reset pay dividends all afternoon."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Maintain posture, hydrate, and close out one key deliverable next.",
            "Consistent afternoon pacing keeps your evening free and uncluttered."
        ),
        ScheduleSlot.EVENING to listOf(
            "Strong opportunity to complete your movement goal and transition cleanly.",
            "Wrap today's commitments neatly so tomorrow begins without friction."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Begin winding down on schedule to protect tomorrow's cognitive edge.",
            "Solid execution today. Shift into recovery mode with zero guilt."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "High performance depends on quality sleep. Time to log off for tonight.",
            "Your records are saved. Rest well for a sharp start tomorrow."
        )
    )

    private val professionalBalancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "First-mover advantage at dawn: clear head, zero inbox noise, clean execution.",
            "Early discipline compounds quietly into unmistakable results."
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning brief: hydrate, align your Charya, and lock in your anchor habit.",
            "Lead the morning proactively before reactive demands take over."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Peak executive bandwidth right now — protect it for meaningful progress.",
            "Quality output comes from single-threaded focus, not frantic multitasking."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Halftime audit: nourish properly, stretch for two minutes, recalibrate.",
            "Smart fueling at midday keeps decision quality high through 5 PM."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon cadence: finish what moves the needle and defer the noise.",
            "Small, disciplined checkpoints keep the afternoon sharp and composed."
        ),
        ScheduleSlot.EVENING to listOf(
            "Transition from desk to movement — close your daily physical targets cleanly.",
            "Review today's wins and set one clear cue for tomorrow morning."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Recovery is part of the performance system. Dim screens and decompress.",
            "Well-paced day. Protect your {wind} wind-down window like a key meeting."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Diminishing returns after midnight — prioritize deep sleep for tomorrow's edge.",
            "Close the loop and recharge; tomorrow's focus starts tonight."
        )
    )

    private val professionalAdvancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Elite rhythm begins before {wake}: calm preparation, decisive first action.",
            "Quiet hours are high-leverage hours. Invest these minutes intentionally."
        ),
        ScheduleSlot.MORNING to listOf(
            "Standard set for today: measurable output, clean nutrition, zero drift.",
            "Win the opening block and the rest of the schedule aligns automatically."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Peak cognitive window active — execute your hardest priority with precision.",
            "Treat attention as your scarcest asset for the next ninety minutes."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday telemetry check: protein on pace, hydration steady, focus intact.",
            "Strategic recovery at noon prevents costly afternoon fatigue."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Precision over hurry: close open loops and preserve evening bandwidth.",
            "Hold your afternoon baseline — consistency separates pros from intentions."
        ),
        ScheduleSlot.EVENING to listOf(
            "Execute your evening training or walk with full focus, then sign off cleanly.",
            "Daily audit: log your metrics, lock the streak, and reset for tomorrow."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Shift intentionally into parasympathetic recovery ahead of {wind}.",
            "Top performers guard sleep with the same rigor as training."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Late-hour alert: stop optimizing tonight and bank full restorative sleep.",
            "System shutdown recommended — tomorrow's clarity depends on tonight's rest."
        )
    )

    // ─── POLITE (Warm, Respectful, Gentle Encouragement) ───
    private val politeBasicQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Good early morning — wishing you a peaceful, gentle start to your day.",
            "How lovely to be up with the quiet dawn. Take a calm sip of water."
        ),
        ScheduleSlot.MORNING to listOf(
            "Good morning! May today unfold smoothly and kindly for you.",
            "Please take a mindful breath and enjoy a steady start this morning."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Hope your morning is flowing nicely — a quick stretch feels wonderful right now.",
            "You're doing very well so far today. Keep going at your comfortable pace."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Warm midday reminder to pause kindly and enjoy a nourishing meal.",
            "Please don't skip lunch today — your energy deserves thoughtful care."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "A gentle afternoon check-in: relax your shoulders and sip some water.",
            "Wishing you a calm, steady afternoon with plenty of breathing room."
        ),
        ScheduleSlot.EVENING to listOf(
            "Good evening! Thank you for showing up for yourself today.",
            "Even a short evening walk or check-in is a wonderful way to close the day."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "You've done plenty today — please allow yourself a peaceful wind-down.",
            "Warm evening wishes as you settle in for a restful night."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "It's getting quite late — please treat yourself to cozy, restorative sleep.",
            "Wishing you a deeply restful night and a bright morning ahead."
        )
    )

    private val politeBalancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "A very good early morning to you — what a graceful head start.",
            "The quiet dawn suits you nicely. Take your time easing into the day."
        ),
        ScheduleSlot.MORNING to listOf(
            "Good morning! Whenever you're ready, one small habit sets a lovely rhythm.",
            "Here's to a courteous, unhurried morning filled with quiet progress."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Kindly checking in mid-morning — you're building admirable consistency.",
            "A thoughtful pause for water and posture goes a surprisingly long way."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday check-in: may your lunch be both delicious and genuinely energizing.",
            "You've earned a proper midday pause — savor a balanced meal."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Gentle nudge for the afternoon: steady kindness to yourself beats rushing.",
            "If the afternoon feels busy, one calm step at a time is more than enough."
        ),
        ScheduleSlot.EVENING to listOf(
            "Good evening — lovely work keeping your routine alive today.",
            "Take pride in every small box you've ticked so far this evening."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Thank you for taking good care of your goals today. Enjoy a serene evening.",
            "May your wind-down hour be soft, unhurried, and genuinely restorative."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Kindly reminding you that tomorrow can wait — please rest peacefully now.",
            "Everything here is safely kept for morning. Good night and sleep well."
        )
    )

    private val politeAdvancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "My compliments on rising so gracefully before the day begins, {name}.",
            "May this tranquil dawn bless your morning with poise and clarity."
        ),
        ScheduleSlot.MORNING to listOf(
            "Wishing you a truly splendid morning — may every small effort feel rewarding.",
            "With respect for your goals today: start gently, move steadily, shine quietly."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "A gracious mid-morning reminder: your quiet consistency is deeply impressive.",
            "Please honor your focus this hour — you're crafting a wonderful day."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Do grant yourself a proper, unhurried lunch — your body will thank you warmly.",
            "Halfway through the day with remarkable grace; refuel kindly and carry on."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Allow yourself a breath of calm this afternoon — poise always outperforms panic.",
            "You are handling today with admirable steadiness. A glass of water would be lovely."
        ),
        ScheduleSlot.EVENING to listOf(
            "What a thoughtful day of effort — enjoy a refreshing evening wrap-up.",
            "Please take a moment this evening to appreciate how far your habits have come."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "You have honored today's commitments wonderfully — step gently into rest.",
            "May the quiet of evening wrap around you as you prepare for deep sleep."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "If I may gently suggest, {name}: your pillow deserves your company now.",
            "Wishing you the kindest, deepest sleep — tomorrow awaits your refreshed spirit."
        )
    )

    // ─── FRIENDLY (Upbeat Everyday Companion) ───
    private val friendlyBasicQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Hey early bird! Quiet mornings are honestly the best vibe.",
            "Up with the sunrise — grab a warm mug and ease right in!"
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning! Ready to knock out a few easy wins together today?",
            "Fresh day, fresh energy — let's make it a really good one."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning high-five! Hope your day is off to a smooth start.",
            "Quick water break check-in — your future self is cheering for you!"
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Lunchtime! Go grab something tasty that actually fuels you.",
            "Halfway through the day already — nice job keeping the vibe steady."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon check-in: quick stretch, deep breath, you've totally got this.",
            "Cruising through the afternoon — one small step counts just as much!"
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening already! Great window for a feel-good workout or breezy walk.",
            "Awesome job getting through today — let's wrap up strong!"
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Cozy wind-down time! Kick back and enjoy a well-earned chill evening.",
            "Nice work today, friend — time to switch into full relax mode."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Night owl check-in! Wrap up soon and snag some awesome sleep.",
            "Catch you tomorrow morning — rest up and recharge!"
        )
    )

    private val friendlyBalancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Look at you beating the sunrise! Today's already looking bright.",
            "Early start energy hits different — water first, then smooth sailing."
        ),
        ScheduleSlot.MORNING to listOf(
            "Good morning! One ticked habit early and the whole day feels lighter.",
            "Let's roll! No perfection needed today — just good, honest momentum."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning vibe check: hydrated, moving, and crushing the little things.",
            "You're right in the groove — ride that focus wave while it's rolling!"
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday fuel stop! Feed the engine well so the afternoon stays fun.",
            "Halfway cheerleader check-in: you're doing way better than you think."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon pep talk: shake out the shoulders and grab a cool glass of water.",
            "Home stretch of the workday — finish one solid thing and feel great."
        ),
        ScheduleSlot.EVENING to listOf(
            "Golden hour! Perfect excuse to move your body and clear your head.",
            "Look at that daily progress stacking up — high five!"
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Dim the lights, put the feet up — you earned a cozy wind-down tonight.",
            "Solid day in the books! Let your brain coast into chill mode."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Friendly bedtime nudge: your sleep score is waving at you from the pillow.",
            "Put the phone down soon, pal — tomorrow's gonna be a fun one!"
        )
    )

    private val friendlyAdvancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Dawn patrol squad! Seriously awesome seeing you up and shining early.",
            "Sunrise club member right here — let's turn this calm morning into magic!"
        ),
        ScheduleSlot.MORNING to listOf(
            "Rise and shine, {name}! Today has main-character energy written all over it.",
            "Coffee or chai in hand, goals on deck — let's make today genuinely fun!"
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning check-in: you're in flow state territory — keep that spark rolling!",
            "Look at that consistency! Every small check-in is a quiet celebration."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Lunch o'clock! Treat yourself to real food and a proper five-minute breather.",
            "Midday high-five! Recharge the battery now so evening-you still has juice."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon boost incoming: posture up, sip water, and cruise past the 3 PM dip!",
            "You've already conquered half the day — let's finish the rest with a grin."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening victory lap time! A quick session or walk will feel ridiculously good.",
            "Wrapping up the day like a pro — seriously proud of this rhythm!"
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Cozy vibes only from here on out — you crushed your schedule today!",
            "Time to trade hustle for comfort — enjoy every minute of tonight's wind-down."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Alright superstar, tuck the phone in and claim those sweet recovery Zzzs!",
            "Tomorrow's energy bar refills the second your head hits the pillow — night!"
        )
    )

    // ─── PERSONAL (Addresses User by Name + Routine Anchors) ───
    private val personalBasicQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Early rise today, {name} — ahead of your {wake} anchor and already calm.",
            "Quiet dawn for you, {name}. Start with a glass of water and breathe easy."
        ),
        ScheduleSlot.MORNING to listOf(
            "Good morning, {name} — your {wake} window is open for a clean start.",
            "Morning, {name}. One small checked habit sets your whole day in motion."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning check-in, {name} — right in your sharpest focus pocket.",
            "Steady pace, {name}. Protect this hour for what matters most to you."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday fuel check, {name} — give yourself a real lunch and a breather.",
            "Halfway through the day, {name}. Refuel well for a smooth afternoon."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon nudge, {name}: un-hunch the shoulders and take a quick water sip.",
            "Keep your rhythm light and steady this afternoon, {name}."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening check-in, {name} — great time to wrap your movement and habits.",
            "Strong day taking shape, {name}. Close out one more win before dusk."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Wind-down time, {name} — right on cue for your {wind} rest target.",
            "Nice work today, {name}. Slow the pace and enjoy your evening."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Late check-in, {name} — your progress is saved; go grab some deep rest.",
            "Past your {wind} window, {name}. Tomorrow will feel much brighter after sleep."
        )
    )

    private val personalBalancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "{name}, beating your {wake} start time? Quietly elite move right there.",
            "Just you and the quiet sunrise, {name} — easiest head start of the week."
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning, {name}! Step one: water. Step two: run your day before it runs you.",
            "Your {wake} rhythm is live, {name} — let's stack an easy morning win."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Looking sharp mid-morning, {name} — prime window to knock out the big stuff.",
            "Quick tap on the shoulder, {name}: hydrate now so 3 PM stays smooth."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Halftime report, {name}: real protein now beats mystery snacks at 4 PM.",
            "Midday checkpoint, {name} — step away for a minute and eat something solid."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "{name}, posture check! Drop the shoulders, sip water, cruise through the stretch.",
            "Afternoon rhythm check, {name} — steady beats hurried every single day."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening golden hour, {name} — lock in your workout or walk before {wind}.",
            "Look at that streak holding steady, {name}. Clean finish ahead!"
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Approaching {wind}, {name} — time to shift from doing mode to recovery mode.",
            "Good shift today, {name}. Dim the lights and let tomorrow handle itself."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "{name}, it's past {wind} — your pillow has been politely waiting for you.",
            "Clocking out time, {name}. Sleep is literally your easiest performance upgrade."
        )
    )

    private val personalAdvancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "{name} up before {wake}? Someone is quietly rewriting their whole standard.",
            "Dawn mode unlocked, {name} — enjoy the peaceful monopoly on the morning."
        ),
        ScheduleSlot.MORNING to listOf(
            "Alright {name}, {wake} window is active — let's turn good intentions into checkmarks.",
            "Morning, {name}. The coffee helps, sure, but that routine of yours does the heavy lifting."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "{name}, this mid-morning focus pocket is pure gold — guard it ruthlessly.",
            "Checking in on your prime hours, {name}: one clean sprint now frees up your evening."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday memo for {name}: coffee is a beverage, not a lunch. Feed the machine!",
            "{name}, halfway mark! Nail lunch and water right now and the afternoon is yours."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Hey {name}, quick spine check — evolve back out of laptop-shrimp mode.",
            "{name}, the 3 PM slump called; tell it you're hydrated and unavailable."
        ),
        ScheduleSlot.EVENING to listOf(
            "{name}, pre-{wind} power hour! Finish your Train or Charya win and coast home.",
            "Look at {name} actually sticking to the evening plan — future-you approves."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "{name}, {wind} is right around the corner — trade blue light for calm recovery.",
            "Wrap it up cleanly, {name}. Tomorrow's PR starts with tonight's sleep."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "{name}, scrolling past {wind} won't add bonus XP — sleep actually will.",
            "Gentle curfew alert for {name}: close the screen and let recovery do its magic."
        )
    )

    // ─── ADVANCED WITTY (Sharper, Clever Everyday Humor) ───
    private val advancedWittyQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Awake before the birds finished stretching — suspiciously functional behavior.",
            "Dawn check-in: either you're ultra-disciplined or your alarm won the argument."
        ),
        ScheduleSlot.MORNING to listOf(
            "Hydration first, caffeine second, pretending to be a morning person third.",
            "Morning schedule loaded. No heroic montages needed — just press start."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning plot twist: doing the hard task first actually works every time.",
            "Focus window active — resist the urge to reorganize three drawers instead."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Midday nutrition reminder: iced coffee is still not a complete food group.",
            "Lunch check-in: feed yourself like someone whose afternoon energy you care about."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon posture audit: your neck was not designed to imitate a question mark.",
            "3 PM negotiation: one glass of water and a 2-minute stretch beats a third espresso."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening workout math: 100% of sessions you almost skipped end up feeling awesome.",
            "Golden hour check-in — wrap up today's checklist before the couch wins custody."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Wind-down mode: the dignified transition from productivity to horizontal excellence.",
            "Evening debrief: you survived the calendar and kept the streak breathing."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Late-night scroll audit: nothing in that feed is better than waking up rested.",
            "Plot twist: going to bed now is the single coolest flex available tonight."
        )
    )

    // ─── ROAST MODE (Playful, Lighthearted Accountability — Strictly Clean & Kind) ───
    private val roastBasicQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Up before {wake}? Careful, {name}, we might have to start taking you seriously.",
            "Early bird sighting! Don't ruin the flex by immediately crawling back under the blanket."
        ),
        ScheduleSlot.MORNING to listOf(
            "Snooze button took a small beating today, huh? Drink water and call it a comeback.",
            "Good morning! Staring at your checklist doesn't technically count as checking it off."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning check-in: still planning the morning, or are we actually starting?",
            "Hydration check — your water bottle has been sitting there looking lonely."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Lunch reminder: running on vibes and caffeine has a strict expiration time around 2 PM.",
            "Midday check-in! Real protein beats pretending two biscuits were a balanced meal."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Posture check, {name} — you're folded like a lawn chair right now. Sit up!",
            "Afternoon check: opening the app counts for style points, now log one actual win."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening alert: the couch is calling, and it definitely doesn't care about your step goal.",
            "Thinking about skipping today's session? Your future self is already raising an eyebrow."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "Wind-down hour! Time to stop negotiating with your bedtime like it's optional.",
            "Solid day overall — now please don't sabotage it with a two-hour bedtime scroll."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Still awake past {wind}? Tomorrow-you is going to have several polite questions.",
            "Bold strategy trading sleep for screen time — let's see how the morning alarm votes."
        )
    )

    private val roastBalancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "Whoa, {name} beat the sunrise! Quick, log a habit before the motivation evaporates.",
            "Up this early? Either peak discipline kicked in or you forgot to turn off an old alarm."
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning, {name}! Step one is water — not scrolling for forty minutes horizontally.",
            "Your workout shoes are watching from the corner wondering if today's finally the day."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning audit: how many tabs are open versus how many tasks are actually done?",
            "Friendly roast: refreshing your stats won't add steps — walking to the kitchen might."
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Half the day is gone, {name}. Did you eat actual food or just inhale coffee fumes?",
            "Macro check: 'eyeballing it' is a fun hobby until protein is somehow at 12 grams."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "3 PM check-in: un-shrimp your spine before your chiropractor sends a thank-you card.",
            "Afternoon reality check — 'I'll do it in ten minutes' is currently on its fourth rerun."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening check: your dumbbells miss you, {name}. Go introduce yourself for twenty minutes.",
            "Step counter is squinting at you right now — a quick ten-minute walk saves the streak!"
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "It's wind-down time! Put the work away — you're not solving world peace at 10 PM.",
            "Your bedtime at {wind} is a schedule, not a loose rumor. Start powering down!"
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Still up, {name}? Even your phone battery wants to go to bed more than you do.",
            "Midnight scroll detected: your sleep score just sighed audibly. Go get some rest!"
        )
    )

    private val roastAdvancedQuotes: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf(
            "{name} awake before {wake}? Frame this screenshot — history is being made today.",
            "Dawn patrol activated! Don't celebrate with a two-hour 'quick rest' on the sofa."
        ),
        ScheduleSlot.MORNING to listOf(
            "Morning, {name}! Your alarm worked overtime for this moment — at least drink some water.",
            "Bold move planning a legendary day while still negotiating with the blanket."
        ),
        ScheduleSlot.LATE_MORNING to listOf(
            "Mid-morning roast: 'researching the optimal routine' is still procrastination in a blazer.",
            "You've checked the app twice since {wake} — go earn a checkmark so it's worth the trip!"
        ),
        ScheduleSlot.MIDDAY to listOf(
            "Lunch intervention, {name}: three sips of water and pure optimism is not a meal plan.",
            "Midday telemetry says your protein goal is still waiting for an invitation to the party."
        ),
        ScheduleSlot.AFTERNOON to listOf(
            "Afternoon alert: your posture currently looks like a parenthesis. Straighten up, {name}!",
            "Thinking about skipping calves or mobility again? The muscle heatmap sees everything."
        ),
        ScheduleSlot.EVENING to listOf(
            "Evening showdown: couch gravity is strong, {name}, but your streak is watching.",
            "Ten minutes of movement right now beats twenty minutes of explaining why you skipped."
        ),
        ScheduleSlot.WIND_DOWN to listOf(
            "{wind} wind-down check: 'just one more reel' has a 0% undefeated record in human history.",
            "Wrap it up, {name} — no PR was ever built by staring at notifications at 11 PM."
        ),
        ScheduleSlot.LATE_NIGHT to listOf(
            "Late-night cameo, {name}! Tomorrow's alarm is already warming up its loudest ringtone.",
            "Seriously, go sleep — your muscles grow on the pillow, not in the settings menu!",
            "Doom-scrolling at midnight won't add a single kilo to your bench press, {name}. Lights out."
        )
    )

    // ─── PERSONA HERO MOTTOS (Compact <= 72 chars) ───
    private val guruHeroMottos: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf("Dawn stillness sharpens the warrior's mind.", "Rise in silence; command the day."),
        ScheduleSlot.MORNING to listOf("Set your Sankalpa and move with clarity.", "Discipline first; mood follows."),
        ScheduleSlot.LATE_MORNING to listOf("Guard your focus like sacred fire.", "Single-pointed effort conquers all."),
        ScheduleSlot.MIDDAY to listOf("Nourish the vessel with calm intent.", "Steady breath, steady center."),
        ScheduleSlot.AFTERNOON to listOf("Hold the standard when energy dips.", "Tapasya thrives in quiet hours."),
        ScheduleSlot.EVENING to listOf("Complete today's vows before twilight.", "Honor your word before sunset."),
        ScheduleSlot.WIND_DOWN to listOf("Release the day; restoration is sacred.", "Stillness prepares tomorrow's strength."),
        ScheduleSlot.LATE_NIGHT to listOf("Unstring the bow and welcome deep rest.", "Sleep guards tomorrow's Prana.")
    )

    private val professionalHeroMottos: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf("Early margin, clear agenda, calm start.", "Quiet preparation wins the day."),
        ScheduleSlot.MORNING to listOf("Clear priorities, decisive morning execution.", "Lead the schedule proactively."),
        ScheduleSlot.LATE_MORNING to listOf("Prime deep-work window — execute cleanly.", "Focused cadence, measurable progress."),
        ScheduleSlot.MIDDAY to listOf("Midday reset: refuel for afternoon clarity.", "Balanced fuel, sustained output."),
        ScheduleSlot.AFTERNOON to listOf("Steady pacing through the afternoon stretch.", "Close key loops with composure."),
        ScheduleSlot.EVENING to listOf("Finish physical goals and sign off cleanly.", "Strong wrap-up, clear evening."),
        ScheduleSlot.WIND_DOWN to listOf("Shift to recovery for tomorrow's edge.", "Protect your evening wind-down."),
        ScheduleSlot.LATE_NIGHT to listOf("Rest now for peak clarity tomorrow.", "Quality sleep powers performance.")
    )

    private val politeHeroMottos: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf("Wishing you a peaceful, gentle dawn.", "A calm start suits you wonderfully."),
        ScheduleSlot.MORNING to listOf("Good morning — may today unfold kindly.", "One gentle step at a time today."),
        ScheduleSlot.LATE_MORNING to listOf("Hope your morning is flowing smoothly.", "Kindly keeping a lovely rhythm."),
        ScheduleSlot.MIDDAY to listOf("Please pause kindly for a good lunch.", "Wishing you a refreshing midday."),
        ScheduleSlot.AFTERNOON to listOf("A gentle breath for a calm afternoon.", "Steady kindness carries the day."),
        ScheduleSlot.EVENING to listOf("Lovely work showing up for yourself.", "Wishing you a warm, restful evening."),
        ScheduleSlot.WIND_DOWN to listOf("You've done plenty — rest peacefully.", "Soft evening vibes well earned."),
        ScheduleSlot.LATE_NIGHT to listOf("Please enjoy a cozy, restful night.", "Sweet rest awaits — good night.")
    )

    private val friendlyHeroMottos: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf("Hey early bird — awesome head start!", "Sunrise vibes and smooth sailing."),
        ScheduleSlot.MORNING to listOf("Morning! Let's stack some fun wins.", "Fresh day, great energy ahead!"),
        ScheduleSlot.LATE_MORNING to listOf("Mid-morning groove — keep rolling!", "You're crushing the little things."),
        ScheduleSlot.MIDDAY to listOf("Lunchtime! Go fuel up nicely.", "Halfway there and looking solid!"),
        ScheduleSlot.AFTERNOON to listOf("Afternoon high-five — you got this!", "Quick stretch and cruise onward."),
        ScheduleSlot.EVENING to listOf("Golden hour — wrap up feeling great!", "Awesome effort today, friend!"),
        ScheduleSlot.WIND_DOWN to listOf("Cozy wind-down mode officially on.", "Kick back — you earned tonight!"),
        ScheduleSlot.LATE_NIGHT to listOf("Catch some awesome Zzzs tonight!", "Rest up — see you tomorrow!")
    )

    private val personalHeroMottos: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf("Ahead of {wake}, {name} — calm flex.", "Quiet dawn head start, {name}."),
        ScheduleSlot.MORNING to listOf("Good morning, {name} — own the day.", "Fresh slate ready for you, {name}."),
        ScheduleSlot.LATE_MORNING to listOf("Prime focus window, {name} — lock in.", "Steady momentum today, {name}."),
        ScheduleSlot.MIDDAY to listOf("Midday refuel time, {name}.", "Halfway check-in — eat well, {name}."),
        ScheduleSlot.AFTERNOON to listOf("Posture check, {name} — stay sharp.", "Smooth afternoon stretch, {name}."),
        ScheduleSlot.EVENING to listOf("Strong evening finish ahead, {name}.", "Lock in your streak before {wind}."),
        ScheduleSlot.WIND_DOWN to listOf("Wind-down cue at {wind}, {name}.", "Solid day in the books, {name}."),
        ScheduleSlot.LATE_NIGHT to listOf("Past {wind}, {name} — rest up well.", "Sleep tight, {name}; dawn awaits.")
    )

    private val roastHeroMottos: Map<ScheduleSlot, List<String>> = mapOf(
        ScheduleSlot.EARLY_DAWN to listOf("Up before {wake}? Frame this moment.", "Dawn flex — don't nap now!"),
        ScheduleSlot.MORNING to listOf("Water first, dramatic sigh second.", "Checking the app won't do the reps."),
        ScheduleSlot.LATE_MORNING to listOf("Less planning, more actual checkmarks.", "Your water bottle feels ignored."),
        ScheduleSlot.MIDDAY to listOf("Iced coffee is still not lunch.", "Feed yourself something real, {name}."),
        ScheduleSlot.AFTERNOON to listOf("Un-shrimp that posture right now.", "3 PM slump? Nice try, hydrate."),
        ScheduleSlot.EVENING to listOf("The couch doesn't protect your streak.", "Go say hi to your step goal."),
        ScheduleSlot.WIND_DOWN to listOf("Bedtime at {wind} isn't a rumor.", "'One more reel' never works out."),
        ScheduleSlot.LATE_NIGHT to listOf("Even your phone wants sleep now.", "Muscles grow on the pillow, {name}.")
    )

    // ─── CONTEXT-AWARE POOLS: ACTIVE STREAKS, EARLY VS LATE SESSIONS, POST-WORKOUT RECOVERY ───
    private fun contextualLinesFor(
        tone: String,
        context: QuoteScreenContext,
        slot: ScheduleSlot,
        schedule: UserScheduleContext
    ): List<String> {
        val extras = mutableListOf<String>()
        val isEarlySlot = slot == ScheduleSlot.EARLY_DAWN || slot == ScheduleSlot.MORNING
        val isLateSlot = slot == ScheduleSlot.WIND_DOWN || slot == ScheduleSlot.LATE_NIGHT

        // 1. Post-workout recovery context (session already logged today)
        if (schedule.trainedToday && (
                context == QuoteScreenContext.TRAIN ||
                    context == QuoteScreenContext.WELLNESS ||
                    context == QuoteScreenContext.FUEL ||
                    context == QuoteScreenContext.HOME ||
                    context == QuoteScreenContext.PROFILE
                )
        ) {
            extras += postWorkoutRecoveryPool(tone, isLateSlot)
        }

        // 2. Early-morning vs. late-night training session context
        if (context == QuoteScreenContext.TRAIN && !schedule.trainedToday) {
            if (isEarlySlot) {
                extras += earlySessionPool(tone)
            } else if (isLateSlot) {
                extras += lateSessionPool(tone)
            } else if (tone == AppCustomization.QUOTE_TONE_ROAST) {
                extras += listOf(
                    "Your gym bag has been staring at you all day, {name} — 'tomorrow for sure' isn't a split.",
                    "Skipping today's lift? Even the squat rack misses watching you pretend Set 4 wasn't heavy."
                )
            }
        }

        // 3. Active discipline streak context (>= 3 days, with deeper tiers at 7+ and 21+)
        if (schedule.activeStreakDays >= 3 && (
                context == QuoteScreenContext.HOME ||
                    context == QuoteScreenContext.CHARYA ||
                    context == QuoteScreenContext.TRAIN ||
                    context == QuoteScreenContext.PROFILE
                )
        ) {
            extras += streakPool(tone, schedule.activeStreakDays)
        }

        return extras
    }

    private fun contextualHeroMottos(
        tone: String,
        slot: ScheduleSlot,
        schedule: UserScheduleContext
    ): List<String> {
        if (schedule.trainedToday) {
            return when (tone) {
                AppCustomization.QUOTE_TONE_GURU -> listOf("Training complete — honor recovery now.")
                AppCustomization.QUOTE_TONE_PROFESSIONAL -> listOf("Session banked. Shift focus to recovery.")
                AppCustomization.QUOTE_TONE_POLITE -> listOf("Wonderful training today — rest kindly.")
                AppCustomization.QUOTE_TONE_FRIENDLY -> listOf("Workout done! Fuel up and coast easy.")
                AppCustomization.QUOTE_TONE_PERSONAL -> listOf("Session logged, {name} — recover well.")
                AppCustomization.QUOTE_TONE_ROAST -> listOf("Work is done — now actually eat protein.")
                else -> listOf("Iron moved today — recovery shift is on.")
            }
        }
        if (schedule.activeStreakDays >= 7 && slot != ScheduleSlot.LATE_NIGHT) {
            return when (tone) {
                AppCustomization.QUOTE_TONE_GURU -> listOf("{streak} days of steady Charya, {name}.")
                AppCustomization.QUOTE_TONE_PROFESSIONAL -> listOf("{streak}-day streak active. Hold the line.")
                AppCustomization.QUOTE_TONE_POLITE -> listOf("{streak} lovely days in a row — well done.")
                AppCustomization.QUOTE_TONE_FRIENDLY -> listOf("{streak}-day streak rolling — keep shining!")
                AppCustomization.QUOTE_TONE_PERSONAL -> listOf("{streak} days strong, {name} — steady pace.")
                AppCustomization.QUOTE_TONE_ROAST -> listOf("{streak} days straight — don't blink now.")
                else -> listOf("{streak}-day streak active. Quietly unstoppable.")
            }
        }
        return emptyList()
    }

    private fun postWorkoutRecoveryPool(tone: String, isLateSlot: Boolean): List<String> = when (tone) {
        AppCustomization.QUOTE_TONE_GURU -> if (isLateSlot) {
            listOf(
                "Today's Tapasya is logged. Release the effort and let deep sleep rebuild the vessel.",
                "The iron is resting, {name}; now let breath and stillness restore your Prana."
            )
        } else {
            listOf(
                "Training complete — nourish the body cleanly so strength takes root in stillness.",
                "Well fought today, {name}. Hydration and calm recovery complete the session."
            )
        }
        AppCustomization.QUOTE_TONE_PROFESSIONAL -> listOf(
            "Session complete. Prioritize protein, electrolytes, and clean recovery bandwidth.",
            "Training stimulus banked — adaptation now happens through nutrition and sleep."
        )
        AppCustomization.QUOTE_TONE_POLITE -> listOf(
            "Lovely work finishing your workout today — please enjoy a nourishing recovery meal.",
            "Your body worked kindly for you today; treat it to water and unhurried rest."
        )
        AppCustomization.QUOTE_TONE_FRIENDLY -> listOf(
            "Workout in the books! Go grab real protein and let your muscles soak up the gains.",
            "Post-session glow unlocked — water, stretch, and chill like you earned it!"
        )
        AppCustomization.QUOTE_TONE_PERSONAL -> listOf(
            "Training checked off today, {name} — feed recovery well before {wind}.",
            "Nice session, {name}! Hydration and solid sleep do the quiet heavy lifting now."
        )
        AppCustomization.QUOTE_TONE_ROAST -> listOf(
            "Great lift — now please don't celebrate by forgetting protein and sleeping at 2 AM.",
            "Muscles are clocked into repair mode; skipping water now is just rude to your sets."
        )
        else -> if (isLateSlot) {
            listOf(
                "Session done and dusted — swap pre-workout energy for pillow-grade recovery.",
                "Weights are racked for the night. Sleep is where tomorrow's PR quietly compiles."
            )
        } else {
            listOf(
                "Post-workout check: protein, water, and walking like stairs aren't personal enemies.",
                "Session banked! Recovery isn't doing nothing — it's cashing in today's sets."
            )
        }
    }

    private fun earlySessionPool(tone: String): List<String> = when (tone) {
        AppCustomization.QUOTE_TONE_GURU -> listOf(
            "Dawn training sharpens both sinew and resolve, {name}. Warm the joints before heavy load.",
            "Early discipline at the rack sets an unshakeable standard for the hours ahead."
        )
        AppCustomization.QUOTE_TONE_PROFESSIONAL -> listOf(
            "Early-morning session: deliberate warm-up first, clean working sets second.",
            "Training before the calendar opens gives you uninterrupted physical momentum."
        )
        AppCustomization.QUOTE_TONE_POLITE -> listOf(
            "What a graceful hour for a morning session — take an extra minute to warm up gently.",
            "Wishing you a crisp, energizing early lift to brighten the whole day."
        )
        AppCustomization.QUOTE_TONE_FRIENDLY -> listOf(
            "Morning lift crew! Two extra warm-up reps and you'll feel unstoppable by Set 2.",
            "Getting your session done before the day gets noisy feels ridiculously good!"
        )
        AppCustomization.QUOTE_TONE_PERSONAL -> listOf(
            "Early training window, {name} — wake the joints cleanly and own the morning.",
            "Ahead of the crowd today, {name}. Smooth warm-up, crisp working sets."
        )
        AppCustomization.QUOTE_TONE_ROAST -> listOf(
            "Early-morning lifter sighting! Half-asleep warm-up reps still need real range of motion.",
            "Up before the gym rush — impressive, just don't skip Set 1 warm-up while yawning."
        )
        else -> listOf(
            "Early-morning session: nobody's hogging the bench and your excuses are still asleep.",
            "Dawn iron feels heavier on Set 1 and twice as satisfying by breakfast."
        )
    }

    private fun lateSessionPool(tone: String): List<String> = when (tone) {
        AppCustomization.QUOTE_TONE_GURU -> listOf(
            "Night training calls for poised focus, {name} — crisp sets, then swift surrender to rest.",
            "Honor the late hour: move with precision, leave ego aside, and guard tonight's sleep."
        )
        AppCustomization.QUOTE_TONE_PROFESSIONAL -> listOf(
            "Late-evening session: keep transitions tight so recovery and sleep stay on schedule.",
            "Controlled intensity tonight — finish cleanly and downshift promptly afterward."
        )
        AppCustomization.QUOTE_TONE_POLITE -> listOf(
            "Training late takes real dedication — keep your breathing calm and cool down gently.",
            "Thank you for making time tonight; remember to wind down kindly once sets are logged."
        )
        AppCustomization.QUOTE_TONE_FRIENDLY -> listOf(
            "Night-shift lifters unite! Knock out clean sets and head straight toward cozy recovery.",
            "Late session dedication right here — stretch it out nicely before hitting the pillow."
        )
        AppCustomization.QUOTE_TONE_PERSONAL -> listOf(
            "Late session tonight, {name} — keep rest crisp so you still catch your {wind} wind-down.",
            "Closing the day under the bar, {name}. Clean reps, then straight into recovery."
        )
        AppCustomization.QUOTE_TONE_ROAST -> listOf(
            "Late-night session? Respect the hustle — just wrap up before the gym turns off the lights.",
            "Midnight PR energy is fun until tomorrow's alarm arrives right on schedule."
        )
        else -> listOf(
            "Late-night session: empty racks, quiet focus, and zero waiting for plates.",
            "Training after dark — keep sets sharp so sleep doesn't file a formal complaint."
        )
    }

    private fun streakPool(tone: String, streakDays: Int): List<String> {
        val isDeepMilestone = streakDays >= 21
        val isWeekPlus = streakDays >= 7
        return when (tone) {
            AppCustomization.QUOTE_TONE_GURU -> when {
                isDeepMilestone -> listOf(
                    "{streak} unbroken days, {name}. Habit has matured into quiet character.",
                    "Through {streak} dawns and dusks your vow held firm — guard this flame gently."
                )
                isWeekPlus -> listOf(
                    "{streak} days of steady Charya. Consistency is now carrying what willpower began.",
                    "A {streak}-day rhythm grows stronger when each day is met without pride or haste."
                )
                else -> listOf(
                    "{streak} consecutive days on the path, {name}. Stay steady and unhurried."
                )
            }
            AppCustomization.QUOTE_TONE_PROFESSIONAL -> listOf(
                "{streak}-day streak active — repeatable execution is outperforming occasional bursts.",
                "Momentum at {streak} consecutive days: protect the baseline and keep friction low."
            )
            AppCustomization.QUOTE_TONE_POLITE -> listOf(
                "A lovely {streak}-day streak in motion — your daily care is truly paying off.",
                "{streak} thoughtful days in a row; please take quiet pride in this steady rhythm."
            )
            AppCustomization.QUOTE_TONE_FRIENDLY -> listOf(
                "{streak} days in a row! That streak graph is looking seriously happy right now.",
                "Look at that {streak}-day streak rolling — tiny daily check-ins add up fast!"
            )
            AppCustomization.QUOTE_TONE_PERSONAL -> listOf(
                "{name}, {streak} days straight on the board — quiet consistency suits you.",
                "Day {streak} alive and well, {name}. Keep today's anchor win effortless."
            )
            AppCustomization.QUOTE_TONE_ROAST -> listOf(
                "{streak}-day streak alive — whatever you do, don't lose it to 'I forgot to tap save.'",
                "{streak} consecutive days? Okay, show-off — keep protecting that streak."
            )
            else -> when {
                isDeepMilestone -> listOf(
                    "{streak}-day streak! At this point your habits basically run on muscle memory.",
                    "Day {streak} consecutive — you've officially promoted discipline from hobby to default."
                )
                else -> listOf(
                    "{streak}-day streak rolling — consistency is looking suspiciously effortless on you.",
                    "Day {streak} on the board. Future-you just gave a crisp nod of approval."
                )
            }
        }
    }
}
