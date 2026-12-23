package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AccentEmerald,
    onPrimary = Color(0xFF042117),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = MintHighlight,
    secondary = PrimaryEmerald,
    onSecondary = TextPrimaryDark,
    secondaryContainer = ElevatedForestSurface,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = InfoTeal,
    onTertiary = ObsidianBg,
    tertiaryContainer = InfoContainerDark,
    onTertiaryContainer = Color(0xFF99F6E4),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = DeepPineSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ForestCardSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = DeepPineSurface,
    surfaceContainer = ForestCardSurface,
    surfaceContainerHigh = ElevatedForestSurface,
    surfaceContainerHighest = Color(0xFF1D362C),
    outline = SurfaceBorderDark,
    outlineVariant = Color(0xFF172B23),
    error = BearishRed,
    onError = Color.White,
    errorContainer = BearishContainerDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryEmerald,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = Color(0xFF023E2D),
    secondary = AccentEmerald,
    onSecondary = Color(0xFF042117),
    secondaryContainer = LightElevatedSurface,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = Color(0xFF0F766E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF115E59),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCardSurface,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightCardSurface,
    surfaceContainerHigh = LightElevatedSurface,
    surfaceContainerHighest = Color(0xFFD5E4DC),
    outline = SurfaceBorderLight,
    outlineVariant = Color(0xFFDAE6E0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = BearishContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AboyTraderTheme(
    darkTheme: Boolean = true,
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
