package br.malhaviva.feature.tracking.net

import br.malhaviva.core.domain.sampling.Sample
import br.malhaviva.core.domain.sampling.SampleBatch
import br.malhaviva.feature.tracking.BatchUploader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class UploadDiagnosticsTest {
    private val now = 1_800_000_000_000L

    private fun batch(
        id: Int,
        timeMs: Long = now,
    ) = SampleBatch(listOf(Sample(seq = id, timeMs = timeMs, lat = -22.9, lon = -43.2, accuracyM = 5f, speedMs = 10.0)))

    @Test
    fun `status codes map to outcomes`() {
        assertEquals(UploadOutcome.ACCEPTED, statusOutcome(202))
        assertEquals(UploadOutcome.RATE_LIMITED, statusOutcome(429))
        assertEquals(UploadOutcome.UNAUTHORIZED, statusOutcome(401))
        assertEquals(UploadOutcome.SERVER_ERROR, statusOutcome(503))
        assertEquals(UploadOutcome.REJECTED_OTHER, statusOutcome(400))
    }

    @Test
    fun `record counts each outcome and reset clears`() {
        val d = UploadDiagnostics()
        UploadOutcome.entries.forEach { d.record(it) }
        d.record(UploadOutcome.ACCEPTED)
        val s = d.snapshot()
        assertEquals(2, s.accepted)
        assertEquals(1, s.rateLimited)
        assertEquals(1, s.network)
        assertEquals(8, s.attempts)
        d.reset()
        assertEquals(UploadDiagnosticsSnapshot(), d.snapshot())
    }

    @Test
    fun `queue tracks size, max, last burst and expired batches`() =
        runTest {
            val d = UploadDiagnostics()
            var now2 = now
            val uploader =
                object : BatchUploader {
                    var ok = false

                    override suspend fun upload(batch: SampleBatch) = ok
                }
            val queue = RetryQueue(uploader, pause = {}, diagnostics = d, jitter = { 1.0 }) { now2 }
            queue.send(listOf(batch(1), batch(2), batch(3)))
            assertEquals(3, d.snapshot().queueSize)
            assertEquals(3, d.snapshot().lastBurst)
            now2 += RetryQueue.MAX_AGE_MS + 1
            uploader.ok = true
            queue.send(listOf(batch(4, timeMs = now2)))
            val s = d.snapshot()
            assertEquals(0, s.queueSize)
            assertEquals(3, s.maxQueueSize)
            assertEquals(3, s.expiredDropped)
        }

    @Test
    fun `blocked backoff cycle still reports the queue to the diagnostics`() =
        runTest {
            val d = UploadDiagnostics()
            val uploader =
                object : BatchUploader {
                    override suspend fun upload(batch: SampleBatch) = false

                    override fun retryAfterMs(): Long = 5_000
                }
            val queue = RetryQueue(uploader, pause = {}, diagnostics = d, jitter = { 1.0 }) { now }
            queue.send(listOf(batch(1)))
            // bloqueado pelo Retry-After: este ciclo nao tenta enviar, mas a fila nova aparece no diagnostico
            queue.send(listOf(batch(2), batch(3)))
            val s = d.snapshot()
            assertEquals(3, s.queueSize)
            assertEquals(3, s.maxQueueSize)
            assertEquals(3, s.lastBurst)
        }

    @Test
    fun `text export has only counts`() {
        val d = UploadDiagnostics()
        d.record(UploadOutcome.RATE_LIMITED)
        val text = d.snapshot().toText()
        assertEquals(true, text.contains("429): 1"))
        assertFalse(text.contains("http"))
        assertFalse(Regex("-[0-9]{1,3}[.][0-9]{3,}").containsMatchIn(text))
    }
}
