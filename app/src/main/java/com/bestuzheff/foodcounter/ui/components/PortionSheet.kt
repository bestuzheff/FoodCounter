package com.bestuzheff.foodcounter.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import com.bestuzheff.foodcounter.ui.common.formatGrams
import com.bestuzheff.foodcounter.ui.common.formatKcal
import com.bestuzheff.foodcounter.ui.common.formatMacro
import com.bestuzheff.foodcounter.ui.common.parseNumber
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PortionSheet(
    product: Product,
    notes: String?,
    initialMeal: MealType,
    date: LocalDate,
    onDismiss: () -> Unit,
    onAdd: (grams: Double, meal: MealType) -> Unit,
    onEdit: (() -> Unit)? = null,
) {
    var gramsText by remember(product.name) { mutableStateOf("100") }
    var meal by remember(initialMeal) { mutableStateOf(initialMeal) }
    val grams = parseNumber(gramsText) ?: 0.0
    val nutrition = product.nutritionFor(grams)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.headlineSmall,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SourceBadge(product.source)
                product.brand?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (product.source == ProductSource.AI) {
                val confidence = product.aiConfidence
                val confidenceText = when {
                    confidence == null -> "уверенность не указана"
                    confidence >= 0.75 -> "высокая уверенность"
                    confidence >= 0.45 -> "средняя уверенность"
                    else -> "низкая уверенность"
                }
                Text(
                    text = "Данные найдены ИИ ($confidenceText). Проверьте их перед сохранением.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (!notes.isNullOrBlank()) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onEdit != null && product.id > 0) {
                TextButton(onClick = onEdit, modifier = Modifier.padding(0.dp)) {
                    Text("Редактировать продукт")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("На 100 г", style = MaterialTheme.typography.labelLarge)
                Text(
                    "${formatKcal(product.kcal100)} ккал · Б ${formatMacro(product.protein100)} · Ж ${formatMacro(product.fat100)} · У ${formatMacro(product.carbs100)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            OutlinedTextField(
                value = gramsText,
                onValueChange = { value ->
                    if (value.isEmpty() || value.all { it.isDigit() || it == ',' || it == '.' }) {
                        gramsText = value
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
                listOf(50, 100, 150, 200).forEach { value ->
                    AssistChip(
                        onClick = { gramsText = value.toString() },
                        label = { Text("$value г") },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Приём пищи", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MealType.entries.forEach { option ->
                        FilterChip(
                            selected = meal == option,
                            onClick = { meal = option },
                            label = { Text(option.title) },
                        )
                    }
                }
            }

            Text(
                text = "Итого: ${formatKcal(nutrition.kcal)} ккал · Б ${formatMacro(nutrition.protein)} · Ж ${formatMacro(nutrition.fat)} · У ${formatMacro(nutrition.carbs)}",
                style = MaterialTheme.typography.titleMedium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Отмена")
                }
                Button(
                    onClick = { onAdd(grams, meal) },
                    enabled = grams > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Добавить")
                }
            }
        }
    }
}

@Composable
fun NotFoundDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onManualCreate: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            if (onManualCreate != null) {
                Button(onClick = onManualCreate) { Text("Создать вручную") }
            } else {
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                onRetry?.let { TextButton(onClick = it) { Text("Повторить") } }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        },
    )
}

fun confidenceLabel(product: Product): String {
    val confidence = product.aiConfidence ?: return "Уверенность не указана"
    return "Уверенность: ${(confidence * 100).roundToInt()}%"
}

@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
) {
    CardRow(
        onClick = onClick,
        title = product.name,
        subtitle = buildString {
            product.brand?.let { append(it).append(" · ") }
            append("${formatKcal(product.kcal100)} ккал / 100 г")
            append(" · Б ${formatMacro(product.protein100)}")
            append(" · Ж ${formatMacro(product.fat100)}")
            append(" · У ${formatMacro(product.carbs100)}")
        },
        badge = { SourceBadge(product.source) },
    )
}

@Composable
private fun CardRow(
    onClick: () -> Unit,
    title: String,
    subtitle: String,
    badge: @Composable () -> Unit,
) {
    androidx.compose.material3.OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                badge()
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
