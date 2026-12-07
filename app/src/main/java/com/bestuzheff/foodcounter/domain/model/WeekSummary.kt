package com.bestuzheff.foodcounter.domain.model

import java.time.LocalDate

data class DayNutrition(
    val date: LocalDate,
    val nutrition: Nutrition,
    val entryCount: Int,
) {
    val hasEntries: Boolean get() = entryCount > 0
}

data class WeekSummary(
    val days: List<DayNutrition>,
) {
    val daysWithData: Int
        get() = days.count { it.hasEntries }

    val averageKcal: Double?
        get() {
            if (daysWithData == 0) return null
            return days.filter { it.hasEntries }.sumOf { it.nutrition.kcal } / daysWithData
        }

    val maxKcal: Double
        get() = days.maxOfOrNull { it.nutrition.kcal } ?: 0.0

    val totalKcal: Double
        get() = days.sumOf { it.nutrition.kcal }
}

fun buildWeekSummary(
    entries: List<DiaryEntry>,
    endDate: LocalDate,
    days: Int = 7,
): WeekSummary {
    require(days > 0) { "days must be positive" }
    val startDate = endDate.minusDays(days - 1L)
    val grouped = entries
        .filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
        .groupBy { it.date }

    val dayList = (0 until days).map { index ->
        val date = startDate.plusDays(index.toLong())
        val dayEntries = grouped[date].orEmpty()
        DayNutrition(
            date = date,
            nutrition = dayEntries.map { it.nutrition }.sumNutrition(),
            entryCount = dayEntries.size,
        )
    }
    return WeekSummary(days = dayList)
}
