package com.bestuzheff.foodcounter.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.repository.DiaryRepository
import com.bestuzheff.foodcounter.data.repository.ProductRepository
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.usecase.LookupResult
import com.bestuzheff.foodcounter.domain.usecase.ProductLookupService
import com.bestuzheff.foodcounter.util.BarcodeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data object LookingUp : ScannerUiState
    data class Found(
        val product: Product,
        val local: Boolean,
        val notes: String? = null,
    ) : ScannerUiState

    data class NeedsAi(
        val barcode: String,
        val message: String? = null,
    ) : ScannerUiState

    data class NeedsAiName(
        val barcode: String,
        val message: String? = null,
        val loading: Boolean = false,
        val query: String = "",
        val error: String? = null,
    ) : ScannerUiState

    data class NotFound(
        val barcode: String,
        val aiAvailable: Boolean,
        val message: String? = null,
    ) : ScannerUiState
}

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val lookupService: ProductLookupService,
    private val productRepository: ProductRepository,
    private val diaryRepository: DiaryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val state: StateFlow<ScannerUiState> = _state

    private var lastBarcode: String? = null

    fun onBarcode(raw: String) {
        if (_state.value != ScannerUiState.Idle) return
        val barcode = BarcodeUtils.normalize(raw)
        if (barcode == null) {
            _state.value = ScannerUiState.NotFound(
                barcode = "",
                aiAvailable = false,
                message = "Некорректный штрихкод. Введите 8–14 цифр вручную.",
            )
            return
        }
        lastBarcode = barcode
        lookup(barcode, allowAi = false)
    }

    fun confirmAi() {
        val barcode = lastBarcode ?: return
        lookup(barcode, allowAi = true)
    }

    fun searchByName(query: String) {
        val barcode = lastBarcode ?: return
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        val current = _state.value as? ScannerUiState.NeedsAiName ?: return
        if (current.loading) return

        viewModelScope.launch {
            _state.value = current.copy(
                loading = true,
                query = trimmed,
                error = null,
            )
            when (val result = lookupService.lookupByName(trimmed)) {
                is LookupResult.Found -> {
                    _state.value = ScannerUiState.Found(
                        product = result.product.copy(barcode = barcode),
                        local = false,
                        notes = listOfNotNull(
                            result.notes?.takeIf { it.isNotBlank() },
                            "Найдено ИИ по названию или описанию.",
                        ).joinToString(" "),
                    )
                }
                is LookupResult.NotFound -> {
                    _state.value = current.copy(
                        loading = false,
                        query = trimmed,
                        error = result.message ?: "Не удалось найти продукт через ИИ.",
                    )
                }
            }
        }
    }

    fun dismissAiName() {
        val current = _state.value as? ScannerUiState.NeedsAiName ?: return
        _state.value = ScannerUiState.NotFound(
            barcode = current.barcode,
            aiAvailable = true,
            message = "Можно создать продукт вручную.",
        )
    }

    fun declineAi() {
        val barcode = lastBarcode.orEmpty()
        _state.value = ScannerUiState.NotFound(
            barcode = barcode,
            aiAvailable = true,
            message = "ИИ не использовался. Можно создать продукт вручную.",
        )
    }

    fun retry() {
        val barcode = lastBarcode
        if (barcode == null) {
            reset()
        } else {
            lookup(barcode, allowAi = false)
        }
    }

    fun reset() {
        lastBarcode = null
        _state.value = ScannerUiState.Idle
    }

    fun saveProductToCatalog(onSaved: (Long) -> Unit) {
        val found = _state.value as? ScannerUiState.Found ?: return
        viewModelScope.launch {
            val existing = found.product.barcode?.let { productRepository.findByBarcode(it) }
            val resolved = existing ?: found.product
            val id = if (resolved.id > 0) {
                resolved.id
            } else {
                productRepository.save(resolved)
            }
            productRepository.markUsed(id)
            _state.value = ScannerUiState.Idle
            onSaved(id)
        }
    }

    fun addToDiary(
        product: Product,
        grams: Double,
        meal: MealType,
        date: LocalDate,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            val existing = product.barcode?.let { productRepository.findByBarcode(it) }
            val resolved = existing ?: product
            val id = if (resolved.id > 0) {
                resolved.id
            } else {
                productRepository.save(resolved)
            }
            productRepository.markUsed(id)
            diaryRepository.addEntry(resolved.copy(id = id), grams, meal, date)
            _state.value = ScannerUiState.Idle
            onSaved()
        }
    }

    private fun lookup(barcode: String, allowAi: Boolean) {
        viewModelScope.launch {
            _state.value = ScannerUiState.LookingUp
            when (val result = lookupService.lookupByBarcode(barcode, allowAi = allowAi)) {
                is LookupResult.Found -> {
                    _state.value = ScannerUiState.Found(
                        product = result.product,
                        local = result.local,
                        notes = result.notes,
                    )
                }
                is LookupResult.NotFound -> {
                    val settings = settingsRepository.settings.first()
                    _state.value = if (!allowAi && result.aiAvailable && settings.aiAskBeforeCall) {
                        ScannerUiState.NeedsAi(barcode = barcode, message = result.message)
                    } else if (allowAi) {
                        ScannerUiState.NeedsAiName(
                            barcode = barcode,
                            message = result.message,
                            error = result.message,
                        )
                    } else {
                        ScannerUiState.NotFound(
                            barcode = barcode,
                            aiAvailable = result.aiAvailable,
                            message = result.message ?: defaultNotFoundMessage(result.aiAvailable),
                        )
                    }
                }
            }
        }
    }

    private fun defaultNotFoundMessage(aiAvailable: Boolean): String =
        if (aiAvailable) {
            "Данные не найдены. Можно найти через ИИ или создать продукт вручную."
        } else {
            "Данные не найдены. Создайте продукт вручную — он сохранится в каталоге."
        }
}
