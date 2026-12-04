package br.malhaviva.tracking.ingest

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CorridorGeometryTest {
    private val corridor = PolylineCorridor(listOf(-22.9 to -43.2, -22.9 to -43.1))

    @Test
    fun `along cresce no sentido do tracado e lateral e perpendicular`() {
        val (along, lateral) = corridor.alongTrack(-22.9, -43.15)!!
        assertEquals(5_100.0, along, 100.0)
        assertEquals(0.0, lateral, 0.5)
        val (_, off) = corridor.alongTrack(-22.8995, -43.15)!!
        assertEquals(55.7, off, 1.0)
    }

    @Test
    fun `com trechos o along fica na escala do km de cada trecho`() {
        // ~10,2 km de line em dois trechos de ~5,1 km gravados como 0-4 km e 4-10 km
        val points = listOf(-22.9 to -43.2, -22.9 to -43.15, -22.9 to -43.15, -22.9 to -43.1)
        val scaled = PolylineCorridor(points, listOf(KmSpan(0, 0.0, 4.0), KmSpan(2, 4.0, 10.0)))
        assertEquals(0.0, scaled.alongTrack(-22.9, -43.2).first, 1.0)
        assertEquals(2_000.0, scaled.alongTrack(-22.9, -43.175).first, 1.0)
        assertEquals(4_000.0, scaled.alongTrack(-22.9, -43.15).first, 1.0)
        assertEquals(7_000.0, scaled.alongTrack(-22.9, -43.125).first, 1.0)
        assertEquals(10_000.0, scaled.alongTrack(-22.9, -43.1).first, 1.0)
        val (_, lateral) = scaled.alongTrack(-22.8995, -43.125)
        assertEquals(55.7, lateral, 1.0, "lateral continua em metros reais")
    }

    @Test
    fun `limite lateral de 150 m`() {
        assertFalse(corridor.offCorridor(-22.8995, -43.15))
        assertFalse(corridor.offCorridor(-22.899, -43.15))
        assertTrue(corridor.offCorridor(-22.8985, -43.15))
    }
}
