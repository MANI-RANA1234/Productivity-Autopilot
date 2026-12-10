package com.example.productivityautopilot.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.productivityautopilot.notification.AppTheme

private val MidnightColorScheme = darkColorScheme(
    primary = MidnightPrimary,
    onPrimary = Color(0xFF00363D),
    primaryContainer = Color(0xFF004F58),
    onPrimaryContainer = Color(0xFF80F3FF),
    secondary = MidnightSecondary,
    onSecondary = Color(0xFF003251),
    secondaryContainer = Color(0xFF004975),
    onSecondaryContainer = Color(0xFFCBE6FF),
    tertiary = MidnightTertiary,
    background = MidnightBackground,
    onBackground = TextPrimaryDark,
    surface = MidnightSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineColorDark,
    error = ErrorRed
)

private val GraphiteColorScheme = darkColorScheme(
    primary = GraphitePrimary,
    onPrimary = Color(0xFF1E2228),
    primaryContainer = Color(0xFF343A43),
    onPrimaryContainer = Color(0xFFE2E7ED),
    secondary = GraphiteSecondary,
    onSecondary = Color(0xFF1E2228),
    secondaryContainer = Color(0xFF343A43),
    onSecondaryContainer = Color(0xFFE2E7ED),
    tertiary = GraphitePrimary,
    background = GraphiteBackground,
    onBackground = GraphiteTextPrimary,
    surface = GraphiteSurface,
    onSurface = GraphiteTextPrimary,
    surfaceVariant = GraphiteSurfaceVariant,
    onSurfaceVariant = GraphiteTextSecondary,
    outline = Color(0xFF363B44),
    error = ErrorRed
)

private val NordColorScheme = darkColorScheme(
    primary = NordPrimary,
    onPrimary = Color(0xFF1B232D),
    primaryContainer = Color(0xFF374457),
    onPrimaryContainer = Color(0xFFD8EEF5),
    secondary = NordSecondary,
    onSecondary = Color(0xFF1B232D),
    secondaryContainer = Color(0xFF374457),
    onSecondaryContainer = Color(0xFFD8EEF5),
    tertiary = NordPrimary,
    background = NordBackground,
    onBackground = NordTextPrimary,
    surface = NordSurface,
    onSurface = NordTextPrimary,
    surfaceVariant = NordSurfaceVariant,
    onSurfaceVariant = NordTextSecondary,
    outline = Color(0xFF434C5E),
    error = ErrorRed
)

private val DuskColorScheme = darkColorScheme(
    primary = DuskPrimary,
    onPrimary = Color(0xFF221833),
    primaryContainer = Color(0xFF403456),
    onPrimaryContainer = Color(0xFFEAE0FA),
    secondary = DuskSecondary,
    onSecondary = Color(0xFF221833),
    secondaryContainer = Color(0xFF403456),
    onSecondaryContainer = Color(0xFFEAE0FA),
    tertiary = DuskPrimary,
    background = DuskBackground,
    onBackground = DuskTextPrimary,
    surface = DuskSurface,
    onSurface = DuskTextPrimary,
    surfaceVariant = DuskSurfaceVariant,
    onSurfaceVariant = DuskTextSecondary,
    outline = Color(0xFF443C54),
    error = ErrorRed
)

private val EmberColorScheme = darkColorScheme(
    primary = EmberPrimary,
    onPrimary = Color(0xFF2A1C14),
    primaryContainer = Color(0xFF4D382A),
    onPrimaryContainer = Color(0xFFF7E4D7),
    secondary = EmberSecondary,
    onSecondary = Color(0xFF2A1C14),
    secondaryContainer = Color(0xFF4D382A),
    onSecondaryContainer = Color(0xFFF7E4D7),
    tertiary = EmberPrimary,
    background = EmberBackground,
    onBackground = EmberTextPrimary,
    surface = EmberSurface,
    onSurface = EmberTextPrimary,
    surfaceVariant = EmberSurfaceVariant,
    onSurfaceVariant = EmberTextSecondary,
    outline = Color(0xFF4A3B33),
    error = ErrorRed
)

