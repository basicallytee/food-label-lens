package com.basicallytee.foodlabellens.engine

import com.basicallytee.foodlabellens.model.ComparisonVerdict
import com.basicallytee.foodlabellens.model.DietSuitability
import com.basicallytee.foodlabellens.model.FatQuality
import com.basicallytee.foodlabellens.model.FiberLevel
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.HealthGrade
import com.basicallytee.foodlabellens.model.NutritionAssessment
import com.basicallytee.foodlabellens.model.ProcessingLevel
import com.basicallytee.foodlabellens.model.ProductComparison
import com.basicallytee.foodlabellens.model.SaltLevel
import com.basicallytee.foodlabellens.model.ScannedProduct
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Deterministic 100% offline nutrition scoring and product comparison engine.
 * Normalizes all labels to per-100g before scoring and ranking.
 */
object NutritionScoringEngine {

    private val ultraProcessedMarkers = listOf(
        "亜硝酸", "nitrite", "nitrate", "発色剤", "リン酸塩", "phosphate",
        "ショートニング", "shortening", "マーガリン", "margarine",
        "果糖ぶどう糖液糖", "high fructose", "hfcs",
        "アスパルテーム", "スクラロース", "アセスルファム", "aspartame", "sucralose",
        "着色料", "artificial color", "香料", "artificial flavor", "乳化剤", "emulsifier"
    )

