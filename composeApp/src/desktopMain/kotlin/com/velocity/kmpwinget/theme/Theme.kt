package com.velocity.kmpwinget.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.velocity.kmpwinget.platform.WindowsNativeBridge

val LocalIsDarkMode = compositionLocalOf { false }

object ThemeState {
    val isDarkMode = mutableStateOf(WindowsNativeBridge.isSystemInDarkMode())

    fun toggleDarkMode() {
        isDarkMode.value = !isDarkMode.value
    }
}

/**
 * Scales the whole UI on large displays so text, icons, spacing, and controls
 * keep their intended proportions instead of shrinking into a corner.
 *
 * The ramp is deliberately bounded: it never shrinks below 1.0x (the layout is
 * already tuned for the 720dp minimum window) and never grows past 1.15x, so
 * large monitors stay readable without turning the UI into a billboard.
 */
private const val MIN_UI_SCALE = 1.0f
private const val MAX_UI_SCALE = 1.15f
private const val SCALE_RAMP_START_DP = 1000f
private const val SCALE_RAMP_END_DP = 1800f

private fun uiScaleForWidth(width: Dp): Float {
    val progress = ((width.value - SCALE_RAMP_START_DP) / (SCALE_RAMP_END_DP - SCALE_RAMP_START_DP))
        .coerceIn(0f, 1f)
    return MIN_UI_SCALE + (MAX_UI_SCALE - MIN_UI_SCALE) * progress
}

@Composable
fun AppTheme(
    isDarkTheme: Boolean = ThemeState.isDarkMode.value,
    content: @Composable () -> Unit
) {
    val colors = if (isDarkTheme) darkColorScheme else lightColorScheme

    CompositionLocalProvider(
        LocalIsDarkMode provides isDarkTheme
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = AppTypography(),
            content = content
        )
    }
}

/**
 * Entry-point theme that applies density-based scaling for the full window.
 * Use this at the root of the app shell; [AppTheme] stays unscaled for previews.
 */
@Composable
fun ResponsiveAppTheme(
    isDarkTheme: Boolean = ThemeState.isDarkMode.value,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val baseDensity = LocalDensity.current
        val scale = uiScaleForWidth(maxWidth)
        val scaledDensity = Density(
            density = baseDensity.density * scale,
            fontScale = baseDensity.fontScale
        )

        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            AppTheme(isDarkTheme = isDarkTheme, content = content)
        }
    }
}
