package com.kora.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = AppleTextBlack,
    secondary = AppleBlue,
    tertiary = AppleGreen,
    background = AppleSystemGray6,
    surface = AppleWhite,
    onPrimary = AppleWhite,
    onSecondary = AppleWhite,
    onTertiary = AppleWhite,
    onBackground = AppleTextBlack,
    onSurface = AppleTextBlack,
    error = AppleRed,
    outline = AppleGrayInput
)

@Composable
fun KoraTheme(
    content: @Composable () -> Unit
) {
    // Forzamos el esquema de colores claro para toda la aplicación
    val colorScheme = LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            // Siempre usamos iconos oscuros en la barra de estado (porque el fondo es claro)
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
