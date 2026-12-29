package com.basicallytee.foodlabellens

import com.basicallytee.foodlabellens.engine.NutritionScoringEngine
import com.basicallytee.foodlabellens.engine.RecipeAndTdeeEngine
import com.basicallytee.foodlabellens.model.ActivityLevel
import com.basicallytee.foodlabellens.model.ComparisonVerdict
import com.basicallytee.foodlabellens.model.DietGoal
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.NutritionFacts
import com.basicallytee.foodlabellens.model.ProcessingLevel
import com.basicallytee.foodlabellens.model.RecipeIngredient
import com.basicallytee.foodlabellens.model.SavedRecipe
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.model.TdeeProfile
import com.basicallytee.foodlabellens.parser.NutritionLabelParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodLabelLensUnitTest {

    @Test
    fun parsesJapaneseNutritionLabelWithFullWidthDigitsAndAdditives() {
        val front = "特選 ロースハム スライス"
        val label = """
            栄養成分表示 １枚（１８ｇ）当たり
            エネルギー ２７ｋｃａｌ
            たんぱく質 ２．９ｇ
            脂質 １．４ｇ
            炭水化物 ０．６ｇ
            食塩相当量 ０．４５ｇ
            原材料名：豚ロース肉、糖類、食塩／リン酸塩（Ｎａ）、発色剤（亜硝酸Ｎａ）、調味料（アミノ酸）
        """.trimIndent()

        val parsed = NutritionLabelParser.parseTwoImages(front, label)
        assertEquals(FoodCategory.HAM_DELI, parsed.category)
        assertEquals(18.0, parsed.nutrition.servingSizeGrams, 0.01)
        assertEquals(27.0, parsed.nutrition.caloriesKcal, 0.01)
        assertEquals(0.45, parsed.nutrition.saltG, 0.01)
        assertTrue(parsed.detectedAdditives.any { it.contains("亜硝酸") })

        val per100 = parsed.nutrition.per100g()
        assertEquals(150.0, per100.caloriesKcal, 0.5)
        assertEquals(2.5, per100.saltG, 0.05)
    }

    @Test
    fun ranksUncuredReducedSaltHamBetterThanStandardHam() {
        val standardHam = ScannedProduct(
            id = "ham_base",
            name = "Standard Loin Ham",
            category = FoodCategory.HAM_DELI,
            nutrition = NutritionFacts(100.0, "100g", 150.0, 16.0, 8.0, 3.0, 0.0, 3.0, 2.0, 0.0, 2.5),
            ingredientsRaw = "豚ロース肉, 食塩 / リン酸塩(Na), 発色剤(亜硝酸Na), 調味料(アミノ酸)",
            detectedAdditives = listOf("リン酸塩(Na)", "発色剤(亜硝酸Na)", "調味料(アミノ酸)"),
            isCurrentStaple = true
        )
        val betterHam = ScannedProduct(
            id = "ham_new",
            name = "Uncured Reduced-Salt Ham",
            category = FoodCategory.HAM_DELI,
            nutrition = NutritionFacts(100.0, "100g", 112.0, 18.5, 3.0, 1.0, 0.0, 1.8, 0.8, 0.2, 1.2),
            ingredientsRaw = "豚ロース肉(国産), 食塩, 香辛料",
            detectedAdditives = emptyList(),
            isCurrentStaple = false
        )

        val stdAssess = NutritionScoringEngine.assess(standardHam)
        val newAssess = NutritionScoringEngine.assess(betterHam)
        assertEquals(ProcessingLevel.ULTRA_PROCESSED, stdAssess.processingLevel)
        assertTrue(newAssess.score > stdAssess.score)

        val comparison = NutritionScoringEngine.compareWithCategory(betterHam, listOf(standardHam))
        assertNotNull(comparison)
        assertEquals(ComparisonVerdict.BETTER, comparison!!.verdict)
        assertEquals(1, comparison.rankInCategory)
        assertTrue(comparison.saltDeltaPer100g < 0)
    }

    @Test
    fun suggestsPastaRecipesAndEvaluatesAglioOlioSwapAgainstTdee() {
        val regularPasta = ScannedProduct(
            id = "pasta_reg",
            name = "Regular Spaghetti",
            category = FoodCategory.PASTA_NOODLES,
            nutrition = NutritionFacts(100.0, "100g", 362.0, 12.0, 2.0, 0.4, 0.0, 74.0, 2.5, 3.0, 0.0),
            isCurrentStaple = true
        )
        val wholeWheatPasta = ScannedProduct(
            id = "pasta_ww",
            name = "全粒粉スパゲッティ",
            category = FoodCategory.PASTA_NOODLES,
            nutrition = NutritionFacts(100.0, "100g", 320.0, 14.5, 2.2, 0.4, 0.0, 66.0, 2.0, 11.0, 0.0)
        )

        val suggestions = RecipeAndTdeeEngine.suggestRecipesFor(wholeWheatPasta)
        assertTrue(suggestions.any { it.title.contains("Aglio e Olio", ignoreCase = true) })

        val tdee = TdeeProfile(
            bmrKcal = 1653.5,
            activityLevel = ActivityLevel.LIGHT,
            dietGoal = DietGoal.MILD_CUT,
            mealsPerDay = 3
        )
        // BMR 1653.5 * 1.375 = 2273.56; - 250 = 2023.56; / 3 = ~674.5 kcal/meal
        assertEquals(2273.56, tdee.tdeeKcal, 0.2)

        val pastAglioOlio = SavedRecipe(
            id = "rec_1",
            title = "Aglio e Olio",
            servings = 1,
            ingredients = listOf(
                RecipeIngredient("Spaghetti", FoodCategory.PASTA_NOODLES, 150.0, regularPasta.id, regularPasta.nutrition),
                RecipeIngredient("Olive Oil", FoodCategory.SAUCES_CONDIMENTS, 30.0, null, NutritionFacts(100.0, "100g", 884.0, 0.0, 100.0, 14.0, 0.0, 0.0, 0.0, 0.0, 0.0))
            )
        )

        val swaps = RecipeAndTdeeEngine.compareRecipeSwaps(
            scannedProduct = wholeWheatPasta,
            savedRecipes = listOf(pastAglioOlio),
            productsById = mapOf(regularPasta.id to regularPasta),
            tdeeProfile = tdee
        )
        assertEquals(1, swaps.size)
        val swap = swaps.first()
        assertTrue(swap.calorieDeltaKcal < -50.0)
        assertTrue(swap.fiberDeltaG > 10.0)
        assertTrue(swap.improvesTdeeGoal)
    }

    @Test
    fun ldlAndHighFiberFocusAdjustsScoreAndPopulatesBreakdownFactors() {
        val highSatFood = ScannedProduct(
            id = "fatty_ham",
            name = "Fatty Processed Ham",
            category = FoodCategory.HAM_DELI,
            nutrition = NutritionFacts(100.0, "100g", 220.0, 14.0, 16.0, 6.5, 0.0, 2.0, 1.0, 0.0, 2.2),
            ingredientsRaw = "豚肉 / 発色剤(亜硝酸Na), リン酸塩(Na)",
            detectedAdditives = listOf("発色剤(亜硝酸Na)", "リン酸塩(Na)")
        )

        val defaultAssess = NutritionScoringEngine.assess(highSatFood)
        val ldlAssess = NutritionScoringEngine.assess(
            highSatFood,
            listOf(
                com.basicallytee.foodlabellens.model.HealthFocus.LDL_MANAGEMENT,
                com.basicallytee.foodlabellens.model.HealthFocus.HIGH_FIBER
            )
        )

        assertTrue(ldlAssess.score < defaultAssess.score)
        assertTrue(ldlAssess.scoreFactors.isNotEmpty())
        assertTrue(ldlAssess.processingTriggers.any { it.contains("亜硝酸") })
        assertTrue(ldlAssess.dietChecks.any { !it.passed })
    }
}
