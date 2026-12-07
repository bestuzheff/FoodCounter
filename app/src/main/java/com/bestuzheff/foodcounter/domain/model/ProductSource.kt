package com.bestuzheff.foodcounter.domain.model

enum class ProductSource(val title: String) {
    MANUAL("Вручную"),
    OFF("Open Food Facts"),
    AI("ИИ");

    companion object {
        fun fromStorage(value: String?): ProductSource =
            entries.firstOrNull { it.name == value } ?: MANUAL
    }
}
