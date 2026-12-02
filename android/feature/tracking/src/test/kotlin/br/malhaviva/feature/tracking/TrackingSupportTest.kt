package br.malhaviva.feature.tracking

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrackingSupportTest {
    @Test
    fun `vigia religa o GPS apos 20 s sem callback e recomeca a contar`() =
        runTest {
            var lastFix = 0L
            var restarts = 0
            backgroundScope.launchGpsWatchdog(now = { currentTime }, lastFixAt = { lastFix }, restart = { restarts++ })
            advanceTimeBy(19_000L)
            assertEquals(0, restarts)
            advanceTimeBy(2_000L)
            assertEquals(1, restarts)
            lastFix = 38_000L
            advanceTimeBy(20_000L)
            assertEquals(1, restarts)
            advanceTimeBy(20_000L)
            assertEquals(2, restarts)
        }

    @Test
    fun `pedido entrega na hora e usa metade do intervalo como minimo`() {
        val p = locationRequestParams(10_000L)
        assertEquals(10_000L, p.intervalMs)
        assertEquals(5_000L, p.minUpdateIntervalMs)
        assertEquals(0L, p.maxUpdateDelayMs)
        assertFalse(p.waitForAccurateLocation)
        assertEquals(0f, p.minUpdateDistanceM, 0f)
    }

    @Test
    fun `minimo tem piso de 1 s mas nunca passa do intervalo`() {
        assertEquals(1_000L, locationRequestParams(1_500L).minUpdateIntervalMs)
        assertEquals(500L, locationRequestParams(500L).minUpdateIntervalMs)
    }

    @Test
    fun `aviso de bateria so sem isencao e antes ou durante a viagem`() {
        val active = TrackingState.Active(0L, TripStatus.Sending)
        assertTrue(shouldOfferBatteryExemption(TrackingState.Off, false))
        assertTrue(shouldOfferBatteryExemption(active, false))
        assertFalse(shouldOfferBatteryExemption(TrackingState.Off, true))
        assertFalse(shouldOfferBatteryExemption(active, true))
        assertFalse(shouldOfferBatteryExemption(TrackingState.Stopped(StopCause.UserStopped), false))
        assertFalse(shouldOfferBatteryExemption(TrackingState.NeedsPermission, false))
    }

    @Test
    fun `diagnostico mostra idade do ultimo bom, precisao do ultimo recebido e fila`() {
        val view = TripDiagnostics(lastGoodAtMs = 10_000L, lastAccuracyM = 37.6f, queuedBatches = 2).toView(25_900L)
        assertEquals(15L, view.goodAgeSec)
        assertEquals(38, view.accuracyM)
        assertEquals(2, view.queuedBatches)
    }

    @Test
    fun `diagnostico sem leitura nao inventa valores`() {
        val view = TripDiagnostics().toView(1_000L)
        assertNull(view.goodAgeSec)
        assertNull(view.accuracyM)
        assertEquals(0, view.queuedBatches)
        assertNull(TripDiagnostics(lastAccuracyM = Float.MAX_VALUE).toView(0L).accuracyM)
    }

    @Test
    fun `relogio para tras nao gera idade negativa`() {
        assertEquals(0L, TripDiagnostics(lastGoodAtMs = 5_000L).toView(1_000L).goodAgeSec)
    }
}
