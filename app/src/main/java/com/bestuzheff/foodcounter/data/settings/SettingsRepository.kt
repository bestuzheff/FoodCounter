package com.bestuzheff.foodcounter.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bestuzheff.foodcounter.domain.model.AppSettings
import com.bestuzheff.foodcounter.domain.model.Goals
import com.bestuzheff.foodcounter.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val goalKcal = intPreferencesKey("goal_kcal")
        val goalProtein = doublePreferencesKey("goal_protein")
        val goalFat = doublePreferencesKey("goal_fat")
        val goalCarbs = doublePreferencesKey("goal_carbs")
        val aiEnabled = booleanPreferencesKey("ai_enabled")
        val aiAskBeforeCall = booleanPreferencesKey("ai_ask_before_call")
        val aiModel = stringPreferencesKey("ai_model")
        val themeMode = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            onboardingDone = prefs[Keys.onboardingDone] ?: false,
            goals = Goals(
                kcal = prefs[Keys.goalKcal],
                protein = prefs[Keys.goalProtein],
                fat = prefs[Keys.goalFat],
                carbs = prefs[Keys.goalCarbs],
            ),
            aiEnabled = prefs[Keys.aiEnabled] ?: true,
            aiAskBeforeCall = prefs[Keys.aiAskBeforeCall] ?: true,
            aiModel = prefs[Keys.aiModel]?.takeIf { it.isNotBlank() } ?: "deepseek-chat",
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.themeMode] }
                ?: ThemeMode.SYSTEM,
        )
    }

    suspend fun completeOnboarding() {
        context.dataStore.edit { it[Keys.onboardingDone] = true }
    }

    suspend fun setGoals(goals: Goals) {
        context.dataStore.edit { prefs ->
            if (goals.kcal != null) prefs[Keys.goalKcal] = goals.kcal else prefs.remove(Keys.goalKcal)
            if (goals.protein != null) prefs[Keys.goalProtein] = goals.protein else prefs.remove(Keys.goalProtein)
            if (goals.fat != null) prefs[Keys.goalFat] = goals.fat else prefs.remove(Keys.goalFat)
            if (goals.carbs != null) prefs[Keys.goalCarbs] = goals.carbs else prefs.remove(Keys.goalCarbs)
        }
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.aiEnabled] = enabled }
    }

    suspend fun setAiAskBeforeCall(enabled: Boolean) {
        context.dataStore.edit { it[Keys.aiAskBeforeCall] = enabled }
    }

    suspend fun setAiModel(model: String) {
        context.dataStore.edit { it[Keys.aiModel] = model.trim().ifBlank { "deepseek-chat" } }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.themeMode] = mode.name }
    }
}
