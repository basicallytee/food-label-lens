package com.basicallytee.foodlabellens.model

import kotlinx.serialization.Serializable

@Serializable
enum class FoodCategory(
    val displayName: String,
    val japaneseName: String
) {
    HAM_DELI("Ham & Deli Meat", "ハム・ソーセージ・加工肉"),
    PASTA_NOODLES("Pasta & Noodles", "パスタ・麺類"),
    BREAD_BAKERY("Bread & Bakery", "パン・ベーカリー"),
    DAIRY_EGGS("Dairy & Eggs", "乳製品・卵"),
    TOFU_SOY("Tofu & Soy", "豆腐・納豆・大豆製品"),
    MEAT_FISH("Meat & Fish", "精肉・魚介"),
    SNACKS_SWEETS("Snacks & Sweets", "お菓子・スナック"),
    BEVERAGES("Beverages", "飲料"),
    SAUCES_CONDIMENTS("Sauces & Condiments", "調味料・ソース"),
    PRODUCE("Fruits & Vegetables", "野菜・果物"),
    GENERAL("General Food", "その他食品")
}

@Serializable
data class NutritionFacts(
    val servingSizeGrams: Double = 100.0,
    val servingLabel: String = "100g",
    val caloriesKcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val fatG: Double = 0.0,
    val saturatedFatG: Double? = null,
    val transFatG: Double? = null,
    val carbsG: Double = 0.0,
    val sugarG: Double? = null,
    val fiberG: Double? = null,
    val saltG: Double = 0.0
) {
    fun per100g(): NutritionFacts {
        val base = if (servingSizeGrams > 0.0) servingSizeGrams else 100.0
        val factor = 100.0 / base
        return NutritionFacts(
            servingSizeGrams = 100.0,
            servingLabel = "100g",
            caloriesKcal = caloriesKcal * factor,
            proteinG = proteinG * factor,
            fatG = fatG * factor,
            saturatedFatG = saturatedFatG?.times(factor),
            transFatG = transFatG?.times(factor),
            carbsG = carbsG * factor,
            sugarG = sugarG?.times(factor),
            fiberG = fiberG?.times(factor),
            saltG = saltG * factor
        )
    }

    fun scaledForGrams(grams: Double): NutritionFacts {
        val base = if (servingSizeGrams > 0.0) servingSizeGrams else 100.0
        val factor = grams / base
        return NutritionFacts(
            servingSizeGrams = grams,
            servingLabel = "${grams.toInt()}g",
            caloriesKcal = caloriesKcal * factor,
            proteinG = proteinG * factor,
            fatG = fatG * factor,
            saturatedFatG = saturatedFatG?.times(factor),
            transFatG = transFatG?.times(factor),
            carbsG = carbsG * factor,
            sugarG = sugarG?.times(factor),
            fiberG = fiberG?.times(factor),
            saltG = saltG * factor
        )
    }
}

@Serializable
enum class HealthFocus(
    val label: String,
    val shortHint: String
) {
    LDL_MANAGEMENT("LDL Management", "Low sat/trans fat, high soluble fiber"),
    HIGH_FIBER("High Fiber", "Prioritize >= 5g fiber / 100g"),
    LOW_SODIUM("Low Sodium", "Stricter salt cap (< 1.0g / 100g)"),
    HIGH_PROTEIN("High Protein", "Boost protein-to-calorie ratio")
}

@Serializable
enum class HealthGrade(val label: String) {
    A("A"),
    B("B"),
    C("C"),
    D("D"),
    F("F")
}

@Serializable
enum class SaltLevel(val label: String) {
    LOW("Low Salt"),
    MODERATE("Moderate Salt"),
    HIGH("High Salt")
}

@Serializable
enum class FiberLevel(val label: String) {
    HIGH("High Fiber"),
    MODERATE("Moderate Fiber"),
    LOW("Low Fiber"),
    UNLISTED("Unlisted")
}

@Serializable
enum class FatQuality(val label: String) {
    HEALTHY("Healthy Fats"),
    BALANCED("Balanced Fat"),
    SATURATED_HEAVY("High Sat. Fat"),
    TRANS_FAT_WARNING("Trans / Industrial")
}

@Serializable
enum class ProcessingLevel(val novaGroup: Int, val label: String) {
    UNPROCESSED(1, "Whole Food"),
    MINIMALLY_PROCESSED(2, "Minimally Processed"),
    PROCESSED(3, "Processed"),
    ULTRA_PROCESSED(4, "Ultra-Processed")
}

@Serializable
enum class DietSuitability(val label: String) {
    GREAT_FOR_DIET("Fits Plan"),
    MODERATE("Moderate Fit"),
    NOT_IDEAL("Not Ideal")
}

@Serializable
data class ScoreFactor(
    val label: String,
    val valueText: String,
    val pointsDelta: Int,
    val isPositive: Boolean,
    val isNeutral: Boolean = false
)

@Serializable
data class DietCheckItem(
    val label: String,
    val passed: Boolean
)

@Serializable
data class NutritionAssessment(
    val score: Int, // 0..100
    val grade: HealthGrade,
    val saltLevel: SaltLevel,
    val fiberLevel: FiberLevel,
    val fatQuality: FatQuality,
    val processingLevel: ProcessingLevel,
    val processingTriggers: List<String> = emptyList(),
    val dietSuitability: DietSuitability,
    val scoreFactors: List<ScoreFactor> = emptyList(),
    val dietChecks: List<DietCheckItem> = emptyList(),
    val highlights: List<String>,
    val warnings: List<String>
)

