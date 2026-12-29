package com.basicallytee.foodlabellens.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.basicallytee.foodlabellens.data.LocalJsonRepository
import com.basicallytee.foodlabellens.engine.NutritionScoringEngine
import com.basicallytee.foodlabellens.engine.RecipeAndTdeeEngine
import com.basicallytee.foodlabellens.model.ActivityLevel
import com.basicallytee.foodlabellens.model.AppDataSnapshot
import com.basicallytee.foodlabellens.model.DietGoal
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.HealthFocus
import com.basicallytee.foodlabellens.model.NutritionAssessment
import com.basicallytee.foodlabellens.model.NutritionFacts
import com.basicallytee.foodlabellens.model.ProductComparison
import com.basicallytee.foodlabellens.model.RecipeIngredient
import com.basicallytee.foodlabellens.model.RecipeSwapComparison
import com.basicallytee.foodlabellens.model.SavedRecipe
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.model.SuggestedRecipe
import com.basicallytee.foodlabellens.model.TdeeProfile
import com.basicallytee.foodlabellens.ocr.JapaneseLabelOcr
import com.basicallytee.foodlabellens.parser.NutritionLabelParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ScanDraftState(
    val frontImageUri: Uri? = null,
    val labelImageUri: Uri? = null,
    val frontOcrText: String = "",
    val labelOcrText: String = "",
    val isScanning: Boolean = false,
    val errorMessage: String? = null,
    val draftProduct: ScannedProduct? = null,
    val assessment: NutritionAssessment? = null,
    val comparison: ProductComparison? = null,
    val suggestedRecipes: List<SuggestedRecipe> = emptyList(),
    val recipeSwaps: List<RecipeSwapComparison> = emptyList()
)

