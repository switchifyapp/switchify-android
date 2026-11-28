package com.enaboapps.switchify.activities.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightSurface = Color(0xFFFFFFFF)
private val DarkSurface = Color(0xFF1C1C1A)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFC62828),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFBE9E7),
    onPrimaryContainer = Color(0xFF5F1412),
    secondary = Color(0xFF2F5D9E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE6F5),
    onSecondaryContainer = Color(0xFF0F2747),
    tertiary = Color(0xFF2E6B4F),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F3F0),
    onBackground = Color(0xFF1A1A1A),
    surface = LightSurface,
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFECEAE5),
    onSurfaceVariant = Color(0xFF5C5A55),
    surfaceTint = LightSurface,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF9F7),
    surfaceContainer = Color(0xFFF4F3F0),
    surfaceContainerHigh = Color(0xFFECEAE5),
    surfaceContainerHighest = Color(0xFFE5E3DD),
    outline = Color(0xFF8A877F),
    outlineVariant = Color(0xFFE4E2DC),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF5F1412)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A80),
    onPrimary = Color(0xFF3B0906),
    primaryContainer = Color(0xFF4A1512),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFA8C4F0),
    onSecondary = Color(0xFF0F2747),
    secondaryContainer = Color(0xFF22344F),
    onSecondaryContainer = Color(0xFFDCE6F5),
    tertiary = Color(0xFF8FD3B0),
    onTertiary = Color(0xFF0B2E1E),
    background = Color(0xFF111110),
    onBackground = Color(0xFFEDEBE6),
    surface = DarkSurface,
    onSurface = Color(0xFFEDEBE6),
    surfaceVariant = Color(0xFF2A2926),
    onSurfaceVariant = Color(0xFFA9A69E),
    surfaceTint = DarkSurface,
    surfaceContainerLowest = Color(0xFF0C0C0B),
    surfaceContainerLow = Color(0xFF181816),
    surfaceContainer = Color(0xFF1C1C1A),
    surfaceContainerHigh = Color(0xFF262523),
    surfaceContainerHighest = Color(0xFF302F2C),
    outline = Color(0xFF77746C),
    outlineVariant = Color(0xFF2E2D2A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF4A1512),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * Semantic colours Material 3 has no slot for. Used as accents (icons, edges)
 * on surface containers, never as full backgrounds, so they only need to
 * contrast with the surface.
 */
@Immutable
data class SwitchifySemanticColors(
    val success: Color,
    val warning: Color
)

private val LightSemanticColors = SwitchifySemanticColors(
    success = Color(0xFF2E7D32),
    warning = Color(0xFFB26A00)
)

private val DarkSemanticColors = SwitchifySemanticColors(
    success = Color(0xFF81C784),
    warning = Color(0xFFFFB74D)
)

val LocalSwitchifySemanticColors = staticCompositionLocalOf { LightSemanticColors }

/** Accessors for theme values outside [MaterialTheme], mirroring how MaterialTheme exposes its own. */
object SwitchifyTheme {
    val semanticColors: SwitchifySemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSwitchifySemanticColors.current
}

@Composable
fun SwitchifyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalSwitchifySemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
