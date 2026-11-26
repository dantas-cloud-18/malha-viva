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
}
