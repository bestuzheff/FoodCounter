package com.bestuzheff.foodcounter.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bestuzheff.foodcounter.domain.model.Goals
import com.bestuzheff.foodcounter.ui.common.parseNumber
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val viewModel: OnboardingViewModel = hiltViewModel()
    var kcal by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("FoodCounter", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Дневник калорий и БЖУ с четырьмя приёмами пищи: завтрак, обед, ужин и перекус.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "Добавляйте продукты сканированием штрихкода, поиском по своему каталогу, через ИИ или вручную.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(8.dp))
        Text("Дневная норма", style = MaterialTheme.typography.titleLarge)
        Text(
            "Все поля необязательные. Норму можно изменить позже в настройках.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = kcal,
            onValueChange = { value -> kcal = filterNumber(value); error = null },
            label = { Text("Калории, ккал") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = protein,
                onValueChange = { value -> protein = filterNumber(value); error = null },
                label = { Text("Белки, г") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = fat,
                onValueChange = { value -> fat = filterNumber(value); error = null },
                label = { Text("Жиры, г") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = carbs,
            onValueChange = { value -> carbs = filterNumber(value); error = null },
            label = { Text("Углеводы, г") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = {
                val goals = parseGoals(kcal, protein, fat, carbs)
                if (goals == null) {
                    error = "Проверьте значения: числа должны быть неотрицательными."
                } else {
                    viewModel.finish(goals, onDone)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Начать")
        }
        TextButton(
            onClick = { viewModel.skip(onDone) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Пропустить и настроить позже")
        }
        Text(
            "Данные хранятся на устройстве. В интернет отправляются только штрихкод или название продукта " +
                "при поиске в Open Food Facts и DeepSeek.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun filterNumber(value: String): String =
    if (value.isEmpty() || value.all { it.isDigit() || it == ',' || it == '.' }) value else ""

private fun parseGoals(
    kcalText: String,
    proteinText: String,
    fatText: String,
    carbsText: String,
): Goals? {
    val kcal = if (kcalText.isBlank()) null else parseNumber(kcalText) ?: return null
    val protein = if (proteinText.isBlank()) null else parseNumber(proteinText) ?: return null
    val fat = if (fatText.isBlank()) null else parseNumber(fatText) ?: return null
    val carbs = if (carbsText.isBlank()) null else parseNumber(carbsText) ?: return null

    if (kcal != null && kcal !in 0.0..20_000.0) return null
    if (protein != null && protein !in 0.0..2_000.0) return null
    if (fat != null && fat !in 0.0..2_000.0) return null
    if (carbs != null && carbs !in 0.0..2_000.0) return null

    return Goals(
        kcal = kcal?.roundToInt(),
        protein = protein,
        fat = fat,
        carbs = carbs,
    )
}
