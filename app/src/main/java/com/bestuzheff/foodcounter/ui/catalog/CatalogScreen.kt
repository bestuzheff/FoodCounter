package com.bestuzheff.foodcounter.ui.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import com.bestuzheff.foodcounter.ui.common.formatKcal
import com.bestuzheff.foodcounter.ui.common.formatMacro
import com.bestuzheff.foodcounter.ui.components.AiNameLookupDialog
import com.bestuzheff.foodcounter.ui.components.ProductRow
import com.bestuzheff.foodcounter.ui.components.SourceBadge
import com.bestuzheff.foodcounter.ui.components.confidenceLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    onCreateManual: (String) -> Unit,
    onOpenProduct: (Long) -> Unit,
) {
    val viewModel: CatalogViewModel = hiltViewModel()
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(ui.aiResult) {
        if (ui.aiResult != null) {
            showAiDialog = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Каталог")
                        Text(
                            text = productCountText(ui.totalCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = ui.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Название, бренд или штрихкод") },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CatalogFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = ui.filter == filter,
                        onClick = { viewModel.setFilter(filter) },
                        label = { Text(filter.title) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Сортировка: ${ui.sort.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.Default.Sort, contentDescription = "Сортировка")
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                ) {
                    CatalogSort.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(sort.title) },
                            onClick = {
                                viewModel.setSort(sort)
                                showSortMenu = false
                            },
                            leadingIcon = {
                                if (ui.sort == sort) {
                                    Text("✓", style = MaterialTheme.typography.bodyLarge)
                                }
                            },
                        )
                    }
                }
            }

            if (ui.loaded && ui.products.isEmpty()) {
                EmptyCatalog(
                    isCatalogEmpty = ui.totalCount == 0,
                    onReset = viewModel::resetFilters,
                    onAddManual = { onCreateManual("") },
                    onAddWithAi = {
                        viewModel.dismissAiDialog()
                        showAiDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ui.products, key = { "catalog-${it.id}" }) { product ->
                        ProductRow(
                            product = product,
                            onClick = { onOpenProduct(product.id) },
                        )
                    }
                }
            }
            }
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Добавить") },
            )
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            AddProductSheet(
                onCreateManual = {
                    showAddSheet = false
                    onCreateManual("")
                },
                onCreateWithAi = {
                    showAddSheet = false
                    viewModel.dismissAiDialog()
                    showAiDialog = true
                },
            )
        }
    }

    if (showAiDialog && ui.aiResult == null) {
        AiNameLookupDialog(
            title = "Создать продукт через ИИ",
            explanation = "Введите название или описание продукта. ИИ найдёт КБЖУ, после чего продукт можно проверить и сохранить в каталог.",
            initialQuery = ui.query,
            loading = ui.aiLoading,
            error = ui.aiError,
            onSearch = viewModel::searchWithAi,
            onManualCreate = { query ->
                showAiDialog = false
                onCreateManual(query)
            },
            onDismiss = {
                showAiDialog = false
                viewModel.dismissAiDialog()
            },
        )
    }

    ui.aiResult?.let { product ->
        AiProductPreviewSheet(
            product = product,
            notes = ui.aiNotes,
            onSave = { viewModel.saveAiProduct() },
            onEdit = {
                viewModel.saveAiProduct { id -> onOpenProduct(id) }
            },
            onDismiss = viewModel::dismissAiDialog,
        )
    }
}

private fun productCountText(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "$count продукт"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "$count продукта"
    else -> "$count продуктов"
}

@Composable
private fun EmptyCatalog(
    isCatalogEmpty: Boolean,
    onReset: () -> Unit,
    onAddManual: () -> Unit,
    onAddWithAi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (isCatalogEmpty) "Каталог пока пуст" else "Ничего не найдено",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = if (isCatalogEmpty) {
                    "Добавьте первый продукт вручную или найдите его через ИИ. Все продукты хранятся только на устройстве."
                } else {
                    "Попробуйте изменить запрос или сбросить фильтры."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isCatalogEmpty) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAddManual, modifier = Modifier.weight(1f)) {
                        Text("Вручную")
                    }
                    OutlinedButton(onClick = onAddWithAi, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Через ИИ")
                    }
                }
            } else {
                TextButton(onClick = onReset) { Text("Сбросить фильтры") }
            }
        }
    }
}

@Composable
private fun AddProductSheet(
    onCreateManual: () -> Unit,
    onCreateWithAi: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Добавить продукт",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Создайте продукт вручную или попросите ИИ найти данные по названию.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCreateManual)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text("Создать вручную", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Ввести название, бренд, штрихкод и КБЖУ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCreateWithAi)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text("Создать через ИИ", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Найти продукт по названию или описанию. Запрос платный.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiProductPreviewSheet(
    product: Product,
    notes: String?,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    )
                }
            }
            if (product.source == ProductSource.AI) {
                Text(
                    text = "Данные найдены ИИ (${confidenceLabel(product)}). Проверьте их перед сохранением.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            notes?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "На 100 г: ${formatKcal(product.kcal100)} ккал · Б ${formatMacro(product.protein100)} · Ж ${formatMacro(product.fat100)} · У ${formatMacro(product.carbs100)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            product.barcode?.let {
                Text(
                    text = "Штрихкод: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Text("Редактировать")
                }
                Button(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Text("Сохранить")
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Отмена")
            }
        }
    }
}
