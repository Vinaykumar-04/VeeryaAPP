package com.example.domain

import com.example.data.core.LocalFoodItem
import kotlin.math.roundToInt

data class ParsedMealItem(
    val food: LocalFoodItem,
    val rawSegment: String,
    val quantity: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double
)

data class LocalMealParseResult(
    val matchedItems: List<ParsedMealItem>,
    val unmatchedSegments: List<String>,
    val totalCalories: Int,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val totalFiberG: Double
) {
    val hasMatches: Boolean get() = matchedItems.isNotEmpty()
    val isFullyMatched: Boolean get() = matchedItems.isNotEmpty() && unmatchedSegments.isEmpty()
    val summaryLabel: String
        get() = matchedItems.joinToString(", ") { item ->
            val q = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else String.format("%.1f", item.quantity)
            "$q× ${item.food.name}"
        }
}

/**
 * Offline multi-item natural language meal parser supporting unrestricted meal descriptions.
 * Parses segments separated by commas, newlines, semicolons, "+", "and", or "&".
 * Recognizes quantities (numbers or words like "one", "two", "half"), units ("g", "grams", "bowl", "cup", etc.),
 * and matches against LocalFoodItem names and aliases.
 */
object LocalMealParser {

    const val MAX_INPUT_CHARS = 1000

    private val WORD_NUMBERS = mapOf(
        "a" to 1.0,
        "an" to 1.0,
        "one" to 1.0,
        "two" to 2.0,
        "three" to 3.0,
        "four" to 4.0,
        "five" to 5.0,
        "six" to 6.0,
        "seven" to 7.0,
        "eight" to 8.0,
        "nine" to 9.0,
        "ten" to 10.0,
        "half" to 0.5,
        "quarter" to 0.25
    )

    private val UNIT_REGEX = Regex(
        """^\s*(\d+(?:\.\d+)?)\s*(g|gm|gms|gram|grams|kg|ml|l|bowl|bowls|katori|cup|cups|plate|plates|piece|pieces|pc|pcs|slice|slices|roti|rotis|chapati|chapatis|idli|idlis|dosa|dosas|egg|eggs|scoop|scoops|glass|glasses|tbsp|tablespoon|tsp|teaspoon|serving|servings|x|×)?\b""",
        RegexOption.IGNORE_CASE
    )

