package com.aituner.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Material Color Utilities, Vibrant scheme from #8B62E3 at standard contrast.
private val LightColors = lightColorScheme(
    primary = Color(0xFF740EFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF5800C8),
    inversePrimary = Color(0xFFD1BCFF),
    secondary = Color(0xFF6C5677),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4D9FF),
    onSecondaryContainer = Color(0xFF533F5F),
    tertiary = Color(0xFF7A5079),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD6F9),
    onTertiaryContainer = Color(0xFF603960),
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1A24),
    surface = Color(0xFFFEF7FF),
    onSurface = Color(0xFF1D1A24),
    surfaceVariant = Color(0xFFE8DFF1),
    onSurfaceVariant = Color(0xFF4A4453),
    surfaceTint = Color(0xFF740EFF),
    surfaceBright = Color(0xFFFEF7FF),
    surfaceDim = Color(0xFFDFD7E6),
    surfaceContainer = Color(0xFFF3EBFA),
    surfaceContainerHigh = Color(0xFFEDE5F4),
    surfaceContainerHighest = Color(0xFFE7E0EE),
    surfaceContainerLow = Color(0xFFF9F1FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF322F3A),
    inverseOnSurface = Color(0xFFF6EEFD),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF7B7484),
    outlineVariant = Color(0xFFCBC3D5),
    scrim = Color(0xFF000000),
    primaryFixed = Color(0xFFEADDFF),
    primaryFixedDim = Color(0xFFD1BCFF),
    onPrimaryFixed = Color(0xFF24005B),
    onPrimaryFixedVariant = Color(0xFF5800C8),
    secondaryFixed = Color(0xFFF4D9FF),
    secondaryFixedDim = Color(0xFFD8BDE4),
    onSecondaryFixed = Color(0xFF261431),
    onSecondaryFixedVariant = Color(0xFF533F5F),
    tertiaryFixed = Color(0xFFFFD6F9),
    tertiaryFixedDim = Color(0xFFEAB6E5),
    onTertiaryFixed = Color(0xFF300D32),
    onTertiaryFixedVariant = Color(0xFF603960),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD1BCFF),
    onPrimary = Color(0xFF3D008F),
    primaryContainer = Color(0xFF5800C8),
    onPrimaryContainer = Color(0xFFEADDFF),
    inversePrimary = Color(0xFF740EFF),
    secondary = Color(0xFFD8BDE4),
    onSecondary = Color(0xFF3C2947),
    secondaryContainer = Color(0xFF533F5F),
    onSecondaryContainer = Color(0xFFF4D9FF),
    tertiary = Color(0xFFEAB6E5),
    onTertiary = Color(0xFF472248),
    tertiaryContainer = Color(0xFF603960),
    onTertiaryContainer = Color(0xFFFFD6F9),
    background = Color(0xFF15121C),
    onBackground = Color(0xFFE7E0EE),
    surface = Color(0xFF15121C),
    onSurface = Color(0xFFE7E0EE),
    surfaceVariant = Color(0xFF4A4453),
    onSurfaceVariant = Color(0xFFCBC3D5),
    surfaceTint = Color(0xFFD1BCFF),
    surfaceBright = Color(0xFF3B3743),
    surfaceDim = Color(0xFF15121C),
    surfaceContainer = Color(0xFF211E28),
    surfaceContainerHigh = Color(0xFF2C2833),
    surfaceContainerHighest = Color(0xFF37333E),
    surfaceContainerLow = Color(0xFF1D1A24),
    surfaceContainerLowest = Color(0xFF100D16),
    inverseSurface = Color(0xFFE7E0EE),
    inverseOnSurface = Color(0xFF322F3A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF958E9E),
    outlineVariant = Color(0xFF4A4453),
    scrim = Color(0xFF000000),
    primaryFixed = Color(0xFFEADDFF),
    primaryFixedDim = Color(0xFFD1BCFF),
    onPrimaryFixed = Color(0xFF24005B),
    onPrimaryFixedVariant = Color(0xFF5800C8),
    secondaryFixed = Color(0xFFF4D9FF),
    secondaryFixedDim = Color(0xFFD8BDE4),
    onSecondaryFixed = Color(0xFF261431),
    onSecondaryFixedVariant = Color(0xFF533F5F),
    tertiaryFixed = Color(0xFFFFD6F9),
    tertiaryFixedDim = Color(0xFFEAB6E5),
    onTertiaryFixed = Color(0xFF300D32),
    onTertiaryFixedVariant = Color(0xFF603960),
)

@Composable
internal fun TunerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

@Composable
internal fun tuningSuccessColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF9DE6AF) else Color(0xFF187647)
