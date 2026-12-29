package com.basicallytee.foodlabellens.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.basicallytee.foodlabellens.model.CalorieStatus
import com.basicallytee.foodlabellens.model.DietSuitability
import com.basicallytee.foodlabellens.model.HealthFocus
import com.basicallytee.foodlabellens.model.HealthGrade
import com.basicallytee.foodlabellens.model.NutritionAssessment
import com.basicallytee.foodlabellens.model.RecipeNutritionTotals
import com.basicallytee.foodlabellens.model.SavedRecipe
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.model.TdeeProfile
import com.basicallytee.foodlabellens.ui.theme.AmberWarn
import com.basicallytee.foodlabellens.ui.theme.CrimsonBad
import com.basicallytee.foodlabellens.ui.theme.ForestGreen
import com.basicallytee.foodlabellens.ui.theme.InfoBlue
import com.basicallytee.foodlabellens.ui.theme.SoftAmber
import com.basicallytee.foodlabellens.ui.theme.SoftBlue
import com.basicallytee.foodlabellens.ui.theme.SoftMint
import com.basicallytee.foodlabellens.ui.theme.SoftRed
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Clean 3-zone horizontal calorie gauge:
 * [ Under (<85%) | On Target (85%..115% green) | Over (>115%) ]
 * with a crisp indicator dot showing where the recipe sits.
 */
