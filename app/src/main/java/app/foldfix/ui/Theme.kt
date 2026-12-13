package app.foldfix.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Same look as Bedtime Mode Reworked's Fancy mode: graphite tiles, one accent (the icon's yellow). */
internal object F {
    val bg = Color(0xFF101112)
    val surface = Color(0xFF1B1C1E)
    val raised = Color(0xFF26282B)
    val track = Color(0xFF2C2E31)
    val text = Color(0xFFEDEDED)
    val muted = Color(0xFFA8A8A8)
    val accent = Color(0xFFF2C14E)
    val onAccent = Color(0xFF1A1300)
    val accentDim = Color(0xFF3A2E12)
    val onAccentDim = Color(0xFFFFE2A8)
    val error = Color(0xFFFF8A80)
}

@Composable
fun FoldTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = F.accent, onPrimary = F.onAccent,
        primaryContainer = F.accentDim, onPrimaryContainer = F.onAccentDim,
        secondary = F.accent, onSecondary = F.onAccent,
        secondaryContainer = F.accentDim, onSecondaryContainer = F.onAccentDim,
        tertiary = F.accent, onTertiary = F.onAccent,
        background = F.bg, onBackground = F.text,
        surface = F.bg, onSurface = F.text,
        surfaceVariant = F.raised, onSurfaceVariant = F.muted,
        surfaceContainerLowest = F.bg, surfaceContainerLow = F.surface, surfaceContainer = F.surface,
        surfaceContainerHigh = F.surface, surfaceContainerHighest = F.surface,
        outline = Color(0xFF55575B), outlineVariant = F.track,
        error = F.error,
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
