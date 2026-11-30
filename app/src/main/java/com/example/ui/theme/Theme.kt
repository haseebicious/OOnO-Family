package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val UnoLightColorScheme = lightColorScheme(
    primary = UnoBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8ECFF),
    onPrimaryContainer = UnoBlueDark,
    secondary = UnoRed,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = UnoRedDark,
    tertiary = FlipPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE9DDFF),
    onTertiaryContainer = FlipPurpleDark,
    background = WarmCream,
    onBackground = InkDark,
    surface = Color.White,
    onSurface = InkDark,
    surfaceVariant = SoftCloud,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFD0D7E5),
)

private val UnoDarkSideColorScheme = darkColorScheme(
    primary = FlipTeal,
    onPrimary = Color(0xFF00201A),
    primaryContainer = FlipTealDark,
    onPrimaryContainer = Color(0xFFA7FFEB),
    secondary = FlipPink,
    onSecondary = Color.White,
    secondaryContainer = FlipPinkDark,
    onSecondaryContainer = Color(0xFFFFD8EC),
    tertiary = FlipOrange,
    onTertiary = Color.White,
    tertiaryContainer = FlipOrangeDark,
    onTertiaryContainer = Color(0xFFFFE0B2),
    background = IndigoNight,
    onBackground = Color(0xFFF5F2FF),
    surface = Color(0xFF231B45),
    onSurface = Color(0xFFF5F2FF),
    surfaceVariant = Color(0xFF2E2459),
    onSurfaceVariant = Color(0xFFC8C0E6),
    outline = Color(0xFF534785),
)

@Composable
fun UnoFamilyTheme(
    darkSideActive: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkSideActive) UnoDarkSideColorScheme else UnoLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = UnoTypography,
        content = content
    )
}
