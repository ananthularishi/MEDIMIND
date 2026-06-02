package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Standard light medical theme
private val LightColorScheme = lightColorScheme(
    primary = HealingTealPrimary,
    onPrimary = HealingOnPrimary,
    primaryContainer = HealingMintContainer,
    onPrimaryContainer = HealingTealSecondary,
    secondary = HealingTealSecondary,
    onSecondary = Color.White,
    tertiary = CriticalCoralRed,
    error = CriticalCoralRed,
    background = LightBackground,
    surface = LightSurface,
    onBackground = HighContrastTextDark,
    onSurface = HighContrastTextDark
)

// Standard dark medical theme
private val DarkColorScheme = darkColorScheme(
    primary = HealingMintContainer,
    onPrimary = HealingTealSecondary,
    primaryContainer = HealingTealPrimary,
    onPrimaryContainer = Color.White,
    secondary = HealingMintContainer,
    onSecondary = HealingTealSecondary,
    tertiary = SoftAlertOrange,
    error = CriticalCoralRed,
    background = DarkBackground,
    surface = DarkSurface,
    onBackground = HighContrastTextLight,
    onSurface = HighContrastTextLight
)

// Elderly high-contrast theme
private val HighContrastColorScheme = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2F1),
    onPrimaryContainer = Color.Black,
    secondary = Color.Black,
    onSecondary = Color.White,
    tertiary = Color(0xFFD32F2F),
    error = Color(0xFFD32F2F),
    background = Color.White,
    surface = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        highContrast -> HighContrastColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
