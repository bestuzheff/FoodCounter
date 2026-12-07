package com.bestuzheff.foodcounter.ui.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.repository.DiaryRepository
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.DiaryEntry
import com.bestuzheff.foodcounter.domain.model.Goals
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Nutrition
import com.bestuzheff.foodcounter.domain.model.sumNutrition
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DiaryUiState(
    val date: LocalDate = LocalDate.now(),
    val entries: List<DiaryEntry> = emptyList(),
    val goals: Goals = Goals(),
    val loaded: Boolean = false,
) {
    val totals: Nutrition
        get() = entries.map { it.nutrition }.sumNutrition()

    val isToday: Boolean
        get() = date == LocalDate.now()

    fun entriesFor(meal: MealType): List<DiaryEntry> =
        entries.filter { it.mealType == meal }

    fun totalFor(meal: MealType): Nutrition =
        entriesFor(meal).map { it.nutrition }.sumNutrition()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DiaryViewModel @Inject constructor(
    private val diaryRepository: DiaryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    private val entriesFlow = selectedDate.flatMapLatest { diaryRepository.entriesFor(it) }

    val uiState = combine(
        selectedDate,
        entriesFlow,
        settingsRepository.settings,
    ) { date, entries, settings ->
        DiaryUiState(
            date = date,
            entries = entries,
            goals = settings.goals,
            loaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiaryUiState(),
    )

    fun previousDay() {
        selectedDate.update { it.minusDays(1) }
    }

    fun nextDay() {
        selectedDate.update { if (it < LocalDate.now()) it.plusDays(1) else it }
    }

    fun setDate(date: LocalDate) {
        selectedDate.value = if (date > LocalDate.now()) LocalDate.now() else date
    }

    fun updateGrams(id: Long, grams: Double) {
        if (grams <= 0) return
        viewModelScope.launch { diaryRepository.updateGrams(id, grams) }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { diaryRepository.delete(id) }
    }
}
