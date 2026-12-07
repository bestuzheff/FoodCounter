package com.bestuzheff.foodcounter.domain

import com.bestuzheff.foodcounter.domain.model.DiaryEntry
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.buildWeekSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HomeSummaryTest {

    private val endDate = LocalDate.of(2026, 12, 7)

    private fun entry(
        date: LocalDate,
        kcal100: Double,
        grams: Double = 100.0,
    ) = DiaryEntry(
        date = date,
        mealType = MealType.BREAKFAST,
        productId = null,
        productName = "Тест",
        grams = grams,
        kcal100 = kcal100,
        protein100 = 10.0,
        fat100 = 5.0,
        carbs100 = 20.0,
    )

    @Test
    fun `week summary includes seven days and empty days are not averaged`() {
        val summary = buildWeekSummary(
            entries = listOf(
                entry(endDate, kcal100 = 200.0),
                entry(endDate.minusDays(2), kcal100 = 100.0),
            ),
            endDate = endDate,
        )

        assertEquals(7, summary.days.size)
        assertEquals(2, summary.daysWithData)
        assertEquals(150.0, summary.averageKcal!!, 0.001)
        assertEquals(200.0, summary.maxKcal, 0.001)
        assertEquals(300.0, summary.totalKcal, 0.001)
    }

    @Test
    fun `week summary ignores entries outside range`() {
        val summary = buildWeekSummary(
            entries = listOf(
                entry(endDate.minusDays(8), kcal100 = 500.0),
                entry(endDate, kcal100 = 50.0),
            ),
            endDate = endDate,
        )

        assertEquals(1, summary.daysWithData)
        assertEquals(50.0, summary.averageKcal!!, 0.001)
        assertEquals(50.0, summary.maxKcal, 0.001)
    }

    @Test
    fun `average is null when there are no entries`() {
        val summary = buildWeekSummary(entries = emptyList(), endDate = endDate)

        assertEquals(7, summary.days.size)
        assertEquals(0, summary.daysWithData)
        assertNull(summary.averageKcal)
        assertEquals(0.0, summary.maxKcal, 0.001)
    }

    @Test
    fun `entry totals are scaled by grams`() {
        val summary = buildWeekSummary(
            entries = listOf(entry(endDate, kcal100 = 250.0, grams = 200.0)),
            endDate = endDate,
        )

        assertEquals(500.0, summary.days.last().nutrition.kcal, 0.001)
        assertEquals(20.0, summary.days.last().nutrition.protein, 0.001)
    }
}
