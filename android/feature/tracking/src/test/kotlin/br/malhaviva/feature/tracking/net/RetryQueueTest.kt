package br.malhaviva.feature.tracking.net

import br.malhaviva.core.domain.sampling.Sample
import br.malhaviva.core.domain.sampling.SampleBatch
import br.malhaviva.feature.tracking.BatchUploader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RetryQueueTest {
    private class FakeUploader : BatchUploader {
        val uploaded = mutableListOf<Int>()
        var failWhen: (Int) -> Boolean = { false }
        var throwWhen: (Int) -> Boolean = { false }
        var retryAfter: Long? = null
        var attempts = 0

        override fun retryAfterMs(): Long? = retryAfter

        override suspend fun upload(batch: SampleBatch): Boolean {
            attempts++
            val id = batch.samples.first().seq
            if (throwWhen(id)) error("rede caiu")
            if (failWhen(id)) return false
            uploaded += id
            return true
        }
    }

    private val uploader = FakeUploader()
    private var now = NOW
    private val pauses = mutableListOf<Long>()
    private val queue = RetryQueue(uploader, pause = { pauses += it }, jitter = { 1.0 }) { now }

    private fun batch(
        id: Int,
        timeMs: Long = NOW,
    ) = SampleBatch(listOf(Sample(seq = id, timeMs = timeMs, lat = 0.0, lon = 0.0, accuracyM = 5f, speedMs = 10.0)))

    @Test
    fun `successful send empties the queue`() =
        runTest {
            val left = queue.send(listOf(batch(1), batch(2)))
            assertEquals(0, left)
            assertEquals(0, queue.size)
            assertEquals(listOf(1, 2), uploader.uploaded)
        }

    @Test
    fun `failed batch is kept and resent before new ones in order`() =
        runTest {
            uploader.failWhen = { true }
            assertEquals(2, queue.send(listOf(batch(1), batch(2))))
            assertEquals(emptyList<Int>(), uploader.uploaded)

            uploader.failWhen = { false }
            assertEquals(0, queue.send(listOf(batch(3))))
            assertEquals(listOf(1, 2, 3), uploader.uploaded)
        }

    @Test
    fun `stops at the first failure and keeps the rest`() =
        runTest {
            uploader.failWhen = { it == 2 }
            val left = queue.send(listOf(batch(1), batch(2), batch(3)))
            assertEquals(2, left)
            assertEquals(listOf(1), uploader.uploaded)

            uploader.failWhen = { false }
            assertEquals(0, queue.send(emptyList()))
            assertEquals(listOf(1, 2, 3), uploader.uploaded)
        }

    @Test
    fun `batch older than max age is dropped`() =
        runTest {
            val left = queue.send(listOf(batch(1, NOW - RetryQueue.MAX_AGE_MS - 1), batch(2)))
            assertEquals(0, left)
            assertEquals(listOf(2), uploader.uploaded)
        }

    @Test
    fun `batch exactly at max age is kept and age uses the newest sample`() =
        runTest {
            val mixed = SampleBatch(batch(1, NOW - RetryQueue.MAX_AGE_MS - 1).samples + batch(2).samples)
            queue.send(listOf(batch(3, NOW - RetryQueue.MAX_AGE_MS), mixed))
            assertEquals(listOf(3, 1), uploader.uploaded)
        }

    @Test
    fun `old batch stuck in the queue expires on a later send`() =
        runTest {
            uploader.failWhen = { true }
            assertEquals(1, queue.send(listOf(batch(1, NOW - RetryQueue.MAX_AGE_MS + 1))))

            now += 2
            uploader.failWhen = { false }
            assertEquals(0, queue.send(emptyList()))
            assertEquals(emptyList<Int>(), uploader.uploaded)
        }

    @Test
    fun `cap drops the oldest batches first`() =
        runTest {
            uploader.failWhen = { true }
            val left = queue.send((1..RetryQueue.MAX_BATCHES + 1).map { batch(it) })
            assertEquals(RetryQueue.MAX_BATCHES, left)

            uploader.failWhen = { false }
            queue.send(emptyList())
            assertEquals(2, uploader.uploaded.first())
            assertEquals(RetryQueue.MAX_BATCHES + 1, uploader.uploaded.last())
            assertEquals(RetryQueue.MAX_BATCHES, uploader.uploaded.size)
        }

    @Test
    fun `clear empties the queue`() =
        runTest {
            uploader.failWhen = { true }
            queue.send(listOf(batch(1), batch(2)))
            queue.clear()
            assertEquals(0, queue.size)

            uploader.failWhen = { false }
            queue.send(emptyList())
            assertEquals(emptyList<Int>(), uploader.uploaded)
        }

    @Test
    fun `uploader exception counts as failure`() =
        runTest {
            uploader.throwWhen = { it == 1 }
            assertEquals(2, queue.send(listOf(batch(1), batch(2))))
            assertEquals(emptyList<Int>(), uploader.uploaded)

            uploader.throwWhen = { false }
            assertEquals(0, queue.send(emptyList()))
            assertEquals(listOf(1, 2), uploader.uploaded)
        }

    @Test
    fun `replay burst is spaced and the first batch is not delayed`() =
        runTest {
            uploader.failWhen = { true }
            queue.send(listOf(batch(1), batch(2), batch(3)))
            uploader.failWhen = { false }
            assertEquals(0, queue.send(emptyList()))
            assertEquals(listOf(1, 2, 3), uploader.uploaded)
            assertEquals(listOf(RetryQueue.REPLAY_GAP_MS, RetryQueue.REPLAY_GAP_MS), pauses)
        }

    @Test
    fun `a batch that ages past the limit during the replay burst is dropped before its upload`() =
        runTest {
            // pausa de 2 s por lote: o terceiro lote (a 8 min 59 s) passa de 9 min enquanto espera a vez
            val q = RetryQueue(uploader, pause = { now += it }, jitter = { 1.0 }) { now }
            uploader.failWhen = { true }
            q.send(listOf(batch(1, now - 100), batch(2, now - 100), batch(3, now - RetryQueue.MAX_AGE_MS + 3_000)))
            uploader.failWhen = { false }
            assertEquals(0, q.send(emptyList()))
            assertEquals(listOf(1, 2), uploader.uploaded)
        }

    @Test
    fun `retry after from the server blocks new attempts until it passes`() =
        runTest {
            uploader.failWhen = { true }
            uploader.retryAfter = 3_000
            queue.send(listOf(batch(1)))
            assertEquals(1, uploader.attempts)

            uploader.failWhen = { false }
            now += 2_999
            assertEquals(2, queue.send(listOf(batch(2))))
            assertEquals(1, uploader.attempts)

            now += 1
            assertEquals(0, queue.send(emptyList()))
            assertEquals(listOf(1, 2), uploader.uploaded)
        }

    @Test
    fun `repeated failures back off exponentially up to the cap and success resets it`() =
        runTest {
            uploader.failWhen = { true }
            queue.send(listOf(batch(1)))
            // 1a falha: sem recuo (o proximo ciclo de 5 s tenta de novo)
            queue.send(emptyList())
            assertEquals(2, uploader.attempts)
            // 2a falha: recua 5 s
            now += 4_999
            queue.send(emptyList())
            assertEquals(2, uploader.attempts)
            now += 1
            queue.send(emptyList())
            assertEquals(3, uploader.attempts)
            // 3a falha: recua 10 s
            now += 9_999
            queue.send(emptyList())
            assertEquals(3, uploader.attempts)
            now += 1
            uploader.failWhen = { false }
            assertEquals(0, queue.send(emptyList()))
            // sucesso zera o recuo
            uploader.failWhen = { true }
            queue.send(listOf(batch(2)))
            queue.send(emptyList())
            assertEquals(6, uploader.attempts)
        }

    private companion object {
        const val NOW = 1_700_000_000_000L
    }
}
