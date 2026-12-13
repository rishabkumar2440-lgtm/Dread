package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DreadDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepCyanInk,
    primaryContainer = CyanContainer,
    onPrimaryContainer = SoftCyan,
    secondary = VoltageCobalt,
    onSecondary = IceWhite,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = SoftCobalt,
    tertiary = ChampionshipGold,
    onTertiary = VoidBlack,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = SoftGold,
    background = VoidBlack,
    onBackground = IceWhite,
    surface = TacticalSlate,
    onSurface = IceWhite,
    surfaceVariant = ElevatedCarbon,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = TacticalSlate,
    surfaceContainer = ElevatedCarbon,
    surfaceContainerHigh = HighSurfaceCarbon,
    surfaceContainerHighest = HighestCarbon,
    outline = SteelBorder,
    outlineVariant = SubtleBorder,
    error = CrimsonAlert,
    onError = IceWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = IceWhite
)

val DreadShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DreadEmpireTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DreadDarkColorScheme,
        typography = DreadTypography,
        shapes = DreadShapes,
        content = content
    )
}
