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

private val LightColors = lightColorScheme(
    primary = IndigoSlate900,
    onPrimary = Color.White,
    primaryContainer = IndigoTint100,
    onPrimaryContainer = IndigoSlate900,
    secondary = Terracotta600,
    onSecondary = Color.White,
    secondaryContainer = Terracotta100,
    onSecondaryContainer = Color(0xFF692507),
    tertiary = Emerald700,
    onTertiary = Color.White,
    tertiaryContainer = Emerald100,
    onTertiaryContainer = Color(0xFF063C31),
    background = AlabasterCanvas,
    onBackground = InkPrimary,
    surface = WarmSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = HairlineStone,
    outlineVariant = Color(0xFFEAE5DB),
    error = Crimson700,
    onError = Color.White,
    errorContainer = Crimson100,
    onErrorContainer = Color(0xFF5D1313)
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = IndigoSlate800,
    onPrimaryContainer = Color(0xFFD6E9FC),
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = Color(0xFF5A2711),
    onSecondaryContainer = Color(0xFFFFDBC9),
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF043429),
    tertiaryContainer = Color(0xFF0D4E40),
    onTertiaryContainer = Color(0xFFA7F3E0),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF223347),
    error = Color(0xFFF28B82),
    onError = Color(0xFF5C110C),
    errorContainer = Color(0xFF7D221D),
    onErrorContainer = Color(0xFFFFDAD6)
)

val RefundRakshaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RefundRakshaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RefundRakshaTypography,
        shapes = RefundRakshaShapes,
        content = content
    )
}
