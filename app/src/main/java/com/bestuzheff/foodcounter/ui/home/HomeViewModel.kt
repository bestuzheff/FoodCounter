package com.bestuzheff.foodcounter.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.repository.DiaryRepository
import com.bestuzheff.foodcounter.data.settings.SelectedDateStore
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.DiaryEntry
import com.bestuzheff.foodcounter.domain.model.Goals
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
import java.time.LocalDate
import javax.inject.Inject

data class HomeUiState(
    val date: LocalDate = LocalDate.now(),
    val entries: List<DiaryEntry> = emptyList(),
    val goals: Goals = Goals(),
    val week: WeekSummary = WeekSummary(emptyList()),
    val loaded: Boolean = false,
) {
    val totals: Nutrition
        get() = entries.map { it.nutrition }.sumNutrition()

    val remainingKcal: Int?
        get() = goals.kcal?.let { it - totals.kcalRounded }

    val kcalProgress: Float?
        get() = goals.kcal
            ?.takeIf { it > 0 }
            ?.let { totals.kcal.toFloat() / it }

    fun macroProgress(value: Double, goal: Double?): Float? =
        goal?.takeIf { it > 0 }?.let { (value / it).toFloat() }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    diaryRepository: DiaryRepository,
    settingsRepository: SettingsRepository,
    selectedDateStore: SelectedDateStore,
) : ViewModel() {

    private val selectedDate = selectedDateStore.date

    private val entriesFlow = selectedDate.flatMapLatest { date ->
        diaryRepository.entriesBetween(date.minusDays(6), date)
    }

    val uiState = combine(
        selectedDate,
        entriesFlow,
        settingsRepository.settings,
    ) { date, entries, settings ->
        HomeUiState(
            date = date,
            entries = entries.filter { it.date == date },
            goals = settings.goals,
            week = buildWeekSummary(entries, date),
            loaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )
}
