package com.example.ai

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Offline-first nutrition & macro estimator used as an instant fallback whenever
 * Firebase AI Logic / App Check attestation or network connectivity is unavailable
 * (e.g. direct/sideloaded APKs, non-Play Store installs, or offline workouts).
 */
object LocalNutritionEstimator {

    private data class FoodMacrosPerUnit(
        val keywords: List<String>,
        val displayName: String,
        val unitLabel: String,
        val calories: Int,
        val protein: Int,
        val carbs: Int,
        val fats: Int,
        val isPer100g: Boolean = false
    )

    private val database = listOf(
        // Proteins
        FoodMacrosPerUnit(listOf("chicken breast", "grilled chicken", "boiled chicken"), "Chicken Breast", "100g", 165, 31, 0, 4, true),
        FoodMacrosPerUnit(listOf("chicken curry", "chicken"), "Chicken", "100g", 195, 27, 4, 8, true),
        FoodMacrosPerUnit(listOf("egg white", "egg whites"), "Egg White", "1 egg white", 17, 4, 0, 0),
        FoodMacrosPerUnit(listOf("boiled egg", "omelette", "omelet", "scrambled egg", "egg", "eggs"), "Whole Egg", "1 large egg", 74, 6, 1, 5),
        FoodMacrosPerUnit(listOf("paneer bhurji", "paneer tikka", "paneer"), "Paneer", "100g", 265, 18, 4, 20, true),
        FoodMacrosPerUnit(listOf("tofu"), "Firm Tofu", "100g", 144, 15, 3, 8, true),
        FoodMacrosPerUnit(listOf("whey", "protein shake", "protein scoop"), "Whey Protein", "1 scoop (32g)", 125, 24, 3, 2),
        FoodMacrosPerUnit(listOf("fish", "salmon", "tuna", "rohu", "tilapia"), "Fish Fillet", "100g", 160, 24, 0, 7, true),
        FoodMacrosPerUnit(listOf("mutton", "lamb", "beef", "steak"), "Lean Red Meat", "100g", 220, 26, 0, 12, true),
        FoodMacrosPerUnit(listOf("soya chunks", "soya", "soy chunks"), "Soya Chunks (Dry)", "50g", 172, 26, 16, 1),
        FoodMacrosPerUnit(listOf("greek yogurt", "hung curd"), "Greek Yogurt", "100g", 95, 10, 4, 4, true),
        FoodMacrosPerUnit(listOf("curd", "dahi", "yogurt"), "Curd / Yogurt", "1 bowl (150g)", 98, 6, 7, 5),
        FoodMacrosPerUnit(listOf("milk"), "Milk", "1 glass (250ml)", 150, 8, 12, 8),

        // Indian & Everyday Staples
        FoodMacrosPerUnit(listOf("roti", "chapati", "phulka"), "Whole Wheat Roti", "1 medium roti", 105, 3, 20, 1),
        FoodMacrosPerUnit(listOf("paratha", "aloo paratha", "paneer paratha"), "Stuffed Paratha", "1 medium paratha", 260, 7, 36, 10),
        FoodMacrosPerUnit(listOf("naan"), "Butter Naan", "1 piece", 290, 8, 48, 7),
        FoodMacrosPerUnit(listOf("brown rice"), "Cooked Brown Rice", "1 bowl (150g)", 170, 4, 36, 1),
        FoodMacrosPerUnit(listOf("fried rice", "biryani", "pulao"), "Biryani / Pulao", "1 plate (250g)", 390, 14, 54, 13),
        FoodMacrosPerUnit(listOf("rice", "steamed rice", "white rice"), "Cooked White Rice", "1 bowl (150g)", 195, 4, 42, 1),
        FoodMacrosPerUnit(listOf("dal", "lentil", "rajma", "chole", "sambar", "chana"), "Dal / Legumes", "1 bowl (200g)", 210, 12, 32, 4),
        FoodMacrosPerUnit(listOf("dosa", "masala dosa"), "Dosa", "1 medium dosa", 210, 5, 34, 6),
        FoodMacrosPerUnit(listOf("idli"), "Idli", "1 idli", 65, 2, 13, 0),
        FoodMacrosPerUnit(listOf("poha"), "Poha", "1 bowl (180g)", 240, 5, 42, 6),
        FoodMacrosPerUnit(listOf("upma"), "Upma", "1 bowl (180g)", 250, 6, 40, 7),
        FoodMacrosPerUnit(listOf("khichdi"), "Dal Khichdi", "1 bowl (220g)", 280, 10, 46, 6),
        FoodMacrosPerUnit(listOf("oats", "oatmeal"), "Oats", "50g dry", 190, 7, 33, 4),
        FoodMacrosPerUnit(listOf("bread", "toast", "sandwich"), "Whole Wheat Bread", "1 slice", 82, 4, 14, 1),
        FoodMacrosPerUnit(listOf("pasta", "noodles", "maggi"), "Pasta / Noodles", "1 bowl (200g)", 310, 10, 52, 7),
        FoodMacrosPerUnit(listOf("sweet potato"), "Sweet Potato", "150g", 130, 2, 30, 0),
        FoodMacrosPerUnit(listOf("potato", "aloo"), "Potato", "150g", 130, 3, 29, 0),

        // Fruits, Fats & Snacks
        FoodMacrosPerUnit(listOf("banana"), "Banana", "1 medium", 105, 1, 27, 0),
        FoodMacrosPerUnit(listOf("apple"), "Apple", "1 medium", 95, 0, 25, 0),
        FoodMacrosPerUnit(listOf("peanut butter"), "Peanut Butter", "1 tbsp (16g)", 95, 4, 3, 8),
        FoodMacrosPerUnit(listOf("almonds", "nuts", "peanuts", "walnuts", "cashews"), "Nuts", "30g handful", 175, 6, 6, 15),
        FoodMacrosPerUnit(listOf("avocado"), "Avocado", "1/2 avocado", 120, 2, 6, 11),
        FoodMacrosPerUnit(listOf("ghee", "butter", "olive oil", "oil"), "Ghee / Oil", "1 tsp (5g)", 45, 0, 0, 5),
        FoodMacrosPerUnit(listOf("salad", "veggies", "vegetables", "sabzi", "broccoli", "spinach"), "Mixed Vegetables", "1 bowl (150g)", 85, 4, 12, 2),
        FoodMacrosPerUnit(listOf("burger"), "Burger", "1 burger", 480, 24, 42, 23),
        FoodMacrosPerUnit(listOf("pizza"), "Pizza", "1 slice", 285, 12, 34, 11),
        FoodMacrosPerUnit(listOf("coffee", "latte", "tea", "chai"), "Milk Tea / Coffee", "1 cup", 90, 3, 12, 3),
        FoodMacrosPerUnit(listOf("smoothie", "shake"), "Protein / Fruit Shake", "1 glass (350ml)", 290, 20, 36, 7)
    )

