package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Premium Dark Theme Design Tokens
val PremiumBG = Color(0xFF0F0F0F)
val PremiumCardBg = Color(0xFF1A1A1A)
val PremiumCardBgSecondary = Color(0xFF222222)
val PremiumBorder = Color(0xFF2C2C2C)

val PremiumCoral = Color(0xFFE8633A)
val PremiumCoralLight = Color(0xFFF07A52)
val PremiumCoralDark = Color(0xFFC84E28)
val PremiumCoralGlow = Color(0xFFE8633A).copy(alpha = 0.18f)

val PremiumProteinGreen = Color(0xFF4CAF7D)
val PremiumCarbsYellow = Color(0xFFF5A623)
val PremiumFatsRed = Color(0xFFE85050)
val PremiumWaterBlue = Color(0xFF4A9EE8)

val PremiumTextPrimary = Color(0xFFFFFFFF)
val PremiumTextSecondary = Color(0xFF888888)

// Compatibility/Legacy fallbacks mapped to Premium tokens for safety
val NutriCoral = PremiumCoral
val NutriGold = PremiumCarbsYellow
val NutriCream = PremiumCardBg
val NutriCharcoal = PremiumBG
val NutriCreamDark = PremiumBorder
val NutriWhite = PremiumBG
val NutriGreenYum = PremiumProteinGreen
val NutriBlueWater = PremiumWaterBlue
val NutriGreyLight = PremiumTextSecondary
val NutriYellowStar = PremiumCarbsYellow
