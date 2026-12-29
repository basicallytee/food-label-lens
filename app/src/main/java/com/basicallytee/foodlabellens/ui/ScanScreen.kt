package com.basicallytee.foodlabellens.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.basicallytee.foodlabellens.model.CalorieStatus
import com.basicallytee.foodlabellens.model.ComparisonVerdict
import com.basicallytee.foodlabellens.model.DietSuitability
import com.basicallytee.foodlabellens.model.FoodCategory
import com.basicallytee.foodlabellens.model.HealthGrade
import com.basicallytee.foodlabellens.model.NutritionAssessment
import com.basicallytee.foodlabellens.model.ProductComparison
import com.basicallytee.foodlabellens.model.RecipeSwapComparison
import com.basicallytee.foodlabellens.model.ScannedProduct
import com.basicallytee.foodlabellens.model.SuggestedRecipe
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanScreen(
    uiState: AppUiState,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val draft = uiState.scanDraft

    var pendingCaptureTarget by remember { mutableStateOf<String?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = tempCameraUri
        if (success && uri != null) {
            if (pendingCaptureTarget == "front") viewModel.setFrontImage(uri)
            else viewModel.setLabelImage(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val target = pendingCaptureTarget ?: "front"
            val file = viewModel.createTempCameraFile(target)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val frontGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.setFrontImage(uri) }

    val labelGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.setLabelImage(uri) }

    fun launchCamera(target: String) {
        pendingCaptureTarget = target
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val file = viewModel.createTempCameraFile(target)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            tempCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Offline Label Scanner",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Snap 2 photos — Product Name & Nutrition Label (日本語 / English). Works 100% offline.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Two-photo capture cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PhotoSlotCard(
                modifier = Modifier.weight(1f),
                stepLabel = "1. Product Name",
                subtitle = "Front of package",
                imageUri = draft.frontImageUri,
                onCamera = { launchCamera("front") },
                onGallery = {
                    frontGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
            PhotoSlotCard(
                modifier = Modifier.weight(1f),
                stepLabel = "2. Nutrition Label",
                subtitle = "栄養成分表示・原材料",
                imageUri = draft.labelImageUri,
                onCamera = { launchCamera("label") },
                onGallery = {
                    labelGalleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.runOfflineScan() },
                enabled = !draft.isScanning && (draft.frontImageUri != null || draft.labelImageUri != null),
                modifier = Modifier.weight(1f)
            ) {
                if (draft.isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Reading Label...")
                } else {
                    Text("Analyze Offline")
                }
            }
            if (draft.draftProduct != null || draft.frontImageUri != null || draft.labelImageUri != null) {
                OutlinedButton(onClick = { viewModel.clearScanDraft() }) {
                    Text("Reset")
                }
            }
        }

        // Quick offline demo buttons so user can test comparison & recipe swap right away
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Try sample:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AssistChip(
                onClick = { viewModel.loadDemoJapaneseScan("ham") },
                label = { Text("JP Reduced-Salt Ham") }
            )
            AssistChip(
                onClick = { viewModel.loadDemoJapaneseScan("pasta") },
                label = { Text("Whole-Wheat Pasta") }
            )
        }

        draft.errorMessage?.let { err ->
            Text(
                text = err,
                color = CrimsonBad,
                style = MaterialTheme.typography.bodySmall
            )
        }

        // Results Section
        val product = draft.draftProduct
        val assessment = draft.assessment
        if (product != null && assessment != null) {
            AssessmentResultCard(
                product = product,
                assessment = assessment,
                onUpdateProduct = { viewModel.updateDraftProduct(it) }
            )

            draft.comparison?.let { comp ->
                ComparisonCard(comp)
            }

            if (draft.recipeSwaps.isNotEmpty()) {
                RecipeSwapsCard(draft.recipeSwaps)
            }

            if (draft.suggestedRecipes.isNotEmpty()) {
                SuggestedRecipesCard(
                    suggestions = draft.suggestedRecipes,
                    scannedProduct = product,
                    onSaveSuggestion = { viewModel.saveSuggestedRecipeWithProduct(it, product) }
                )
            }

            // Save actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.saveDraftToPantry(markAsStaple = false) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save to Pantry")
                }
                Button(
                    onClick = { viewModel.saveDraftToPantry(markAsStaple = true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save as Staple")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PhotoSlotCard(
    modifier: Modifier,
    stepLabel: String,
    subtitle: String,
    imageUri: Uri?,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(stepLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = stepLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onCamera) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Snap")
                }
                TextButton(onClick = onGallery) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pick")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssessmentResultCard(
    product: ScannedProduct,
    assessment: NutritionAssessment,
    onUpdateProduct: (ScannedProduct) -> Unit
) {
    var editing by remember(product.id) { mutableStateOf(false) }
    var showBreakdown by remember(product.id) { mutableStateOf(false) }
    val per100 = product.nutrition.per100g()

    val gradeColor = when (assessment.grade) {
        HealthGrade.A, HealthGrade.B -> ForestGreen
        HealthGrade.C -> AmberWarn
        HealthGrade.D, HealthGrade.F -> CrimsonBad
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${product.category.displayName} · ${product.category.japaneseName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(gradeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = assessment.grade.label,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${assessment.score}",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            // Key health pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                StatusPill(assessment.saltLevel.label, SoftBlue, InfoBlue)
                StatusPill(assessment.fiberLevel.label, SoftMint, ForestGreen)
                StatusPill(assessment.fatQuality.label, SoftAmber, AmberWarn)
                StatusPill(
                    text = "NOVA ${assessment.processingLevel.novaGroup}: ${assessment.processingLevel.label}",
                    bg = if (assessment.processingLevel.novaGroup >= 4) SoftRed else MaterialTheme.colorScheme.surfaceVariant,
                    fg = if (assessment.processingLevel.novaGroup >= 4) CrimsonBad else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Per-100g macro grid
            Text(
                text = "Normalized Nutrition (per 100g)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MacroStat("Calories", "${per100.caloriesKcal.roundToInt()} kcal")
                MacroStat("Protein", "${fmt1(per100.proteinG)}g")
                MacroStat("Fat", "${fmt1(per100.fatG)}g")
                MacroStat("Fiber", per100.fiberG?.let { "${fmt1(it)}g" } ?: "-")
                MacroStat("Salt", "${fmt1(per100.saltG)}g")
            }

            if (assessment.highlights.isNotEmpty()) {
                assessment.highlights.forEach { h ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = ForestGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(h, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (assessment.warnings.isNotEmpty()) {
                assessment.warnings.forEach { w ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null, tint = CrimsonBad, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(w, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (product.detectedFatSources.isNotEmpty()) {
                Text(
                    text = "Fat sources: ${product.detectedFatSources.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showBreakdown = true }) {
                    Text("Why this grade?")
                }
                TextButton(onClick = { editing = !editing }) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (editing) "Hide Edit" else "Edit Numbers")
                }
            }

            if (editing) {
                QuickEditProductSection(product = product, onApply = {
                    onUpdateProduct(it)
                    editing = false
                })
            }
        }
    }

    if (showBreakdown) {
        ProductDetailSheet(
            product = product,
            assessment = assessment,
            onDismiss = { showBreakdown = false }
        )
    }
}

@Composable
private fun QuickEditProductSection(
    product: ScannedProduct,
    onApply: (ScannedProduct) -> Unit
) {
    var name by remember(product.id) { mutableStateOf(product.name) }
    var category by remember(product.id) { mutableStateOf(product.category) }
    var catMenuOpen by remember { mutableStateOf(false) }
    var serving by remember(product.id) { mutableStateOf(product.nutrition.servingSizeGrams.toString()) }
    var cal by remember(product.id) { mutableStateOf(product.nutrition.caloriesKcal.toString()) }
    var protein by remember(product.id) { mutableStateOf(product.nutrition.proteinG.toString()) }
    var fat by remember(product.id) { mutableStateOf(product.nutrition.fatG.toString()) }
    var fiber by remember(product.id) { mutableStateOf(product.nutrition.fiberG?.toString() ?: "") }
    var salt by remember(product.id) { mutableStateOf(product.nutrition.saltG.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Product Name") },
            modifier = Modifier.fillMaxWidth()
        )
        Box {
            OutlinedButton(onClick = { catMenuOpen = true }) {
                Text("Category: ${category.displayName}")
            }
            DropdownMenu(expanded = catMenuOpen, onDismissRequest = { catMenuOpen = false }) {
                FoodCategory.entries.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text("${cat.displayName} (${cat.japaneseName})") },
                        onClick = {
                            category = cat
                            catMenuOpen = false
                        }
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Serving (g)", serving, { serving = it }, Modifier.weight(1f))
            NumField("kcal", cal, { cal = it }, Modifier.weight(1f))
            NumField("Salt (g)", salt, { salt = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField("Protein (g)", protein, { protein = it }, Modifier.weight(1f))
            NumField("Fat (g)", fat, { fat = it }, Modifier.weight(1f))
            NumField("Fiber (g)", fiber, { fiber = it }, Modifier.weight(1f))
        }
        Button(
            onClick = {
                onApply(
                    product.copy(
                        name = name.ifBlank { product.name },
                        category = category,
                        nutrition = product.nutrition.copy(
                            servingSizeGrams = serving.toDoubleOrNull() ?: product.nutrition.servingSizeGrams,
                            caloriesKcal = cal.toDoubleOrNull() ?: product.nutrition.caloriesKcal,
                            proteinG = protein.toDoubleOrNull() ?: product.nutrition.proteinG,
                            fatG = fat.toDoubleOrNull() ?: product.nutrition.fatG,
                            fiberG = fiber.toDoubleOrNull(),
                            saltG = salt.toDoubleOrNull() ?: product.nutrition.saltG
                        )
                    )
                )
            }
        ) {
            Text("Apply & Re-Rank")
        }
    }
}

@Composable
private fun NumField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun ComparisonCard(comp: ProductComparison) {
    val (bg, fg) = when (comp.verdict) {
        ComparisonVerdict.BETTER -> SoftMint to ForestGreen
        ComparisonVerdict.SIMILAR -> SoftAmber to AmberWarn
        ComparisonVerdict.WORSE -> SoftRed to CrimsonBad
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CompareArrows, null, tint = fg)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${comp.verdict.label} · Ranked #${comp.rankInCategory} of ${comp.totalInCategory}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
            Text(
                text = "Compared vs your baseline: ${comp.baselineName} (${if (comp.scoreDelta >= 0) "+" else ""}${comp.scoreDelta} pts)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            comp.reasons.forEach { r ->
                Text("• $r", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun RecipeSwapsCard(swaps: List<RecipeSwapComparison>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Impact on Your Past Recipes (TDEE Check)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            swaps.forEach { swap ->
                val accent = if (swap.improvesTdeeGoal) ForestGreen else AmberWarn
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (swap.improvesTdeeGoal) SoftMint.copy(alpha = 0.6f) else SoftAmber.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = swap.recipeTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Swap \"${swap.replacedIngredientName}\": ${swap.previousTotals.perServingCalories.roundToInt()} kcal → ${swap.swappedTotals.perServingCalories.roundToInt()} kcal",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                        Text(
                            text = swap.summary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Status: ${swap.previousTotals.status.label} → ${swap.swappedTotals.status.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestedRecipesCard(
    suggestions: List<SuggestedRecipe>,
    scannedProduct: ScannedProduct,
    onSaveSuggestion: (SuggestedRecipe) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Restaurant, null, tint = ForestGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Simple Recipes Using This Ingredient",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            suggestions.forEach { sug ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${sug.title} (${sug.japaneseTitle})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${sug.prepMinutes} min · ${sug.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onSaveSuggestion(sug) }) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MacroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
