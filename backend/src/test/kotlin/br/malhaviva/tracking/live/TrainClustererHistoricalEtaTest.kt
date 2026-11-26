package br.malhaviva.tracking.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TrainClustererHistoricalEtaTest {
    private val now = 1_800_000_000_000L
    private val dir = Direction.CENTRAL_TO_SANTA_CRUZ
    private val stations = listOf(StationRef("A", 1000.0), StationRef("B", 3000.0), StationRef("C", 5000.0))

    private fun table(
        trips: String,
        dwells: String = "",
    ) = SegmentTimes.parse("""{"versao":1,"trechos":[$trips],"estacoes":[$dwells]}""")

    private fun trip(
        de: String,
        para: String,
        s: Int,
    ) = """{"direcao":"CENTRAL_TO_SANTA_CRUZ","de":"$de","para":"$para","mediana_s":$s}"""

    private fun clusterer(times: SegmentTimes? = null) =
        if (times == null) {
            TrainClusterer(newId = { "t" }, stations = { stations })
        } else {
            TrainClusterer(newId = { "t" }, stations = { stations }, segmentTimes = times)
        }

    private fun run(
        c: TrainClusterer,
        along: Double,
        speed: Double,
    ) = c.cluster(listOf(PassengerPosition(along, speed, now)), now, direction = dir).single()

    @Test
    fun `tabela vazia mantem a velocidade constante`() {
        val t = run(clusterer(SegmentTimes.EMPTY), 2000.0, 10.0)
        assertEquals(listOf(Eta("B", 100), Eta("C", 300)), t.etas)
        assertEquals(run(clusterer(), 2000.0, 10.0).etas, t.etas)
    }

    @Test
    fun `com tabela usa fracao restante do trecho, mediana, seguintes e parada`() {
        val times = table(trip("A", "B", 200) + "," + trip("B", "C", 300), """{"estacao":"B","parado_s":40}""")
        // a meio caminho de A->B: metade de 200 s; C = 100 + 40 de parada + 300
        val t = run(clusterer(times), 2000.0, 10.0)
        assertEquals(listOf(Eta("B", 100), Eta("C", 440)), t.etas)
    }

    @Test
    fun `trecho sem dado cai na velocidade constante so naquele trecho`() {
        val times = table(trip("A", "B", 200))
        val t = run(clusterer(times), 2000.0, 10.0)
        // B historico (100 s); B->C sem dado: 2000 m a 10 m/s = 200 s
        assertEquals(listOf(Eta("B", 100), Eta("C", 300)), t.etas)
    }

    @Test
    fun `trem parado em estacao ganha eta historico`() {
        val times = table(trip("B", "C", 300))
        val t = run(clusterer(times), 3000.0, 0.0)
        assertEquals(Situation.AT_STATION, t.situation)
        assertEquals(listOf(Eta("C", 300)), t.etas)
    }

    @Test
    fun `parado fora de estacao segue sem eta`() {
        val times = table(trip("A", "B", 200))
        val c = clusterer(times)
        val known = listOf(run(c, 2000.0, 10.0)) // trem ja publicado: parar nao o torna pedestre
        val stopped = c.cluster(listOf(PassengerPosition(2000.0, 0.0, now)), now, known, dir).single()
        assertTrue(stopped.etas.isEmpty())
    }

    @Test
    fun `parado em estacao sem dado historico nao tem eta`() {
        val times = table(trip("A", "B", 200))
        assertTrue(run(clusterer(times), 3000.0, 0.0).etas.isEmpty())
    }

    @Test
    fun `limite ETA_MAX_S e mantido`() {
        val times = table(trip("A", "B", 200) + "," + trip("B", "C", ClusterPolicy.ETA_MAX_S))
        val t = run(clusterer(times), 2000.0, 10.0)
        assertEquals(listOf(Eta("B", 100)), t.etas)
    }
}