    fun assess(product: ScannedProduct): NutritionAssessment {
        val n = product.nutrition.per100g()
        var score = 70.0
        val highlights = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // 1. Salt assessment (per 100g)
        val saltLevel = when {
            n.saltG <= 0.6 -> {
                score += 8.0
                highlights.add("Low salt (${fmt1(n.saltG)}g / 100g)")
                SaltLevel.LOW
            }
            n.saltG <= 1.5 -> {
                SaltLevel.MODERATE
            }
            else -> {
                val penalty = ((n.saltG - 1.5) * 8.0).coerceIn(6.0, 22.0)
                score -= penalty
                warnings.add("High salt (${fmt1(n.saltG)}g / 100g)")
                SaltLevel.HIGH
            }
        }

        // 2. Dietary fiber assessment (per 100g)
        val fiberLevel = when {
            n.fiberG == null -> FiberLevel.UNLISTED
            n.fiberG >= 5.0 -> {
                score += 12.0
                highlights.add("High fiber (${fmt1(n.fiberG)}g / 100g)")
                FiberLevel.HIGH
            }
            n.fiberG >= 2.5 -> {
                score += 5.0
                highlights.add("Good fiber (${fmt1(n.fiberG)}g / 100g)")
                FiberLevel.MODERATE
            }
            else -> {
                score -= 2.0
                FiberLevel.LOW
            }
        }

        // 3. Fat quality assessment
        val hasTransSource = (n.transFatG != null && n.transFatG > 0.1) ||
            product.detectedFatSources.any { it.contains("Trans", ignoreCase = true) || it.contains("Industrial", ignoreCase = true) }
        val hasSaturatedSource = (n.saturatedFatG != null && n.saturatedFatG >= 5.0) ||
            (n.fatG > 0 && n.saturatedFatG != null && (n.saturatedFatG / n.fatG) >= 0.45) ||
            product.detectedFatSources.any { it.contains("Saturated", ignoreCase = true) }
        val hasHealthyFatSource = product.detectedFatSources.any {
            it.contains("Unsaturated", ignoreCase = true) || it.contains("Omega-3", ignoreCase = true)
        }

        val fatQuality = when {
            hasTransSource -> {
                score -= 18.0
                warnings.add("Contains industrial/trans-risk fats")
                FatQuality.TRANS_FAT_WARNING
            }
            hasSaturatedSource -> {
                score -= 9.0
                warnings.add("High saturated fat profile")
                FatQuality.SATURATED_HEAVY
            }
            hasHealthyFatSource || (n.fatG <= 5.0) -> {
                score += 6.0
                if (hasHealthyFatSource) {
                    highlights.add("Healthy unsaturated fat source")
                } else {
                    highlights.add("Low fat (${fmt1(n.fatG)}g / 100g)")
                }
                FatQuality.HEALTHY
            }
            else -> FatQuality.BALANCED
        }

        // 4. Processing level (NOVA 1-4)
        val ingredientsLower = product.ingredientsRaw.lowercase()
        val hasUltraMarker = product.detectedAdditives.any { add ->
            ultraProcessedMarkers.any { m -> add.lowercase().contains(m.lowercase()) }
        } || ultraProcessedMarkers.any { ingredientsLower.contains(it.lowercase()) }

        val additiveCount = product.detectedAdditives.size
        val processingLevel = when {
            additiveCount >= 3 || hasUltraMarker -> {
                score -= 16.0
                warnings.add("Ultra-processed ($additiveCount additives detected)")
                ProcessingLevel.ULTRA_PROCESSED
            }
            additiveCount in 1..2 || product.category == FoodCategory.HAM_DELI -> {
                score -= 7.0
                if (additiveCount > 0) {
                    warnings.add("Processed ($additiveCount additive${if (additiveCount > 1) "s" else ""})")
                }
                ProcessingLevel.PROCESSED
            }
            product.ingredientsRaw.isNotBlank() && product.ingredientsRaw.split(",", "、").size <= 2 -> {
                score += 10.0
                highlights.add("Minimal / whole ingredients")
                ProcessingLevel.UNPROCESSED
            }
            else -> {
                score += 4.0
                ProcessingLevel.MINIMALLY_PROCESSED
            }
        }

        // 5. Protein & sugar balance
        val proteinCalorieRatio = if (n.caloriesKcal > 0) (n.proteinG * 4.0) / n.caloriesKcal else 0.0
        if (proteinCalorieRatio >= 0.25 && n.proteinG >= 10.0) {
            score += 10.0
            highlights.add("High protein (${fmt1(n.proteinG)}g / 100g)")
        } else if (n.proteinG >= 8.0) {
            score += 4.0
        }

        if (n.sugarG != null && n.sugarG >= 15.0) {
            score -= 10.0
            warnings.add("High sugar (${fmt1(n.sugarG)}g / 100g)")
        }

        val finalScore = score.roundToInt().coerceIn(0, 100)
        val grade = when {
            finalScore >= 85 -> HealthGrade.A
            finalScore >= 72 -> HealthGrade.B
            finalScore >= 58 -> HealthGrade.C
            finalScore >= 42 -> HealthGrade.D
            else -> HealthGrade.F
        }

        // 6. Diet suitability
        val dietSuitability = when {
            finalScore >= 74 &&
                saltLevel != SaltLevel.HIGH &&
                fatQuality != FatQuality.TRANS_FAT_WARNING &&
                (n.caloriesKcal <= 260.0 || proteinCalorieRatio >= 0.22 || fiberLevel == FiberLevel.HIGH) ->
                DietSuitability.GREAT_FOR_DIET

            finalScore >= 52 && fatQuality != FatQuality.TRANS_FAT_WARNING ->
                DietSuitability.MODERATE

            else ->
                DietSuitability.NOT_IDEAL
        }

        return NutritionAssessment(
            score = finalScore,
            grade = grade,
            saltLevel = saltLevel,
            fiberLevel = fiberLevel,
            fatQuality = fatQuality,
            processingLevel = processingLevel,
            dietSuitability = dietSuitability,
            highlights = highlights.distinct().take(4),
            warnings = warnings.distinct().take(4)
        )
    }

