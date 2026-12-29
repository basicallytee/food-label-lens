package com.basicallytee.foodlabellens.engine

import com.basicallytee.foodlabellens.model.ComparisonVerdict
import com.basicallytee.foodlabellens.model.DietCheckItem
import com.basicallytee.foodlabellens.model.DietSuitability
import com.basicallytee.foodlabellens.model.FatQuality
import com.basicallytee.foodlabellens.model.FiberLevel
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.HealthFocus
import com.basicallytee.foodlabellens.model.HealthGrade
import com.basicallytee.foodlabellens.model.NutritionAssessment
import com.basicallytee.foodlabellens.model.ProcessingLevel
import com.basicallytee.foodlabellens.model.ProductComparison
import com.basicallytee.foodlabellens.model.SaltLevel
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.model.ScoreFactor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Deterministic 100% offline nutrition scoring and product comparison engine.
 * Normalizes all labels to per-100g before scoring and ranking, and produces
 * transparent per-factor point breakdowns + plan fit checks.
 */
object NutritionScoringEngine {

    private val ultraProcessedMarkers = listOf(
        "亜硝酸", "nitrite", "nitrate", "発色剤", "リン酸塩", "phosphate",
        "ショートニング", "shortening", "マーガリン", "margarine",
        "果糖ぶどう糖液糖", "high fructose", "hfcs",
        "アスパルテーム", "スクラロース", "アセスルファム", "aspartame", "sucralose",
        "着色料", "artificial color", "香料", "artificial flavor", "乳化剤", "emulsifier"
    )

