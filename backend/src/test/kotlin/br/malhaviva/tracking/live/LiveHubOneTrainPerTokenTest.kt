package br.malhaviva.tracking.live

import kotlin.test.Test
import kotlin.test.assertEquals

/** S-014: um token (id efemero) alimenta um unico trem por vez, mesmo alternando o sentido. */
class LiveHubOneTrainPerTokenTest {
    private val now = 1_800_000_000_000L
    private val ida = LineKey("RAMAL_SANTA_CRUZ", Direction.CENTRAL_TO_SANTA_CRUZ)
    private val volta = LineKey("RAMAL_SANTA_CRUZ", Direction.SANTA_CRUZ_TO_CENTRAL)

    private fun hub() = LiveHub(clock = { now }, clusterer = TrainClusterer(minContributors = 1), snapshotTtlMs = 0)

    @Test
    fun `o mesmo token nos dois sentidos fica so no ultimo`() {
        val hub = hub()
        hub.update(ida, "epoca-1", PassengerPosition(1_000.0, 10.0, now))
        assertEquals(1, hub.snapshot(ida).size)
        hub.update(volta, "epoca-1", PassengerPosition(5_000.0, 10.0, now))
        assertEquals(0, hub.snapshot(ida).size, "saiu do sentido antigo")
        assertEquals(1, hub.snapshot(volta).size)
    }

    @Test
    fun `tokens diferentes seguem independentes`() {
        val hub = hub()
        hub.update(ida, "epoca-1", PassengerPosition(1_000.0, 10.0, now))
        hub.update(volta, "epoca-2", PassengerPosition(5_000.0, 10.0, now))
        assertEquals(1, hub.snapshot(ida).size)
        assertEquals(1, hub.snapshot(volta).size)
    }
}
