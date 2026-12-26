package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FindeezerExtendedColors(
    val auraStart: Color,
    val auraEnd: Color,
    val hairline: Color,
    val success: Color,
    val successContainer: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
)

private val LightExtendedColors = FindeezerExtendedColors(
    auraStart = LightAuraStart,
    auraEnd = LightAuraEnd,
    hairline = LightHairline,
    success = LightSuccess,
    successContainer = LightSuccessContainer,
    shimmerBase = Color(0xFFE7DFFA),
    shimmerHighlight = Color(0xFFF3EEFF),
)

private val DarkExtendedColors = FindeezerExtendedColors(
    auraStart = DarkAuraStart,
    auraEnd = DarkAuraEnd,
    hairline = DarkHairline,
    success = DarkSuccess,
    successContainer = DarkSuccessContainer,
    shimmerBase = Color(0xFF2B1D4A),
    shimmerHighlight = Color(0xFF3A2963),
)

val LocalFindeezerColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = LightAccentContainer,
    onPrimaryContainer = LightOnAccentContainer,
    secondary = LightSecondaryAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF9E5FF),
    onSecondaryContainer = Color(0xFF4A044E),
    tertiary = LightAccentDeep,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightMutedInk,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFFCF9FF),
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFF0E9FC),
    surfaceContainerHighest = LightHairline,
    outline = LightHairline,
    outlineVariant = Color(0xFFE7DFF6),
    error = LightError,
    errorContainer = LightErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF1D0036),
    primaryContainer = DarkAccentContainer,
    onPrimaryContainer = DarkOnAccentContainer,
    secondary = DarkSecondaryAccent,
    onSecondary = Color(0xFF310035),
    secondaryContainer = Color(0xFF4A194F),
    onSecondaryContainer = Color(0xFFFCE7FF),
    tertiary = DarkAccentDeep,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = Color(0xFF110A21),
    surfaceContainerLow = DarkBackground,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = DarkHairline,
    outline = DarkHairline,
    outlineVariant = Color(0xFF2D204B),
    error = DarkError,
    errorContainer = DarkErrorContainer,
)

val FindeezerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FindeezerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalFindeezerColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FindeezerTypography,
            shapes = FindeezerShapes,
            content = content,
        )
    }
}
