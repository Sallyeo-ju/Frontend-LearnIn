package com.learnin.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// The Figma file is still a grayscale wireframe, so these are placeholder tokens.
// When the hi-fi palette exists, only this file needs to change.
val Primary = Color(0xFF5B4FCF)
val PrimaryContainer = Color(0xFFE6E0FF)
val SurfaceColor = Color(0xFFFFFFFF)
val SurfaceVariant = Color(0xFFF1F0F5)
val Outline = Color(0xFF8E8C99)
val StarColor = Color(0xFFF5A623)

private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = Color(0xFF1B0F6B),
    surface = SurfaceColor,
    background = SurfaceColor,
    surfaceVariant = SurfaceVariant,
    outline = Outline,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC8BFFF),
    onPrimary = Color(0xFF2A1C8F),
    primaryContainer = Color(0xFF41349E),
)

val LearnInShapes = Shapes(
    small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
)

@Composable
fun LearnInTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = LearnInShapes,
        content = content,
    )
}
