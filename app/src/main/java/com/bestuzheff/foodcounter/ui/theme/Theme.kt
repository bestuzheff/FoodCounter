package com.bestuzheff.foodcounter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F6212),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F99D),
    onPrimaryContainer = Color(0xFF1A2E05),
    secondary = Color(0xFF4B5563),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E7EB),
    onSecondaryContainer = Color(0xFF111827),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = Color(0xFFFAFAF7),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFAFAF7),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE5E7EB),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFF9CA3AF),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceDim = Color(0xFFDADDD4),
    surfaceBright = Color(0xFFFAFAF7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F5F0),
    surfaceContainer = Color(0xFFEEF0E9),
    surfaceContainerHigh = Color(0xFFE8EAE3),
    surfaceContainerHighest = Color(0xFFE2E5DC),
    inverseSurface = Color(0xFF1F2937),
    inverseOnSurface = Color(0xFFF3F4F6),
    inversePrimary = Color(0xFFBEF264),
    outlineVariant = Color(0xFFD1D5DB),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBEF264),
    onPrimary = Color(0xFF1A2E05),
    primaryContainer = Color(0xFF365314),
    onPrimaryContainer = Color(0xFFECFCCB),
    secondary = Color(0xFF9CA3AF),
    onSecondary = Color(0xFF111827),
    secondaryContainer = Color(0xFF374151),
    onSecondaryContainer = Color(0xFFE5E7EB),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF134E4A),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0E1110),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF0E1110),
    onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF374151),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF6B7280),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceDim = Color(0xFF080B09),
    surfaceBright = Color(0xFF2A2F2B),
    surfaceContainerLowest = Color(0xFF050806),
    surfaceContainerLow = Color(0xFF111512),
    surfaceContainer = Color(0xFF171B18),
    surfaceContainerHigh = Color(0xFF1F241F),
    surfaceContainerHighest = Color(0xFF282E28),
    inverseSurface = Color(0xFFE5E7EB),
    inverseOnSurface = Color(0xFF1F2937),
    inversePrimary = Color(0xFF3F6212),
    outlineVariant = Color(0xFF374151),
    scrim = Color(0xFF000000),
)

@Composable
fun FoodCounterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalMacroColors provides if (darkTheme) DarkMacroColors else LightMacroColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content,
        )
    }
}
