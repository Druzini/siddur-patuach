package app.siddur.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.siddur.core.settings.NightMode

// Original palette: ink blue on warm paper, one copper accent.
private val Ink = Color(0xFF1F2A44)
private val Paper = Color(0xFFFBF8F1)
private val Copper = Color(0xFFB2643A)
private val Muted = Color(0xFF6B6F7A)

private val Light = lightColorScheme(
    primary = Ink, onPrimary = Paper, secondary = Copper, onSecondary = Color.White,
    background = Paper, onBackground = Ink, surface = Paper, onSurface = Ink,
    surfaceVariant = Color(0xFFF1ECE0), onSurfaceVariant = Muted,
    // Menus, dialogs and switches; without these Material fills in its own lavender.
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF7F3EA), surfaceContainer = Color(0xFFF5F0E5),
    surfaceContainerHigh = Color(0xFFF1ECE0), surfaceContainerHighest = Color(0xFFEAE4D6), surfaceTint = Ink,
    outline = Color(0xFF85827A), outlineVariant = Color(0xFFD3CCBC),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFD7DDEB), onPrimary = Color(0xFF121722), secondary = Color(0xFFE0A07C),
    background = Color(0xFF121722), onBackground = Color(0xFFE7E3D9), surface = Color(0xFF121722),
    onSurface = Color(0xFFE7E3D9), surfaceVariant = Color(0xFF1E2433), onSurfaceVariant = Color(0xFFA3A7B1),
    surfaceContainerLowest = Color(0xFF0D111A), surfaceContainerLow = Color(0xFF171D2A), surfaceContainer = Color(0xFF1B2130),
    surfaceContainerHigh = Color(0xFF222939), surfaceContainerHighest = Color(0xFF2A3143), surfaceTint = Color(0xFFD7DDEB),
    outline = Color(0xFF7D8290), outlineVariant = Color(0xFF3A4153),
)

@Composable
fun SiddurTheme(night: NightMode = NightMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (night) { NightMode.SYSTEM -> isSystemInDarkTheme(); NightMode.DARK -> true; NightMode.LIGHT -> false }
    MaterialTheme(colorScheme = if (dark) Dark else Light) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
    }
}
