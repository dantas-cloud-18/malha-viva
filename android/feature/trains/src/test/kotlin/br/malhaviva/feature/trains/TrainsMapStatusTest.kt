package br.malhaviva.feature.trains

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainsMapStatusTest {
    private val line =
        LineNetwork(listOf(LineStation("C", "Central", 0.0), LineStation("S", "Santa Cruz", 10_000.0)), 10_000.0)

    private fun state(
        link: Link,
        nowMs: Long = 100_000,
        lastUpdateMs: Long? = nowMs,
        withLine: Boolean = true,
    ) = TrainsState(
        line = if (withLine) line else null,
        link = link,
        nowMs = nowMs,
        lastUpdateMs = lastUpdateMs,
    )

    @Test
    fun `live link with a fresh update shows no strip`() {
        assertNull(stripState(state(Link.Live)))
        assertNull(stripState(state(Link.Live, lastUpdateMs = 100_000 - STALE_AFTER_MS)))
    }

    @Test
    fun `live link with an old update is quiet, not a lost connection`() {
        val strip = stripState(state(Link.Live, lastUpdateMs = 100_000 - STALE_AFTER_MS - 1_000))
        assertEquals(StripState(11, reconnecting = false), strip)
    }

    @Test
    fun `reconnecting shows the strip even without any update`() {
        assertEquals(StripState(null, reconnecting = true), stripState(state(Link.Reconnecting, lastUpdateMs = null)))
        assertEquals(StripState(3, reconnecting = true), stripState(state(Link.Reconnecting, lastUpdateMs = 97_000)))
    }

    @Test
    fun `no line or paused screen shows nothing to say`() {
        assertNull(stripState(state(Link.Reconnecting, withLine = false)))
        assertNull(stripState(state(Link.Idle, lastUpdateMs = 0)))
    }

    @Test
    fun `first connection without updates is not shown as stale`() {
        assertNull(stripState(state(Link.Connecting, lastUpdateMs = null)))
    }

    @Test
    fun `retry gate allows one click per window`() {
        var now = 1_000L
        val gate = RetryGate(clock = { now })
        assertTrue(gate.tryAcquire())
        now += RETRY_MIN_GAP_MS - 1
        assertFalse(gate.tryAcquire())
        now += 1
        assertTrue(gate.tryAcquire())
        now += 1
        assertFalse(gate.tryAcquire())
    }

    @Test
    fun `map fails only when the style never loaded and the listener fired or the time ran out`() {
        assertFalse(mapFailed(styleLoaded = true, listenerFailed = true, waitedMs = MAP_LOAD_TIMEOUT_MS * 2))
        assertTrue(mapFailed(styleLoaded = false, listenerFailed = true, waitedMs = 0))
        assertFalse(mapFailed(styleLoaded = false, listenerFailed = false, waitedMs = MAP_LOAD_TIMEOUT_MS - 1))
        assertTrue(mapFailed(styleLoaded = false, listenerFailed = false, waitedMs = MAP_LOAD_TIMEOUT_MS))
    }
}
