package com.bestuzheff.foodcounter.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.backup.BackupManager
import com.bestuzheff.foodcounter.data.remote.deepseek.DeepSeekProductSource
import com.bestuzheff.foodcounter.data.settings.ApiKeyStore
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.AppSettings
import com.bestuzheff.foodcounter.domain.model.Goals
import com.bestuzheff.foodcounter.domain.model.ThemeMode
import com.bestuzheff.foodcounter.ui.common.parseNumber
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

enum class GoalField { KCAL, PROTEIN, FAT, CARBS }

data class GoalInput(
    val kcal: String = "",
    val protein: String = "",
    val fat: String = "",
    val carbs: String = "",
) {
    fun with(field: GoalField, value: String): GoalInput = when (field) {
        GoalField.KCAL -> copy(kcal = value)
        GoalField.PROTEIN -> copy(protein = value)
        GoalField.FAT -> copy(fat = value)
        GoalField.CARBS -> copy(carbs = value)
    }

    companion object {
        fun from(goals: Goals): GoalInput = GoalInput(
            kcal = goals.kcal?.toString().orEmpty(),
            protein = goals.protein?.let(::trimNumber).orEmpty(),
            fat = goals.fat?.let(::trimNumber).orEmpty(),
            carbs = goals.carbs?.let(::trimNumber).orEmpty(),
        )

        private fun trimNumber(value: Double): String =
            if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
    }
}

data class SettingsUiState(
    val settings: AppSettings? = null,
    val goals: GoalInput = GoalInput(),
    val model: String = "",
    val keyInput: String = "",
    val keyPresent: Boolean = false,
    val testInProgress: Boolean = false,
    val message: String? = null,
    val initialized: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val apiKeyStore: ApiKeyStore,
    private val deepSeekProductSource: DeepSeekProductSource,
    private val backupManager: BackupManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { current ->
                    if (!current.initialized) {
                        current.copy(
                            settings = settings,
                            goals = GoalInput.from(settings.goals),
                            model = settings.aiModel,
                            keyPresent = apiKeyStore.hasKey(),
                            initialized = true,
                        )
                    } else {
                        current.copy(
                            settings = settings,
                            keyPresent = apiKeyStore.hasKey(),
                        )
                    }
                }
            }
        }
    }

    fun updateGoal(field: GoalField, value: String) {
        if (value.isNotEmpty() && value.any { !(it.isDigit() || it == ',' || it == '.') }) return
        _uiState.update { it.copy(goals = it.goals.with(field, value)) }
    }

    fun saveGoals() {
        val goals = parseGoals(_uiState.value.goals)
        if (goals == null) {
            showMessage("Проверьте цели: числа должны быть неотрицательными.")
            return
        }
        viewModelScope.launch {
            settingsRepository.setGoals(goals)
            showMessage("Цели сохранены.")
        }
    }

    fun clearGoals() {
        viewModelScope.launch {
            settingsRepository.setGoals(Goals())
            _uiState.update { it.copy(goals = GoalInput()) }
            showMessage("Цели очищены.")
        }
    }

    fun setAiEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAiEnabled(enabled) }
    }

    fun setAskBeforeCall(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAiAskBeforeCall(enabled) }
    }

    fun updateModel(value: String) {
        _uiState.update { it.copy(model = value) }
    }

    fun saveModel() {
        viewModelScope.launch {
            settingsRepository.setAiModel(_uiState.value.model)
            showMessage("Модель сохранена.")
        }
    }

    fun updateKeyInput(value: String) {
        _uiState.update { it.copy(keyInput = value) }
    }

    fun saveKey() {
        val key = _uiState.value.keyInput.trim()
        if (key.isEmpty()) {
            showMessage("Вставьте API-ключ DeepSeek.")
            return
        }
        apiKeyStore.setKey(key)
        _uiState.update { it.copy(keyInput = "", keyPresent = apiKeyStore.hasKey()) }
        showMessage("Ключ сохранён на устройстве.")
    }

    fun deleteKey() {
        apiKeyStore.setKey(null)
        _uiState.update { it.copy(keyPresent = false, keyInput = "") }
        showMessage("Ключ удалён.")
    }

    fun testKey() {
        if (_uiState.value.testInProgress) return
        viewModelScope.launch {
            _uiState.update { it.copy(testInProgress = true) }
            val result = deepSeekProductSource.testKey()
            _uiState.update { it.copy(testInProgress = false) }
            showMessage(
                result.fold(
                    onSuccess = { "Ключ работает: DeepSeek ответил." },
                    onFailure = { "Ошибка проверки: ${it.message ?: "неизвестная ошибка"}" },
                )
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    suspend fun exportJson(): String = backupManager.exportJson()

    fun importJson(text: String) {
        viewModelScope.launch {
            val result = backupManager.importJson(text)
            if (result.isSuccess) {
                val settings = settingsRepository.settings.first()
                _uiState.update {
                    it.copy(goals = GoalInput.from(settings.goals))
                }
                showMessage("Данные импортированы.")
            } else {
                showMessage("Ошибка импорта: ${result.exceptionOrNull()?.message ?: "неизвестная ошибка"}")
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun parseGoals(input: GoalInput): Goals? {
        val kcalText = input.kcal.trim()
        val proteinText = input.protein.trim()
        val fatText = input.fat.trim()
        val carbsText = input.carbs.trim()

        val kcal = if (kcalText.isEmpty()) null else parseNumber(kcalText) ?: return null
        val protein = if (proteinText.isEmpty()) null else parseNumber(proteinText) ?: return null
        val fat = if (fatText.isEmpty()) null else parseNumber(fatText) ?: return null
        val carbs = if (carbsText.isEmpty()) null else parseNumber(carbsText) ?: return null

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
}
