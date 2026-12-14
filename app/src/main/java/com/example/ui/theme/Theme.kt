package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = LembaraDarkPrimary,
    onPrimary = LembaraDarkOnPrimary,
    primaryContainer = LembaraDarkPrimaryContainer,
    onPrimaryContainer = LembaraDarkOnPrimaryContainer,
    secondary = LembaraDarkSecondary,
    onSecondary = LembaraDarkOnSecondary,
    secondaryContainer = LembaraDarkSecondaryContainer,
    onSecondaryContainer = LembaraDarkOnSecondaryContainer,
    background = LembaraDarkBackground,
    onBackground = LembaraDarkOnBackground,
    surface = LembaraDarkSurface,
    onSurface = LembaraDarkOnSurface,
    surfaceVariant = LembaraDarkSurfaceVariant,
    onSurfaceVariant = LembaraDarkOnSurfaceVariant,
    outline = LembaraDarkOutline,
    outlineVariant = LembaraDarkOutlineVariant,
    error = LembaraErrorDark
)

private val LightColorScheme = lightColorScheme(
    primary = LembaraLightPrimary,
    onPrimary = LembaraLightOnPrimary,
    primaryContainer = LembaraLightPrimaryContainer,
    onPrimaryContainer = LembaraLightOnPrimaryContainer,
    secondary = LembaraLightSecondary,
    onSecondary = LembaraLightOnSecondary,
    secondaryContainer = LembaraLightSecondaryContainer,
    onSecondaryContainer = LembaraLightOnSecondaryContainer,
    background = LembaraLightBackground,
    onBackground = LembaraLightOnBackground,
    surface = LembaraLightSurface,
    onSurface = LembaraLightOnSurface,
    surfaceVariant = LembaraLightSurfaceVariant,
    onSurfaceVariant = LembaraLightOnSurfaceVariant,
    outline = LembaraLightOutline,
    outlineVariant = LembaraLightOutlineVariant,
    error = LembaraErrorLight
)

@Composable
fun LembaraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Preserve warm paper editorial branding by default
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
