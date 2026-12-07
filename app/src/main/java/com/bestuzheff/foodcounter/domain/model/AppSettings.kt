package com.bestuzheff.foodcounter.domain.model

data class AppSettings(
    val onboardingDone: Boolean = false,
    val goals: Goals = Goals(),
    val aiEnabled: Boolean = true,
    val aiAskBeforeCall: Boolean = true,
    val aiModel: String = "deepseek-chat",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

enum class ThemeMode(val title: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная");
}
