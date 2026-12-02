package br.malhaviva.feature.tracking.net

import br.malhaviva.core.domain.sampling.SampleBatch
import br.malhaviva.feature.tracking.BatchUploader
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.random.Random

/**
 * Fila de reenvio so em memoria (privacidade: posicao nunca vai para disco; o processo morrer apaga a fila).
 * Lote que falha fica e sai antes dos novos, em ordem. Para no primeiro que falhar (sem rede, o resto tambem falha).
 * O servidor recusa amostra com mais de 10 min (`SamplePolicy.MAX_AGE_MS`): lote mais velho que [MAX_AGE_MS] e
 * descartado, e a fila tem teto de [MAX_BATCHES] (o mais antigo sai primeiro).
 *
 * S-039 (429 na rajada de reenvio): o reenvio de varios lotes seguidos e espacado de [REPLAY_GAP_MS] (o limite do
 * servidor repoe 0,5 lote/s), o `Retry-After` do servidor e respeitado e falhas seguidas recuam de forma
 * exponencial com jitter. Durante o recuo os lotes so ficam na fila (nada se perde: valem ate [MAX_AGE_MS]).
 */
class RetryQueue(
    private val uploader: BatchUploader,
    private val pause: suspend (Long) -> Unit = { delay(it) },
    private val diagnostics: UploadDiagnostics? = null,
    private val jitter: () -> Double = { JITTER_MIN + Random.nextDouble() * (JITTER_MAX - JITTER_MIN) },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val pending = ArrayDeque<SampleBatch>()
    private var failures = 0
    private var blockedUntilMs = 0L

    val size: Int get() = pending.size

    /** Enfileira [batches], tenta enviar tudo em ordem e devolve quantos lotes ainda esperam. */
    suspend fun send(batches: List<SampleBatch>): Int {
        pending.addAll(batches)
        var expired = dropExpired()
        val burst = pending.size
        if (clock() < blockedUntilMs) return pending.size.also { diagnostics?.queue(it, burst, expired) }
        var sentInThisCall = false
        var go = true
        while (go && pending.isNotEmpty()) {
            if (sentInThisCall) {
                pause(REPLAY_GAP_MS)
                // a pausa e o tempo de envio envelhecem os lotes: reavalia a idade antes de cada upload
                expired += dropExpired()
            }
            go = pending.isNotEmpty() && attempt(pending.first())
            sentInThisCall = sentInThisCall || go
        }
        return pending.size.also { diagnostics?.queue(it, burst, expired) }
    }

    /** Tenta o lote da frente; sucesso o tira da fila e zera o recuo, falha registra o recuo. */
    private suspend fun attempt(batch: SampleBatch): Boolean {
        val ok = runCatching { uploader.upload(batch) }.getOrDefault(false)
        if (ok) {
            failures = 0
            pending.removeFirst()
        } else {
            registerFailure()
        }
        return ok
    }

    private fun registerFailure() {
        failures++
        val serverWait = uploader.retryAfterMs()?.coerceIn(0L, MAX_BACKOFF_MS) ?: 0L
        val exponential =
            if (failures < 2) {
                0L
            } else {
                (min(MAX_BACKOFF_MS, BACKOFF_BASE_MS shl min(failures - 2, MAX_SHIFT)) * jitter()).toLong()
            }
        blockedUntilMs = clock() + maxOf(serverWait, exponential)
    }

    /** Descarta tudo (consentimento revogado: nada mais sai do aparelho). */
    fun clear() {
        pending.clear()
        failures = 0
        blockedUntilMs = 0L
    }

    /** Devolve quantos lotes saíram por idade ou por teto. */
    private fun dropExpired(): Int {
        val before = pending.size
        val limit = clock() - MAX_AGE_MS
        pending.removeAll { b -> b.samples.maxOfOrNull { it.timeMs }?.let { it < limit } ?: true }
        while (pending.size > MAX_BATCHES) pending.removeFirst()
        return before - pending.size
    }

    companion object {
        /** Margem de 1 min abaixo dos 10 min do servidor. */
        const val MAX_AGE_MS = 9 * 60_000L
        const val MAX_BATCHES = 120

        /** Espaco entre lotes numa rajada de reenvio (o servidor repoe 0,5 lote/s por token). */
        const val REPLAY_GAP_MS = 2_000L
        const val BACKOFF_BASE_MS = 5_000L
        const val MAX_BACKOFF_MS = 30_000L
        private const val MAX_SHIFT = 4
        private const val JITTER_MIN = 0.8
        private const val JITTER_MAX = 1.2
    }
}
