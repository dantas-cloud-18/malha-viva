package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Cores por ramal (S-051): valores da tabela da IRIS e a regra de uso de cada tom. */
class RamalPaletteTest {
    private val dark = RamalPalettes.DARK_MAP
    private val light = RamalPalettes.LIGHT_MAP

    private fun assertRatio(
        expected: Double,
        a: String,
        b: String,
    ) {
        val actual = contrastRatio(a, b)
        assertTrue("$a vs $b = $actual, esperado ~$expected", abs(actual - expected) < 0.02)
    }

    @Test
    fun `wcag formula gives the reference extremes`() {
        assertRatio(21.0, "#000000", "#FFFFFF")
        assertRatio(1.0, "#FFFFFF", "#FFFFFF")
    }

    @Test
    fun `table has the eight ramais with unique corridors and no gray`() {
        assertEquals(8, RamalPalettes.all.size)
        val corridors = RamalPalettes.all.map { it.corridor }
        assertEquals(8, corridors.toSet().size)
        RamalPalettes.all.forEach { p ->
            listOf(p.base, p.neon, p.muted).forEach { hex ->
                val r = hex.substring(1, 3).toInt(16)
                val g = hex.substring(3, 5).toInt(16)
                val b = hex.substring(5, 7).toInt(16)
                assertTrue("${p.name} $hex e cinza", maxOf(r, g, b) - minOf(r, g, b) > 24)
            }
        }
    }

    @Test
    fun `neon on the dark map and muted on the light map reach 3 to 1 for every ramal`() {
        RamalPalettes.all.forEach { p ->
            assertTrue("${p.name} neon", contrastRatio(p.neon, dark) >= RamalPalettes.MIN_CONTRAST)
            assertTrue("${p.name} apagado", contrastRatio(p.muted, light) >= RamalPalettes.MIN_CONTRAST)
        }
    }

    @Test
    fun `contrast matches the IRIS table for sample ramais`() {
        val deodoro = requireNotNull(RamalPalettes.of("RAMAL_DEODORO"))
        assertRatio(6.33, deodoro.base, light)
        assertRatio(4.89, deodoro.neon, dark)
        assertRatio(10.90, deodoro.muted, light)
        val belford = requireNotNull(RamalPalettes.of("RAMAL_BELFORD_ROXO"))
        assertRatio(3.20, belford.neon, dark)
        val guapimirim = requireNotNull(RamalPalettes.of("RAMAL_GUAPIMIRIM"))
        assertRatio(1.49, guapimirim.base, light)
    }

    @Test
    fun `base fails 3 to 1 on white for five ramais so it is never used as map line`() {
        val failing = RamalPalettes.all.filter { contrastRatio(it.base, light) < RamalPalettes.MIN_CONTRAST }
        assertEquals(
            setOf("Santa Cruz", "Paracambi", "Saracuruna", "Vila Inhomirim", "Guapimirim"),
            failing.map { it.name }.toSet(),
        )
        failing.forEach { assertTrue(RamalPalettes.lineColor(it.corridor) == it.muted) }
    }

    @Test
    fun `untracked line color is the muted tone and unknown corridors never fall back to gray`() {
        assertEquals("#6F2031", RamalPalettes.lineColor("RAMAL_DEODORO"))
        assertNull(RamalPalettes.of("RAMAL_X"))
        assertEquals(RamalPalettes.FALLBACK_MUTED, RamalPalettes.lineColor("RAMAL_X"))
        assertTrue(contrastRatio(RamalPalettes.FALLBACK_MUTED, light) >= RamalPalettes.MIN_CONTRAST)
    }

    @Test
    fun `tracked corridor has a palette`() {
        assertNotNull(RamalPalettes.of(RamalPalettes.TRACKED_CORRIDOR))
    }
}
