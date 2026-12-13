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
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageContainer,
    onSecondaryContainer = SageOnContainer,
    tertiary = SaffronTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SaffronContainer,
    onTertiaryContainer = SaffronOnContainer,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonOnContainer,
    background = WarmCanvas,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSandSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFCFD),
    surfaceContainer = Color(0xFFF6F8FA),
    surfaceContainerHigh = Color(0xFFEFF3F6),
    surfaceContainerHighest = Color(0xFFE7ECF0),
    outline = HairlineBorder,
    outlineVariant = HairlineBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = EmeraldContainer,
    secondary = SageContainer,
    onSecondary = SageOnContainer,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = SageContainer,
    tertiary = Color(0xFFFFB77B),
    onTertiary = SaffronOnContainer,
    tertiaryContainer = Color(0xFF5D3408),
    onTertiaryContainer = SaffronContainer,
    error = Color(0xFFFF8A8A),
    onError = CrimsonOnContainer,
    errorContainer = Color(0xFF5F1818),
    onErrorContainer = CrimsonContainer,
    background = DarkCanvas,
    onBackground = Color(0xFFF2F1EC),
    surface = DarkSurface,
    onSurface = Color(0xFFF2F1EC),
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = Color(0xFFB4B8B5),
    outline = DarkOutline,
    outlineVariant = DarkOutline
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MenuCostTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
