package com.wattcoste.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/*
 * Tema Material 3 de WattCoste.
 * - En Android 12+ usa Dynamic Color (colores del fondo de pantalla del usuario).
 * - En versiones anteriores usa una paleta verde propia con contraste AA.
 * - Sigue el modo oscuro del sistema.
 */

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F0B0),
    onPrimaryContainer = Color(0xFF002204),
    secondary = Color(0xFF52634F),
    tertiary = Color(0xFF38656A),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DD496),
    onPrimary = Color(0xFF00390A),
    primaryContainer = Color(0xFF0F5314),
    onPrimaryContainer = Color(0xFFB8F0B0),
    secondary = Color(0xFFB9CCB4),
    tertiary = Color(0xFFA0CFD4),
    error = Color(0xFFFFB4AB),
)

/**
 * Aplica el tema de la app.
 *
 * @param darkTheme usa colores oscuros (por defecto, según el sistema).
 * @param dynamicColor usa Dynamic Color cuando el dispositivo lo admite.
 */
@Composable
fun WattCosteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
