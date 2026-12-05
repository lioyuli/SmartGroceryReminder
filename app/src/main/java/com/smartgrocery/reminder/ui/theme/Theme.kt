package com.smartgrocery.reminder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = SoftMintGreen,
    onPrimaryContainer = ForestGreenDark,
    secondary = Color(0xFF5D635A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6E4DA),
    onSecondaryContainer = Color(0xFF2A2C26),
    tertiary = Tertiary,
    onTertiary = Color.White,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    background = LightGreyBackground,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFAF6),
    surfaceContainer = Color(0xFFF3F1EA),
    surfaceContainerHigh = Color(0xFFEDEAE2),
    surfaceContainerHighest = Color(0xFFE7E3DA),
    outline = Outline,
    outlineVariant = OutlineVariant,
    error = AlertRed,
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Color(0xFFC9C9C4),
    onSecondary = Color(0xFF242422),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = Color(0xFFE6E6E1),
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = Color(0xFF5C3A14),
    onTertiaryContainer = Color(0xFFFFDDBB),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkCardSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF0D0D0D),
    surfaceContainerLow = Color(0xFF161615),
    surfaceContainer = Color(0xFF1F1F1E),
    surfaceContainerHigh = Color(0xFF282826),
    surfaceContainerHighest = Color(0xFF323230),
    outline = DarkOutline,
    outlineVariant = Color(0xFF444440),
    error = DarkAlertRed,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * Screen headings and emphasised counts.
 *
 * In light mode the brand green reads as a title colour. On the near-black dark
 * surface the same role resolves to mint (#9ED4A2), which looks like coloured
 * body text rather than a heading — so dark mode uses the plain foreground.
 */
val ColorScheme.headingColor: Color
    get() = if (background.luminance() < 0.5f) onBackground else primary

/** Restrained corners for the editorial look: 4 / 8 / 10 / 14 / 20. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun SmartGroceryReminderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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
