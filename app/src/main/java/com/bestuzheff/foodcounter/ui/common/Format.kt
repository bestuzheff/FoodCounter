package com.bestuzheff.foodcounter.ui.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

private val RU_LOCALE = Locale("ru", "RU")

fun formatKcal(value: Double): String = value.roundToInt().toString()

fun formatMacro(value: Double): String = String.format(RU_LOCALE, "%.1f", value)

fun formatGrams(value: Double): String =
    if (value == floor(value)) value.roundToInt().toString()
    else String.format(RU_LOCALE, "%.1f", value)

fun parseNumber(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()

fun formatDate(date: LocalDate): String {
    val formatted = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", RU_LOCALE))
    return formatted.replaceFirstChar { it.uppercase(RU_LOCALE) }
}

fun formatDateShort(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM", RU_LOCALE))

fun formatWeekdayShort(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EE", RU_LOCALE))
        .replace(".", "")
        .replaceFirstChar { it.uppercase(RU_LOCALE) }

fun formatDateIso(date: LocalDate): String =
    date.format(DateTimeFormatter.ISO_LOCAL_DATE)
