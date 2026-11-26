package br.malhaviva.feature.trains

import br.malhaviva.core.designsystem.TrainStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrainsSituationTest {
    private val line =
        LineNetwork(
            listOf(
                LineStation("C", "Central", 0.0),
                LineStation("M", "Madureira", 10_000.0),
                LineStation("S", "Santa Cruz", 30_000.0),
            ),
            lengthM = 30_000.0,
        )

    private fun view(
        situation: Situation,
        along: Double,
        speed: Double = 10.0,
        ageMs: Long = 0L,
        etas: Map<String, Int> = emptyMap(),
    ): TrainView {
        val train = LiveTrain("t", along, speed, ConfidenceBand.Low, 1L, situation, "M", etas)
        return projectTrain(TrackedTrain(train, 1_000L), line, Direction.CentralToSantaCruz, 1_000L + ageMs)
    }

    @Test
    fun `estimated train is not extrapolated by the client`() {
        val v = view(Situation.EstimatedPosition, 5_000.0, ageMs = 30_000L)
        assertEquals(5_000.0, v.alongM, 1e-9)
        assertEquals(Freshness.Estimated, v.freshness)
    }

    @Test
    fun `estimated silence is the contract minimum plus device age, in whole minutes`() {
        val v = view(Situation.EstimatedPosition, 5_000.0, ageMs = 130_000L)
        assertEquals(310_000L, v.silentMs)
        assertEquals(5, (v.silentMs / TrainsPolicy.MS_PER_MIN).toInt())
        assertEquals(0L, view(Situation.Moving, 5_000.0).silentMs)
    }

    @Test
    fun `at terminal train stays fixed and keeps its confidence`() {
        val v = view(Situation.AtTerminal, 29_990.0, speed = 8.0, ageMs = 45_000L)
        assertEquals(29_990.0, v.alongM, 1e-9)
        assertEquals(ConfidenceBand.Low.level, v.confidence, 1e-9)
        assertEquals("S", v.atStationId)
    }

    @Test
    fun `at terminal train gives no eta even with a moving speed`() {
        val v = view(Situation.AtTerminal, 29_990.0, speed = 8.0)
        assertNull(etaMinutes(listOf(v), line.stations[2], Direction.CentralToSantaCruz))
    }

    @Test
    fun `terminal marker is shown as parked, estimated as doubtful`() {
        assertEquals(
            TrainStatus.NoSignal,
            markerStatus(view(Situation.AtTerminal, 29_990.0)),
        )
        assertEquals(
            TrainStatus.LowConfidence,
            markerStatus(view(Situation.EstimatedPosition, 5_000.0)),
        )
    }
}
