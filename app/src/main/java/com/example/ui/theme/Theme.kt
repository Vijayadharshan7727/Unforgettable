package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CockpitColorScheme = darkColorScheme(
    primary = ElectricCyan,
    secondary = AmberOrange,
    tertiary = SoftPurple,
    background = DeepNavyBlack,
    surface = CardDark,
    onBackground = Color.White,
    onSurface = Color.White,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    error = AlertRedPulsing
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark luxury mode for cockpit aesthetic
    dynamicColor: Boolean = false, // Disable dynamic colors to enforce branding
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CockpitColorScheme,
        typography = Typography, // uses DM Sans body adjustments
        content = content
    )
}
