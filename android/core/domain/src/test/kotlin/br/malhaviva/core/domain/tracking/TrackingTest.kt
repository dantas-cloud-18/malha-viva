package br.malhaviva.core.domain.tracking

import br.malhaviva.core.domain.checkin.GeoPoint
import br.malhaviva.core.domain.checkin.Reading
import br.malhaviva.core.domain.checkin.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingTest {
    private val lonPerM = 1 / 102_500.0
    private val stations =
        listOf(
            Station("a", GeoPoint(LAT, -43.20)),
            Station("b", GeoPoint(LAT, -43.15)),
            Station("c", GeoPoint(LAT, -43.10)),
        )
    private val route = Route(listOf(GeoPoint(LAT, -43.20), GeoPoint(LAT, -43.10)), stations)
    private val stationB = route.stationsAlong[1].second

    private fun rd(
        alongM: Double,
        t: Long,
        kmh: Float = 36f,
        acc: Float = 10f,
        lat: Double = LAT,
    ) = Reading(GeoPoint(lat, -43.20 + alongM * lonPerM), acc, kmh, t)

    @Test
    fun routeProjectsStationsInOrder() {
        assertEquals(listOf("a", "b", "c"), route.stationsAlong.map { it.first.id })
        assertEquals(5_127.0, stationB, 60.0)
    }

    @Test
    fun trainStoppedNearStationSnapsToIt() {
        val f = TrackFilter(route)
        f.update(rd(4_000.0, 1_000))
        f.update(rd(4_500.0, 21_000))
        f.update(rd(5_090.0, 41_000, kmh = 0f))
        f.update(rd(5_090.0, 51_000, kmh = 0f))
        val s = f.update(rd(5_090.0, 61_000, kmh = 0f))
        assertEquals(TrackStatus.AtStation, s?.status)
        assertEquals("b", s?.stationId)
        assertEquals(stationB, s!!.alongM, 0.001)
    }

    @Test
    fun lowAccuracyAndOffCorridorAreIgnored() {
        val f = TrackFilter(route)
        val first = f.update(rd(1_000.0, 1_000))
        assertEquals(first, f.update(rd(1_200.0, 6_000, acc = 250f)))
        assertEquals(first, f.update(rd(1_200.0, 7_000, lat = LAT - 0.01)))
    }

    @Test
    fun singleJumpIsRejectedButRepeatedJumpResyncs() {
        val f = TrackFilter(route)
        val first = f.update(rd(1_000.0, 1_000))
        assertEquals(first, f.update(rd(6_000.0, 2_000)))
        assertEquals(first, f.update(rd(6_010.0, 3_000)))
        val s = f.update(rd(6_020.0, 4_000))
        assertTrue(s!!.alongM > 3_000.0)
    }

    @Test
    fun jitterNeverMovesTrainBackwards() {
        val f = TrackFilter(route)
        f.update(rd(2_000.0, 1_000))
        val before = f.update(rd(2_100.0, 5_000))!!.alongM
        val after = f.update(rd(2_090.0, 9_000))!!.alongM
        assertTrue(after >= before)
    }

    @Test
    fun gapIsExtrapolatedThenLosesSignal() {
        val f = TrackFilter(route)
        f.update(rd(1_000.0, 1_000, kmh = 72f))
        val mid = f.at(31_000)!!
        assertEquals(TrackStatus.Extrapolated, mid.status)
        assertEquals(1_600.0, mid.alongM, 80.0)
        assertTrue(mid.confidence in 0.0..1.0 && mid.confidence < 1.0)
        assertEquals(TrackStatus.NoSignal, f.at(100_000)!!.status)
        assertEquals(TrackStatus.Live, f.at(5_000)!!.status)
    }

    @Test
    fun extrapolationStopsAtNextStation() {
        val f = TrackFilter(route)
        f.update(rd(4_500.0, 1_000, kmh = 108f))
        assertEquals(stationB, f.at(46_000)!!.alongM, 0.001)
    }

    @Test
    fun noStateBeforeFirstReading() {
        assertNull(TrackFilter(route).at(1_000))
    }

    @Test
    fun sanitizeDropsOffCorridorAndTrimsEnds() {
        // viagem longe das estacoes nas pontas (de 2.000 m a 9.700 m): corta 300 m no inicio e 100 m no fim
        val trip =
            (0..70).map {
                rd(2_000.0 + it * 110.0, 1_000L + it * 5_000, lat = if (it == 35) LAT - 0.01 else LAT)
            }
        val out = sanitizeTrip(trip, route)
        assertEquals(66, out.size)
        assertTrue(out.none { it.point.lat != LAT })
        assertEquals(2_330.0, route.project(out.first().point).alongM, 10.0)
        assertEquals(9_590.0, route.project(out.last().point).alongM, 10.0)
    }

    @Test
    fun lateralLimitFollowsAccuracyWithHardCap() {
        assertTrue(isLateralUsable(150.0, 10f))
        assertTrue(!isLateralUsable(180.0, 10f))
        assertTrue(isLateralUsable(180.0, 200f))
        assertTrue(!isLateralUsable(180.0, 100f))
        assertTrue(!isLateralUsable(501.0, 200f))
        assertTrue(!isLateralUsable(501.0, Float.MAX_VALUE))
    }

    @Test
    fun speedFromLineWhenAccuracyIsPoor() {
        // GPS diz 0 km/h com 100 m de erro, mas o trem andou 400 m em 20 s: nao encaixa na estacao.
        val f = TrackFilter(route)
        f.update(rd(4_000.0, 1_000, kmh = 0f, acc = 100f))
        f.update(rd(4_200.0, 11_000, kmh = 0f, acc = 100f))
        val s = f.update(rd(4_400.0, 21_000, kmh = 0f, acc = 100f))!!
        assertTrue(s.speedMs > 10.0)
        // com precisao boa a velocidade do GPS vale
        val g = TrackFilter(route)
        g.update(rd(4_000.0, 1_000, kmh = 0f))
        g.update(rd(4_200.0, 11_000, kmh = 0f))
        assertEquals(0.0, g.update(rd(4_400.0, 21_000, kmh = 0f))!!.speedMs, 0.001)
    }

    @Test
    fun sanitizeKeepsPointsNearStationsInsideTheTrim() {
        // viagem termina na estacao c (fim do tracado): sem isencao os ultimos 100 m sumiriam
        val trip = (0..92).map { rd(it * 110.0, 1_000L + it * 5_000) }
        val out = sanitizeTrip(trip, route)
        val lastAlong = route.project(out.last().point).alongM
        assertTrue(lastAlong > route.lengthM - PrivacyPolicy.STATION_EXEMPT_M - 120.0)
        // longe de estacao o corte continua: o trecho entre 300 e 9.7 km
        val mid = sanitizeTrip((0..40).map { rd(2_000.0 + it * 110.0, 1_000L + it * 5_000) }, route)
        assertEquals(330.0, route.project(mid.first().point).alongM - 2_000.0, 120.0)
    }

    @Test
    fun shortTripSendsNothing() {
        // viagem curta longe de estacao: os cortes (300 m no inicio, 100 m no fim) consomem tudo e nada e enviado
        val trip = (0..3).map { rd(2_000.0 + it * 100.0, 1_000L + it * 5_000) }
        assertTrue(sanitizeTrip(trip, route).isEmpty())
    }

    private companion object {
        const val LAT = -22.90
    }
}
