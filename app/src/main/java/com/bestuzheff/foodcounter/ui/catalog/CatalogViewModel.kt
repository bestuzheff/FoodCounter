package com.bestuzheff.foodcounter.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.repository.ProductRepository
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import com.bestuzheff.foodcounter.domain.usecase.LookupResult
import com.bestuzheff.foodcounter.domain.usecase.ProductLookupService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

enum class CatalogFilter(val title: String) {
    ALL("Все"),
    MANUAL("Вручную"),
    AI("ИИ"),
    OFF("OFF"),
}

enum class CatalogSort(val title: String) {
    RECENT("По недавним"),
    NAME("По названию"),
    NEWEST("Сначала новые"),
}

data class CatalogUiState(
    val query: String = "",
    val filter: CatalogFilter = CatalogFilter.ALL,
    val sort: CatalogSort = CatalogSort.RECENT,
    val products: List<Product> = emptyList(),
    val totalCount: Int = 0,
    val loaded: Boolean = false,
    val aiLoading: Boolean = false,
    val aiQuery: String = "",
    val aiResult: Product? = null,
    val aiNotes: String? = null,
    val aiError: String? = null,
)

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val lookupService: ProductLookupService,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(CatalogFilter.ALL)
    private val sortFlow = MutableStateFlow(CatalogSort.RECENT)
    private val aiState = MutableStateFlow(AiState())

    private data class AiState(
        val loading: Boolean = false,
        val query: String = "",
        val result: Product? = null,
        val notes: String? = null,
        val error: String? = null,
    )

    val uiState: StateFlow<CatalogUiState> = combine(
        productRepository.observeAll(),
        queryFlow,
        filterFlow,
        sortFlow,
        aiState,
    ) { products, query, filter, sort, ai ->
        CatalogUiState(
            query = query,
            filter = filter,
            sort = sort,
            products = filterAndSortProducts(products, query, filter, sort),
            totalCount = products.size,
            loaded = true,
            aiLoading = ai.loading,
            aiQuery = ai.query,
            aiResult = ai.result,
            aiNotes = ai.notes,
            aiError = ai.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CatalogUiState(),
    )

    fun onQueryChange(query: String) {
        queryFlow.value = query
    }

    fun setFilter(filter: CatalogFilter) {
        filterFlow.value = filter
    }

    fun setSort(sort: CatalogSort) {
        sortFlow.value = sort
    }

    fun resetFilters() {
        queryFlow.value = ""
        filterFlow.value = CatalogFilter.ALL
        sortFlow.value = CatalogSort.RECENT
    }

    fun searchWithAi(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2 || aiState.value.loading) return
        viewModelScope.launch {
            aiState.update {
                it.copy(
                    loading = true,
                    query = trimmed,
                    result = null,
                    notes = null,
                    error = null,
                )
            }
            when (val result = lookupService.lookupByName(trimmed)) {
                is LookupResult.Found -> aiState.update {
                    it.copy(
                        loading = false,
                        result = result.product,
                        notes = result.notes,
                    )
                }
                is LookupResult.NotFound -> aiState.update {
                    it.copy(
                        loading = false,
                        error = result.message ?: "Не удалось найти продукт через ИИ.",
                    )
                }
            }
        }
    }

    fun dismissAiDialog() {
        aiState.value = AiState()
    }

    fun saveAiProduct(onSaved: (Long) -> Unit = {}) {
        val product = aiState.value.result ?: return
        viewModelScope.launch {
            val id = productRepository.save(product)
            aiState.value = AiState()
            onSaved(id)
        }
    }
}

fun filterAndSortProducts(
    products: List<Product>,
    query: String,
    filter: CatalogFilter,
    sort: CatalogSort,
): List<Product> {
    val normalizedQuery = query.trim().lowercase(Locale.ROOT)
    val filtered = products.filter { product ->
        val matchesFilter = when (filter) {
            CatalogFilter.ALL -> true
            CatalogFilter.MANUAL -> product.source == ProductSource.MANUAL
            CatalogFilter.AI -> product.source == ProductSource.AI
            CatalogFilter.OFF -> product.source == ProductSource.OFF
        }
        if (!matchesFilter) return@filter false
        if (normalizedQuery.isEmpty()) return@filter true
        listOfNotNull(product.name, product.brand, product.barcode)
            .any { it.lowercase(Locale.ROOT).contains(normalizedQuery) }
    }

    return when (sort) {
        CatalogSort.RECENT -> filtered.sortedWith(
            compareByDescending<Product> { it.lastUsedAt ?: Long.MIN_VALUE }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
        CatalogSort.NAME -> filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
        CatalogSort.NEWEST -> filtered.sortedWith(
            compareByDescending<Product> { it.createdAt }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }
}
