package com.bestuzheff.foodcounter.ui.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.repository.DiaryRepository
import com.bestuzheff.foodcounter.data.settings.SelectedDateStore
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.DiaryEntry
import com.bestuzheff.foodcounter.domain.model.Goals
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Nutrition
import com.bestuzheff.foodcounter.domain.model.WeekSummary
import com.bestuzheff.foodcounter.domain.model.buildWeekSummary
import com.bestuzheff.foodcounter.domain.model.sumNutrition
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DiaryUiState(
    val date: LocalDate = LocalDate.now(),
    val entries: List<DiaryEntry> = emptyList(),
    val week: WeekSummary = WeekSummary(emptyList()),
    val goals: Goals = Goals(),
    val loaded: Boolean = false,
) {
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
    private val selectedDateStore: SelectedDateStore,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedDate = selectedDateStore.date

    private val weekEntriesFlow = selectedDate.flatMapLatest { date ->
        diaryRepository.entriesBetween(date.minusDays(6), date)
    }

    val uiState = combine(
        selectedDate,
        weekEntriesFlow,
        settingsRepository.settings,
    ) { date, rangeEntries, settings ->
        DiaryUiState(
            date = date,
            entries = rangeEntries.filter { it.date == date },
            week = buildWeekSummary(rangeEntries, date),
            goals = settings.goals,
            loaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiaryUiState(),
    )

    fun previousDay() {
        selectedDateStore.previousDay()
    }

    fun nextDay() {
        selectedDateStore.nextDay()
    }

    fun setDate(date: LocalDate) {
        selectedDateStore.setDate(date)
    }

    fun updateEntry(id: Long, grams: Double, mealType: MealType) {
        if (grams <= 0) return
        viewModelScope.launch { diaryRepository.updateEntry(id, grams, mealType) }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { diaryRepository.delete(id) }
    }
}