@Composable
fun CalorieRangeBar(
    calories: Double,
    minTarget: Double,
    maxTarget: Double,
    status: CalorieStatus,
    modifier: Modifier = Modifier
) {
    val scaleMax = (maxTarget * 1.45).coerceAtLeast(calories * 1.1).coerceAtLeast(100.0)
    val minFrac = (minTarget / scaleMax).toFloat().coerceIn(0.05f, 0.85f)
    val maxFrac = (maxTarget / scaleMax).toFloat().coerceIn(minFrac + 0.05f, 0.95f)
    val valueFrac = (calories / scaleMax).toFloat().coerceIn(0.02f, 0.98f)

    val dotColor = when (status) {
        CalorieStatus.UNDER -> InfoBlue
        CalorieStatus.NORMAL -> ForestGreen
        CalorieStatus.OVER -> CrimsonBad
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val barH = 8.dp.toPx()
            val y = (size.height - barH) / 2f
            val r = CornerRadius(barH / 2f, barH / 2f)

            // Under zone
            drawRoundRect(
                color = SoftBlue,
                topLeft = Offset(0f, y),
                size = Size(size.width * minFrac, barH),
                cornerRadius = r
            )
            // Target green zone
            drawRect(
                color = SoftMint,
                topLeft = Offset(size.width * minFrac, y),
                size = Size(size.width * (maxFrac - minFrac), barH)
            )
            // Over zone
            drawRoundRect(
                color = SoftRed,
                topLeft = Offset(size.width * maxFrac, y),
                size = Size(size.width * (1f - maxFrac), barH),
                cornerRadius = r
            )
            // Marker dot
            val cx = size.width * valueFrac
            drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(cx, size.height / 2f))
            drawCircle(color = dotColor, radius = 5.dp.toPx(), center = Offset(cx, size.height / 2f))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Under < ${minTarget.roundToInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = InfoBlue
            )
            Text(
                text = "Target ${minTarget.roundToInt()}–${maxTarget.roundToInt()} kcal",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = ForestGreen
            )
            Text(
                text = "Over > ${maxTarget.roundToInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonBad
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailSheet(
    recipe: SavedRecipe,
    totals: RecipeNutritionTotals,
    profile: TdeeProfile,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val delta = totals.calorieDeltaFromTarget.roundToInt()
    val deltaText = if (delta >= 0) "+$delta kcal vs meal target" else "$delta kcal vs meal target"
    val (bg, fg) = when (totals.status) {
        CalorieStatus.NORMAL -> SoftMint to ForestGreen
        CalorieStatus.UNDER -> SoftBlue to InfoBlue
        CalorieStatus.OVER -> SoftRed to CrimsonBad
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(recipe.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${totals.perServingCalories.roundToInt()} kcal / serving · ${recipe.servings} serving(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(totals.status.label, bg, fg)
            }

            // Calorie range visual gauge
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = fg
                )
                CalorieRangeBar(
                    calories = totals.perServingCalories,
                    minTarget = totals.mealTargetMinKcal,
                    maxTarget = totals.mealTargetMaxKcal,
                    status = totals.status
                )
            }

            HorizontalDivider()

            // Compact macro strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat("Protein", "${fmt1(totals.perServingProteinG)}g")
                MiniStat("Fat", "${fmt1(totals.perServingFatG)}g")
                MiniStat("Carbs", "${fmt1(totals.perServingCarbsG)}g")
                MiniStat("Fiber", "${fmt1(totals.perServingFiberG)}g")
                MiniStat("Salt", "${fmt1(totals.perServingSaltG)}g")
            }

            // Active Health Focus checks (if any)
            if (profile.healthFocuses.isNotEmpty()) {
                HorizontalDivider()
                Text("Plan Focus Check", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (HealthFocus.LDL_MANAGEMENT in profile.healthFocuses) {
                        val satOk = totals.perServingSatFatG <= 6.0
                        CheckRow(
                            passed = satOk,
                            text = "LDL Sat. Fat: ${fmt1(totals.perServingSatFatG)}g / serving (aim <= 6g)"
                        )
                    }
                    if (HealthFocus.HIGH_FIBER in profile.healthFocuses) {
                        val fiberOk = totals.perServingFiberG >= 7.0
                        CheckRow(
                            passed = fiberOk,
                            text = "Fiber: ${fmt1(totals.perServingFiberG)}g / serving (aim >= 7g)"
                        )
                    }
                    if (HealthFocus.LOW_SODIUM in profile.healthFocuses) {
                        val saltOk = totals.perServingSaltG <= 2.0
                        CheckRow(
                            passed = saltOk,
                            text = "Salt: ${fmt1(totals.perServingSaltG)}g / serving (aim <= 2.0g)"
                        )
                    }
                    if (HealthFocus.HIGH_PROTEIN in profile.healthFocuses) {
                        val protOk = totals.perServingProteinG >= 25.0
                        CheckRow(
                            passed = protOk,
                            text = "Protein: ${fmt1(totals.perServingProteinG)}g / serving (aim >= 25g)"
                        )
                    }
                }
            }

            HorizontalDivider()

            // Ingredient calorie table
            Text("Ingredients (per serving)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                totals.contributions.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${item.grams.roundToInt()}g · P ${fmt1(item.proteinG)}g · F ${fmt1(item.fatG)}g · Salt ${fmt1(item.saltG)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${item.caloriesKcal.roundToInt()} kcal",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (recipe.notes.isNotBlank()) {
                HorizontalDivider()
                Text(
                    text = recipe.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailSheet(
    product: ScannedProduct,
    assessment: NutritionAssessment,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val per100 = product.nutrition.per100g()
    val gradeColor = when (assessment.grade) {
        HealthGrade.A, HealthGrade.B -> ForestGreen
        HealthGrade.C -> AmberWarn
        HealthGrade.D, HealthGrade.F -> CrimsonBad
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(product.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${product.category.displayName} · Per 100g normalized",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(gradeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(assessment.grade.label, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("${assessment.score}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // 1. Score Breakdown Table
            Text("Grade Breakdown (0–100)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    assessment.scoreFactors.forEach { factor ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(factor.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(factor.valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(12.dp))
                            val ptsText = when {
                                factor.isNeutral && factor.label == "Base Score" -> "70"
                                factor.pointsDelta > 0 -> "+${factor.pointsDelta}"
                                factor.pointsDelta < 0 -> "${factor.pointsDelta}"
                                else -> "0"
                            }
                            val ptsColor = when {
                                factor.isNeutral -> MaterialTheme.colorScheme.onSurfaceVariant
                                factor.pointsDelta > 0 -> ForestGreen
                                else -> CrimsonBad
                            }
                            Text(ptsText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ptsColor)
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Final Score", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${assessment.score} / 100 (Grade ${assessment.grade.label})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = gradeColor
                        )
                    }
                }
            }

            // 2. NOVA Processing Scale + Exact Triggers
            Text("Processing Level (NOVA 1–4)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val levels = listOf(1 to "1 Whole", 2 to "2 Minimal", 3 to "3 Proc.", 4 to "4 Ultra")
                levels.forEach { (grp, lbl) ->
                    val active = assessment.processingLevel.novaGroup == grp
                    val chipBg = when {
                        !active -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        grp <= 2 -> SoftMint
                        grp == 3 -> SoftAmber
                        else -> SoftRed
                    }
                    val chipFg = when {
                        !active -> MaterialTheme.colorScheme.onSurfaceVariant
                        grp <= 2 -> ForestGreen
                        grp == 3 -> AmberWarn
                        else -> CrimsonBad
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = chipBg,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, color = chipFg)
                        }
                    }
                }
            }
            if (assessment.processingTriggers.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assessment.processingTriggers.forEach { trigger ->
                        StatusPill(trigger, SoftRed, CrimsonBad)
                    }
                }
            }

            // 3. Why Fits Plan / Not Ideal
            Text(
                text = "Plan Fit: ${assessment.dietSuitability.label}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = when (assessment.dietSuitability) {
                    DietSuitability.GREAT_FOR_DIET -> ForestGreen
                    DietSuitability.MODERATE -> AmberWarn
                    DietSuitability.NOT_IDEAL -> CrimsonBad
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                assessment.dietChecks.forEach { check ->
                    CheckRow(passed = check.passed, text = check.label)
                }
            }

            HorizontalDivider()

            // Per 100g macro strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat("Calories", "${per100.caloriesKcal.roundToInt()}")
                MiniStat("Protein", "${fmt1(per100.proteinG)}g")
                MiniStat("Fat", "${fmt1(per100.fatG)}g")
                MiniStat("Fiber", per100.fiberG?.let { "${fmt1(it)}g" } ?: "-")
                MiniStat("Salt", "${fmt1(per100.saltG)}g")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CheckRow(passed: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
            contentDescription = null,
            tint = if (passed) ForestGreen else CrimsonBad,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