    fun assess(
        product: ScannedProduct,
        focuses: List<HealthFocus> = emptyList()
    ): NutritionAssessment {
        val n = product.nutrition.per100g()
        var score = 70.0
        val factors = mutableListOf(
            ScoreFactor(label = "Base Score", valueText = "Start", pointsDelta = 70, isPositive = true, isNeutral = true)
        )
        val highlights = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val dietChecks = mutableListOf<DietCheckItem>()

        val lowSodiumFocus = HealthFocus.LOW_SODIUM in focuses
        val ldlFocus = HealthFocus.LDL_MANAGEMENT in focuses
        val highFiberFocus = HealthFocus.HIGH_FIBER in focuses
        val highProteinFocus = HealthFocus.HIGH_PROTEIN in focuses

        // 1. Salt assessment (per 100g)
        val highSaltThreshold = if (lowSodiumFocus) 1.0 else 1.5
        val saltLevel = when {
            n.saltG <= 0.6 -> {
                val pts = if (lowSodiumFocus) 10 else 8
                score += pts
                factors.add(ScoreFactor("Salt", "${fmt1(n.saltG)}g / 100g", pts, isPositive = true))
                highlights.add("Low salt (${fmt1(n.saltG)}g / 100g)")
                SaltLevel.LOW
            }
            n.saltG <= highSaltThreshold -> {
                factors.add(ScoreFactor("Salt", "${fmt1(n.saltG)}g / 100g", 0, isPositive = true, isNeutral = true))
                SaltLevel.MODERATE
            }
            else -> {
                val basePenalty = ((n.saltG - highSaltThreshold) * (if (lowSodiumFocus) 11.0 else 8.0))
                    .coerceIn(6.0, if (lowSodiumFocus) 26.0 else 22.0)
                    .roundToInt()
                score -= basePenalty
                factors.add(ScoreFactor("Salt", "${fmt1(n.saltG)}g / 100g", -basePenalty, isPositive = false))
                warnings.add("High salt (${fmt1(n.saltG)}g / 100g)")
                SaltLevel.HIGH
            }
        }
        dietChecks.add(
            DietCheckItem(
                label = if (saltLevel != SaltLevel.HIGH) "Salt OK (${fmt1(n.saltG)}g/100g)" else "Salt high (${fmt1(n.saltG)}g > ${fmt1(highSaltThreshold)}g/100g)",
                passed = saltLevel != SaltLevel.HIGH
            )
        )

        // 2. Dietary fiber assessment (per 100g)
        val fiberLevel = when {
            n.fiberG == null -> {
                if (highFiberFocus) {
                    factors.add(ScoreFactor("Fiber", "Not listed", -3, isPositive = false))
                    score -= 3
                } else {
                    factors.add(ScoreFactor("Fiber", "Not listed", 0, isPositive = true, isNeutral = true))
                }
                FiberLevel.UNLISTED
            }
            n.fiberG >= 5.0 -> {
                val pts = if (highFiberFocus || ldlFocus) 15 else 12
                score += pts
                factors.add(ScoreFactor("Fiber", "${fmt1(n.fiberG)}g / 100g", pts, isPositive = true))
                highlights.add("High fiber (${fmt1(n.fiberG)}g / 100g)")
                FiberLevel.HIGH
            }
            n.fiberG >= 2.5 -> {
                val pts = if (highFiberFocus) 7 else 5
                score += pts
                factors.add(ScoreFactor("Fiber", "${fmt1(n.fiberG)}g / 100g", pts, isPositive = true))
                highlights.add("Good fiber (${fmt1(n.fiberG)}g / 100g)")
                FiberLevel.MODERATE
            }
            else -> {
                val pen = if (highFiberFocus) 6 else 2
                score -= pen
                factors.add(ScoreFactor("Fiber", "${fmt1(n.fiberG)}g / 100g", -pen, isPositive = false))
                FiberLevel.LOW
            }
        }
        if (highFiberFocus || ldlFocus) {
            dietChecks.add(
                DietCheckItem(
                    label = if (fiberLevel == FiberLevel.HIGH || fiberLevel == FiberLevel.MODERATE)
                        "Fiber supports plan (${n.fiberG?.let { fmt1(it) } ?: "0"}g/100g)"
                    else
                        "Low fiber (${n.fiberG?.let { fmt1(it) } ?: "0"}g/100g)",
                    passed = fiberLevel == FiberLevel.HIGH || fiberLevel == FiberLevel.MODERATE
                )
            )
        }

        // 3. Fat quality assessment (especially important for LDL Management)
        val satThreshold = if (ldlFocus) 3.0 else 5.0
        val hasTransSource = (n.transFatG != null && n.transFatG > 0.1) ||
            product.detectedFatSources.any { it.contains("Trans", ignoreCase = true) || it.contains("Industrial", ignoreCase = true) }
        val hasSaturatedSource = (n.saturatedFatG != null && n.saturatedFatG >= satThreshold) ||
            (n.fatG > 0 && n.saturatedFatG != null && (n.saturatedFatG / n.fatG) >= (if (ldlFocus) 0.35 else 0.45)) ||
            product.detectedFatSources.any { it.contains("Saturated", ignoreCase = true) }
        val hasHealthyFatSource = product.detectedFatSources.any {
            it.contains("Unsaturated", ignoreCase = true) || it.contains("Omega-3", ignoreCase = true)
        }

        val satValueText = n.saturatedFatG?.let { "Sat ${fmt1(it)}g · Fat ${fmt1(n.fatG)}g" } ?: "Fat ${fmt1(n.fatG)}g"
        val fatQuality = when {
            hasTransSource -> {
                val pen = if (ldlFocus) 24 else 18
                score -= pen
                factors.add(ScoreFactor("Fat Quality", "Trans / industrial", -pen, isPositive = false))
                warnings.add("Contains industrial/trans-risk fats")
                FatQuality.TRANS_FAT_WARNING
            }
            hasSaturatedSource -> {
                val pen = if (ldlFocus) 15 else 9
                score -= pen
                factors.add(ScoreFactor("Fat Quality", satValueText, -pen, isPositive = false))
                warnings.add(if (ldlFocus) "High saturated fat (LDL caution)" else "High saturated fat profile")
                FatQuality.SATURATED_HEAVY
            }
            hasHealthyFatSource || (n.fatG <= 5.0) -> {
                val pts = if (ldlFocus) 8 else 6
                score += pts
                factors.add(ScoreFactor("Fat Quality", satValueText, pts, isPositive = true))
                if (hasHealthyFatSource) highlights.add("Healthy unsaturated fat") else highlights.add("Low fat (${fmt1(n.fatG)}g / 100g)")
                FatQuality.HEALTHY
            }
            else -> {
                factors.add(ScoreFactor("Fat Quality", satValueText, 0, isPositive = true, isNeutral = true))
                FatQuality.BALANCED
            }
        }
        if (ldlFocus || fatQuality == FatQuality.TRANS_FAT_WARNING || fatQuality == FatQuality.SATURATED_HEAVY) {
            dietChecks.add(
                DietCheckItem(
                    label = when (fatQuality) {
                        FatQuality.HEALTHY, FatQuality.BALANCED -> "Fat profile OK ($satValueText)"
                        FatQuality.SATURATED_HEAVY -> "High saturated fat ($satValueText)"
                        FatQuality.TRANS_FAT_WARNING -> "Trans / industrial fat detected"
                    },
                    passed = fatQuality == FatQuality.HEALTHY || fatQuality == FatQuality.BALANCED
                )
            )
        }

        // 4. Processing level (NOVA 1-4)
        val ingredientsLower = product.ingredientsRaw.lowercase()
        val matchedUltraTriggers = LinkedHashSet<String>()
        product.detectedAdditives.forEach { add ->
            if (ultraProcessedMarkers.any { m -> add.lowercase().contains(m.lowercase()) }) {
                matchedUltraTriggers.add(add)
            }
        }
        if (matchedUltraTriggers.isEmpty()) {
            ultraProcessedMarkers.forEach { m ->
                if (ingredientsLower.contains(m.lowercase())) matchedUltraTriggers.add(m)
            }
        }

        val additiveCount = product.detectedAdditives.size
        val processingTriggers = when {
            matchedUltraTriggers.isNotEmpty() -> (matchedUltraTriggers + product.detectedAdditives).distinct()
            product.detectedAdditives.isNotEmpty() -> product.detectedAdditives
            else -> emptyList()
        }

        val processingLevel = when {
            additiveCount >= 3 || matchedUltraTriggers.isNotEmpty() -> {
                score -= 16
                factors.add(ScoreFactor("Processing", "NOVA 4 ($additiveCount additives)", -16, isPositive = false))
                warnings.add("Ultra-processed ($additiveCount additives)")
                ProcessingLevel.ULTRA_PROCESSED
            }
            additiveCount in 1..2 || product.category == FoodCategory.HAM_DELI -> {
                score -= 7
                val reason = if (additiveCount > 0) "NOVA 3 ($additiveCount additives)" else "NOVA 3 (cured/deli)"
                factors.add(ScoreFactor("Processing", reason, -7, isPositive = false))
                if (additiveCount > 0) warnings.add("Processed ($additiveCount additive${if (additiveCount > 1) "s" else ""})")
                ProcessingLevel.PROCESSED
            }
            product.ingredientsRaw.isNotBlank() && product.ingredientsRaw.split(",", "、").size <= 2 -> {
                score += 10
                factors.add(ScoreFactor("Processing", "NOVA 1 (whole)", 10, isPositive = true))
                highlights.add("Minimal / whole ingredients")
                ProcessingLevel.UNPROCESSED
            }
            else -> {
                score += 4
                factors.add(ScoreFactor("Processing", "NOVA 2 (minimal)", 4, isPositive = true))
                ProcessingLevel.MINIMALLY_PROCESSED
            }
        }
        dietChecks.add(
            DietCheckItem(
                label = if (processingLevel.novaGroup <= 2)
                    "Minimally processed (NOVA ${processingLevel.novaGroup})"
                else
                    "${processingLevel.label} (NOVA ${processingLevel.novaGroup})",
                passed = processingLevel.novaGroup <= 2
            )
        )

        // 5. Protein & sugar balance
        val proteinCalorieRatio = if (n.caloriesKcal > 0) (n.proteinG * 4.0) / n.caloriesKcal else 0.0
        if (proteinCalorieRatio >= 0.25 && n.proteinG >= 10.0) {
            val pts = if (highProteinFocus) 14 else 10
            score += pts
            factors.add(ScoreFactor("Protein", "${fmt1(n.proteinG)}g (${(proteinCalorieRatio * 100).roundToInt()}% kcal)", pts, isPositive = true))
            highlights.add("High protein (${fmt1(n.proteinG)}g / 100g)")
            dietChecks.add(DietCheckItem("High protein (${fmt1(n.proteinG)}g/100g)", passed = true))
        } else if (n.proteinG >= 8.0) {
            val pts = if (highProteinFocus) 6 else 4
            score += pts
            factors.add(ScoreFactor("Protein", "${fmt1(n.proteinG)}g / 100g", pts, isPositive = true))
        } else if (highProteinFocus) {
            score -= 4
            factors.add(ScoreFactor("Protein", "${fmt1(n.proteinG)}g / 100g (low)", -4, isPositive = false))
            dietChecks.add(DietCheckItem("Low protein (${fmt1(n.proteinG)}g/100g)", passed = false))
        }

        if (n.sugarG != null && n.sugarG >= 15.0) {
            score -= 10
            factors.add(ScoreFactor("Sugar", "${fmt1(n.sugarG)}g / 100g", -10, isPositive = false))
            warnings.add("High sugar (${fmt1(n.sugarG)}g / 100g)")
            dietChecks.add(DietCheckItem("High sugar (${fmt1(n.sugarG)}g/100g)", passed = false))
        }

        val finalScore = score.roundToInt().coerceIn(0, 100)
        val grade = when {
            finalScore >= 85 -> HealthGrade.A
            finalScore >= 72 -> HealthGrade.B
            finalScore >= 58 -> HealthGrade.C
            finalScore >= 42 -> HealthGrade.D
            else -> HealthGrade.F
        }

        // 6. Diet / Plan suitability
        val ldlBlocked = ldlFocus && (fatQuality == FatQuality.SATURATED_HEAVY || fatQuality == FatQuality.TRANS_FAT_WARNING)
        val dietSuitability = when {
            finalScore >= 74 &&
                saltLevel != SaltLevel.HIGH &&
                !ldlBlocked &&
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
            processingTriggers = processingTriggers,
            dietSuitability = dietSuitability,
            scoreFactors = factors,
            dietChecks = dietChecks,
            highlights = highlights.distinct().take(4),
            warnings = warnings.distinct().take(4)
        )
    }

    fun compareWithCategory(
        candidate: ScannedProduct,
        existingProducts: List<ScannedProduct>,
        focuses: List<HealthFocus> = emptyList()
    ): ProductComparison? {
        val peers = existingProducts
            .filter { it.category == candidate.category && it.id != candidate.id }
        if (peers.isEmpty()) return null

        val baseline = peers.firstOrNull { it.isCurrentStaple }
            ?: peers.maxByOrNull { assess(it, focuses).score }
            ?: peers.first()

        val candAssess = assess(candidate, focuses)
        val baseAssess = assess(baseline, focuses)

        val cand100 = candidate.nutrition.per100g()
        val base100 = baseline.nutrition.per100g()

        val allScored = (peers + candidate)
            .map { it.id to assess(it, focuses).score }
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
                "Same processing (${candAssess.processingLevel.label})"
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
