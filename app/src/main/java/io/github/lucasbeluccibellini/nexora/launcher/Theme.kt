package io.github.lucasbeluccibellini.nexora.launcher

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta provisória: a identidade visual do NEXORA Mobile ainda não foi definida.
private val NexoraColors = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF0B305F),
    background = Color(0xFF101722),
    onBackground = Color(0xFFF2F5FA),
    surface = Color(0xFF101722),
    onSurface = Color(0xFFF2F5FA),
    onSurfaceVariant = Color(0xFFC3CBD8),
)

@Composable
fun NexoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NexoraColors, content = content)
}
