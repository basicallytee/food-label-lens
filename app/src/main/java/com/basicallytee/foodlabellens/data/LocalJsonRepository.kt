package com.basicallytee.foodlabellens.data

import android.content.Context
import android.net.Uri
import com.basicallytee.foodlabellens.model.ActivityLevel
import com.basicallytee.foodlabellens.model.AppDataSnapshot
import com.basicallytee.foodlabellens.model.DietGoal
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.NutritionFacts
import com.basicallytee.foodlabellens.model.RecipeIngredient
import com.basicallytee.foodlabellens.model.SavedRecipe
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.model.TdeeProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * 100% offline local JSON persistence for scanned products, saved recipes, TDEE profile,
 * and local copies of captured product/recipe images.
 */
class LocalJsonRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val dataFile: File
        get() = File(context.filesDir, "food_label_lens_data.json")

    private val imagesDir: File
        get() = File(context.filesDir, "images").apply { if (!exists()) mkdirs() }

    fun loadSnapshot(): AppDataSnapshot {
        if (!dataFile.exists()) {
            val seeded = createStarterSnapshot()
            saveSnapshot(seeded)
            return seeded
        }
        return runCatching {
            json.decodeFromString<AppDataSnapshot>(dataFile.readText())
        }.getOrElse {
            createStarterSnapshot()
        }
    }

    fun saveSnapshot(snapshot: AppDataSnapshot) {
        dataFile.writeText(json.encodeToString(snapshot))
    }

    fun exportToJsonString(snapshot: AppDataSnapshot): String =
        json.encodeToString(snapshot)

    /**
     * Imports either a full AppDataSnapshot JSON OR a JSON array of SavedRecipe objects
     * (so users can upload past recipes JSON files directly).
     */
    fun importFromJsonString(rawJson: String, current: AppDataSnapshot): Result<AppDataSnapshot> = runCatching {
        val trimmed = rawJson.trim()
        if (trimmed.startsWith("[")) {
            val importedRecipes = json.decodeFromString<List<SavedRecipe>>(trimmed)
            val merged = (current.recipes + importedRecipes).distinctBy { it.id }
            current.copy(recipes = merged)
        } else {
            val imported = json.decodeFromString<AppDataSnapshot>(trimmed)
            current.copy(
                tdeeProfile = imported.tdeeProfile,
                products = (current.products + imported.products).distinctBy { it.id },
                recipes = (current.recipes + imported.recipes).distinctBy { it.id }
            )
        }
    }

    /**
     * Copies a camera/gallery URI into app-private `files/images/` so local JSON records
     * permanently retain a valid local image path offline.
     */
    fun persistImageUri(uri: Uri, prefix: String): String? = runCatching {
        val outFile = File(imagesDir, "${prefix}_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        outFile.absolutePath
    }.getOrNull()

    fun createTempCameraImageFile(prefix: String): File {
        val dir = File(context.cacheDir, "captures").apply { if (!exists()) mkdirs() }
        return File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
    }

    private fun createStarterSnapshot(): AppDataSnapshot {
        val sampleHam = ScannedProduct(
            id = "sample_ham_1",
            name = "特選ロースハム (Standard Loin Ham)",
            category = FoodCategory.HAM_DELI,
            nutrition = NutritionFacts(
                servingSizeGrams = 100.0,
                servingLabel = "100g",
                caloriesKcal = 148.0,
                proteinG = 16.2,
                fatG = 7.8,
                saturatedFatG = 2.9,
                transFatG = 0.0,
                carbsG = 3.2,
                sugarG = 2.5,
                fiberG = 0.0,
                saltG = 2.5
            ),
            ingredientsRaw = "豚ロース肉, 糖類(水あめ, 砂糖), 食塩 / リン酸塩(Na), 調味料(アミノ酸), 酸化防止剤(ビタミンC), 発色剤(亜硝酸Na)",
            detectedAdditives = listOf("リン酸塩(Na)", "調味料(アミノ酸)", "酸化防止剤(ビタミンC)", "発色剤(亜硝酸Na)"),
            detectedFatSources = listOf("Pork Fat / Lard (Saturated)"),
            isCurrentStaple = true
        )

        val sampleSpaghetti = ScannedProduct(
            id = "sample_pasta_1",
            name = "標準スパゲッティ 1.6mm (Regular Spaghetti)",
            category = FoodCategory.PASTA_NOODLES,
            nutrition = NutritionFacts(
                servingSizeGrams = 100.0,
                servingLabel = "100g",
                caloriesKcal = 362.0,
                proteinG = 12.0,
                fatG = 2.0,
                saturatedFatG = 0.4,
                transFatG = 0.0,
                carbsG = 74.0,
                sugarG = 71.0,
                fiberG = 3.0,
                saltG = 0.0
            ),
            ingredientsRaw = "デュラム小麦のセモリナ",
            detectedAdditives = emptyList(),
            detectedFatSources = emptyList(),
            isCurrentStaple = true
        )

        val sampleAglioOlio = SavedRecipe(
            id = "sample_recipe_aglio_olio",
            title = "Aglio e Olio (ペペロンチーノ)",
            servings = 1,
            ingredients = listOf(
                RecipeIngredient(
                    name = "Spaghetti 1.6mm (dry)",
                    category = FoodCategory.PASTA_NOODLES,
                    grams = 120.0,
                    linkedProductId = sampleSpaghetti.id,
                    fallbackPer100g = sampleSpaghetti.nutrition
                ),
                RecipeIngredient(
                    name = "Extra Virgin Olive Oil",
                    category = FoodCategory.SAUCES_CONDIMENTS,
                    grams = 18.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 884.0, 0.0, 100.0, 14.0, 0.0, 0.0, 0.0, 0.0, 0.0)
                ),
                RecipeIngredient(
                    name = "Garlic & Red Chili",
                    category = FoodCategory.PRODUCE,
                    grams = 12.0,
                    fallbackPer100g = NutritionFacts(100.0, "100g", 130.0, 6.0, 0.5, 0.1, 0.0, 28.0, 1.0, 2.1, 0.0)
                )
            ),
            notes = "Cooked with regular 1.6mm spaghetti. Scan another pasta to compare!"
        )

        return AppDataSnapshot(
            schemaVersion = 1,
            tdeeProfile = TdeeProfile(
                bmrKcal = 1653.5,
                activityLevel = ActivityLevel.LIGHT,
                dietGoal = DietGoal.MILD_CUT,
                mealsPerDay = 3
            ),
            products = listOf(sampleHam, sampleSpaghetti),
            recipes = listOf(sampleAglioOlio)
        )
    }
}
