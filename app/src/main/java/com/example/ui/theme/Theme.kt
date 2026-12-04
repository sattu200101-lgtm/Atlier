package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AtelierLightColorScheme = lightColorScheme(
    primary = AtelierObsidian,
    onPrimary = AtelierPureWhite,
    primaryContainer = AtelierWarmSurface,
    onPrimaryContainer = AtelierObsidian,
    secondary = AtelierRoyalBlue,
    onSecondary = AtelierPureWhite,
    secondaryContainer = AtelierRoyalBlueSoft,
    onSecondaryContainer = AtelierRoyalBlue,
    tertiary = AtelierGold,
    onTertiary = AtelierPureWhite,
    tertiaryContainer = AtelierGoldSoft,
    onTertiaryContainer = AtelierObsidian,
    background = AtelierIvoryBg,
    onBackground = AtelierObsidian,
    surface = AtelierPureWhite,
    onSurface = AtelierObsidian,
    surfaceVariant = AtelierWarmSurface,
    onSurfaceVariant = AtelierSlate,
    outline = AtelierBorder,
    outlineVariant = AtelierBorder,
    error = AtelierError,
    onError = AtelierPureWhite,
    errorContainer = AtelierErrorSoft,
    onErrorContainer = AtelierError
)

private val ColorMutedDark = androidx.compose.ui.graphics.Color(0xFFA0A5B5)

private val AtelierDarkColorScheme = darkColorScheme(
    primary = AtelierDarkPrimary,
    onPrimary = AtelierDarkBg,
    primaryContainer = AtelierDarkSurfaceElevated,
    onPrimaryContainer = AtelierDarkPrimary,
    secondary = AtelierDarkAccent,
    onSecondary = AtelierDarkBg,
    secondaryContainer = AtelierDarkSurfaceElevated,
    onSecondaryContainer = AtelierDarkAccent,
    tertiary = AtelierGold,
    onTertiary = AtelierDarkBg,
    tertiaryContainer = AtelierDarkSurfaceElevated,
    onTertiaryContainer = AtelierGold,
    background = AtelierDarkBg,
    onBackground = AtelierDarkPrimary,
    surface = AtelierDarkSurface,
    onSurface = AtelierDarkPrimary,
    surfaceVariant = AtelierDarkSurfaceElevated,
    onSurfaceVariant = ColorMutedDark,
    outline = AtelierDarkBorder,
    outlineVariant = AtelierDarkBorder,
    error = AtelierError,
    onError = AtelierPureWhite
)

val AtelierShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AtelierTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AtelierDarkColorScheme else AtelierLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content
    )
}
