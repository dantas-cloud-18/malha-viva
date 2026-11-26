package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainShapeTest {
    // Trecho reto rumo ao norte, 1 km, na latitude do Rio
    private val a = LatLon(-22.9000, -43.4000)
    private val b = LatLon(-22.9000 + 1_000.0 / 111_320.0, -43.4000)
    private val line =
        LineNetwork(
            listOf(LineStation("A", "A", 0.0), LineStation("B", "B", 1_000.0)),
            lengthM = 1_000.0,
            shape = LineShape(mapOf("A" to a, "B" to b), mapOf(("A" to "B") to listOf(a, b))),
        )

    private fun northOf(p: LatLon) = (p.lat - a.lat) * 111_320.0

    @Test
    fun `train is four closed cars of the real size`() {
        val cars = trainCars(line, 500.0, Direction.CentralToSantaCruz)
        assertEquals(4, cars.size)
        cars.forEach { ring ->
            assertEquals(5, ring.size)
            assertEquals(ring.first(), ring.last())
            assertEquals(3.0, distanceM(ring[0], ring[1]), 0.05)
            assertEquals(22.0, distanceM(ring[1], ring[2]), 0.05)
        }
    }

    @Test
    fun `composition is centred on the position and the first car leads`() {
        val up = trainCars(line, 500.0, Direction.CentralToSantaCruz)
        val centres = up.map { ring -> northOf(LatLon(ring.take(4).map { it.lat }.average(), ring[0].lon)) }
        assertEquals(500.0, centres.average(), 0.05)
        assertTrue(centres.zipWithNext().all { (lead, next) -> lead > next })
        val down = trainCars(line, 500.0, Direction.SantaCruzToCentral)
        val downCentres = down.map { ring -> northOf(LatLon(ring.take(4).map { it.lat }.average(), ring[0].lon)) }
        assertTrue(downCentres.zipWithNext().all { (lead, next) -> lead < next })
    }

    @Test
    fun `car poses face the travel direction and sit on the car centres`() {
        val up = trainCarPoses(line, 500.0, Direction.CentralToSantaCruz)
        assertEquals(4, up.size)
        up.forEach { assertEquals(0.0, it.bearingDeg, 0.01) }
        assertEquals(500.0, up.map { northOf(it.center) }.average(), 0.05)
        val down = trainCarPoses(line, 500.0, Direction.SantaCruzToCentral)
        down.forEach { assertEquals(180.0, kotlin.math.abs(it.bearingDeg), 0.01) }
    }

    @Test
    fun `line without geometry draws nothing`() {
        val bare = LineNetwork(line.stations, line.lengthM)
        assertTrue(trainCars(bare, 500.0, Direction.CentralToSantaCruz).isEmpty())
    }
}
