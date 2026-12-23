
package com.example.atalaia.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = YellowPrimary,
    onPrimary = BlackBackground,

    secondary = GraySurface,
    onSecondary = WhiteText,

    tertiary = SuccessGreen,
    onTertiary = BlackBackground,

    background = BlackBackground,
    onBackground = WhiteText,

    surface = DarkSurface,
    onSurface = WhiteText,

    surfaceVariant = GraySurface,
    onSurfaceVariant = GrayText,

    error = DangerRed,
    onError = WhiteText
)

private val LightColorScheme = lightColorScheme(
    primary = YellowPrimary,
    onPrimary = BlackBackground,

    secondary = GraySurface,
    onSecondary = WhiteText,

    tertiary = SuccessGreen,
    onTertiary = BlackBackground,

    background = Color(0xFFF5F5F5),
    onBackground = BlackBackground,

    surface = WhiteText,
    onSurface = BlackBackground,

    surfaceVariant = Color(0xFFE5E5E5),
    onSurfaceVariant = GraySurface,

    error = DangerRed,
    onError = WhiteText
)

@Composable
fun AtalaiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                DarkColorScheme
            } else {
                LightColorScheme
            }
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
