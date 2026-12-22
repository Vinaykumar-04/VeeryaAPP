package com.example.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedMealRecipe(
    val id: String,
    val name: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int,
    val servingNote: String = "",
    val mealType: String = "Lunch",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

data class CopyYesterdayResult(
    val logs: List<FoodLog>,
    val matchedActiveMealOnly: Boolean
)

/**
 * Lightweight JSON-backed SharedPreferences store for custom Fuel recipes.
 * Keeps both Room databases strictly at version = 1.
 */
object CustomRecipeStore {
    private const val PREFS_NAME = "veerya_custom_recipes"
    private const val KEY_RECIPES_JSON = "saved_recipes_json"
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeRecipes(recipes: List<SavedMealRecipe>): String = json.encodeToString(recipes)

    fun decodeRecipes(raw: String?): List<SavedMealRecipe> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<SavedMealRecipe>>(raw) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.createdAtEpochMs }
    }

    fun load(context: Context): List<SavedMealRecipe> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECIPES_JSON, null)
        return decodeRecipes(raw)
    }

    fun saveAll(context: Context, recipes: List<SavedMealRecipe>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECIPES_JSON, encodeRecipes(recipes))
            .apply()
    }

    fun upsert(context: Context, recipe: SavedMealRecipe): List<SavedMealRecipe> {
        val current = load(context).filterNot { it.id == recipe.id }.toMutableList()
        current.add(0, recipe)
        val capped = current.take(60)
        saveAll(context, capped)
        return capped
    }

    fun delete(context: Context, recipeId: String): List<SavedMealRecipe> {
        val updated = load(context).filterNot { it.id == recipeId }
        saveAll(context, updated)
        return updated
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_RECIPES_JSON)
            .apply()
    }

    /**
     * Resolves yesterday's logs for 1-tap copy: prefers the active meal slot,
     * falling back to all of yesterday's entries if that slot was empty yesterday.
     */
    fun resolveCopyYesterdayMeals(
        allLogs: List<FoodLog>,
        yesterdayKey: String,
        activeMealType: String
    ): CopyYesterdayResult {
        val yesterdayAll = allLogs.filter { it.date == yesterdayKey }
        if (yesterdayAll.isEmpty()) {
            return CopyYesterdayResult(logs = emptyList(), matchedActiveMealOnly = false)
        }
        val activeSlotLogs = yesterdayAll.filter { it.mealType.equals(activeMealType, ignoreCase = true) }
        return if (activeSlotLogs.isNotEmpty()) {
            CopyYesterdayResult(logs = activeSlotLogs, matchedActiveMealOnly = true)
        } else {
            CopyYesterdayResult(logs = yesterdayAll, matchedActiveMealOnly = false)
        }
    }
}
