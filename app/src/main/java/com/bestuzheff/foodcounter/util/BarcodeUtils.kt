package com.bestuzheff.foodcounter.util

import java.util.Locale

object BarcodeUtils {

    fun normalize(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length !in 8..14) return null
        return if (digits.length == 12) "0$digits" else digits
    }

    fun isNumeric(raw: String): Boolean = raw.isNotEmpty() && raw.all { it.isDigit() }

    /** Проверка контрольной суммы для EAN-8 / EAN-13 / UPC-A. */
    fun hasValidChecksum(barcode: String): Boolean {
        if (barcode.length != 8 && barcode.length != 13) return true
        if (!isNumeric(barcode)) return false
        val digits = barcode.map { it.digitToInt() }
        val check = digits.last()
        val sum = digits.dropLast(1).asReversed()
            .mapIndexed { index, digit -> digit * if (index % 2 == 0) 3 else 1 }
            .sum()
        return (10 - sum % 10) % 10 == check
    }

    fun formatForDisplay(barcode: String?): String = barcode.orEmpty()

    fun normalizeOrNull(raw: String): String? = normalize(raw)?.takeIf { hasValidChecksum(it) }

    fun looksLikeBarcode(raw: String): Boolean {
        val normalized = normalize(raw) ?: return false
        return normalized.length >= 8
    }

    fun normalizeName(raw: String): String = raw.trim().lowercase(Locale.ROOT)
}
