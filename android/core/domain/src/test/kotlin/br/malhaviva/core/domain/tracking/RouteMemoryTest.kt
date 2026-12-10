package br.malhaviva.core.domain.tracking

import br.malhaviva.core.domain.checkin.GeoPoint
import br.malhaviva.core.domain.checkin.Reading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteMemoryTest {
    // U: ida ao norte em lon 0 (~11 km) e volta ao sul em lon 0,0004 (~44 m ao lado); vertice a cada ~111 m
    private val route =
        Route(
            (0..STEPS).map { GeoPoint(it * DEG, 0.0) } + (STEPS downTo 0).map { GeoPoint(it * DEG, LEG_GAP) },
            emptyList(),
        )

    // meio da ida (~5,5 km); o ponto esta a ~33 m da ida e ~11 m da volta
    private val nearReturn = GeoPoint(0.05, 0.0003)
    private val outboundAlongM = 0.05 * METERS_PER_DEG
    private val returnAlongM = route.lengthM - outboundAlongM

    @Test
    fun `without hint projects on the nearest leg even when it is the wrong side`() {
        val proj = route.project(nearReturn)
        assertEquals(returnAlongM, proj.alongM, TOLERANCE_M)
        assertTrue(proj.lateralM < 20.0)
    }

    @Test
    fun `hint near the right km keeps the projection on the right leg`() {
        val proj = route.project(nearReturn, nearAlongM = outboundAlongM - 300.0)
        assertEquals(outboundAlongM, proj.alongM, TOLERANCE_M)
        assertTrue(proj.lateralM in 25.0..45.0)
    }

    @Test
    fun `window limits how far from the hint the search goes`() {
        val proj = route.project(nearReturn, nearAlongM = returnAlongM - 300.0, windowM = 1_000.0)
        assertEquals(returnAlongM, proj.alongM, TOLERANCE_M)
    }

    @Test
    fun `far hint with no local match falls back to the full search`() {
        // a busca local (+-2 km do km 1) fica a mais de 150 m do ponto
        val proj = route.project(nearReturn, nearAlongM = 1_000.0)
        assertEquals(returnAlongM, proj.alongM, TOLERANCE_M)
        assertTrue(proj.lateralM <= Route.MEMORY_MAX_LATERAL_M)
    }

    @Test
    fun `sanitizeTrip uses the previous km so an ambiguous last point does not skip the end trim`() {
        val trip =
            (0..LAST_STEP).map { Reading(GeoPoint(it * DEG, 0.0), 10f, 40f, it * TEN_S) } +
                // perto da volta (11 m) e da ida (33 m): sem memoria cairia na volta, ~12 km adiante no tracado
                Reading(GeoPoint((LAST_STEP + 1) * DEG, 0.0003), 10f, 40f, (LAST_STEP + 1) * TEN_S)
        val out = sanitizeTrip(trip, route)
        val lastLat = out.maxOf { it.point.lat }
        // fim da viagem no km do ultimo ponto na IDA; 100 m cortados antes dele (o ponto ambiguo nao sai)
        assertTrue("end trim missed: lat=$lastLat", lastLat <= LAST_STEP * DEG)
    }

    private companion object {
        const val LAST_STEP = 44
        const val TEN_S = 10_000L
        const val STEPS = 100
        const val DEG = 0.001
        const val LEG_GAP = 0.0004
        const val METERS_PER_DEG = 111_320.0
        const val TOLERANCE_M = 30.0
    }
}
