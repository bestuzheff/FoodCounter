package com.bestuzheff.foodcounter.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.repository.DiaryRepository
import com.bestuzheff.foodcounter.data.repository.ProductRepository
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.usecase.LookupResult
import com.bestuzheff.foodcounter.domain.usecase.ProductLookupService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val results: List<Product> = emptyList(),
    val recent: List<Product> = emptyList(),
    val aiLoading: Boolean = false,
    val selectedProduct: Product? = null,
    val selectedNotes: String? = null,
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val diaryRepository: DiaryRepository,
    private val lookupService: ProductLookupService,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState

    init {
        viewModelScope.launch {
            productRepository.recent().collect { recent ->
                _uiState.update { it.copy(recent = recent) }
            }
        }
        viewModelScope.launch {
            queryFlow.flatMapLatest { productRepository.search(it) }.collect { results ->
                _uiState.update { it.copy(results = results) }
            }
        }
    }

    fun onQueryChange(query: String) {
        queryFlow.value = query
        _uiState.update { it.copy(query = query) }
    }

    fun selectProduct(product: Product, notes: String? = null) {
        _uiState.update { it.copy(selectedProduct = product, selectedNotes = notes) }
    }

    fun dismissSelection() {
        _uiState.update { it.copy(selectedProduct = null, selectedNotes = null) }
    }

    fun searchWithAi() {
        val query = _uiState.value.query.trim()
        if (query.length < 2) return
        viewModelScope.launch {
            _uiState.update { it.copy(aiLoading = true, message = null) }
            when (val result = lookupService.lookupByName(query)) {
                is LookupResult.Found -> _uiState.update {
                    it.copy(
                        aiLoading = false,
                        selectedProduct = result.product,
                        selectedNotes = result.notes,
                    )
                }
                is LookupResult.NotFound -> _uiState.update {
                    it.copy(
                        aiLoading = false,
                        message = result.message ?: "Не удалось найти продукт через ИИ.",
                    )
                }
            }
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
            _uiState.update { it.copy(selectedProduct = null, selectedNotes = null) }
            onSaved()
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
