package br.malhaviva.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun atLeast(
        what: String,
        min: Float,
        a: Color,
        b: Color,
    ) {
        val ratio = contrast(a, b)
        assertTrue("$what: contraste $ratio < $min", ratio >= min)
    }

    private fun check(colors: MalhaVivaColors) {
        val s = colors.status
        val text = listOf(colors.primary, colors.text, colors.textMuted)
        val status = listOf(s.onTime, s.delayed, s.interrupted, s.noSignal, s.lowConfidence)
        (text + status).forEach { atLeast("texto/estado sobre surface", TEXT_MIN, it, colors.surface) }
        atLeast("accent", GRAPHIC_MIN, colors.accent, colors.surface)
        atLeast("live", GRAPHIC_MIN, colors.live, colors.surface)
        checkTokensOfE1(colors)
    }

    /** E1 (S-028): papeis novos de superficie, contorno, selecao e texto de destaque. */
    private fun checkTokensOfE1(c: MalhaVivaColors) {
        atLeast("outline/surface", GRAPHIC_MIN, c.outline, c.surface)
        atLeast("outline/surfaceRaised", GRAPHIC_MIN, c.outline, c.surfaceRaised)
        atLeast("onSelected/selected", TEXT_MIN, c.onSelected, c.selected)
        atLeast("textMuted/surface", TEXT_MIN, c.textMuted, c.surface)
        atLeast("textMuted/surfaceRaised", TEXT_MIN, c.textMuted, c.surfaceRaised)
        atLeast("accentText/surface", TEXT_MIN, c.accentText, c.surface)
        atLeast("accentText/surfaceRaised", TEXT_MIN, c.accentText, c.surfaceRaised)
        atLeast("noSignal/surface", TEXT_MIN, c.status.noSignal, c.surface)
        // texto sempre em `text` sobre o cartao elevado
        atLeast("text/surfaceRaised", TEXT_MIN, c.text, c.surfaceRaised)
        checkStatusPills(c)
    }

    /** E2: pilula, selo e marcador: texto em `text`; glifo e borda de cada estado >= 3:1 sobre o fundo real. */
    private fun checkStatusPills(c: MalhaVivaColors) {
        val s = c.status
        listOf(
            "onTime" to s.onTime,
            "delayed" to s.delayed,
            "interrupted" to s.interrupted,
            "noSignal" to s.noSignal,
            "lowConfidence" to s.lowConfidence,
        ).forEach { (name, color) ->
            atLeast("glifo $name/surfaceRaised", GRAPHIC_MIN, color, c.surfaceRaised)
            atLeast("glifo $name/surface", GRAPHIC_MIN, color, c.surface)
        }
        atLeast("texto da pilula/surfaceRaised", TEXT_MIN, c.text, c.surfaceRaised)
        atLeast("texto da pilula/surface", TEXT_MIN, c.text, c.surface)
        atLeast("anel live/surface", GRAPHIC_MIN, c.live, c.surface)
    }

    @Test
    fun lightPaletteMeetsWcagAa() = check(LightMalhaVivaColors)

    @Test
    fun darkPaletteMeetsWcagAa() = check(DarkMalhaVivaColors)

    private companion object {
        const val TEXT_MIN = 4.5f
        const val GRAPHIC_MIN = 3f
    }
}
