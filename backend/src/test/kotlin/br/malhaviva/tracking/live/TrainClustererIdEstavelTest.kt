package br.malhaviva.tracking.live

import kotlin.test.Test
import kotlin.test.assertEquals

/** Campo 09/12: uma viagem com um celular virou 9 trens (um novo a cada poucos minutos). */
class TrainClustererIdEstavelTest {
    private val now = 1_800_000_000_000L
    private val dir = Direction.CENTRAL_TO_SANTA_CRUZ
    private val stations = listOf(StationRef("A", 1000.0), StationRef("B", 3000.0), StationRef("C", 6000.0))
    private var seq = 0
    private val clusterer = TrainClusterer(newId = { "t${++seq}" }, stations = { stations })

    private fun step(
        previous: List<TrainState>,
        along: Double,
        speed: Double,
        atS: Long,
        ageS: Long,
    ): List<TrainState> {
        val t = now + atS * 1000
        return clusterer.cluster(listOf(PassengerPosition(along, speed, t - ageS * 1000)), t, previous, dir)
    }

    @Test
    fun `saida da estacao com amostra atrasada mantem o mesmo trem`() {
        // parado na estacao B; o app retem os ultimos 300 m, entao a proxima amostra chega adiantada e com 35 s
        val parado = step(emptyList(), 3000.0, 0.0, atS = 0, ageS = 0)
        val saiu = step(parado, 3100.0, 12.0, atS = 40, ageS = 35)
        assertEquals(parado.single().id, saiu.single().id)
    }

    @Test
    fun `freada com projecao que recua mantem o mesmo trem`() {
        // a 15 m/s a posicao e projetada 900 m a frente; a amostra seguinte, ja freando, recua a projecao
        val rapido = step(emptyList(), 4000.0, 15.0, atS = 0, ageS = 60)
        val freando = step(rapido, 4050.0, 0.5, atS = 5, ageS = 60)
        assertEquals(rapido.single().id, freando.single().id)
    }

    @Test
    fun `posicao muito distante continua sendo outro trem`() {
        val um = step(emptyList(), 1500.0, 10.0, atS = 0, ageS = 0)
        val outro = step(um, 5000.0, 10.0, atS = 5, ageS = 0)
        assertEquals("t2", outro.single().id)
    }
}
