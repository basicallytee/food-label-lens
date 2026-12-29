package com.basicallytee.foodlabellens.engine

import com.basicallytee.foodlabellens.model.CalorieStatus
import com.basicallytee.foodlabellens.model.DietGoal
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.IngredientContribution
import com.basicallytee.foodlabellens.model.NutritionFacts
import com.basicallytee.foodlabellens.model.RecipeIngredient
import com.basicallytee.foodlabellens.model.RecipeNutritionTotals
import com.basicallytee.foodlabellens.model.RecipeSwapComparison
import com.basicallytee.foodlabellens.model.SavedRecipe
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.model.SuggestedRecipe
import com.basicallytee.foodlabellens.model.TdeeProfile
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Offline recipe recommendation, meal calorie range evaluation, and ingredient-swap comparison engine.
 */
object RecipeAndTdeeEngine {

    val builtInSuggestions: List<SuggestedRecipe> = listOf(
        SuggestedRecipe(
            id = "sug_aglio_olio",
            title = "Aglio e Olio (Garlic Olive Oil Pasta)",
            japaneseTitle = "ペペロンチーノ",
            matchCategories = listOf(FoodCategory.PASTA_NOODLES),
            matchKeywords = listOf("spaghetti", "pasta", "スパゲッティ", "スパゲティ", "パスタ"),
            prepMinutes = 15,
            description = "Simple classic pasta with garlic, chili flakes, and extra-virgin olive oil.",
            defaultIngredients = listOf(
                RecipeIngredient(
                    name = "Spaghetti (dry)",
                    category = FoodCategory.PASTA_NOODLES,
                    grams = 100.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 358.0, 12.0, 2.0, 0.4, 0.0, 72.0, 2.5, 3.0, 0.0)
                ),
                RecipeIngredient(
                    name = "Olive Oil",
                    category = FoodCategory.SAUCES_CONDIMENTS,
                    grams = 14.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 884.0, 0.0, 100.0, 14.0, 0.0, 0.0, 0.0, 0.0, 0.0)
                ),
                RecipeIngredient(
                    name = "Garlic & Chili",
                    category = FoodCategory.PRODUCE,
                    grams = 10.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 130.0, 6.0, 0.5, 0.1, 0.0, 28.0, 1.0, 2.1, 0.0)
                )
            )
        ),
        SuggestedRecipe(
            id = "sug_tomato_pasta",
            title = "Simple Tomato Basil Pasta",
            japaneseTitle = "トマトバジルパスタ",
            matchCategories = listOf(FoodCategory.PASTA_NOODLES),
            matchKeywords = listOf("spaghetti", "pasta", "penne", "スパゲッティ", "パスタ"),
            prepMinutes = 20,
            description = "Lighter tomato-based pasta with garlic, canned tomatoes, and basil.",
            defaultIngredients = listOf(
                RecipeIngredient(
                    name = "Spaghetti (dry)",
                    category = FoodCategory.PASTA_NOODLES,
                    grams = 90.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 358.0, 12.0, 2.0, 0.4, 0.0, 72.0, 2.5, 3.0, 0.0)
                ),
                RecipeIngredient(
                    name = "Crushed Tomatoes",
                    category = FoodCategory.PRODUCE,
                    grams = 150.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 24.0, 1.2, 0.2, 0.0, 0.0, 4.8, 3.2, 1.4, 0.3)
                ),
                RecipeIngredient(
                    name = "Olive Oil",
                    category = FoodCategory.SAUCES_CONDIMENTS,
                    grams = 8.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 884.0, 0.0, 100.0, 14.0, 0.0, 0.0, 0.0, 0.0, 0.0)
                )
            )
        ),
        SuggestedRecipe(
            id = "sug_wafu_mushroom_pasta",
            title = "Japanese Wafu Mushroom Pasta",
            japaneseTitle = "和風きのこパスタ",
            matchCategories = listOf(FoodCategory.PASTA_NOODLES),
            matchKeywords = listOf("spaghetti", "pasta", "スパゲッティ", "パスタ", "麺"),
            prepMinutes = 15,
            description = "High-fiber shimeji & shiitake mushrooms tossed with soy sauce and pasta.",
            defaultIngredients = listOf(
                RecipeIngredient(
                    name = "Spaghetti (dry)",
                    category = FoodCategory.PASTA_NOODLES,
                    grams = 90.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 358.0, 12.0, 2.0, 0.4, 0.0, 72.0, 2.5, 3.0, 0.0)
                ),
                RecipeIngredient(
                    name = "Mixed Mushrooms",
                    category = FoodCategory.PRODUCE,
                    grams = 100.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 22.0, 2.7, 0.4, 0.0, 0.0, 4.8, 0.5, 3.5, 0.0)
                ),
                RecipeIngredient(
                    name = "Soy Sauce",
                    category = FoodCategory.SAUCES_CONDIMENTS,
                    grams = 12.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 71.0, 7.7, 0.0, 0.0, 0.0, 10.1, 1.0, 0.0, 14.5)
                )
            )
        ),
        SuggestedRecipe(
            id = "sug_ham_egg_toast",
            title = "Ham & Egg Whole-Grain Toast",
            japaneseTitle = "ハムエッグトースト",
            matchCategories = listOf(FoodCategory.HAM_DELI, FoodCategory.BREAD_BAKERY, FoodCategory.DAIRY_EGGS),
            matchKeywords = listOf("ham", "ハム", "ロースハム", "bread", "食パン", "egg", "卵"),
            prepMinutes = 10,
            description = "Quick high-protein breakfast with lean ham, a fried egg, and toasted bread.",
            defaultIngredients = listOf(
                RecipeIngredient(
                    name = "Sliced Ham",
                    category = FoodCategory.HAM_DELI,
                    grams = 40.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 130.0, 16.5, 5.5, 2.0, 0.0, 2.0, 1.0, 0.0, 2.4)
                ),
                RecipeIngredient(
                    name = "Bread (1 thick slice)",
                    category = FoodCategory.BREAD_BAKERY,
                    grams = 60.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 250.0, 9.0, 4.0, 1.0, 0.0, 44.0, 4.0, 4.5, 1.1)
                ),
                RecipeIngredient(
                    name = "Egg (1 large)",
                    category = FoodCategory.DAIRY_EGGS,
                    grams = 55.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 143.0, 12.6, 9.5, 3.1, 0.0, 0.7, 0.4, 0.0, 0.35)
                )
            )
        ),
        SuggestedRecipe(
            id = "sug_ham_salad",
            title = "Crisp Ham & Greens Power Salad",
            japaneseTitle = "ハムと彩り野菜のサラダ",
            matchCategories = listOf(FoodCategory.HAM_DELI, FoodCategory.PRODUCE),
            matchKeywords = listOf("ham", "ハム", "サラダ", "salad"),
            prepMinutes = 8,
            description = "Low-calorie, high-fiber salad topped with sliced ham and olive oil dressing.",
            defaultIngredients = listOf(
                RecipeIngredient(
                    name = "Sliced Ham",
                    category = FoodCategory.HAM_DELI,
                    grams = 50.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 130.0, 16.5, 5.5, 2.0, 0.0, 2.0, 1.0, 0.0, 2.4)
                ),
                RecipeIngredient(
                    name = "Mixed Leafy Greens & Tomato",
                    category = FoodCategory.PRODUCE,
                    grams = 150.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 20.0, 1.5, 0.2, 0.0, 0.0, 3.6, 1.8, 2.0, 0.0)
                ),
                RecipeIngredient(
                    name = "Olive Oil & Lemon",
                    category = FoodCategory.SAUCES_CONDIMENTS,
                    grams = 10.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 600.0, 0.0, 67.0, 9.0, 0.0, 2.0, 0.5, 0.0, 0.1)
                )
            )
        ),
        SuggestedRecipe(
            id = "sug_tofu_stirfry",
            title = "Ginger Soy Tofu & Veggie Stir-Fry",
            japaneseTitle = "豆腐と野菜の生姜炒め",
            matchCategories = listOf(FoodCategory.TOFU_SOY, FoodCategory.PRODUCE),
            matchKeywords = listOf("tofu", "豆腐", "soy", "大豆"),
            prepMinutes = 15,
            description = "High-protein, low-fat Japanese homestyle stir-fry ideal for fat loss.",
            defaultIngredients = listOf(
                RecipeIngredient(
                    name = "Firm Tofu",
                    category = FoodCategory.TOFU_SOY,
                    grams = 200.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 73.0, 7.0, 4.2, 0.6, 0.0, 1.5, 0.5, 0.4, 0.0)
                ),
                RecipeIngredient(
                    name = "Broccoli & Bell Pepper",
                    category = FoodCategory.PRODUCE,
                    grams = 150.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 32.0, 3.0, 0.4, 0.0, 0.0, 6.0, 2.0, 3.6, 0.0)
                )
            )
        )
    )

    fun suggestRecipesFor(product: ScannedProduct): List<SuggestedRecipe> {
        val text = "${product.name} ${product.ingredientsRaw}".lowercase()
        val scored = builtInSuggestions.mapNotNull { recipe ->
            var relevance = 0
            if (product.category in recipe.matchCategories) relevance += 2
            if (recipe.matchKeywords.any { text.contains(it.lowercase()) }) relevance += 3
            if (relevance > 0) recipe to relevance else null
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }

    fun evaluateRecipe(
        recipe: SavedRecipe,
        productsById: Map<String, ScannedProduct>,
        tdeeProfile: TdeeProfile
    ): RecipeNutritionTotals {
        var totalCal = 0.0
        var totalProtein = 0.0
        var totalFat = 0.0
        var totalSatFat = 0.0
        var totalCarbs = 0.0
        var totalFiber = 0.0
        var totalSalt = 0.0

        val servings = recipe.servings.coerceAtLeast(1).toDouble()
        val contributions = mutableListOf<IngredientContribution>()

        for (ing in recipe.ingredients) {
            val linked = ing.linkedProductId?.let { productsById[it] }
            val per100 = linked?.nutrition?.per100g() ?: ing.fallbackPer100g.per100g()
            val scaled = per100.scaledForGrams(ing.grams)
            totalCal += scaled.caloriesKcal
            totalProtein += scaled.proteinG
            totalFat += scaled.fatG
            totalSatFat += scaled.saturatedFatG ?: 0.0
            totalCarbs += scaled.carbsG
            totalFiber += scaled.fiberG ?: 0.0
            totalSalt += scaled.saltG

            contributions.add(
                IngredientContribution(
                    name = ing.name,
                    grams = ing.grams / servings,
                    caloriesKcal = scaled.caloriesKcal / servings,
                    proteinG = scaled.proteinG / servings,
                    fatG = scaled.fatG / servings,
                    fiberG = (scaled.fiberG ?: 0.0) / servings,
                    saltG = scaled.saltG / servings,
                    linkedProductName = linked?.name
                )
            )
        }

        val calPerServing = totalCal / servings
        val mealTarget = tdeeProfile.mealTargetKcal
        val minTarget = tdeeProfile.mealTargetMinKcal
        val maxTarget = tdeeProfile.mealTargetMaxKcal

        val status = when {
            calPerServing < minTarget -> CalorieStatus.UNDER
            calPerServing > maxTarget -> CalorieStatus.OVER
            else -> CalorieStatus.NORMAL
        }

        return RecipeNutritionTotals(
            perServingCalories = calPerServing,
            perServingProteinG = totalProtein / servings,
            perServingFatG = totalFat / servings,
            perServingSatFatG = totalSatFat / servings,
            perServingCarbsG = totalCarbs / servings,
            perServingFiberG = totalFiber / servings,
            perServingSaltG = totalSalt / servings,
            status = status,
            mealTargetKcal = mealTarget,
            mealTargetMinKcal = minTarget,
            mealTargetMaxKcal = maxTarget,
            calorieDeltaFromTarget = calPerServing - mealTarget,
            contributions = contributions.sortedByDescending { it.caloriesKcal }
        )
    }

    fun compareRecipeSwaps(
        scannedProduct: ScannedProduct,
        savedRecipes: List<SavedRecipe>,
        productsById: Map<String, ScannedProduct>,
        tdeeProfile: TdeeProfile
    ): List<RecipeSwapComparison> {
        val results = mutableListOf<RecipeSwapComparison>()
        val extendedMap = productsById + (scannedProduct.id to scannedProduct)

        for (recipe in savedRecipes) {
            val matchIndex = recipe.ingredients.indexOfFirst { ing ->
                ing.category == scannedProduct.category && ing.linkedProductId != scannedProduct.id
            }
            if (matchIndex == -1) continue

            val oldTotals = evaluateRecipe(recipe, productsById, tdeeProfile)
            val replacedIng = recipe.ingredients[matchIndex]
            val swappedIngredients = recipe.ingredients.toMutableList().apply {
                this[matchIndex] = replacedIng.copy(
                    linkedProductId = scannedProduct.id,
                    fallbackPer100g = scannedProduct.nutrition.per100g()
                )
            }
            val swappedRecipe = recipe.copy(ingredients = swappedIngredients)
            val newTotals = evaluateRecipe(swappedRecipe, extendedMap, tdeeProfile)

            val calDelta = newTotals.perServingCalories - oldTotals.perServingCalories
            val fiberDelta = newTotals.perServingFiberG - oldTotals.perServingFiberG
            val proteinDelta = newTotals.perServingProteinG - oldTotals.perServingProteinG
            val saltDelta = newTotals.perServingSaltG - oldTotals.perServingSaltG

            val oldDist = abs(oldTotals.perServingCalories - tdeeProfile.mealTargetKcal)
            val newDist = abs(newTotals.perServingCalories - tdeeProfile.mealTargetKcal)

            val improvesTdee = when (tdeeProfile.dietGoal) {
                DietGoal.FAT_LOSS, DietGoal.MILD_CUT ->
                    newDist < oldDist || (oldTotals.status == CalorieStatus.OVER && calDelta < -5.0)
                DietGoal.LEAN_BULK ->
                    newDist < oldDist || (oldTotals.status == CalorieStatus.UNDER && calDelta > 5.0)
                DietGoal.MAINTAIN ->
                    newDist <= oldDist
            }

            val calSign = if (calDelta >= 0) "+" else ""
            val verdictText = when {
                improvesTdee && calDelta < -5.0 ->
                    "Improves calories (${calSign}${calDelta.roundToInt()} kcal) toward ${tdeeProfile.mealTargetKcal.roundToInt()} kcal target"
                improvesTdee && calDelta > 5.0 ->
                    "Closer to target (${calSign}${calDelta.roundToInt()} kcal vs ${tdeeProfile.mealTargetKcal.roundToInt()} kcal)"
                abs(calDelta) <= 5.0 && (fiberDelta >= 1.0 || proteinDelta >= 1.5 || saltDelta <= -0.2) ->
                    "Same calories, better macros (${if (fiberDelta >= 1.0) "+${String.format("%.1f", fiberDelta)}g fiber" else if (proteinDelta >= 1.5) "+${String.format("%.1f", proteinDelta)}g protein" else "${String.format("%.1f", saltDelta)}g salt"})"
                else ->
                    "Moves ${calSign}${calDelta.roundToInt()} kcal away from ${tdeeProfile.mealTargetKcal.roundToInt()} kcal target"
            }

            results.add(
                RecipeSwapComparison(
                    recipeId = recipe.id,
                    recipeTitle = recipe.title,
                    replacedIngredientName = replacedIng.name,
                    previousTotals = oldTotals,
                    swappedTotals = newTotals,
                    calorieDeltaKcal = calDelta,
                    fiberDeltaG = fiberDelta,
                    proteinDeltaG = proteinDelta,
                    saltDeltaG = saltDelta,
                    improvesTdeeGoal = improvesTdee,
                    summary = verdictText
                )
            )
        }
        return results
    }
}