private val SageColorScheme = darkColorScheme(
    primary = SagePrimary,
    onPrimary = Color(0xFF1C2619),
    primaryContainer = Color(0xFF3D4E3A),
    onPrimaryContainer = Color(0xFFE1ECE0),
    secondary = SageSecondary,
    onSecondary = Color(0xFF1C2619),
    secondaryContainer = Color(0xFF3D4E3A),
    onSecondaryContainer = Color(0xFFE1ECE0),
    tertiary = SagePrimary,
    background = SageBackground,
    onBackground = SageTextPrimary,
    surface = SageSurface,
    onSurface = SageTextPrimary,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = SageTextSecondary,
    outline = Color(0xFF3E4F43),
    error = ErrorRed
)

private val OceanColorScheme = darkColorScheme(
    primary = OceanPrimary,
    onPrimary = Color(0xFF00344D),
    primaryContainer = Color(0xFF004C6D),
    onPrimaryContainer = Color(0xFFCBE6FF),
    secondary = OceanSecondary,
    onSecondary = Color(0xFF00344D),
    secondaryContainer = Color(0xFF004C6D),
    onSecondaryContainer = Color(0xFFCBE6FF),
    tertiary = OceanTertiary,
    background = OceanBackground,
    onBackground = TextPrimaryDark,
    surface = OceanSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = OceanSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = Color(0xFF223348),
    error = ErrorRed
)

private val ForestColorScheme = darkColorScheme(
    primary = ForestPrimary,
    onPrimary = Color(0xFF003822),
    primaryContainer = Color(0xFF005230),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = ForestSecondary,
    onSecondary = Color(0xFF003822),
    secondaryContainer = Color(0xFF005230),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = ForestTertiary,
    background = ForestBackground,
    onBackground = TextPrimaryDark,
    surface = ForestSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ForestSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = Color(0xFF223B2A),
    error = ErrorRed
)

private val SandColorScheme = lightColorScheme(
    primary = SandPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEFE6D5),
    onPrimaryContainer = Color(0xFF5E462E),
    secondary = SandSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFE6D5),
    onSecondaryContainer = Color(0xFF5E462E),
    tertiary = SandPrimary,
    background = SandBackground,
    onBackground = SandTextPrimary,
    surface = SandSurface,
    onSurface = SandTextPrimary,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = SandTextSecondary,
    outline = Color(0xFFD3C8B4),
    error = Color(0xFFDC2626)
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0369A1),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0369A1),
    tertiary = LightTertiary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = OutlineColorLight,
    error = Color(0xFFDC2626)
)

@Composable
fun ProductivityAutopilotTheme(
    theme: AppTheme = AppTheme.SYSTEM_DEFAULT,
    content: @Composable () -> Unit
) {
    val isDarkSystem = isSystemInDarkTheme()
    val effectiveTheme = if (theme == AppTheme.SYSTEM_DEFAULT) {
        if (isDarkSystem) AppTheme.MIDNIGHT else AppTheme.LIGHT
    } else {
        theme
    }

    val colorScheme = when (effectiveTheme) {
        AppTheme.SYSTEM_DEFAULT -> if (isDarkSystem) MidnightColorScheme else LightColorScheme
        AppTheme.MIDNIGHT -> MidnightColorScheme
        AppTheme.GRAPHITE -> GraphiteColorScheme
        AppTheme.NORD -> NordColorScheme
        AppTheme.DUSK -> DuskColorScheme
        AppTheme.EMBER -> EmberColorScheme
        AppTheme.SAGE -> SageColorScheme
        AppTheme.OCEAN -> OceanColorScheme
        AppTheme.FOREST -> ForestColorScheme
        AppTheme.SAND -> SandColorScheme
        AppTheme.LIGHT -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
