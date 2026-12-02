package br.malhaviva.tracking.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TrainEventsTest {
    private val key = LineKey("santa-cruz", Direction.CENTRAL_TO_SANTA_CRUZ)

    private fun train(
        id: String,
        situation: Situation,
        station: String? = "S1",
    ) = TrainState(id, 1000.0, 0.0, ConfidenceBand.LOW, 0L, situation, station, emptyList())

    private fun types(
        before: List<TrainState>,
        after: List<TrainState>,
    ) = diffTrainEvents(key, before, after, 5L).map { it.type }

    @Test
    fun `stop between stations starts and ends a pause`() {
        val moving = train("a", Situation.MOVING)
        val stopped = train("a", Situation.STOPPED_BETWEEN_STATIONS)
        assertEquals(listOf(TrainEventType.PAUSE_START), types(listOf(moving), listOf(stopped)))
        assertEquals(listOf(TrainEventType.PAUSE_END), types(listOf(stopped), listOf(moving)))
    }

    @Test
    fun `station arrival and departure`() {
        val moving = train("a", Situation.MOVING)
        val at = train("a", Situation.AT_STATION)
        assertEquals(listOf(TrainEventType.STATION_ARRIVAL), types(listOf(moving), listOf(at)))
        assertEquals(listOf(TrainEventType.STATION_DEPARTURE), types(listOf(at), listOf(moving)))
    }

    @Test
    fun `no change, new train and vanished train give no event`() {
        val moving = train("a", Situation.MOVING)
        assertTrue(types(listOf(moving), listOf(moving)).isEmpty())
        assertTrue(types(emptyList(), listOf(train("b", Situation.STOPPED_BETWEEN_STATIONS))).isEmpty())
        assertTrue(types(listOf(train("c", Situation.STOPPED_BETWEEN_STATIONS)), emptyList()).isEmpty())
    }

    @Test
    fun `hub hands the stop alert to the sink`() {
        val got = mutableListOf<TrainEvent>()
        var now = 0L
        val hub =
            LiveHub(
                clock = { now },
                clusterer = TrainClusterer(),
                events = TrainEventSink { got += it },
            )
        hub.update(key, "e", PassengerPosition(5000.0, 10.0, 0L))
        now = 1_000L
        hub.update(key, "e", PassengerPosition(5000.0, 0.0, now))
        assertTrue(got.isEmpty())
        now = 1_000L + ClusterPolicy.STOP_ALERT_MS + 1
        hub.update(key, "e", PassengerPosition(5000.0, 0.0, now))
        assertEquals(listOf(TrainEventType.PAUSE_START), got.map { it.type })
    }

    private val stations = listOf(StationRef("S1", 1000.0), StationRef("S2", 3000.0), StationRef("S3", 5000.0))

    private fun at(
        along: Double,
        situation: Situation = Situation.MOVING,
        station: String? = null,
    ) = TrainState("a", along, 10.0, ConfidenceBand.LOW, 0L, situation, station, emptyList())

    private fun pass(
        before: TrainState,
        after: TrainState,
    ) = diffTrainEvents(key, listOf(before), listOf(after), 20_000L, 10_000L, stations)

    @Test
    fun `moving train that crosses a station emits arrival then departure at the interpolated instant`() {
        val ev = pass(at(900.0), at(1100.0))
        assertEquals(listOf(TrainEventType.STATION_ARRIVAL, TrainEventType.STATION_DEPARTURE), ev.map { it.type })
        assertEquals(listOf("S1", "S1"), ev.map { it.stationId })
        // metade do caminho entre 900 e 1100: 10_000 + 5_000 ms; a saida vem 1 ms depois
        assertEquals(listOf(15_000L, 15_001L), ev.map { it.atMs })
    }

    @Test
    fun `crossing two stations in one step gives pairs in travel order`() {
        val ev = pass(at(900.0), at(3100.0))
        assertEquals(listOf("S1", "S1", "S2", "S2"), ev.map { it.stationId })
        assertTrue(ev.zipWithNext().all { (a, b) -> a.atMs <= b.atMs })
    }

    @Test
    fun `no pass event when no station is crossed, when going backwards or when the train is estimated`() {
        assertTrue(pass(at(1100.0), at(1900.0)).isEmpty())
        assertTrue(pass(at(1100.0), at(900.0)).isEmpty())
        assertTrue(pass(at(900.0), at(1100.0, Situation.ESTIMATED)).isEmpty())
    }

    @Test
    fun `real at_station arrival or departure is not duplicated by a pass`() {
        val arrival = pass(at(900.0), at(1010.0, Situation.AT_STATION, "S1"))
        assertEquals(listOf(TrainEventType.STATION_ARRIVAL), arrival.map { it.type })
        val departure = pass(at(1000.0, Situation.AT_STATION, "S1"), at(1300.0))
        assertEquals(listOf(TrainEventType.STATION_DEPARTURE), departure.map { it.type })
    }

    @Test
    fun `crossing the terminal emits only the arrival, never a departure`() {
        val ev = pass(at(4900.0), at(5100.0))
        assertEquals(listOf(TrainEventType.STATION_ARRIVAL), ev.map { it.type })
        assertEquals(listOf("S3"), ev.map { it.stationId })
        val back = LineKey("santa-cruz", Direction.SANTA_CRUZ_TO_CENTRAL)
        val reverse = diffTrainEvents(back, listOf(at(1100.0)), listOf(at(900.0)), 20_000L, 10_000L, stations)
        assertEquals(listOf(TrainEventType.STATION_ARRIVAL), reverse.map { it.type })
        assertEquals(listOf("S1"), reverse.map { it.stationId })
    }

    @Test
    fun `opposite direction crosses in decreasing along`() {
        val back = LineKey("santa-cruz", Direction.SANTA_CRUZ_TO_CENTRAL)
        val ev = diffTrainEvents(back, listOf(at(3100.0)), listOf(at(2900.0)), 20_000L, 10_000L, stations)
        assertEquals(listOf("S2", "S2"), ev.map { it.stationId })
    }
}