data class AppUiState(
    val snapshot: AppDataSnapshot = AppDataSnapshot(),
    val scanDraft: ScanDraftState = ScanDraftState(),
    val statusBanner: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LocalJsonRepository(application)
    private val ocr = JapaneseLabelOcr(application)

    private val _uiState = MutableStateFlow(AppUiState(snapshot = repository.loadSnapshot()))
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun createTempCameraFile(prefix: String): File = repository.createTempCameraImageFile(prefix)

    fun setFrontImage(uri: Uri) {
        _uiState.update { state ->
            state.copy(scanDraft = state.scanDraft.copy(frontImageUri = uri, errorMessage = null))
        }
    }

    fun setLabelImage(uri: Uri) {
        _uiState.update { state ->
            state.copy(scanDraft = state.scanDraft.copy(labelImageUri = uri, errorMessage = null))
        }
    }

    fun runOfflineScan() {
        val draft = _uiState.value.scanDraft
        if (draft.labelImageUri == null && draft.frontImageUri == null) {
            _uiState.update {
                it.copy(scanDraft = it.scanDraft.copy(errorMessage = "Please capture or pick at least the Nutrition Label image."))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(scanDraft = it.scanDraft.copy(isScanning = true, errorMessage = null))
            }

            val frontText = draft.frontImageUri?.let { uri ->
                ocr.recognizeText(uri).getOrDefault("")
            } ?: ""

            val labelText = draft.labelImageUri?.let { uri ->
                ocr.recognizeText(uri).getOrDefault("")
            } ?: ""

            val frontSavedPath = withContext(Dispatchers.IO) {
                draft.frontImageUri?.let { repository.persistImageUri(it, "front") }
            }
            val labelSavedPath = withContext(Dispatchers.IO) {
                draft.labelImageUri?.let { repository.persistImageUri(it, "label") }
            }

            val parsed = NutritionLabelParser.parseTwoImages(frontText, labelText)
            val candidate = ScannedProduct(
                id = UUID.randomUUID().toString(),
                name = parsed.suggestedName,
                category = parsed.category,
                nutrition = parsed.nutrition,
                ingredientsRaw = parsed.ingredientsRaw,
                detectedAdditives = parsed.detectedAdditives,
                detectedFatSources = parsed.detectedFatSources,
                frontImagePath = frontSavedPath,
                labelImagePath = labelSavedPath,
                isCurrentStaple = false
            )

            applyDraftProduct(candidate, frontText, labelText)
        }
    }

    /**
     * Lets the user test the entire pipeline offline with realistic Japanese label text
     * (e.g., an uncured reduced-salt ham or high-fiber whole-wheat spaghetti).
     */
    fun loadDemoJapaneseScan(demoType: String) {
        val (frontText, labelText) = when (demoType) {
            "ham" -> "無塩せき ロースハム 減塩タイプ" to """
                栄養成分表示 (100g当たり)
                エネルギー 112kcal
                たんぱく質 18.4g
                脂質 3.2g
                飽和脂肪酸 1.1g
                炭水化物 1.8g
                食物繊維 0.2g
                食塩相当量 1.3g
                原材料名: 豚ロース肉(国産), 食塩, 砂糖, 香辛料
            """.trimIndent()

            else -> "全粒粉 スパゲッティ 1.6mm 高食物繊維" to """
                栄養成分表示 100g当たり
                エネルギー 332kcal
                たんぱく質 14.2g
                脂質 2.4g
                飽和脂肪酸 0.4g
                炭水化物 69.5g
                糖質 58.5g
                食物繊維 11.0g
                食塩相当量 0.0g
                原材料名: 全粒粉デュラム小麦(イタリア製造)
            """.trimIndent()
        }

        val parsed = NutritionLabelParser.parseTwoImages(frontText, labelText)
        val candidate = ScannedProduct(
            id = UUID.randomUUID().toString(),
            name = parsed.suggestedName,
            category = parsed.category,
            nutrition = parsed.nutrition,
            ingredientsRaw = parsed.ingredientsRaw,
            detectedAdditives = parsed.detectedAdditives,
            detectedFatSources = parsed.detectedFatSources,
            isCurrentStaple = false
        )
        applyDraftProduct(candidate, frontText, labelText)
    }

    fun updateDraftProduct(updated: ScannedProduct) {
        val current = _uiState.value.scanDraft
        applyDraftProduct(updated, current.frontOcrText, current.labelOcrText)
    }

    private fun applyDraftProduct(
        candidate: ScannedProduct,
        frontText: String,
        labelText: String
    ) {
        val snap = _uiState.value.snapshot
        val focuses = snap.tdeeProfile.healthFocuses
        val assessment = NutritionScoringEngine.assess(candidate, focuses)
        val comparison = NutritionScoringEngine.compareWithCategory(candidate, snap.products, focuses)
        val suggestions = RecipeAndTdeeEngine.suggestRecipesFor(candidate)
        val productsById = snap.products.associateBy { it.id }
        val swaps = RecipeAndTdeeEngine.compareRecipeSwaps(
            scannedProduct = candidate,
            savedRecipes = snap.recipes,
            productsById = productsById,
            tdeeProfile = snap.tdeeProfile
        )

        _uiState.update { state ->
            state.copy(
                scanDraft = state.scanDraft.copy(
                    frontOcrText = frontText,
                    labelOcrText = labelText,
                    isScanning = false,
                    errorMessage = null,
                    draftProduct = candidate,
                    assessment = assessment,
                    comparison = comparison,
                    suggestedRecipes = suggestions,
                    recipeSwaps = swaps
                )
            )
        }
    }

    fun saveDraftToPantry(markAsStaple: Boolean) {
        val draft = _uiState.value.scanDraft.draftProduct ?: return
        val toSave = draft.copy(isCurrentStaple = markAsStaple)
        updateSnapshot { snap ->
            val updatedList = snap.products.map { existing ->
                if (markAsStaple && existing.category == toSave.category) {
                    existing.copy(isCurrentStaple = false)
                } else {
                    existing
                }
            } + toSave
            snap.copy(products = updatedList)
        }
        showBanner("Saved \"${toSave.name}\" to Pantry${if (markAsStaple) " as Current Staple" else ""}")
    }

    fun clearScanDraft() {
        _uiState.update { it.copy(scanDraft = ScanDraftState()) }
    }

    fun setProductAsStaple(productId: String) {
        updateSnapshot { snap ->
            val target = snap.products.find { it.id == productId } ?: return@updateSnapshot snap
            snap.copy(
                products = snap.products.map { p ->
                    if (p.category == target.category) {
                        p.copy(isCurrentStaple = p.id == productId)
                    } else {
                        p
                    }
                }
            )
        }
        showBanner("Updated Current Staple for category")
    }

    fun deleteProduct(productId: String) {
        updateSnapshot { snap ->
            snap.copy(products = snap.products.filterNot { it.id == productId })
        }
    }

    fun saveSuggestedRecipeWithProduct(suggested: SuggestedRecipe, product: ScannedProduct?) {
        val ingredients = suggested.defaultIngredients.map { ing ->
            if (product != null && ing.category == product.category) {
                ing.copy(
                    name = product.name,
                    linkedProductId = product.id,
                    fallbackPer100g = product.nutrition.per100g()
                )
            } else {
                ing
            }
        }
        val newRecipe = SavedRecipe(
            id = UUID.randomUUID().toString(),
            title = "${suggested.title} (${suggested.japaneseTitle})",
            servings = 1,
            ingredients = ingredients,
            notes = suggested.description,
            imagePath = product?.frontImagePath
        )
        updateSnapshot { snap ->
            snap.copy(recipes = listOf(newRecipe) + snap.recipes)
        }
        showBanner("Saved recipe \"${suggested.title}\" to local JSON")
    }

    fun addCustomRecipe(
        title: String,
        servings: Int,
        ingredientName: String,
        category: FoodCategory,
        grams: Double,
        caloriesPer100g: Double,
        proteinPer100g: Double,
        fatPer100g: Double,
        carbsPer100g: Double,
        fiberPer100g: Double,
        saltPer100g: Double,
        notes: String
    ) {
        val recipe = SavedRecipe(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "My Recipe" },
            servings = servings.coerceAtLeast(1),
            ingredients = listOf(
                RecipeIngredient(
                    name = ingredientName.ifBlank { "Main Ingredient" },
                    category = category,
                    grams = grams.coerceAtLeast(1.0),
                    fallbackPer100g = NutritionFacts(
                        servingSizeGrams = 100.0,
                        servingLabel = "100g",
                        caloriesKcal = caloriesPer100g,
                        proteinG = proteinPer100g,
                        fatG = fatPer100g,
                        carbsG = carbsPer100g,
                        fiberG = fiberPer100g,
                        saltG = saltPer100g
                    )
                )
            ),
            notes = notes
        )
        updateSnapshot { snap ->
            snap.copy(recipes = listOf(recipe) + snap.recipes)
        }
        showBanner("Saved recipe \"${recipe.title}\"")
    }

    fun deleteRecipe(recipeId: String) {
        updateSnapshot { snap ->
            snap.copy(recipes = snap.recipes.filterNot { it.id == recipeId })
        }
    }

    fun updateTdeeProfile(
        bmrKcal: Double,
        activityLevel: ActivityLevel,
        dietGoal: DietGoal,
        mealsPerDay: Int,
        healthFocuses: List<HealthFocus> = _uiState.value.snapshot.tdeeProfile.healthFocuses
    ) {
        updateSnapshot { snap ->
            snap.copy(
                tdeeProfile = TdeeProfile(
                    bmrKcal = bmrKcal.coerceIn(800.0, 5000.0),
                    activityLevel = activityLevel,
                    dietGoal = dietGoal,
                    mealsPerDay = mealsPerDay.coerceIn(1, 6),
                    healthFocuses = healthFocuses
                )
            )
        }
        // Re-evaluate any active scan draft against new Health Plan
        val draft = _uiState.value.scanDraft.draftProduct
        if (draft != null) {
            applyDraftProduct(draft, _uiState.value.scanDraft.frontOcrText, _uiState.value.scanDraft.labelOcrText)
        }
        showBanner("Saved Health Plan")
    }

    fun exportJsonString(): String = repository.exportToJsonString(_uiState.value.snapshot)

    fun importJsonString(rawJson: String) {
        val result = repository.importFromJsonString(rawJson, _uiState.value.snapshot)
        result.onSuccess { merged ->
            repository.saveSnapshot(merged)
            _uiState.update { it.copy(snapshot = merged) }
            showBanner("Imported JSON successfully (${merged.products.size} products, ${merged.recipes.size} recipes)")
        }.onFailure { err ->
            showBanner("Import failed: ${err.localizedMessage ?: "Invalid JSON"}")
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    private fun updateSnapshot(transform: (AppDataSnapshot) -> AppDataSnapshot) {
        _uiState.update { state ->
            val updated = transform(state.snapshot)
            repository.saveSnapshot(updated)
            state.copy(snapshot = updated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        ocr.close()
    }
}
