package com.example.lancersim.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta clara
private val LightColors = lightColorScheme(
    primary = Color(0xFFB71C1C),     // Rojo oscuro (como sangre o energía)
    secondary = Color(0xFF212121),   // Gris oscuro
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF5F5F5),
    onPrimary = Color.White,
    onSecondary = Color.White,
)

// Paleta oscura (por si activas modo oscuro)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF5252),     // Rojo brillante
    secondary = Color(0xFFBDBDBD),
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    onPrimary = Color.Black,
    onSecondary = Color.Black,
)

@Composable
fun LancerSimTheme(
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}