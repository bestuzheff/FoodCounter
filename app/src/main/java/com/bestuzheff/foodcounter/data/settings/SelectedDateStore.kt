package com.bestuzheff.foodcounter.data.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shared diary date. Home and Diary show the same day: changing the date in
 * Diary immediately changes the data on Home as well.
 */
@Singleton
class SelectedDateStore @Inject constructor() {

    private val _date = MutableStateFlow(LocalDate.now())
    val date: StateFlow<LocalDate> = _date.asStateFlow()

    fun setDate(date: LocalDate) {
        _date.value = if (date.isAfter(LocalDate.now())) LocalDate.now() else date
    }

    fun previousDay() {
        _date.value = _date.value.minusDays(1)
    }

    fun nextDay() {
        _date.value = if (_date.value < LocalDate.now()) {
            _date.value.plusDays(1)
        } else {
            _date.value
        }
    }
}
