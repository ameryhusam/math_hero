package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ChampionshipGold,
    onPrimary = MidnightSapphire,
    primaryContainer = DarkGoldContainer,
    onPrimaryContainer = ChampionshipGold,
    secondary = BrightSapphire,
    onSecondary = CrispWhite,
    secondaryContainer = DeepIndigo,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = EmeraldFastBright,
    onTertiary = MidnightSapphire,
    background = DarkCanvas,
    onBackground = TextPrimaryDark,
    surface = DarkCard,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = TextSecondaryDark,
    error = CrimsonErrorBright,
    onError = DarkCanvas,
    errorContainer = CrimsonDarkContainer,
    onErrorContainer = CrimsonErrorBright,
    outline = DarkCardElevated,
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalSapphire,
    onPrimary = CrispWhite,
    primaryContainer = SoftGoldContainer,
    onPrimaryContainer = MidnightSapphire,
    secondary = WarmAmber,
    onSecondary = CrispWhite,
    secondaryContainer = SoftSlateSurface,
    onSecondaryContainer = MidnightSapphire,
    tertiary = EmeraldFast,
    onTertiary = CrispWhite,
    background = ParchmentCream,
    onBackground = TextPrimaryLight,
    surface = CrispWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = TextSecondaryLight,
    error = CrimsonError,
    onError = CrispWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError,
    outline = SlateBorder,
)

val PythagorasShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PythagorasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PythagorasShapes,
        content = content,
    )
}
