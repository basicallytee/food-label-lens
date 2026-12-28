package com.basicallytee.foodlabellens.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.basicallytee.foodlabellens.engine.NutritionScoringEngine
import com.basicallytee.foodlabellens.model.FoodCategory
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
    val grouped: Map<FoodCategory, List<Pair<ScannedProduct, Int>>> = uiState.snapshot.products
        .groupBy { it.category }
        .mapValues { (_, items) ->
            items.map { it to NutritionScoringEngine.assess(it).score }
                .sortedByDescending { it.second }
        }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "My Pantry & Rankings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Items are ranked within each category. Star (★) your current staple to auto-compare new supermarket scans against it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (grouped.isEmpty()) {
            item {
                Text(
                    text = "No saved products yet. Scan a food label to get started!",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
        }

        grouped.forEach { (category, rankedItems) ->
            item {
                Text(
                    text = "${category.displayName} (${category.japaneseName})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(rankedItems.withIndex().toList(), key = { it.value.first.id }) { (idx, pair) ->
                val (product, score) = pair
                val assessment = NutritionScoringEngine.assess(product)
                val per100 = product.nutrition.per100g()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ForestGreen
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Grade ${assessment.grade.label} ($score/100) · ${assessment.processingLevel.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { viewModel.setProductAsStaple(product.id) }) {
                                    Icon(
                                        imageVector = if (product.isCurrentStaple) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Set as current staple",
                                        tint = if (product.isCurrentStaple) AmberWarn else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteProduct(product.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete product",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (product.isCurrentStaple) {
                                StatusPill("Current Staple", SoftAmber, AmberWarn)
                            }
                            StatusPill(
                                text = assessment.dietSuitability.label,
                                bg = if (score >= 74) SoftMint else if (score >= 52) SoftAmber else SoftRed,
                                fg = if (score >= 74) ForestGreen else if (score >= 52) AmberWarn else CrimsonBad
                            )
                        }

                        Text(
                            text = "Per 100g: ${per100.caloriesKcal.roundToInt()} kcal · P ${fmt1(per100.proteinG)}g · F ${fmt1(per100.fatG)}g · Fiber ${per100.fiberG?.let { fmt1(it) } ?: "-"}g · Salt ${fmt1(per100.saltG)}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
