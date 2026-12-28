package com.basicallytee.foodlabellens.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.basicallytee.foodlabellens.model.ActivityLevel
import com.basicallytee.foodlabellens.model.DietGoal
import com.basicallytee.foodlabellens.model.TdeeProfile
import com.basicallytee.foodlabellens.ui.theme.ForestGreen
import com.basicallytee.foodlabellens.ui.theme.SoftMint
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    uiState: AppUiState,
    viewModel: MainViewModel
) {
    val profile = uiState.snapshot.tdeeProfile
    var bmrInput by remember(profile.bmrKcal) { mutableStateOf(profile.bmrKcal.toString()) }
    var selectedActivity by remember(profile.activityLevel) { mutableStateOf(profile.activityLevel) }
    var selectedGoal by remember(profile.dietGoal) { mutableStateOf(profile.dietGoal) }
    var mealsPerDay by remember(profile.mealsPerDay) { mutableStateOf(profile.mealsPerDay.toString()) }

    val preview = TdeeProfile(
        bmrKcal = bmrInput.toDoubleOrNull() ?: profile.bmrKcal,
        activityLevel = selectedActivity,
        dietGoal = selectedGoal,
        mealsPerDay = mealsPerDay.toIntOrNull()?.coerceIn(1, 6) ?: profile.mealsPerDay
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "BMR & TDEE Goals",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Saved recipes and scanned ingredient swaps are automatically evaluated against your daily & per-meal calorie targets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Live TDEE summary card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SoftMint)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GoalStat("Est. TDEE", "${preview.tdeeKcal.roundToInt()} kcal")
                GoalStat("Daily Target", "${preview.dailyTargetKcal.roundToInt()} kcal")
                GoalStat("Per Meal", "${preview.mealTargetKcal.roundToInt()} kcal")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = bmrInput,
                onValueChange = { bmrInput = it },
                label = { Text("Your BMR (kcal)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = mealsPerDay,
                onValueChange = { mealsPerDay = it },
                label = { Text("Meals / day") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Text("Activity Level", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ActivityLevel.entries.forEach { level ->
                FilterChip(
                    selected = selectedActivity == level,
                    onClick = { selectedActivity = level },
                    label = { Text("${level.label} (×${level.multiplier})") }
                )
            }
        }

        Text("Calorie Goal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DietGoal.entries.forEach { goal ->
                FilterChip(
                    selected = selectedGoal == goal,
                    onClick = { selectedGoal = goal },
                    label = { Text(goal.label) }
                )
            }
        }

        Button(
            onClick = {
                viewModel.updateTdeeProfile(
                    bmrKcal = bmrInput.toDoubleOrNull() ?: profile.bmrKcal,
                    activityLevel = selectedActivity,
                    dietGoal = selectedGoal,
                    mealsPerDay = mealsPerDay.toIntOrNull() ?: profile.mealsPerDay
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save TDEE Goal")
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun GoalStat(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = ForestGreen
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
