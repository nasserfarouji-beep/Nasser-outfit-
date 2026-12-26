package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AtelierDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianVoid,
    primaryContainer = ChampagneMuted,
    onPrimaryContainer = ChampagneGold,
    secondary = RoseQuartz,
    onSecondary = ObsidianVoid,
    secondaryContainer = RoseContainer,
    onSecondaryContainer = RoseQuartz,
    tertiary = DeepSage,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = IvoryInk,
    surface = CharcoalVelvet,
    onSurface = IvoryInk,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = StoneSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = BottomBarSurface,
    surfaceContainer = CharcoalVelvet,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = SoftGraphite,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = MutedCrimson,
    onError = ObsidianVoid,
    errorContainer = CrimsonContainer,
    onErrorContainer = MutedCrimson
)

val AtelierShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AtelierTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AtelierDarkColorScheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content
    )
}
