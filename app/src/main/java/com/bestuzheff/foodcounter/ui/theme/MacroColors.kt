package com.bestuzheff.foodcounter.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class MacroColors(
    val kcal: Color,
    val protein: Color,
    val fat: Color,
    val carbs: Color,
)

internal val LightMacroColors = MacroColors(
    kcal = Color(0xFF3F6212),
    protein = Color(0xFF2563EB),
    fat = Color(0xFFD97706),
    carbs = Color(0xFF7C3AED),
)

internal val DarkMacroColors = MacroColors(
    kcal = Color(0xFFBEF264),
    protein = Color(0xFF93C5FD),
    fat = Color(0xFFFCD34D),
    carbs = Color(0xFFC4B5FD),
)

val LocalMacroColors = staticCompositionLocalOf { LightMacroColors }

val MaterialTheme.macroColors: MacroColors
    @Composable
    @ReadOnlyComposable
    get() = LocalMacroColors.current
