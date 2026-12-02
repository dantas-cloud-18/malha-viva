package br.malhaviva.feature.trains

/** Sem posicao nova por mais que isto (ou link caido), a faixa avisa. PRESSUPOSTO: Atena e Heimdall ajustam. */
internal const val STALE_AFTER_MS = 10_000L

/** Tempo maximo esperando o estilo do mapa antes de mostrar o erro. Validar no 4G real (risco de erro falso). */
internal const val MAP_LOAD_TIMEOUT_MS = 8_000L

/** "Tentar agora" do mapa: no maximo 1 clique valido por esta janela (sem rajada de requisicoes). */
internal const val RETRY_MIN_GAP_MS = 3_000L

private const val MS_PER_S = 1_000L

/**
 * Faixa de status acima da lista e do mapa. [staleSeconds] e nulo se nunca chegou posicao. [reconnecting] separa
 * "Sem conexao" (link reconectando) de "Sem posicao nova ha N s" (link vivo, mas sem atualizacao recente).
 */
internal data class StripState(
    val staleSeconds: Int?,
    val reconnecting: Boolean,
)

/**
 * Mostra a faixa quando o link esta reconectando ou a ultima atualizacao ficou velha. Sem linha carregada (ou com a
 * tela pausada) nao ha o que dizer. Logica pura, sem tick novo: usa o `nowMs` que o reducer ja atualiza.
 */
internal fun stripState(state: TrainsState): StripState? {
    val age = state.lastUpdateMs?.let { (state.nowMs - it).coerceAtLeast(0L) }
    val stale = age != null && age > STALE_AFTER_MS
    val relevant = state.line != null && state.link != Link.Idle
    val reconnecting = state.link == Link.Reconnecting
    return if (relevant && (reconnecting || stale)) {
        StripState(age?.let { (it / MS_PER_S).toInt() }, reconnecting)
    } else {
        null
    }
}

/** Limite de 1 clique por janela, com relogio injetado para teste. */
internal class RetryGate(
    private val minGapMs: Long = RETRY_MIN_GAP_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var lastAtMs: Long? = null

    fun tryAcquire(): Boolean {
        val now = clock()
        val last = lastAtMs
        if (last != null && now - last < minGapMs) return false
        lastAtMs = now
        return true
    }
}

/** O mapa falhou se o estilo nunca carregou e o listener de erro disparou ou o tempo acabou. */
internal fun mapFailed(
    styleLoaded: Boolean,
    listenerFailed: Boolean,
    waitedMs: Long,
): Boolean = !styleLoaded && (listenerFailed || waitedMs >= MAP_LOAD_TIMEOUT_MS)
