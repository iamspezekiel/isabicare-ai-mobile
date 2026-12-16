package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = IndigoOnPrimary,
    primaryContainer = IndigoSecondary,
    onPrimaryContainer = IndigoOnBackground,
    secondary = IndigoSecondary,
    onSecondary = IndigoOnBackground,
    secondaryContainer = IndigoInputSurface,
    onSecondaryContainer = IndigoOnBackground,
    tertiary = WalkingStart,
    onTertiary = Color.White,
    background = IndigoBackground,
    onBackground = IndigoOnBackground,
    surface = IndigoSurface,
    onSurface = IndigoOnBackground,
    surfaceVariant = IndigoInputSurface,
    onSurfaceVariant = IndigoMutedText,
    outline = IndigoBorder,
    outlineVariant = IndigoBorder.copy(alpha = 0.6f),
    error = EmergencyRed,
    onError = Color.White,
    errorContainer = EmergencyRed.copy(alpha = 0.12f),
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = IndigoOnPrimaryDark,
    primaryContainer = IndigoSecondaryDark,
    onPrimaryContainer = IndigoOnBackgroundDark,
    secondary = IndigoSecondaryDark,
    onSecondary = IndigoOnBackgroundDark,
    secondaryContainer = IndigoInputSurfaceDark,
    onSecondaryContainer = IndigoOnBackgroundDark,
    tertiary = WalkingStart,
    onTertiary = Color.White,
    background = IndigoBackgroundDark,
    onBackground = IndigoOnBackgroundDark,
    surface = IndigoSurfaceDark,
    onSurface = IndigoOnBackgroundDark,
    surfaceVariant = IndigoInputSurfaceDark,
    onSurfaceVariant = IndigoMutedTextDark,
    outline = IndigoBorderDark,
    outlineVariant = IndigoBorderDark.copy(alpha = 0.6f),
    error = EmergencyRed,
    onError = Color.White,
    errorContainer = EmergencyRedDark,
    onErrorContainer = Color(0xFFFECACA)
)

@Composable
fun IsabiCareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = IsabiCareTypography,
        shapes = IsabiCareShapes,
        content = content
    )
}
