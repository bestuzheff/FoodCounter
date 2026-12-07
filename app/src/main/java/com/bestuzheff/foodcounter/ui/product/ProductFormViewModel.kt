package com.bestuzheff.foodcounter.ui.product

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.repository.DiaryRepository
import com.bestuzheff.foodcounter.data.repository.ProductRepository
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import com.bestuzheff.foodcounter.ui.common.parseNumber
import com.bestuzheff.foodcounter.util.BarcodeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ProductFormUiState(
    val isEdit: Boolean = false,
    val loaded: Boolean = false,
    val name: String = "",
    val brand: String = "",
    val barcode: String = "",
    val kcal: String = "",
    val protein: String = "",
    val fat: String = "",
    val carbs: String = "",
    val grams: String = "100",
    val meal: MealType = MealType.forTime(java.time.LocalTime.now()),
    val addToDiary: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProductFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    private val diaryRepository: DiaryRepository,
) : ViewModel() {

    private val productId: Long = savedStateHandle.get<Long>("productId") ?: 0L
    private val dateEpochDay: Long = savedStateHandle.get<Long>("date") ?: 0L
    private val addToDiary: Boolean = dateEpochDay > 0
    private val initialBarcode: String = savedStateHandle.get<String>("barcode").orEmpty()
    private val initialName: String = savedStateHandle.get<String>("name").orEmpty()
    private val initialMeal: MealType = MealType.fromStorage(savedStateHandle.get<String>("meal"))

    private var existing: Product? = null

    private val _uiState = MutableStateFlow(
        ProductFormUiState(
            meal = initialMeal,
            addToDiary = addToDiary,
        )
    )
    val uiState: StateFlow<ProductFormUiState> = _uiState

    init {
        viewModelScope.launch {
            if (productId > 0) {
                val product = productRepository.findById(productId)
                if (product != null) {
                    existing = product
                    _uiState.update {
                        it.copy(
                            isEdit = true,
                            name = product.name,
                            brand = product.brand.orEmpty(),
                            barcode = product.barcode.orEmpty(),
                            kcal = numberForInput(product.kcal100),
                            protein = numberForInput(product.protein100),
                            fat = numberForInput(product.fat100),
                            carbs = numberForInput(product.carbs100),
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        name = initialName,
                        barcode = initialBarcode,
                    )
                }
            }
            _uiState.update { it.copy(loaded = true) }
        }
    }

    fun updateName(value: String) = _uiState.update { it.copy(name = value, error = null) }
    fun updateBrand(value: String) = _uiState.update { it.copy(brand = value, error = null) }
    fun updateBarcode(value: String) = _uiState.update { it.copy(barcode = value, error = null) }
    fun updateKcal(value: String) = _uiState.update { it.copy(kcal = value, error = null) }
    fun updateProtein(value: String) = _uiState.update { it.copy(protein = value, error = null) }
    fun updateFat(value: String) = _uiState.update { it.copy(fat = value, error = null) }
    fun updateCarbs(value: String) = _uiState.update { it.copy(carbs = value, error = null) }
    fun updateGrams(value: String) = _uiState.update { it.copy(grams = value, error = null) }
    fun updateMeal(value: MealType) = _uiState.update { it.copy(meal = value) }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        if (state.saving) return

        val name = state.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(error = "Укажите название продукта.") }
            return
        }
        val kcal = parseNumber(state.kcal)
        val protein = parseNumber(state.protein)
        val fat = parseNumber(state.fat)
        val carbs = parseNumber(state.carbs)
        if (kcal == null || protein == null || fat == null || carbs == null) {
            _uiState.update { it.copy(error = "Заполните все поля КБЖУ числами.") }
            return
        }
        if (kcal !in 0.0..900.0) {
            _uiState.update { it.copy(error = "Калории должны быть от 0 до 900.") }
            return
        }
        if (protein !in 0.0..100.0 || fat !in 0.0..100.0 || carbs !in 0.0..100.0) {
            _uiState.update { it.copy(error = "Белки, жиры и углеводы должны быть от 0 до 100 г.") }
            return
        }
        val barcode = if (state.barcode.isBlank()) {
            null
        } else {
            BarcodeUtils.normalize(state.barcode)
                ?: run {
                    _uiState.update { it.copy(error = "Штрихкод должен содержать 8–14 цифр.") }
                    return
                }
        }
        val grams = parseNumber(state.grams)
        if (addToDiary && (grams == null || grams <= 0)) {
            _uiState.update { it.copy(error = "Укажите количество в граммах.") }
            return
        }

        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            if (barcode != null) {
                val duplicate = productRepository.findByBarcode(barcode)
                if (duplicate != null && duplicate.id != existing?.id) {
                    _uiState.update {
                        it.copy(
                            saving = false,
                            error = "Продукт с таким штрихкодом уже есть: ${duplicate.name}",
                        )
                    }
                    return@launch
                }
            }

            val now = System.currentTimeMillis()
            val product = existing?.copy(
                name = name,
                brand = state.brand.trim().takeIf { it.isNotEmpty() },
                barcode = barcode,
                kcal100 = kcal,
                protein100 = protein,
                fat100 = fat,
                carbs100 = carbs,
                userEdited = true,
                updatedAt = now,
            ) ?: Product(
                name = name,
                brand = state.brand.trim().takeIf { it.isNotEmpty() },
                barcode = barcode,
                kcal100 = kcal,
                protein100 = protein,
                fat100 = fat,
                carbs100 = carbs,
                source = ProductSource.MANUAL,
                createdAt = now,
                updatedAt = now,
            )

            val id = productRepository.save(product)
            if (addToDiary && grams != null) {
                productRepository.markUsed(id)
                diaryRepository.addEntry(
                    product = product.copy(id = id),
                    grams = grams,
                    mealType = state.meal,
                    date = LocalDate.ofEpochDay(dateEpochDay),
                )
            }
            _uiState.update { it.copy(saving = false) }
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val product = existing ?: return
        viewModelScope.launch {
            productRepository.delete(product.id)
            onDeleted()
        }
    }

    private fun numberForInput(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}
