package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.exp

class TrainMotionTest {
    private fun target(
        id: String,
        along: Double,
    ) = TrainView(
        id = id,
        alongM = along,
        speedMps = 10.0,
        band = ConfidenceBand.High,
        confidence = 0.9,
        freshness = Freshness.Live,
        atStationId = null,
    )

    private val up = Direction.CentralToSantaCruz
    private val down = Direction.SantaCruzToCentral

    @Test
    fun `new train appears exactly at its target`() {
        val shown = smoothTrains(emptyMap(), listOf(target("a", 12_000.0)), up, dtMs = 16)
        assertEquals(12_000.0, shown.getValue("a"), 1e-9)
    }

    @Test
    fun `known train eases toward the target instead of jumping`() {
        val shown = smoothTrains(mapOf("a" to 12_000.0), listOf(target("a", 12_100.0)), up, dtMs = 900)
        val expected = 12_000.0 + 100.0 * (1 - exp(-1.0))
        assertEquals(expected, shown.getValue("a"), 1e-6)
    }

    @Test
    fun `repeated steps converge on the target`() {
        var shown = mapOf("a" to 12_000.0)
        repeat(300) { shown = smoothTrains(shown, listOf(target("a", 12_100.0)), up, dtMs = 16) }
        assertEquals(12_100.0, shown.getValue("a"), 0.5)
    }

    @Test
    fun `jump larger than the snap distance moves at once`() {
        val shown = smoothTrains(mapOf("a" to 12_000.0), listOf(target("a", 12_400.0)), up, dtMs = 16)
        assertEquals(12_400.0, shown.getValue("a"), 1e-9)
    }

    @Test
    fun `reduced motion always snaps`() {
        val shown =
            smoothTrains(mapOf("a" to 12_000.0), listOf(target("a", 12_050.0)), up, dtMs = 16, reducedMotion = true)
        assertEquals(12_050.0, shown.getValue("a"), 1e-9)
    }

    @Test
    fun `small backward noise does not pull the train back`() {
        val ascending = smoothTrains(mapOf("a" to 12_000.0), listOf(target("a", 11_990.0)), up, dtMs = 500)
        assertEquals(12_000.0, ascending.getValue("a"), 1e-9)
        val descending = smoothTrains(mapOf("a" to 12_000.0), listOf(target("a", 12_010.0)), down, dtMs = 500)
        assertEquals(12_000.0, descending.getValue("a"), 1e-9)
    }

    @Test
    fun `real backward correction beyond the noise band is followed`() {
        val shown = smoothTrains(mapOf("a" to 12_000.0), listOf(target("a", 11_900.0)), up, dtMs = 900)
        assertTrue(shown.getValue("a") < 12_000.0)
    }

    @Test
    fun `trains that left the list are dropped`() {
        val shown = smoothTrains(mapOf("a" to 1.0, "b" to 2.0), listOf(target("b", 2.0)), up, dtMs = 16)
        assertFalse("a" in shown)
        assertEquals(setOf("b"), shown.keys)
    }

    @Test
    fun `zero or negative frame time keeps the shown position`() {
        val shown = smoothTrains(mapOf("a" to 12_000.0), listOf(target("a", 12_100.0)), up, dtMs = 0)
        assertEquals(12_000.0, shown.getValue("a"), 1e-9)
    }
}
