package com.gexetr.eavehomemaintenance.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Eave owns its palette outright: both schemes are declared from slot constants and Material You
// dynamic colour is deliberately absent. The ember tertiary roles are the only alert colours.

private val LightColorScheme = lightColorScheme(
    primary = AmberDeep,
    onPrimary = Paper,
    primaryContainer = AmberPale,
    onPrimaryContainer = Ink,
    inversePrimary = Amber,
    secondary = AccentDeep,
    onSecondary = Paper,
    secondaryContainer = CopperPale,
    onSecondaryContainer = Ink,
    tertiary = EmberDark,
    onTertiary = Paper,
    tertiaryContainer = EmberPale,
    onTertiaryContainer = Ink,
    error = ErrorLight,
    onError = Paper,
    errorContainer = ErrorPaleLight,
    onErrorContainer = ErrorInkLight,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperShade,
    onSurfaceVariant = InkLift,
    surfaceTint = AmberDeep,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    outline = Muted,
    outlineVariant = PaperDim,
    scrim = Bezel,
    surfaceBright = PaperBright,
    surfaceContainer = PaperShade,
    surfaceContainerHigh = PaperDim,
    surfaceContainerHighest = PaperDim,
    surfaceContainerLow = Paper,
    surfaceContainerLowest = PaperBright,
    surfaceDim = PaperDim,
)

private val DarkColorScheme = darkColorScheme(
    primary = Amber,
    onPrimary = OnVerdigris,
    primaryContainer = AmberDeep,
    onPrimaryContainer = AmberPale,
    inversePrimary = AmberDeep,
    secondary = CopperLight,
    onSecondary = Ink,
    secondaryContainer = AccentDeep,
    onSecondaryContainer = CopperPale,
    tertiary = EmberLight,
    onTertiary = Ink,
    tertiaryContainer = EmberDeep,
    onTertiaryContainer = EmberPale,
    error = ErrorDark,
    onError = Ink,
    errorContainer = ErrorPaleDark,
    onErrorContainer = ErrorInkDark,
    background = Ink,
    onBackground = Paper,
    surface = Ink,
    onSurface = Paper,
    surfaceVariant = InkSoft,
    onSurfaceVariant = TextDarkVariant,
    surfaceTint = Amber,
    inverseSurface = Paper,
    inverseOnSurface = Ink,
    outline = BezelRim,
    outlineVariant = InkLift,
    scrim = Bezel,
    surfaceBright = InkLift,
    surfaceContainer = InkSoft,
    surfaceContainerHigh = InkLift,
    surfaceContainerHighest = SurfaceHighDark,
    surfaceContainerLow = Ink,
    surfaceContainerLowest = Ink,
    surfaceDim = Ink,
)

@Composable
fun PlayKilnTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PlayKilnTypography,
        shapes = PlayKilnShapes,
        content = content,
    )
}