    private val FILLER_PREFIX = Regex(
        """^(i\s+ate|i\s+had|had|ate|with|plus|also|some|about|around|roughly|approx|approximately|for\s+breakfast|for\s+lunch|for\s+dinner|snack)\s+""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawInput: String, catalog: List<LocalFoodItem>): LocalMealParseResult {
        val cleaned = rawInput.trim().take(MAX_INPUT_CHARS)
        if (cleaned.isEmpty() || catalog.isEmpty()) {
            return LocalMealParseResult(emptyList(), if (cleaned.isEmpty()) emptyList() else listOf(cleaned), 0, 0.0, 0.0, 0.0, 0.0)
        }

        val segments = cleaned
            .replace("\n", ",")
            .replace(";", ",")
            .replace("+", ",")
            .replace("&", ",")
            .split(Regex("""\s*,\s*|\s+\band\b\s+|\s+\bwith\b\s+""", RegexOption.IGNORE_CASE))
            .map { it.trim().trimEnd('.', '!') }
            .filter { it.isNotBlank() }

        val matched = mutableListOf<ParsedMealItem>()
        val unmatched = mutableListOf<String>()

        for (rawSeg in segments) {
            var seg = rawSeg
            repeat(3) { seg = FILLER_PREFIX.replace(seg, "").trim() }
            if (seg.isBlank()) continue

            val (qty, unit, foodQuery) = extractQuantityUnitAndName(seg)
            val best = findBestMatch(foodQuery, catalog)
            if (best == null) {
                unmatched += rawSeg
                continue
            }

            val multiplier = computeMultiplier(qty, unit, best)
            val cal = (best.calories * multiplier).roundToInt().coerceAtLeast(0)
            val pro = round1(best.proteinG * multiplier)
            val carbs = round1(best.carbsG * multiplier)
            val fat = round1(best.fatG * multiplier)
            val fiber = round1(best.fiberG * multiplier)
            matched += ParsedMealItem(
                food = best,
                rawSegment = rawSeg,
                quantity = round1(multiplier),
                calories = cal,
                proteinG = pro,
                carbsG = carbs,
                fatG = fat,
                fiberG = fiber
            )
        }

        return LocalMealParseResult(
            matchedItems = matched,
            unmatchedSegments = unmatched,
            totalCalories = matched.sumOf { it.calories },
            totalProteinG = round1(matched.sumOf { it.proteinG }),
            totalCarbsG = round1(matched.sumOf { it.carbsG }),
            totalFatG = round1(matched.sumOf { it.fatG }),
            totalFiberG = round1(matched.sumOf { it.fiberG })
        )
    }

    private fun extractQuantityUnitAndName(segment: String): Triple<Double, String, String> {
        val trimmed = segment.trim()
        val match = UNIT_REGEX.find(trimmed)
        if (match != null) {
            val number = match.groupValues[1].toDoubleOrNull() ?: 1.0
            val unit = match.groupValues[2].lowercase()
            val rest = trimmed.substring(match.range.last + 1)
                .removePrefix("of ").trim()
            val finalQuery = if (rest.isNotBlank()) rest else unit
            return Triple(number, unit, finalQuery)
        }

        val tokens = trimmed.split(Regex("\\s+"))
        val firstLower = tokens.firstOrNull()?.lowercase().orEmpty()
        val wordQty = WORD_NUMBERS[firstLower]
        if (wordQty != null && tokens.size > 1) {
            val rest = tokens.drop(1).joinToString(" ").removePrefix("of ").trim()
            return Triple(wordQty, "", rest)
        }
        return Triple(1.0, "", trimmed)
    }

    private fun computeMultiplier(qty: Double, unit: String, item: LocalFoodItem): Double {
        if (qty <= 0.0) return 1.0
        val safeGrams = item.gramsPerServing.takeIf { it > 0.0 } ?: 100.0
        val isGramInput = unit in setOf("g", "gm", "gms", "gram", "grams")
        val isMlInput = unit == "ml"
        val isKgInput = unit == "kg"
        return when {
            isKgInput -> (qty * 1000.0) / safeGrams
            isGramInput || isMlInput -> qty / safeGrams
            else -> qty.coerceIn(0.1, 20.0)
        }
    }

    private fun findBestMatch(queryRaw: String, catalog: List<LocalFoodItem>): LocalFoodItem? {
        val q = queryRaw.lowercase().replace(Regex("""[^a-z0-9\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
        if (q.isEmpty()) return null
        val qTokens = q.split(" ").filter { it.length >= 2 }.toSet()

        var bestItem: LocalFoodItem? = null
        var bestScore = 0.0

        for (item in catalog) {
            val candidates = buildList {
                add(item.name.lowercase())
                item.aliasesLower.split("|").forEach { if (it.isNotBlank()) add(it.trim()) }
            }
            for (cand in candidates) {
                val score = when {
                    q == cand -> 100.0
                    q.contains(cand) && cand.length >= 4 -> 80.0 + cand.length * 0.5
                    cand.contains(q) && q.length >= 4 -> 65.0 + q.length * 0.5
                    qTokens.isNotEmpty() -> {
                        val cTokens = cand.split(" ").filter { it.length >= 2 }.toSet()
                        val overlap = qTokens.intersect(cTokens).size
                        if (overlap > 0) (overlap.toDouble() / maxOf(qTokens.size, cTokens.size)) * 60.0 else 0.0
                    }
                    else -> 0.0
                }
                if (score > bestScore) {
                    bestScore = score
                    bestItem = item
                }
            }
        }
        return if (bestScore >= 30.0) bestItem else null
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
