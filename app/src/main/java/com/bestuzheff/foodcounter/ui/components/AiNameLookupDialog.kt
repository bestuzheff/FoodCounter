package com.bestuzheff.foodcounter.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AiNameLookupDialog(
    title: String = "Найти продукт через ИИ",
    explanation: String = "Введите название или описание продукта. ИИ попробует найти КБЖУ на 100 г.",
    initialQuery: String = "",
    loading: Boolean = false,
    error: String? = null,
    onSearch: (String) -> Unit,
    onManualCreate: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    val canSearch = query.trim().length >= 2 && !loading

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Запрос к ИИ платный.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { if (!loading) query = it },
                    label = { Text("Название или описание") },
                    singleLine = false,
                    maxLines = 3,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Text("ИИ ищет данные…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSearch(query.trim()) },
                enabled = canSearch,
            ) { Text("Найти через ИИ") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onManualCreate != null) {
                    TextButton(
                        onClick = { onManualCreate(query.trim()) },
                        enabled = !loading,
                    ) { Text("Вручную") }
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !loading,
                ) { Text("Отмена") }
            }
        },
    )
}
