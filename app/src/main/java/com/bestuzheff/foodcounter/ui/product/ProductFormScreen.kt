package com.bestuzheff.foodcounter.ui.product

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Nutrition
import com.bestuzheff.foodcounter.ui.common.parseNumber
import com.bestuzheff.foodcounter.util.BarcodeUtils
import com.bestuzheff.foodcounter.util.NutritionValidator

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
) {
    val viewModel: ProductFormViewModel = hiltViewModel()
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    val kcal = parseNumber(ui.kcal)
    val protein = parseNumber(ui.protein)
    val fat = parseNumber(ui.fat)
    val carbs = parseNumber(ui.carbs)
    val nutrition = if (kcal != null && protein != null && fat != null && carbs != null) {
        Nutrition(kcal, protein, fat, carbs)
    } else {
        null
    }
    val inconsistent = nutrition != null &&
        NutritionValidator.inReasonableRange(nutrition) &&
        !NutritionValidator.isConsistent(nutrition)
    val digits = ui.barcode.filter { it.isDigit() }
    val checksumWarning = digits.length in setOf(8, 13) &&
        BarcodeUtils.isNumeric(digits) &&
        !BarcodeUtils.hasValidChecksum(digits)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (ui.isEdit) "Редактировать продукт" else "Новый продукт") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (ui.isEdit) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить продукт")
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (!ui.loaded) {
            Column(modifier = Modifier.padding(padding).fillMaxSize(), verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator(modifier = Modifier.padding(24.dp))
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = ui.name,
                onValueChange = viewModel::updateName,
                label = { Text("Название") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.brand,
                onValueChange = viewModel::updateBrand,
                label = { Text("Бренд (необязательно)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = ui.barcode,
                onValueChange = { value ->
                    if (value.length <= 14 && value.all { it.isDigit() }) {
                        viewModel.updateBarcode(value)
                    }
                },
                label = { Text("Штрихкод (необязательно)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                supportingText = {
                    if (checksumWarning) {
                        Text("Контрольная сумма штрихкода не сходится. Проверьте цифры.")
                    }
                },
                isError = checksumWarning,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Пищевая ценность на 100 г",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    value = ui.kcal,
                    onValueChange = viewModel::updateKcal,
                    label = "Калории, ккал",
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    value = ui.protein,
                    onValueChange = viewModel::updateProtein,
                    label = "Белки, г",
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    value = ui.fat,
                    onValueChange = viewModel::updateFat,
                    label = "Жиры, г",
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    value = ui.carbs,
                    onValueChange = viewModel::updateCarbs,
                    label = "Углеводы, г",
                    modifier = Modifier.weight(1f),
                )
            }

            if (inconsistent) {
                Text(
                    text = "Калории плохо сходятся с БЖУ (4×Б + 9×Ж + 4×У). Проверьте данные, но сохранить можно.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (ui.addToDiary) {
                Text(
                    text = "Добавить в дневник",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
                OutlinedTextField(
                    value = ui.grams,
                    onValueChange = { value ->
                        if (value.isEmpty() || value.all { it.isDigit() || it == ',' || it == '.' }) {
                            viewModel.updateGrams(value)
                        }
                    },
                    label = { Text("Количество, г") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MealType.entries.forEach { meal ->
                        FilterChip(
                            selected = ui.meal == meal,
                            onClick = { viewModel.updateMeal(meal) },
                            label = { Text(meal.title) },
                        )
                    }
                }
            }

            ui.error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { viewModel.save(onSaved) },
                enabled = !ui.saving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (ui.saving) {
                    CircularProgressIndicator(modifier = Modifier.height(18.dp).width(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text(if (ui.addToDiary) "Сохранить и добавить" else "Сохранить")
            }
            Text(
                text = "Продукт сохраняется в локальной базе и будет доступен без интернета.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить продукт?") },
            text = { Text("Записи в дневнике останутся, потому что хранят снимок КБЖУ.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete(onDeleted)
                    }
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { newValue ->
            if (newValue.isEmpty() || newValue.all { it.isDigit() || it == ',' || it == '.' }) {
                onValueChange(newValue)
            }
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier,
    )
}
