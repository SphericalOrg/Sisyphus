package cl.sisyphus.app.core.designsystem

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val LightColors = lightColorScheme(
    primary = Palette.Primary,
    onPrimary = Palette.Background,
    primaryContainer = Palette.Primary50,
    onPrimaryContainer = Palette.Primary,
    secondary = Palette.Secondary,
    onSecondary = Palette.Background,
    secondaryContainer = Palette.Secondary50,
    onSecondaryContainer = Palette.Secondary,
    tertiary = Palette.Accent,
    onTertiary = Palette.Text,
    tertiaryContainer = Palette.Accent50,
    onTertiaryContainer = Palette.Accent700,
    background = Palette.Background,
    onBackground = Palette.Text,
    surface = Palette.Background,
    onSurface = Palette.Text,
    surfaceVariant = Palette.Text50,
    onSurfaceVariant = Palette.Text600,
    outline = Palette.Text200,
    outlineVariant = Palette.Text100,
    error = Palette.Accent700,
    onError = Palette.Background, // el diseño no define rojo
    errorContainer = Palette.Accent50,
    onErrorContainer = Palette.Accent700,
    inverseSurface = Palette.Secondary,
    inverseOnSurface = Palette.Background,
    inversePrimary = Palette.Accent,
    scrim = Palette.Text,
    surfaceTint = Palette.Primary,
)

@Composable
fun SisyphusTheme(content: @Composable () -> Unit) {
    // Modo claro por el momento. El edge-to-edge se configura en MainActivity.
    MaterialTheme(
        colorScheme = LightColors,
        typography = SisyphusTypography,
        shapes = MaterialShapes,
    ) {
        CompositionLocalProvider(LocalContentColor provides Palette.Text, content = content)
    }
}
