package com.example.data

import kotlin.random.Random

data class WarriorQuote(
    val text: String,
    val source: String
)

/**
 * Curated Mahabharata & Bhagavad Gita warrior quotes — displayed strictly on the loading screen
 * in a minimal, whisper-quiet size.
 */
object MahabharataQuotes {
    val quotes: List<WarriorQuote> = listOf(
        WarriorQuote(
            text = "You have the right to action alone, never to its fruits.",
            source = "Bhagavad Gita 2.47"
        ),
        WarriorQuote(
            text = "Yield not to weakness, O Partha. Rise and conquer.",
            source = "Bhagavad Gita 2.3"
        ),
        WarriorQuote(
            text = "The mind is a friend to one who masters it, and a foe to one who does not.",
            source = "Bhagavad Gita 6.6"
        ),
        WarriorQuote(
            text = "Steady in joy and sorrow alike — that warrior is forged for victory.",
            source = "Bhagavad Gita 2.15"
        ),
        WarriorQuote(
            text = "Lift yourself by your own self; never let yourself sink.",
            source = "Bhagavad Gita 6.5"
        ),
        WarriorQuote(
            text = "Where there is dharma, there is victory.",
            source = "Mahabharata · Udyoga Parva"
        ),
        WarriorQuote(
            text = "Discipline is the silent armor of the undefeated.",
            source = "Mahabharata · Shanti Parva"
        ),
        WarriorQuote(
            text = "Act with full resolve, free from doubt, and stand unshaken.",
            source = "Bhagavad Gita 4.42"
        ),
        WarriorQuote(
            text = "A warrior who conquers the self conquers the world.",
            source = "Mahabharata · Vana Parva"
        ),
        WarriorQuote(
            text = "Even a spark of steadfast effort shields you from great fear.",
            source = "Bhagavad Gita 2.40"
        ),
        WarriorQuote(
            text = "Endure the passing storms; strength is tempered in stillness.",
            source = "Bhagavad Gita 2.14"
        ),
        WarriorQuote(
            text = "Arise, O Kaunteya, resolved to prevail.",
            source = "Bhagavad Gita 2.37"
        )
    )

    fun randomQuote(): WarriorQuote = quotes[Random.nextInt(quotes.size)]
}
