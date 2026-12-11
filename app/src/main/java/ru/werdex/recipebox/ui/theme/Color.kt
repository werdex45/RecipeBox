package ru.werdex.recipebox.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val BrowseLightButton = listOf(Color(0xFF5C7650), Color(0xFF354D2E), Color(0xFF445F39))
internal val BrowseDarkButton = listOf(Color(0xFF4B6347), Color(0xFF263D2B), Color(0xFF415B3F))
internal val BrowseLightDock = listOf(Color(0xC4F6F8EE), Color(0xB2E4ECD9), Color(0xC3CCDABB))
internal val BrowseDarkDock = listOf(Color(0xC0394838), Color(0xBA233326), Color(0xC3354935))
internal val BrowseButtonText = Color(0xFFF6F8F0)
internal val BrowseButtonRim = Color(0xFF9CB08D)

internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF466239),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8E8B4),
    onPrimaryContainer = Color(0xFF102008),
    inversePrimary = Color(0xFFACC996),
    secondary = Color(0xFF575F4D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBE5CD),
    onSecondaryContainer = Color(0xFF151E10),
    tertiary = Color(0xFF805444),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBCE),
    onTertiaryContainer = Color(0xFF321205),
    background = Color(0xFFFAF9F0),
    onBackground = Color(0xFF1C3020),
    surface = Color(0xFFFAF9F0),
    onSurface = Color(0xFF1C3020),
    surfaceVariant = Color(0xFFE0E4D6),
    onSurfaceVariant = Color(0xFF43483D),
    surfaceBright = Color(0xFFFAF9F0),
    surfaceDim = Color(0xFFDADBD1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F4EA),
    surfaceContainer = Color(0xFFEEEEE4),
    surfaceContainerHigh = Color(0xFFE8E9DF),
    surfaceContainerHighest = Color(0xFFE2E3D9),
    inverseSurface = Color(0xFF2F312A),
    inverseOnSurface = Color(0xFFF1F1E7),
    outline = Color(0xFF74796C),
    outlineVariant = Color(0xFFC4C8BA),
    primaryFixed = Color(0xFFC8E8B4),
    primaryFixedDim = Color(0xFFACC996),
    onPrimaryFixed = Color(0xFF102008),
    onPrimaryFixedVariant = Color(0xFF334D27),
    secondaryFixed = Color(0xFFDBE5CD),
    secondaryFixedDim = Color(0xFFBFC9B2),
    onSecondaryFixed = Color(0xFF151E10),
    onSecondaryFixedVariant = Color(0xFF414A39),
    tertiaryFixed = Color(0xFFFFDBCE),
    tertiaryFixedDim = Color(0xFFF4B9A4),
    onTertiaryFixed = Color(0xFF321205),
    onTertiaryFixedVariant = Color(0xFF653D2E)
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFACC996),
    onPrimary = Color(0xFF1E3614),
    primaryContainer = Color(0xFF334D27),
    onPrimaryContainer = Color(0xFFC8E8B4),
    inversePrimary = Color(0xFF466239),
    secondary = Color(0xFFBFC9B2),
    onSecondary = Color(0xFF2A3323),
    secondaryContainer = Color(0xFF414A39),
    onSecondaryContainer = Color(0xFFDBE5CD),
    tertiary = Color(0xFFF4B9A4),
    onTertiary = Color(0xFF4B2619),
    tertiaryContainer = Color(0xFF653D2E),
    onTertiaryContainer = Color(0xFFFFDBCE),
    background = Color(0xFF151F18),
    onBackground = Color(0xFFFAFDF0),
    surface = Color(0xFF151F18),
    onSurface = Color(0xFFFAFDF0),
    surfaceVariant = Color(0xFF354A35),
    onSurfaceVariant = Color(0xFFC4C8BA),
    surfaceBright = Color(0xFF383A31),
    surfaceDim = Color(0xFF12140F),
    surfaceContainerLowest = Color(0xFF0D0F0A),
    surfaceContainerLow = Color(0xFF1E2E22),
    surfaceContainer = Color(0xFF263D2B),
    surfaceContainerHigh = Color(0xFF30482E),
    surfaceContainerHighest = Color(0xFF33352D),
    inverseSurface = Color(0xFFE2E3D9),
    inverseOnSurface = Color(0xFF2F312A),
    outline = Color(0xFF8E9385),
    outlineVariant = Color(0xFF43483D),
    primaryFixed = LightColorScheme.primaryFixed,
    primaryFixedDim = LightColorScheme.primaryFixedDim,
    onPrimaryFixed = LightColorScheme.onPrimaryFixed,
    onPrimaryFixedVariant = LightColorScheme.onPrimaryFixedVariant,
    secondaryFixed = LightColorScheme.secondaryFixed,
    secondaryFixedDim = LightColorScheme.secondaryFixedDim,
    onSecondaryFixed = LightColorScheme.onSecondaryFixed,
    onSecondaryFixedVariant = LightColorScheme.onSecondaryFixedVariant,
    tertiaryFixed = LightColorScheme.tertiaryFixed,
    tertiaryFixedDim = LightColorScheme.tertiaryFixedDim,
    onTertiaryFixed = LightColorScheme.onTertiaryFixed,
    onTertiaryFixedVariant = LightColorScheme.onTertiaryFixedVariant
)
