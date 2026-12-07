package com.bestuzheff.foodcounter.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.ui.components.PortionSheet
import com.bestuzheff.foodcounter.ui.components.ProductRow
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    date: LocalDate,
    initialMeal: MealType,
    onBack: () -> Unit,
    onManualCreate: (String) -> Unit,
    onEditProduct: (Long) -> Unit,
    onSaved: () -> Unit,
) {
    val viewModel: SearchViewModel = hiltViewModel()
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Добавить продукт") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = ui.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Название, бренд или описание") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (ui.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (ui.query.isBlank()) {
                    if (ui.recent.isNotEmpty()) {
                        item {
                            Text(
                                text = "Недавние",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                        items(ui.recent, key = { "recent-${it.id}" }) { product ->
                            ProductRow(product = product, onClick = {
                                viewModel.selectProduct(product)
                            })
                        }
                    } else {
                        item {
                            Text(
                                text = "Начните вводить название продукта, создайте его вручную или найдите через ИИ.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                } else {
                    if (ui.results.isEmpty() && !ui.aiLoading) {
                        item {
                            Text(
                                text = "В каталоге ничего не найдено.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                    items(ui.results, key = { "local-${it.id}" }) { product ->
                        ProductRow(product = product, onClick = {
                            viewModel.selectProduct(product)
                        })
                    }

                    item {
                        Spacer(Modifier.padding(top = 4.dp))
                        OutlinedButton(
                            onClick = viewModel::searchWithAi,
                            enabled = ui.query.trim().length >= 2 && !ui.aiLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (ui.aiLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("ИИ ищет данные…")
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text("Найти через ИИ")
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { onManualCreate(ui.query.trim()) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("Создать продукт вручную")
                    }
                }
            }
        }
    }

    ui.selectedProduct?.let { product ->
        PortionSheet(
            product = product,
            notes = ui.selectedNotes,
            initialMeal = initialMeal,
            date = date,
            onDismiss = viewModel::dismissSelection,
            onAdd = { grams, meal ->
                viewModel.addToDiary(
                    product = product,
                    grams = grams,
                    meal = meal,
                    date = date,
                    onSaved = onSaved,
                )
            },
            onEdit = {
                val id = product.id
                viewModel.dismissSelection()
                onEditProduct(id)
            },
        )
    }
}
