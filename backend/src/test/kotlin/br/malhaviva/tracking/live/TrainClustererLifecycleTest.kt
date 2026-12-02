package br.malhaviva.tracking.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TrainClustererLifecycleTest {
    private val now = 1_800_000_000_000L
    private val dir = Direction.CENTRAL_TO_SANTA_CRUZ
    private val stations = listOf(StationRef("A", 1000.0), StationRef("B", 3000.0), StationRef("C", 5000.0))
    private var counter = 0

    private fun clusterer(times: SegmentTimes = SegmentTimes.EMPTY) =
        TrainClusterer(newId = { "t${counter++}" }, stations = { stations }, segmentTimes = times)

    private fun pos(
        along: Double,
        speed: Double,
        ts: Long = now,
    ) = PassengerPosition(along, speed, ts)

    private fun live(
        c: TrainClusterer,
        along: Double,
        speed: Double,
        direction: Direction = dir,
    ) = c.cluster(listOf(pos(along, speed)), now, direction = direction)

    private fun later(
        c: TrainClusterer,
        prev: List<TrainState>,
        seconds: Long,
        fresh: List<PassengerPosition> = emptyList(),
    ) = c.cluster(fresh, now + seconds * 1000, prev, dir)

    @Test
    fun `parado no terminal fica fixado por 90 min e some depois`() {
        val c = clusterer()
        val first = live(c, 4950.0, 0.0).single()
        assertEquals(Situation.AT_TERMINAL, first.situation)
        assertEquals(5000.0, first.alongM)
        assertEquals("C", first.stationId)
        assertEquals(ConfidenceBand.LOW, first.confidence)
        assertTrue(first.etas.isEmpty())

        val held = later(c, listOf(first), 90 * 60).single()
        assertEquals(first, held)
        assertEquals(now, held.updatedAtMs)
        assertTrue(later(c, listOf(first), 90 * 60 + 1).isEmpty())
    }

    @Test
    fun `terminal do outro sentido e a estacao de menor along`() {
        val c = clusterer()
        val t = live(c, 1050.0, 0.0, Direction.SANTA_CRUZ_TO_CENTRAL).single()
        assertEquals(Situation.AT_TERMINAL, t.situation)
        assertEquals("A", t.stationId)
        // parado na estacao do meio continua at_station, nao terminal
        assertEquals(Situation.AT_STATION, live(clusterer(), 3000.0, 0.0).single().situation)
        // em movimento perto do terminal ainda e moving
        assertEquals(Situation.MOVING, live(clusterer(), 4950.0, 8.0).single().situation)
    }

    @Test
    fun `estimado extrapola pela velocidade e para na proxima estacao`() {
        val c = clusterer()
        val first = live(c, 1500.0, 10.0).single()
        val mid = later(c, listOf(first), 190).single()
        assertEquals(Situation.ESTIMATED, mid.situation)
        assertEquals(2800.0, mid.alongM, 0.001)
        assertEquals(ConfidenceBand.LOW, mid.confidence)
        assertEquals(now, mid.updatedAtMs)
        assertTrue(mid.etas.isEmpty())
        assertEquals("B", mid.stationId)

        val parked = later(c, listOf(mid), 400).single()
        assertEquals(Situation.ESTIMATED, parked.situation)
        assertEquals(3000.0, parked.alongM, 0.001)
        assertEquals("C", parked.stationId)
        // ja parado em B: nao anda mais, mesmo muito depois
        assertEquals(3000.0, later(c, listOf(parked), 900).single().alongM, 0.001)
    }

    @Test
    fun `estimado com velocidade menor que 1 m s nao se move`() {
        val c = clusterer()
        val first = live(c, 1000.0, 0.5).single()
        val est = later(c, listOf(first), 600).single()
        assertEquals(Situation.ESTIMATED, est.situation)
        assertEquals(1000.0, est.alongM, 0.001)
    }

    @Test
    fun `estimado some em 20 min do ultimo sinal`() {
        val c = clusterer()
        val first = live(c, 1500.0, 10.0).single()
        assertEquals(1, later(c, listOf(first), 20 * 60).size)
        assertTrue(later(c, listOf(first), 20 * 60 + 1).isEmpty())
    }

    @Test
    fun `amostra fresca a menos de 1,5 km reassume o id, mais longe vira trem novo`() {
        val c = clusterer()
        val first = live(c, 1500.0, 10.0).single()
        val est = later(c, listOf(first), 190).single()
        val back = later(c, listOf(est), 200, listOf(pos(3500.0, 10.0, now + 200_000))).single()
        assertEquals(first.id, back.id)
        assertEquals(Situation.MOVING, back.situation)

        val far = later(c, listOf(est), 200, listOf(pos(6500.0, 10.0, now + 200_000)))
        assertEquals(2, far.size)
        assertNotEquals(far[0].id, far[1].id)
    }

    @Test
    fun `tabela vazia extrapola por velocidade, com dado usa o tempo historico do trecho`() {
        val times =
            SegmentTimes.parse(
                """{"versao":1,"trechos":[{"direcao":"CENTRAL_TO_SANTA_CRUZ","de":"A","para":"B","mediana_s":600}],""" +
                    """"estacoes":[]}""",
            )
        // 240 s depois do sinal: 180 s de extrapolacao. Historico: A->B em 600 s, de 1500 faltam 1500 m = 450 s
        // (40% feito = 2100). Sem tabela: 5 m/s por 180 s = 900 m (2400).
        val withTable = clusterer(times)
        assertEquals(2100.0, later(withTable, live(withTable, 1500.0, 5.0), 240).single().alongM, 0.001)
        val empty = clusterer(SegmentTimes.EMPTY)
        assertEquals(2400.0, later(empty, live(empty, 1500.0, 5.0), 240).single().alongM, 0.001)
    }

    @Test
    fun `estimado que chega ao terminal vira at_terminal`() {
        val c = clusterer()
        val first = live(c, 4700.0, 10.0).single()
        val t = later(c, listOf(first), 200).single()
        assertEquals(Situation.AT_TERMINAL, t.situation)
        assertEquals(5000.0, t.alongM)
        assertEquals("C", t.stationId)
        assertEquals(now, t.updatedAtMs)
    }

    @Test
    fun `trem com sinal fresco nao muda e sem anterior nao aparece`() {
        val c = clusterer()
        val t = live(c, 2000.0, 10.0).single()
        assertEquals(Situation.MOVING, t.situation)
        assertEquals(listOf(Eta("B", 100), Eta("C", 300)), t.etas)
        assertEquals(ConfidenceBand.LOW, t.confidence)
        assertTrue(c.cluster(listOf(pos(2000.0, 10.0)), now + 181_000, direction = dir).isEmpty())
        // trem fresco que nao casou com grupo some, sem virar estimado
        val gone = c.cluster(emptyList(), now + 5_000, listOf(t), dir)
        assertTrue(gone.isEmpty())
    }

    @Test
    fun `eventos chegada ao terminal e sem pausa para estimado`() {
        val key = LineKey("c", dir)

        fun train(s: Situation) = TrainState("a", 1.0, 0.0, ConfidenceBand.LOW, 0L, s, "C", emptyList())

        fun types(
            from: Situation,
            to: Situation,
        ) = diffTrainEvents(key, listOf(train(from)), listOf(train(to)), 1L).map { it.type }
        assertEquals(listOf(TrainEventType.STATION_ARRIVAL), types(Situation.MOVING, Situation.AT_TERMINAL))
        assertEquals(listOf(TrainEventType.STATION_ARRIVAL), types(Situation.ESTIMATED, Situation.AT_TERMINAL))
        assertTrue(types(Situation.MOVING, Situation.ESTIMATED).isEmpty())
        assertTrue(types(Situation.AT_STATION, Situation.ESTIMATED).isEmpty())
        assertTrue(types(Situation.STOPPED_BETWEEN_STATIONS, Situation.ESTIMATED).isEmpty())
        assertTrue(types(Situation.AT_TERMINAL, Situation.AT_TERMINAL).isEmpty())
    }

    @Test
    fun `hub mantem o trem estimado e depois o remove`() {
        var clock = now
        val hub = LiveHub(clock = { clock }, clusterer = clusterer(), snapshotTtlMs = 0)
        val key = LineKey("c", dir)
        hub.update(key, "x", pos(1500.0, 10.0))
        assertEquals(Situation.MOVING, hub.snapshot(key).single().situation)
        clock = now + 190_000
        assertEquals(Situation.ESTIMATED, hub.snapshot(key).single().situation)
        clock = now + 20 * 60_000 + 1
        assertTrue(hub.snapshot(key).isEmpty())
    }

    @Test
    fun `grupo que andou mais que 300 m desde o ultimo sinal herda o id pela velocidade x tempo`() {
        val c = clusterer()
        val first = live(c, 1000.0, 15.0).single()
        // 60 s depois sem foto nova: 15 m/s x 60 s = 900 m de folga, alem dos 300 m fixos
        val next = later(c, listOf(first), 60, listOf(pos(1700.0, 15.0, now + 60_000))).single()
        assertEquals(first.id, next.id)
        // parado nao ganha folga: 700 m longe vira trem novo
        val still = live(c, 1000.0, 0.0).single()
        val far = later(c, listOf(still), 5, listOf(pos(1700.0, 0.0, now + 5_000)))
        assertTrue(far.none { it.id == still.id })
    }

    @Test
    fun `fantasma estimado parado na estacao nao coexiste com o aparelho que reaparece adiante`() {
        val c = clusterer()
        val first = live(c, 1500.0, 15.0).single()
        // sem sinal por 400 s: estimado parou em B (3000); o trem real reaparece a 1,9 km do fantasma
        val est = later(c, listOf(first), 400).single()
        assertEquals(Situation.ESTIMATED, est.situation)
        val back = later(c, listOf(est), 400, listOf(pos(4900.0, 15.0, now + 400_000)))
        assertEquals(1, back.size)
        assertEquals(first.id, back.single().id)
        assertEquals(Situation.MOVING, back.single().situation)
    }

    @Test
    fun `estimado perto de trem vivo com outro id e descartado`() {
        val c = clusterer()
        val a = live(c, 1500.0, 15.0).single()
        val est = later(c, listOf(a), 400).single()
        val other =
            TrainState("zz", 3900.0, 10.0, ConfidenceBand.LOW, now + 400_000, Situation.MOVING, "C", emptyList())
        // grupo novo casa com o trem vivo "zz" (mais perto); o estimado, dentro do raio de reaquisicao, nao fica
        val out = later(c, listOf(est, other), 400, listOf(pos(3950.0, 10.0, now + 400_000)))
        assertEquals(listOf("zz"), out.map { it.id })
    }
}
