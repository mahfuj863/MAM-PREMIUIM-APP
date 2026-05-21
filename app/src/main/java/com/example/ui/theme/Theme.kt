package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Indigo100,
    secondary = Slate400,
    tertiary = Orange500,
    background = Slate950,
    surface = Slate800,
    onPrimary = Slate950,
    onSecondary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    primaryContainer = Slate800,
    onPrimaryContainer = Color.White,
    surfaceVariant = Slate900,
    outline = Slate500
)

private val LightColorScheme = lightColorScheme(
    primary = Indigo600,
    secondary = Slate900,
    tertiary = Orange500,
    background = Color(0xFFF4F6F9), // Clean light gray
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Slate900,
    onBackground = Slate900,
    onSurface = Slate900,
    primaryContainer = Indigo100,
    onPrimaryContainer = Indigo900,
    surfaceVariant = Slate50,
    outline = Slate200
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
