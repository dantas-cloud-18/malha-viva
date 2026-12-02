package br.malhaviva.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** E1 (S-028): o tema preenche todos os papeis do Material 3; nenhum fica na cor padrao (roxa). */
class ColorSchemeRolesTest {
    private fun roles(s: ColorScheme): Map<String, Color> =
        mapOf(
            "primary" to s.primary,
            "onPrimary" to s.onPrimary,
            "primaryContainer" to s.primaryContainer,
            "onPrimaryContainer" to s.onPrimaryContainer,
            "inversePrimary" to s.inversePrimary,
            "secondary" to s.secondary,
            "onSecondary" to s.onSecondary,
            "secondaryContainer" to s.secondaryContainer,
            "onSecondaryContainer" to s.onSecondaryContainer,
            "tertiary" to s.tertiary,
            "onTertiary" to s.onTertiary,
            "tertiaryContainer" to s.tertiaryContainer,
            "onTertiaryContainer" to s.onTertiaryContainer,
            "background" to s.background,
            "onBackground" to s.onBackground,
            "surface" to s.surface,
            "onSurface" to s.onSurface,
            "surfaceVariant" to s.surfaceVariant,
            "onSurfaceVariant" to s.onSurfaceVariant,
            "surfaceTint" to s.surfaceTint,
            "inverseSurface" to s.inverseSurface,
            "inverseOnSurface" to s.inverseOnSurface,
            "error" to s.error,
            "onError" to s.onError,
            "errorContainer" to s.errorContainer,
            "onErrorContainer" to s.onErrorContainer,
            "outline" to s.outline,
            "outlineVariant" to s.outlineVariant,
            "scrim" to s.scrim,
            "surfaceBright" to s.surfaceBright,
            "surfaceDim" to s.surfaceDim,
            "surfaceContainerLowest" to s.surfaceContainerLowest,
            "surfaceContainerLow" to s.surfaceContainerLow,
            "surfaceContainer" to s.surfaceContainer,
            "surfaceContainerHigh" to s.surfaceContainerHigh,
            "surfaceContainerHighest" to s.surfaceContainerHighest,
        )

    private fun assertNoDefaultRole(
        mine: ColorScheme,
        default: ColorScheme,
        theme: String,
    ) {
        val defaults = roles(default)
        val same = roles(mine).filter { (name, color) -> defaults.getValue(name) == color }.keys
        assertTrue("$theme: papeis na cor padrao do Material: $same", same.isEmpty())
    }

    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun assertInversePairs(
        s: ColorScheme,
        theme: String,
    ) {
        val text = contrast(s.inverseOnSurface, s.inverseSurface)
        val accent = contrast(s.inversePrimary, s.inverseSurface)
        assertTrue("$theme: inverseOnSurface/inverseSurface $text < 4.5", text >= 4.5f)
        assertTrue("$theme: inversePrimary/inverseSurface $accent < 3", accent >= 3f)
    }

    @Test
    fun inverseRolesKeepReadablePairsInBothThemes() {
        assertInversePairs(LightMalhaVivaColors.toColorScheme(dark = false), "claro")
        assertInversePairs(DarkMalhaVivaColors.toColorScheme(dark = true), "escuro")
    }

    @Test
    fun lightSchemeHasNoDefaultRole() =
        assertNoDefaultRole(LightMalhaVivaColors.toColorScheme(dark = false), lightColorScheme(), "claro")

    @Test
    fun darkSchemeHasNoDefaultRole() =
        assertNoDefaultRole(DarkMalhaVivaColors.toColorScheme(dark = true), darkColorScheme(), "escuro")

    @Test
    fun rolesFollowTheTokens() {
        val c = LightMalhaVivaColors
        val s = c.toColorScheme(dark = false)
        assertEquals(c.surface, s.surface)
        assertEquals(c.surfaceRaised, s.surfaceContainerHigh)
        assertEquals(c.outline, s.outline)
        assertEquals(c.outlineSoft, s.outlineVariant)
        assertEquals(c.selected, s.secondaryContainer)
        assertEquals(c.onSelected, s.onSecondaryContainer)
        assertEquals(MalhaVivaAlpha.SCRIM_LIGHT, s.scrim.alpha, 0.001f)
        assertEquals(MalhaVivaAlpha.SCRIM_DARK, DarkMalhaVivaColors.toColorScheme(dark = true).scrim.alpha, 0.001f)
    }

    @Test
    fun glassDerivesFromSurfaceAndOutline() {
        val c = DarkMalhaVivaColors
        assertEquals(c.surface.copy(alpha = MalhaVivaAlpha.GLASS_DARK), c.glass(dark = true))
        assertEquals(c.outline.copy(alpha = MalhaVivaAlpha.GLASS_BORDER), c.glassBorder)
    }
}
