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
    val use24HourClock: Boolean = false
) {
    companion object {
        fun from(
            customization: AppCustomization,
            todayWellness: WellnessLog? = null
        ): UserScheduleContext = UserScheduleContext(
            activeStartHour = customization.quietHoursStartHour.coerceIn(4, 12),
            activeEndHour = customization.quietHoursEndHour.coerceIn(18, 23),
            foodReminderHour = customization.foodReminderHour.coerceIn(6, 22),
            foodRemindersEnabled = customization.foodRemindersEnabled,
            stepReminderHour = customization.stepReminderHour.coerceIn(6, 22),
            stepAlertsEnabled = customization.stepAlertsEnabled,
            wakeTimeMinutes = todayWellness?.wakeTimeMinutes,
            bedtimeMinutes = todayWellness?.bedtimeMinutes,
            use24HourClock = customization.use24HourClock
        )
    }
}

data class ScheduleWittyQuote(
    val slot: ScheduleSlot,
    val scheduleBadge: String,
    val text: String
)

/**
 * Friendly, witty, everyday-normal quotes adapted to the user's current time of day
 * and personal schedule preferences across every major section of Veerya Charya.
 */
object ScheduleWittyQuotes {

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
        val pool = poolFor(context, slot)
        val hourBlock = hourOfDay / 2
        val baseIndex = abs(dateKey.hashCode() * 31 + context.ordinal * 17 + slot.ordinal * 13 + hourBlock)
        val index = (baseIndex + abs(cycleOffset)) % pool.size
        val badge = buildScheduleBadge(slot, context, hourOfDay, minuteOfDay, schedule)
        return ScheduleWittyQuote(
            slot = slot,
            scheduleBadge = badge,
            text = pool[index]
        )
    }

    fun heroMottoFor(
        hourOfDay: Int,
        minuteOfDay: Int = 0,
        dateKey: String = DateUtils.localDateKey(),
        schedule: UserScheduleContext = UserScheduleContext()
    ): String {
        val slot = resolveSlot(hourOfDay, minuteOfDay, schedule, QuoteScreenContext.HOME)
        val pool = heroMottos[slot] ?: defaultHeroMottos
        val idx = abs(dateKey.hashCode() + slot.ordinal * 7) % pool.size
        return pool[idx]
    }

    private fun buildScheduleBadge(
        slot: ScheduleSlot,
        context: QuoteScreenContext,
        hourOfDay: Int,
        minuteOfDay: Int,
        schedule: UserScheduleContext
    ): String {
        val totalMinutes = hourOfDay.coerceIn(0, 23) * 60 + minuteOfDay.coerceIn(0, 59)
        return when {
            context == QuoteScreenContext.FUEL && schedule.foodRemindersEnabled &&
                abs(totalMinutes - schedule.foodReminderHour * 60) <= 60 -> {
                "MEAL CHECK · ${formatShortHour(schedule.foodReminderHour, 0, schedule.use24HourClock)}"
            }
            context == QuoteScreenContext.STEPS && schedule.stepAlertsEnabled &&
                abs(totalMinutes - schedule.stepReminderHour * 60) <= 60 -> {
                "WALK WINDOW · ${formatShortHour(schedule.stepReminderHour, 0, schedule.use24HourClock)}"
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
}
