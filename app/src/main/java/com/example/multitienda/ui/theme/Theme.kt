package com.example.multitienda.ui.theme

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
    primary = BexNavyPrimaryDark,
    onPrimary = BexOnNavyPrimaryDark,
    primaryContainer = BexNavyContainerDark,
    onPrimaryContainer = BexOnNavyContainerDark,
    secondary = BexTealSecondaryDark,
    onSecondary = BexOnTealSecondaryDark,
    secondaryContainer = BexTealContainerDark,
    onSecondaryContainer = BexOnTealContainerDark,
    tertiary = BexAmberTertiaryDark,
    onTertiary = BexOnAmberTertiaryDark,
    tertiaryContainer = BexAmberContainerDark,
    onTertiaryContainer = BexOnAmberContainerDark,
    error = BexErrorDark,
    onError = BexOnErrorDark,
    errorContainer = BexErrorContainerDark,
    onErrorContainer = BexOnErrorContainerDark,
    background = BexBackgroundDark,
    onBackground = BexOnBackgroundDark,
    surface = BexSurfaceDark,
    onSurface = BexOnSurfaceDark,
    surfaceContainerLow = BexSurfaceContainerLowDark,
    surfaceContainer = BexSurfaceContainerDark,
    surfaceContainerHigh = BexSurfaceContainerHighDark,
    surfaceVariant = BexSurfaceVariantDark,
    onSurfaceVariant = BexOnSurfaceVariantDark,
    outline = BexOutlineDark,
    outlineVariant = BexOutlineVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = BexNavyPrimary,
    onPrimary = BexOnNavyPrimary,
    primaryContainer = BexNavyContainer,
    onPrimaryContainer = BexOnNavyContainer,
    secondary = BexTealSecondary,
    onSecondary = BexOnTealSecondary,
    secondaryContainer = BexTealContainer,
    onSecondaryContainer = BexOnTealContainer,
    tertiary = BexAmberTertiary,
    onTertiary = BexOnAmberTertiary,
    tertiaryContainer = BexAmberContainer,
    onTertiaryContainer = BexOnAmberContainer,
    error = BexError,
    onError = BexOnError,
    errorContainer = BexErrorContainer,
    onErrorContainer = BexOnErrorContainer,
    background = BexBackgroundLight,
    onBackground = BexOnBackgroundLight,
    surface = BexSurfaceLight,
    onSurface = BexOnSurfaceLight,
    surfaceContainerLow = BexSurfaceContainerLowLight,
    surfaceContainer = BexSurfaceContainerLight,
    surfaceContainerHigh = BexSurfaceContainerHighLight,
    surfaceVariant = BexSurfaceVariantLight,
    onSurfaceVariant = BexOnSurfaceVariantLight,
    outline = BexOutlineLight,
    outlineVariant = BexOutlineVariantLight
)

@Composable
fun MultiTiendaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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
