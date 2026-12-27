package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = IndigoInk,
    onPrimary = Color.White,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = IndigoOnSoft,
    secondary = CrimsonAccent,
    onSecondary = Color.White,
    secondaryContainer = CrimsonSoft,
    onSecondaryContainer = CrimsonOnSoft,
    tertiary = AmberGold,
    onTertiary = Color.White,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = Color(0xFF563204),
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperBackground,
    onSurface = InkPrimary,
    surfaceVariant = PaperElevated,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = SheetWhite,
    surfaceContainerLow = Color(0xFFFDFBF8),
    surfaceContainer = Color(0xFFF6F2EC),
    surfaceContainerHigh = Color(0xFFEEE9E0),
    surfaceContainerHighest = Color(0xFFE6E0D6),
    outline = PaperOutline,
    outlineVariant = PaperOutlineSubtle,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF0C1C36),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFDCE7FA),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF4C0915),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = Color(0xFFFFD8DC),
    tertiary = Color(0xFFF2B749),
    onTertiary = Color(0xFF3E2700),
    tertiaryContainer = Color(0xFF5A3B06),
    onTertiaryContainer = Color(0xFFFFE5B0),
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkCanvas,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkElevated,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkSheet,
    surfaceContainerLow = Color(0xFF141D2E),
    surfaceContainer = Color(0xFF192438),
    surfaceContainerHigh = Color(0xFF212E46),
    surfaceContainerHighest = Color(0xFF2A3955),
    outline = DarkOutline,
    outlineVariant = Color(0xFF233047),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MeroQuotationTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