    /**
     * Compares a newly scanned product against existing saved products in the same category.
     * Prioritizes the user's marked "Current Staple" item as the baseline.
     */
    fun compareWithCategory(
        candidate: ScannedProduct,
        existingProducts: List<ScannedProduct>
    ): ProductComparison? {
        val peers = existingProducts
            .filter { it.category == candidate.category && it.id != candidate.id }
        if (peers.isEmpty()) return null

        val baseline = peers.firstOrNull { it.isCurrentStaple }
            ?: peers.maxByOrNull { assess(it).score }
            ?: peers.first()

        val candAssess = assess(candidate)
        val baseAssess = assess(baseline)

        val cand100 = candidate.nutrition.per100g()
        val base100 = baseline.nutrition.per100g()

        // Rank candidate among all category items (candidate + peers)
        val allScored = (peers + candidate)
            .map { it.id to assess(it).score }
            .sortedByDescending { it.second }
        val rank = allScored.indexOfFirst { it.first == candidate.id } + 1

        val scoreDelta = candAssess.score - baseAssess.score
        val calDelta = cand100.caloriesKcal - base100.caloriesKcal
        val saltDelta = cand100.saltG - base100.saltG
        val fiberDelta = (cand100.fiberG ?: 0.0) - (base100.fiberG ?: 0.0)
        val proteinDelta = cand100.proteinG - base100.proteinG
        val fatDelta = cand100.fatG - base100.fatG

        val verdict = when {
            scoreDelta >= 4 -> ComparisonVerdict.BETTER
            scoreDelta <= -4 -> ComparisonVerdict.WORSE
            else -> ComparisonVerdict.SIMILAR
        }

        val processingComparison = when {
            candAssess.processingLevel.novaGroup < baseAssess.processingLevel.novaGroup ->
                "Less processed (${candAssess.processingLevel.label} vs ${baseAssess.processingLevel.label})"
            candAssess.processingLevel.novaGroup > baseAssess.processingLevel.novaGroup ->
                "More processed (${candAssess.processingLevel.label} vs ${baseAssess.processingLevel.label})"
            else ->
                "Same processing level (${candAssess.processingLevel.label})"
        }

        val reasons = mutableListOf<String>()
        if (abs(saltDelta) >= 0.15) {
            val dir = if (saltDelta < 0) "Less salt" else "More salt"
            reasons.add("$dir (${signed1(saltDelta)}g / 100g)")
        }
        if (abs(fiberDelta) >= 0.5) {
            val dir = if (fiberDelta > 0) "More fiber" else "Less fiber"
            reasons.add("$dir (${signed1(fiberDelta)}g / 100g)")
        }
        if (abs(proteinDelta) >= 1.0) {
            val dir = if (proteinDelta > 0) "Higher protein" else "Lower protein"
            reasons.add("$dir (${signed1(proteinDelta)}g / 100g)")
        }
        if (abs(calDelta) >= 15.0) {
            val dir = if (calDelta < 0) "Lower calories" else "Higher calories"
            reasons.add("$dir (${signed0(calDelta)} kcal / 100g)")
        }
        if (candAssess.processingLevel.novaGroup != baseAssess.processingLevel.novaGroup) {
            reasons.add(processingComparison)
        }
        if (reasons.isEmpty()) {
            reasons.add("Very similar nutrition profile per 100g")
        }

        return ProductComparison(
            candidateId = candidate.id,
            baselineId = baseline.id,
            baselineName = baseline.name,
            verdict = verdict,
            rankInCategory = rank,
            totalInCategory = allScored.size,
            scoreDelta = scoreDelta,
            caloriesDeltaPer100g = calDelta,
            saltDeltaPer100g = saltDelta,
            fiberDeltaPer100g = fiberDelta,
            proteinDeltaPer100g = proteinDelta,
            fatDeltaPer100g = fatDelta,
            processingComparison = processingComparison,
            reasons = reasons
        )
    }

    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun signed1(v: Double): String = if (v >= 0) "+${fmt1(v)}" else fmt1(v)
    private fun signed0(v: Double): String = if (v >= 0) "+${v.roundToInt()}" else "${v.roundToInt()}"
}
