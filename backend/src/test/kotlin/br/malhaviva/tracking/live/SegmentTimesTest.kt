package br.malhaviva.tracking.live

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SegmentTimesTest {
    private val json =
        """
        {"versao":1,"extra":true,
         "trechos":[
           {"direcao":"CENTRAL_TO_SANTA_CRUZ","de":"A","para":"B","mediana_s":120,"amostras":8},
           {"direcao":"SENTIDO_INEXISTENTE","de":"A","para":"B","mediana_s":50},
           {"direcao":"CENTRAL_TO_SANTA_CRUZ","de":"B","para":"C","mediana_s":0}],
         "estacoes":[{"estacao":"B","parado_s":35,"x":1}]}
        """.trimIndent()

    @Test
    fun `le trechos e paradas ignorando campos extras e entradas invalidas`() {
        val t = SegmentTimes.parse(json)
        assertEquals(120.0, t.tripS(Direction.CENTRAL_TO_SANTA_CRUZ, "A", "B"))
        assertNull(t.tripS(Direction.SANTA_CRUZ_TO_CENTRAL, "A", "B"))
        assertNull(t.tripS(Direction.CENTRAL_TO_SANTA_CRUZ, "B", "C"))
        assertEquals(35.0, t.dwellS("B"))
        assertEquals(0.0, t.dwellS("Z"))
    }

    @Test
    fun `json invalido lanca no parse e vira tabela vazia no carregador`() {
        assertFailsWith<IllegalArgumentException> { SegmentTimes.parse("{nao e json") }
        val t = SegmentTimes.fromEnv({ "x.json" }, { "{nao e json" })
        assertTrue(t.isEmpty())
    }

    @Test
    fun `variavel ausente ou arquivo ilegivel dao tabela vazia`() {
        assertTrue(SegmentTimes.fromEnv({ null }).isEmpty())
        assertTrue(SegmentTimes.fromEnv({ " " }).isEmpty())
        assertTrue(SegmentTimes.fromEnv({ "x.json" }, { throw IOException("sem arquivo") }).isEmpty())
    }

    @Test
    fun `arquivo valido pelo carregador`() {
        val t = SegmentTimes.fromEnv({ "x.json" }, { json })
        assertEquals(120.0, t.tripS(Direction.CENTRAL_TO_SANTA_CRUZ, "A", "B"))
    }
}
