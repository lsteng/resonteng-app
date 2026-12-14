package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BedtimeDarkColorScheme = darkColorScheme(
    primary = CandleAmber,
    onPrimary = OnCandleAmber,
    primaryContainer = CandleAmberDeep,
    onPrimaryContainer = CandleAmberBright,
    secondary = MoonSage,
    onSecondary = OnMoonSage,
    secondaryContainer = MoonSageContainer,
    onSecondaryContainer = MoonSage,
    tertiary = CandleAmberBright,
    onTertiary = OnCandleAmber,
    background = MidnightObsidian,
    onBackground = ParchmentCream,
    surface = WarmCharcoal,
    onSurface = ParchmentCream,
    surfaceVariant = StudyWalnut,
    onSurfaceVariant = MutedSand,
    surfaceContainerLowest = MidnightObsidian,
    surfaceContainerLow = WarmCharcoal,
    surfaceContainer = StudyWalnut,
    surfaceContainerHigh = ElevatedWalnut,
    surfaceContainerHighest = ElevatedWalnut,
    outline = SubtleBorder,
    outlineVariant = StudyWalnut,
    error = SoftTerracotta,
    onError = OnTerracotta,
    errorContainer = TerracottaContainer,
    onErrorContainer = SoftTerracotta
)

private val BedtimeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ResonTengTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BedtimeDarkColorScheme,
        typography = BedtimeTypography,
        shapes = BedtimeShapes,
        content = content
    )
}
