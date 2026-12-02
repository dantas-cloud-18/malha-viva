package br.malhaviva.feature.tracking.net

/** Resultado de uma tentativa de envio de lote, para o diagnostico (S-037). */
enum class UploadOutcome { ACCEPTED, RATE_LIMITED, UNAUTHORIZED, SERVER_ERROR, REJECTED_OTHER, NETWORK, NO_SESSION }

/** Fotografia dos contadores. So numeros: nunca posicao, horario de amostra, token nem endereco. */
data class UploadDiagnosticsSnapshot(
    val accepted: Int = 0,
    val rateLimited: Int = 0,
    val unauthorized: Int = 0,
    val serverError: Int = 0,
    val rejectedOther: Int = 0,
    val network: Int = 0,
    val noSession: Int = 0,
    val queueSize: Int = 0,
    val maxQueueSize: Int = 0,
    val lastBurst: Int = 0,
    val expiredDropped: Int = 0,
) {
    val attempts get() = accepted + rateLimited + unauthorized + serverError + rejectedOther + network + noSession

    /** Texto para o usuario copiar e mandar ao suporte; so contagens. */
    fun toText(): String =
        listOf(
            "lotes aceitos (202): $accepted",
            "recusados por limite (429): $rateLimited",
            "sessao recusada (401): $unauthorized",
            "erro do servidor (5xx): $serverError",
            "outras recusas: $rejectedOther",
            "falhas de rede: $network",
            "sem sessao de envio: $noSession",
            "fila agora: $queueSize (maxima $maxQueueSize, ultima rajada $lastBurst)",
            "lotes descartados por idade: $expiredDropped",
        ).joinToString("\n")
}

/**
 * Contadores de envio so em memoria (zeram ao fechar o app), thread-safe. Alimentados pelo [HttpBatchUploader] e
 * pela [RetryQueue]; a tela de diagnostico le [snapshot].
 */
class UploadDiagnostics {
    private val lock = Any()
    private var state = UploadDiagnosticsSnapshot()

    fun record(outcome: UploadOutcome) =
        synchronized(lock) {
            val s = state
            state =
                when (outcome) {
                    UploadOutcome.ACCEPTED -> s.copy(accepted = s.accepted + 1)
                    UploadOutcome.RATE_LIMITED -> s.copy(rateLimited = s.rateLimited + 1)
                    UploadOutcome.UNAUTHORIZED -> s.copy(unauthorized = s.unauthorized + 1)
                    UploadOutcome.SERVER_ERROR -> s.copy(serverError = s.serverError + 1)
                    UploadOutcome.REJECTED_OTHER -> s.copy(rejectedOther = s.rejectedOther + 1)
                    UploadOutcome.NETWORK -> s.copy(network = s.network + 1)
                    UploadOutcome.NO_SESSION -> s.copy(noSession = s.noSession + 1)
                }
        }

    /** Fila depois de um ciclo de envio: [burst] e quantos lotes estavam na fila no inicio do ciclo. */
    internal fun queue(
        size: Int,
        burst: Int,
        expired: Int,
    ) = synchronized(lock) {
        state =
            state.copy(
                queueSize = size,
                maxQueueSize = maxOf(state.maxQueueSize, size),
                lastBurst = burst,
                expiredDropped = state.expiredDropped + expired,
            )
    }

    fun snapshot(): UploadDiagnosticsSnapshot = synchronized(lock) { state }

    fun reset() = synchronized(lock) { state = UploadDiagnosticsSnapshot() }
}

internal fun statusOutcome(status: Int): UploadOutcome =
    when {
        status == STATUS_ACCEPTED -> UploadOutcome.ACCEPTED
        status == STATUS_TOO_MANY -> UploadOutcome.RATE_LIMITED
        status == STATUS_UNAUTHORIZED -> UploadOutcome.UNAUTHORIZED
        status >= STATUS_SERVER_ERROR -> UploadOutcome.SERVER_ERROR
        else -> UploadOutcome.REJECTED_OTHER
    }

private const val STATUS_ACCEPTED = 202
private const val STATUS_TOO_MANY = 429
private const val STATUS_UNAUTHORIZED = 401
private const val STATUS_SERVER_ERROR = 500