    private val gramsRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:g|gm|gms|grams|ml)\b""", RegexOption.IGNORE_CASE)
    private val countRegex = Regex("""(?:^|\s)(\d+(?:\.\d+)?)\s*(?:x\s*)?(?:pcs?|pieces?|bowls?|cups?|slices?|scoops?|tbsp|tsp|eggs?|rotis?|chapatis?|idlis?|dosas?|bananas?|plates?|glasses?)?""", RegexOption.IGNORE_CASE)

    fun estimate(foodQuery: String, mealType: String): AiFoodEstimate {
        val cleaned = foodQuery.trim()
        val segments = cleaned
            .split(Regex("""[,+&]|\band\b|\bwith\b""", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        var totalCals = 0
        var totalProtein = 0
        var totalCarbs = 0
        var totalFats = 0
        val matchedNotes = mutableListOf<String>()

        segments.forEach { seg ->
            val lower = seg.lowercase(Locale.US)
            val match = database.firstOrNull { entry ->
                entry.keywords.any { kw -> lower.contains(kw) }
            }
            if (match != null) {
                val gramsMatch = gramsRegex.find(lower)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                val multiplier = when {
                    gramsMatch != null && match.isPer100g -> (gramsMatch / 100.0).coerceIn(0.2, 10.0)
                    gramsMatch != null -> (gramsMatch / 100.0).coerceIn(0.3, 6.0)
                    else -> {
                        val qty = countRegex.find(lower)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        if (qty != null && qty in 0.25..15.0) qty else 1.0
                    }
                }
                val c = (match.calories * multiplier).roundToInt()
                val p = (match.protein * multiplier).roundToInt()
                val cb = (match.carbs * multiplier).roundToInt()
                val f = (match.fats * multiplier).roundToInt()
                totalCals += c
                totalProtein += p
                totalCarbs += cb
                totalFats += f
                val qtyLabel = if (gramsMatch != null) "${gramsMatch.roundToInt()}g" else if (multiplier != 1.0) "${if (multiplier % 1.0 == 0.0) multiplier.toInt() else multiplier}×" else "1×"
                matchedNotes += "$qtyLabel ${match.displayName} (${c} kcal)"
            }
        }

        if (totalCals == 0) {
            // Sensible meal-type fallback when an unfamiliar dish is entered offline
            val (baseCal, baseP, baseC, baseF) = when (mealType.lowercase(Locale.US)) {
                "breakfast" -> listOf(380, 20, 48, 12)
                "snack" -> listOf(210, 12, 24, 7)
                "dinner" -> listOf(520, 32, 54, 18)
                else -> listOf(540, 30, 60, 18)
            }
            return AiFoodEstimate(
                foodName = cleaned.replaceFirstChar { it.uppercase() }.take(60),
                servingNote = "1 standard serving (offline estimate)",
                calories = baseCal,
                protein = baseP,
                carbs = baseC,
                fats = baseF,
                breakdown = "Offline reference estimate for $mealType — adjust grams or macros anytime."
            )
        }

        // Reconcile calories cleanly with macro totals
        val macroCals = (totalProtein * 4) + (totalCarbs * 4) + (totalFats * 9)
        val finalCals = if (macroCals > 0) ((totalCals + macroCals) / 2.0).roundToInt() else totalCals

        return AiFoodEstimate(
            foodName = cleaned.replaceFirstChar { it.uppercase() }.take(64),
            servingNote = "Offline portion estimate",
            calories = finalCals.coerceAtLeast(10),
            protein = totalProtein.coerceAtLeast(0),
            carbs = totalCarbs.coerceAtLeast(0),
            fats = totalFats.coerceAtLeast(0),
            breakdown = "${matchedNotes.joinToString(" + ")} · Offline macro fallback"
        )
    }
}
