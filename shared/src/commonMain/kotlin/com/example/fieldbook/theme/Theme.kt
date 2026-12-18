package com.example.fieldbook.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Brand: Field Green #15603E, Pin Amber #F2A93B, Paper #FAFAF7, Ink #1B2A22, green tint #CFE3D7.
// The only place colours are defined; UI code reads them from MaterialTheme.colorScheme.
private val LightColors = lightColorScheme(
    primary = Color(0xFF15603E), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFE3D7), onPrimaryContainer = Color(0xFF1B2A22),
    secondary = Color(0xFFF2A93B), onSecondary = Color(0xFF1B2A22),
    secondaryContainer = Color(0xFFFCE7C4), onSecondaryContainer = Color(0xFF1B2A22),
    background = Color(0xFFFAFAF7), onBackground = Color(0xFF1B2A22),
    surface = Color(0xFFFAFAF7), onSurface = Color(0xFF1B2A22),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD3AE), onPrimary = Color(0xFF003822),
    primaryContainer = Color(0xFF15603E), onPrimaryContainer = Color(0xFFCFE3D7),
    secondary = Color(0xFFF2A93B), onSecondary = Color(0xFF1B2A22),
    secondaryContainer = Color(0xFF5C3F0F), onSecondaryContainer = Color(0xFFFCE7C4),
    background = Color(0xFF121A16), onBackground = Color(0xFFE3EAE5),
    surface = Color(0xFF121A16), onSurface = Color(0xFFE3EAE5),
)

@Composable
fun FieldBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FieldBookTypography,
        content = content,
    )
}
