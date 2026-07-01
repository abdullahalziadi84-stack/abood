package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = PremiumCoral,
    secondary = PremiumCarbsYellow,
    tertiary = PremiumProteinGreen,
    background = PremiumBG,
    surface = PremiumCardBg,
    onPrimary = Color.White,
    onSecondary = PremiumBG,
    onBackground = Color.White,
    onSurface = Color.White
  )

object NutriTheme {
    val background: Color
        @Composable
        get() = PremiumBG

    val surface: Color
        @Composable
        get() = PremiumCardBg

    val text: Color
        @Composable
        get() = PremiumTextPrimary

    val cardFill: Color
        @Composable
        get() = PremiumCardBgSecondary

    val border: Color
        @Composable
        get() = PremiumBorder

    val textSecondary: Color
        @Composable
        get() = PremiumTextSecondary
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark premium theme as requested
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = DarkColorScheme,
    typography = Typography,
    content = content
  )
}
