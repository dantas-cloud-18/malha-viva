package br.malhaviva.feature.tracking.net

import br.malhaviva.core.domain.sampling.SampleBatch
import br.malhaviva.feature.tracking.BatchUploader

/**
 * Fila de reenvio so em memoria (privacidade: posicao nunca vai para disco; o processo morrer apaga a fila).
 * Lote que falha fica e sai antes dos novos, em ordem. Para no primeiro que falhar (sem rede, o resto tambem falha).
 * O servidor recusa amostra com mais de 10 min (`SamplePolicy.MAX_AGE_MS`): lote mais velho que [MAX_AGE_MS] e
 * descartado, e a fila tem teto de [MAX_BATCHES] (o mais antigo sai primeiro).
 */
class RetryQueue(
    private val uploader: BatchUploader,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val pending = ArrayDeque<SampleBatch>()

    val size: Int get() = pending.size

    /** Enfileira [batches], tenta enviar tudo em ordem e devolve quantos lotes ainda esperam. */
    suspend fun send(batches: List<SampleBatch>): Int {
        pending.addAll(batches)
        dropExpired()
        while (pending.isNotEmpty()) {
            val ok = runCatching { uploader.upload(pending.first()) }.getOrDefault(false)
            if (!ok) break
            pending.removeFirst()
        }
        return pending.size
    }

    /** Descarta tudo (consentimento revogado: nada mais sai do aparelho). */
    fun clear() = pending.clear()

    private fun dropExpired() {
        val limit = clock() - MAX_AGE_MS
        pending.removeAll { b -> b.samples.maxOfOrNull { it.timeMs }?.let { it < limit } ?: true }
        while (pending.size > MAX_BATCHES) pending.removeFirst()
    }

    companion object {
        /** Margem de 1 min abaixo dos 10 min do servidor. */
        const val MAX_AGE_MS = 9 * 60_000L
        const val MAX_BATCHES = 120
    }
}
