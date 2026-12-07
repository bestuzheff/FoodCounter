package com.bestuzheff.foodcounter.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bestuzheff.foodcounter.BuildConfig
import com.bestuzheff.foodcounter.domain.model.AppSettings
import com.bestuzheff.foodcounter.domain.model.ThemeMode
import com.bestuzheff.foodcounter.ui.common.formatDateIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: (() -> Unit)? = null) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    var keyVisible by remember { mutableStateOf(false) }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val text = viewModel.exportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(text.toByteArray(Charsets.UTF_8))
                        } ?: error("не удалось открыть файл для записи")
                    }
                }.onSuccess {
                    viewModel.showMessage("Данные экспортированы.")
                }.onFailure {
                    viewModel.showMessage("Ошибка экспорта: ${it.message ?: "неизвестная ошибка"}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                            it.readText()
                        }
                    }
                }.getOrNull()
                if (text == null) {
                    viewModel.showMessage("Не удалось прочитать файл.")
                } else {
                    pendingImport = text
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val settings = ui.settings
        if (settings == null) {
            Column(
                modifier = Modifier.padding(padding).fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionTitle("Дневная норма") }
            item {
                GoalsCard(
                    goals = ui.goals,
                    onGoalChange = viewModel::updateGoal,
                    onSave = viewModel::saveGoals,
                    onClear = viewModel::clearGoals,
                )
            }

            item { SectionTitle("DeepSeek") }
            item {
                AiCard(
                    settings = settings,
                    model = ui.model,
                    keyInput = ui.keyInput,
                    keyPresent = ui.keyPresent,
                    keyVisible = keyVisible,
                    testInProgress = ui.testInProgress,
                    onToggleKeyVisibility = { keyVisible = !keyVisible },
                    onKeyInput = viewModel::updateKeyInput,
                    onSaveKey = viewModel::saveKey,
                    onDeleteKey = viewModel::deleteKey,
                    onTestKey = viewModel::testKey,
                    onModelChange = viewModel::updateModel,
                    onSaveModel = viewModel::saveModel,
                    onAiEnabled = viewModel::setAiEnabled,
                    onAskBeforeCall = viewModel::setAskBeforeCall,
                )
            }

            item { SectionTitle("Оформление") }
            item {
                ThemeCard(
                    current = settings.themeMode,
                    onSelect = viewModel::setThemeMode,
                )
            }

            item { SectionTitle("Данные") }
            item {
                DataCard(
                    onExport = {
                        exportLauncher.launch("foodcounter-${formatDateIso(LocalDate.now())}.json")
                    },
                    onImport = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                )
            }

            item { SectionTitle("О приложении") }
            item { AboutCard() }
        }
    }

    pendingImport?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Импортировать данные?") },
            text = {
                Text(
                    "Все текущие продукты и записи дневника будут заменены данными из файла. " +
                        "Действие нельзя отменить."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingImport = null
                        viewModel.importJson(text)
                    }
                ) { Text("Заменить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun GoalsCard(
    goals: GoalInput,
    onGoalChange: (GoalField, String) -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Все поля необязательные. Если цели не заданы, приложение показывает только суммы съеденного.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = goals.kcal,
                onValueChange = { onGoalChange(GoalField.KCAL, it) },
                label = { Text("Калории, ккал") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = goals.protein,
                    onValueChange = { onGoalChange(GoalField.PROTEIN, it) },
                    label = { Text("Белки, г") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = goals.fat,
                    onValueChange = { onGoalChange(GoalField.FAT, it) },
                    label = { Text("Жиры, г") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = goals.carbs,
                onValueChange = { onGoalChange(GoalField.CARBS, it) },
                label = { Text("Углеводы, г") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Text("Сохранить цели")
                }
                TextButton(onClick = onClear) {
                    Text("Очистить")
                }
            }
        }
    }
}

@Composable
private fun AiCard(
    settings: AppSettings,
    model: String,
    keyInput: String,
    keyPresent: Boolean,
    keyVisible: Boolean,
    testInProgress: Boolean,
    onToggleKeyVisibility: () -> Unit,
    onKeyInput: (String) -> Unit,
    onSaveKey: () -> Unit,
    onDeleteKey: () -> Unit,
    onTestKey: () -> Unit,
    onModelChange: (String) -> Unit,
    onSaveModel: () -> Unit,
    onAiEnabled: (Boolean) -> Unit,
    onAskBeforeCall: (Boolean) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "ИИ используется, когда продукт не найден в каталоге и Open Food Facts: " +
                    "по штрихкоду или по названию. Запросы к DeepSeek платные.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SwitchRow(
                title = "Использовать ИИ",
                subtitle = "Разрешить поиск через DeepSeek",
                checked = settings.aiEnabled,
                onCheckedChange = onAiEnabled,
            )
            SwitchRow(
                title = "Спрашивать перед вызовом",
                subtitle = "Показывать подтверждение платного запроса",
                checked = settings.aiAskBeforeCall,
                onCheckedChange = onAskBeforeCall,
            )

            OutlinedTextField(
                value = keyInput,
                onValueChange = onKeyInput,
                label = { Text("API-ключ DeepSeek") },
                singleLine = true,
                visualTransformation = if (keyVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = onToggleKeyVisibility) {
                        Icon(
                            imageVector = if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (keyVisible) "Скрыть ключ" else "Показать ключ",
                        )
                    }
                },
                supportingText = {
                    Text(if (keyPresent) "Ключ сохранён на устройстве" else "Ключ не задан")
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSaveKey,
                    enabled = keyInput.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Сохранить ключ") }
                OutlinedButton(
                    onClick = onTestKey,
                    enabled = keyPresent && !testInProgress,
                    modifier = Modifier.weight(1f),
                ) {
                    if (testInProgress) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Проверить")
                }
            }
            if (keyPresent) {
                TextButton(onClick = onDeleteKey) {
                    Text("Удалить ключ", color = MaterialTheme.colorScheme.error)
                }
            }

            OutlinedTextField(
                value = model,
                onValueChange = onModelChange,
                label = { Text("Модель") },
                singleLine = true,
                supportingText = { Text("По умолчанию deepseek-chat") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = onSaveModel, modifier = Modifier.fillMaxWidth()) {
                Text("Сохранить модель")
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThemeCard(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = current == mode,
                        onClick = { onSelect(mode) },
                        label = { Text(mode.title) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DataCard(
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Резервная копия продуктов и дневника в JSON. API-ключ в файл не попадает.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Экспорт")
                }
                OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Импорт")
                }
            }
        }
    }
}

@Composable
private fun AboutCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("FoodCounter ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
            Text(
                "Данные о продуктах могут быть неточными. Всегда проверяйте КБЖУ по упаковке.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Источники данных: Open Food Facts (ODbL) и DeepSeek (ИИ). " +
                    "Продукты, добавленные вручную, хранятся только на устройстве.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Штрихкод и название продукта отправляются в Open Food Facts и DeepSeek только для поиска данных. " +
                    "Дневник и ключ API хранятся только на устройстве.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
