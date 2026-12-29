package com.basicallytee.foodlabellens.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.basicallytee.foodlabellens.engine.NutritionScoringEngine
import com.basicallytee.foodlabellens.model.DietSuitability
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.HealthGrade
import com.basicallytee.foodlabellens.model.NutritionAssessment
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.ui.theme.AmberWarn
import com.basicallytee.foodlabellens.ui.theme.CrimsonBad
import com.basicallytee.foodlabellens.ui.theme.ForestGreen
import com.basicallytee.foodlabellens.ui.theme.SoftAmber
import com.basicallytee.foodlabellens.ui.theme.SoftMint
import com.basicallytee.foodlabellens.ui.theme.SoftRed
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PantryScreen(
    uiState: AppUiState,
    viewModel: MainViewModel
) {
    val focuses = uiState.snapshot.tdeeProfile.healthFocuses
    var selectedProductDetail by remember { mutableStateOf<Pair<ScannedProduct, NutritionAssessment>?>(null) }

    val grouped: Map<FoodCategory, List<Pair<ScannedProduct, NutritionAssessment>>> = uiState.snapshot.products
        .groupBy { it.category }
        .mapValues { (_, items) ->
            items.map { it to NutritionScoringEngine.assess(it, focuses) }
                .sortedByDescending { it.second.score }
        }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Pantry",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap any item for score & NOVA breakdown. Star (★) sets your comparison baseline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (grouped.isEmpty()) {
            item {
                Text(
                    text = "No saved products yet. Scan a food label to get started.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
        }

        grouped.forEach { (category, rankedItems) ->
            item {
                Text(
                    text = "${category.displayName} · ${category.japaneseName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(rankedItems.withIndex().toList(), key = { it.value.first.id }) { (idx, pair) ->
                val (product, assessment) = pair
                val per100 = product.nutrition.per100g()
                val gradeColor = when (assessment.grade) {
                    HealthGrade.A, HealthGrade.B -> ForestGreen
                    HealthGrade.C -> AmberWarn
                    HealthGrade.D, HealthGrade.F -> CrimsonBad
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedProductDetail = product to assessment },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Grade badge
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(gradeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = assessment.grade.label,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "#${idx + 1}  ${product.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${assessment.score}/100 · ${per100.caloriesKcal.roundToInt()} kcal · Salt ${fmt1(per100.saltG)}g / 100g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.setProductAsStaple(product.id) }) {
                                    Icon(
                                        imageVector = if (product.isCurrentStaple) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Set staple",
                                        tint = if (product.isCurrentStaple) AmberWarn else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteProduct(product.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Score details",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (product.isCurrentStaple) {
                                StatusPill("Staple", SoftAmber, AmberWarn)
                            }
                            StatusPill(
                                text = assessment.dietSuitability.label,
                                bg = when (assessment.dietSuitability) {
                                    DietSuitability.GREAT_FOR_DIET -> SoftMint
                                    DietSuitability.MODERATE -> SoftAmber
                                    DietSuitability.NOT_IDEAL -> SoftRed
                                },
                                fg = when (assessment.dietSuitability) {
                                    DietSuitability.GREAT_FOR_DIET -> ForestGreen
                                    DietSuitability.MODERATE -> AmberWarn
                                    DietSuitability.NOT_IDEAL -> CrimsonBad
                                }
                            )
                            StatusPill(
                                text = "NOVA ${assessment.processingLevel.novaGroup}",
                                bg = if (assessment.processingLevel.novaGroup >= 4) SoftRed else MaterialTheme.colorScheme.surfaceVariant,
                                fg = if (assessment.processingLevel.novaGroup >= 4) CrimsonBad else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    selectedProductDetail?.let { (product, assessment) ->
        ProductDetailSheet(
            product = product,
            assessment = assessment,
            onDismiss = { selectedProductDetail = null }
        )
    }
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
