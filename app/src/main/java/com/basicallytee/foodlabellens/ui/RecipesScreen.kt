package com.basicallytee.foodlabellens.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.basicallytee.foodlabellens.engine.RecipeAndTdeeEngine
import com.basicallytee.foodlabellens.model.CalorieStatus
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.RecipeNutritionTotals
import com.basicallytee.foodlabellens.model.SavedRecipe
import com.basicallytee.foodlabellens.ui.theme.CrimsonBad
import com.basicallytee.foodlabellens.ui.theme.ForestGreen
import com.basicallytee.foodlabellens.ui.theme.InfoBlue
import com.basicallytee.foodlabellens.ui.theme.SoftBlue
import com.basicallytee.foodlabellens.ui.theme.SoftMint
import com.basicallytee.foodlabellens.ui.theme.SoftRed
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun RecipesScreen(
    uiState: AppUiState,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val snap = uiState.snapshot
    val productsById = remember(snap.products) { snap.products.associateBy { it.id } }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedRecipeDetail by remember { mutableStateOf<Pair<SavedRecipe, RecipeNutritionTotals>?>(null) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text != null) viewModel.importJsonString(text)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(viewModel.exportJsonString().toByteArray(Charsets.UTF_8))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Recipes",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Target: ${snap.tdeeProfile.mealTargetMinKcal.roundToInt()}–${snap.tdeeProfile.mealTargetMaxKcal.roundToInt()} kcal / meal",
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
                OutlinedButton(onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/*")) }) {
                    Icon(Icons.Default.Upload, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import JSON")
                }
                OutlinedButton(onClick = { exportJsonLauncher.launch("food_label_lens_recipes.json") }) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export")
                }
            }
        }

        if (snap.recipes.isEmpty()) {
            item {
                Text(
                    text = "No recipes yet. Add one or import a JSON file.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }

        items(snap.recipes, key = { it.id }) { recipe ->
            val totals = RecipeAndTdeeEngine.evaluateRecipe(recipe, productsById, snap.tdeeProfile)
            val (bg, fg) = when (totals.status) {
                CalorieStatus.NORMAL -> SoftMint to ForestGreen
                CalorieStatus.UNDER -> SoftBlue to InfoBlue
                CalorieStatus.OVER -> SoftRed to CrimsonBad
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRecipeDetail = recipe to totals },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = recipe.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${totals.perServingCalories.roundToInt()} kcal · P ${fmt1(totals.perServingProteinG)}g · F ${fmt1(totals.perServingFatG)}g · Fiber ${fmt1(totals.perServingFiberG)}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(totals.status.label, bg, fg)
                            IconButton(onClick = { viewModel.deleteRecipe(recipe.id) }) {
                                Icon(Icons.Default.Delete, "Delete recipe", modifier = Modifier.size(18.dp))
                            }
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "Details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Clean visual range bar showing exactly why it is Under / On Target / Over
                    CalorieRangeBar(
                        calories = totals.perServingCalories,
                        minTarget = totals.mealTargetMinKcal,
                        maxTarget = totals.mealTargetMaxKcal,
                        status = totals.status
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    selectedRecipeDetail?.let { (recipe, totals) ->
        RecipeDetailSheet(
            recipe = recipe,
            totals = totals,
            profile = snap.tdeeProfile,
            onDismiss = { selectedRecipeDetail = null }
        )
    }

    if (showAddDialog) {
        AddRecipeDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, servings, ingName, category, grams, kcal, p, f, c, fiber, salt, notes ->
                viewModel.addCustomRecipe(title, servings, ingName, category, grams, kcal, p, f, c, fiber, salt, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddRecipeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String, FoodCategory, Double, Double, Double, Double, Double, Double, Double, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var servings by remember { mutableStateOf("1") }
    var ingName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(FoodCategory.PASTA_NOODLES) }
    var catExpanded by remember { mutableStateOf(false) }
    var grams by remember { mutableStateOf("100") }
    var kcal by remember { mutableStateOf("350") }
    var protein by remember { mutableStateOf("12") }
    var fat by remember { mutableStateOf("2") }
    var carbs by remember { mutableStateOf("70") }
    var fiber by remember { mutableStateOf("3") }
    var salt by remember { mutableStateOf("0.5") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recipe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Recipe Title") }, singleLine = true)
                OutlinedTextField(value = ingName, onValueChange = { ingName = it }, label = { Text("Main Ingredient") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { catExpanded = true }) {
                        Text("Category: ${category.displayName}")
                    }
                    DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        FoodCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it },
                        label = { Text("Grams") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it },
                        label = { Text("kcal/100g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = servings,
                        onValueChange = { servings = it },
                        label = { Text("Servings") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text("P/100g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber,
                        onValueChange = { fiber = it },
                        label = { Text("Fiber") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salt,
                        onValueChange = { salt = it },
                        label = { Text("Salt") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        title,
                        servings.toIntOrNull() ?: 1,
                        ingName,
                        category,
                        grams.toDoubleOrNull() ?: 100.0,
                        kcal.toDoubleOrNull() ?: 350.0,
                        protein.toDoubleOrNull() ?: 10.0,
                        fat.toDoubleOrNull() ?: 2.0,
                        carbs.toDoubleOrNull() ?: 60.0,
                        fiber.toDoubleOrNull() ?: 2.0,
                        salt.toDoubleOrNull() ?: 0.5,
                        notes
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