@Serializable
data class ScannedProduct(
    val id: String,
    val name: String,
    val category: FoodCategory,
    val nutrition: NutritionFacts,
    val ingredientsRaw: String = "",
    val detectedAdditives: List<String> = emptyList(),
    val detectedFatSources: List<String> = emptyList(),
    val frontImagePath: String? = null,
    val labelImagePath: String? = null,
    val isCurrentStaple: Boolean = false,
    val scannedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
enum class ComparisonVerdict(val label: String) {
    BETTER("Better Choice"),
    SIMILAR("Similar"),
    WORSE("Worse Choice")
}

@Serializable
data class ProductComparison(
    val candidateId: String,
    val baselineId: String,
    val baselineName: String,
    val verdict: ComparisonVerdict,
    val rankInCategory: Int,
    val totalInCategory: Int,
    val scoreDelta: Int,
    val caloriesDeltaPer100g: Double,
    val saltDeltaPer100g: Double,
    val fiberDeltaPer100g: Double,
    val proteinDeltaPer100g: Double,
    val fatDeltaPer100g: Double,
    val processingComparison: String,
    val reasons: List<String>
)

@Serializable
data class RecipeIngredient(
    val name: String,
    val category: FoodCategory,
    val grams: Double,
    val linkedProductId: String? = null,
    val fallbackPer100g: NutritionFacts = NutritionFacts()
)

@Serializable
data class SavedRecipe(
    val id: String,
    val title: String,
    val servings: Int = 1,
    val ingredients: List<RecipeIngredient>,
    val notes: String = "",
    val imagePath: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class SuggestedRecipe(
    val id: String,
    val title: String,
    val japaneseTitle: String,
    val matchCategories: List<FoodCategory>,
    val matchKeywords: List<String>,
    val prepMinutes: Int,
    val description: String,
    val defaultIngredients: List<RecipeIngredient>
)

@Serializable
enum class ActivityLevel(val label: String, val multiplier: Double) {
    SEDENTARY("Sedentary (desk job)", 1.2),
    LIGHT("Light (1-3 workouts/wk)", 1.375),
    MODERATE("Moderate (3-5 workouts/wk)", 1.55),
    ACTIVE("Active (6-7 workouts/wk)", 1.725),
    VERY_ACTIVE("Very Active (physical job/2x)", 1.9)
}

@Serializable
enum class DietGoal(val label: String, val dailyOffsetKcal: Double) {
    FAT_LOSS("Fat Loss (-400 kcal)", -400.0),
    MILD_CUT("Mild Cut (-250 kcal)", -250.0),
    MAINTAIN("Maintain Weight", 0.0),
    LEAN_BULK("Lean Bulk (+250 kcal)", 250.0)
}

@Serializable
data class TdeeProfile(
    val bmrKcal: Double = 1653.5,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val dietGoal: DietGoal = DietGoal.MILD_CUT,
    val mealsPerDay: Int = 3,
    val healthFocuses: List<HealthFocus> = emptyList()
) {
    val tdeeKcal: Double
        get() = bmrKcal * activityLevel.multiplier

    val dailyTargetKcal: Double
        get() = (tdeeKcal + dietGoal.dailyOffsetKcal).coerceAtLeast(1200.0)

    val mealTargetKcal: Double
        get() = dailyTargetKcal / mealsPerDay.coerceAtLeast(1)

    val mealTargetMinKcal: Double
        get() = mealTargetKcal * 0.85

    val mealTargetMaxKcal: Double
        get() = mealTargetKcal * 1.15
}

@Serializable
enum class CalorieStatus(val label: String) {
    UNDER("Under Target"),
    NORMAL("On Target"),
    OVER("Over Target")
}

@Serializable
data class IngredientContribution(
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val fiberG: Double,
    val saltG: Double,
    val linkedProductName: String? = null
)

@Serializable
data class RecipeNutritionTotals(
    val perServingCalories: Double,
    val perServingProteinG: Double,
    val perServingFatG: Double,
    val perServingSatFatG: Double,
    val perServingCarbsG: Double,
    val perServingFiberG: Double,
    val perServingSaltG: Double,
    val status: CalorieStatus,
    val mealTargetKcal: Double,
    val mealTargetMinKcal: Double,
    val mealTargetMaxKcal: Double,
    val calorieDeltaFromTarget: Double,
    val contributions: List<IngredientContribution> = emptyList()
)

@Serializable
data class RecipeSwapComparison(
    val recipeId: String,
    val recipeTitle: String,
    val replacedIngredientName: String,
    val previousTotals: RecipeNutritionTotals,
    val swappedTotals: RecipeNutritionTotals,
    val calorieDeltaKcal: Double,
    val fiberDeltaG: Double,
    val proteinDeltaG: Double,
    val saltDeltaG: Double,
    val improvesTdeeGoal: Boolean,
    val summary: String
)

@Serializable
data class AppDataSnapshot(
    val schemaVersion: Int = 1,
    val tdeeProfile: TdeeProfile = TdeeProfile(),
    val products: List<ScannedProduct> = emptyList(),
    val recipes: List<SavedRecipe> = emptyList()
)
