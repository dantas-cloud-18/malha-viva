package br.malhaviva.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp

object MalhaVivaSpacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

val MalhaVivaShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
    )

object MalhaVivaTheme {
    val colors: MalhaVivaColors
        @Composable get() = LocalMalhaVivaColors.current
}

@Composable
fun MalhaVivaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkMalhaVivaColors else LightMalhaVivaColors
    CompositionLocalProvider(LocalMalhaVivaColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(darkTheme),
            typography = MalhaVivaTypography,
            shapes = MalhaVivaShapes,
            content = content,
        )
    }
}

/** Parte do erro (12%) que tinge o container de erro sobre a superficie. */
private const val ERROR_CONTAINER_ALPHA = 0.12f

/**
 * Preenche todos os papeis do Material 3 a partir dos tokens, para nenhum componente cair na cor padrao (roxa)
 * do Material. Os valores padrao so servem de base do `copy`; o teste de papeis garante que nenhum sobra.
 */
internal fun MalhaVivaColors.toColorScheme(dark: Boolean): ColorScheme =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary,
        onPrimary = surface,
        primaryContainer = selected,
        onPrimaryContainer = onSelected,
        inversePrimary = if (dark) surface else selected,
        secondary = accent,
        onSecondary = surface,
        secondaryContainer = selected,
        onSecondaryContainer = onSelected,
        tertiary = status.onTime,
        onTertiary = surface,
        tertiaryContainer = surfaceRaised,
        onTertiaryContainer = text,
        background = surface,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surface,
        onSurfaceVariant = textMuted,
        surfaceTint = primary,
        inverseSurface = text,
        inverseOnSurface = surface,
        error = status.interrupted,
        onError = surface,
        errorContainer = status.interrupted.copy(alpha = ERROR_CONTAINER_ALPHA).compositeOver(surface),
        onErrorContainer = text,
        outline = outline,
        outlineVariant = outlineSoft,
        scrim = scrimOverlay(dark),
        surfaceBright = surfaceRaised,
        surfaceDim = surface,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceRaised,
        surfaceContainerHigh = surfaceRaised,
        surfaceContainerHighest = surfaceRaised,
    )
