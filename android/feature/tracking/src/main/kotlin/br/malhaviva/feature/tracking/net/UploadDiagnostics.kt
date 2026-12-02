package br.malhaviva.feature.tracking.net

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
    /** Hora (epoch ms) do ultimo 202; nulo se nenhum lote foi aceito nesta sessao. */
    val lastAcceptedAtMs: Long? = null,
    val lastAttemptAtMs: Long? = null,
    val lastOutcome: UploadOutcome? = null,
) {
    val attempts get() = accepted + rateLimited + unauthorized + serverError + rejectedOther + network + noSession

    /**
     * Texto para o usuario copiar e mandar ao suporte; so contagens, rotulos e horas. Nunca token, coordenada,
     * endereco, e-mail nem identificador de conta, aparelho ou sessao.
     */
    fun toText(
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String =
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
            "ultimo envio aceito: ${lastAcceptedAtMs?.let {
                "ha ${secondsSince(
                    it,
                    nowMs,
                )} s"
            } ?: "nenhum nesta sessao"}",
            "ultimo resultado: ${lastOutcome?.name ?: "nenhum"}",
            "gerado as ${DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(nowMs).atZone(zone))}",
        ).joinToString("\n")
}

private fun secondsSince(
    thenMs: Long,
    nowMs: Long,
): Long = ((nowMs - thenMs) / MS_PER_S).coerceAtLeast(0)

private const val MS_PER_S = 1_000L

/** Limite em que um 429 recente ainda vale como "servidor pediu pausa" (PRESSUPOSTO; o Heimdall ajusta). */
const val RATE_LIMIT_WINDOW_MS = 60_000L

/** Limite em que uma falha de rede ou 5xx ainda vale como "sem conexao" (PRESSUPOSTO; o Heimdall ajusta). */
const val OFFLINE_WINDOW_MS = 60_000L

/** Limite em que o ultimo envio aceito ainda vale como "enviando normalmente" (PRESSUPOSTO; o Heimdall ajusta). */
const val FRESH_ACCEPT_MS = 15_000L

enum class VerdictKind {
    UNAUTHORIZED,
    OFFLINE,
    RATE_LIMITED,
    QUEUE_WAITING,
    SENDING_OK,
    NO_ATTEMPT,
    NONE_ACCEPTED,
    STALE,
}

/** [count] e a fila (QUEUE_WAITING) ou os segundos desde o ultimo aceito (STALE); 0 nos demais. */
data class Verdict(
    val kind: VerdictKind,
    val count: Long = 0,
)

/** Veredito da tela de diagnostico: a primeira regra que casar, na ordem da especificacao. Logica pura, sem UI. */
fun verdictOf(
    s: UploadDiagnosticsSnapshot,
    nowMs: Long,
): Verdict =
    when {
        s.lastOutcome == UploadOutcome.UNAUTHORIZED -> Verdict(VerdictKind.UNAUTHORIZED)
        s.isOffline(nowMs) -> Verdict(VerdictKind.OFFLINE)
        s.isRecentlyThrottled(nowMs) -> Verdict(VerdictKind.RATE_LIMITED)
        s.queueSize > 0 -> Verdict(VerdictKind.QUEUE_WAITING, s.queueSize.toLong())
        s.acceptedWithin(FRESH_ACCEPT_MS, nowMs) -> Verdict(VerdictKind.SENDING_OK)
        s.attempts == 0 -> Verdict(VerdictKind.NO_ATTEMPT)
        s.lastAcceptedAtMs == null -> Verdict(VerdictKind.NONE_ACCEPTED)
        else -> Verdict(VerdictKind.STALE, secondsSince(s.lastAcceptedAtMs, nowMs))
    }

/** Falha de rede ou 5xx so vale como "sem conexao" enquanto a tentativa e recente (sem novas tentativas, caduca). */
private fun UploadDiagnosticsSnapshot.isOffline(nowMs: Long) =
    (lastOutcome == UploadOutcome.NETWORK || lastOutcome == UploadOutcome.SERVER_ERROR) &&
        lastAttemptAtMs?.let { nowMs - it <= OFFLINE_WINDOW_MS } == true

private fun UploadDiagnosticsSnapshot.isRecentlyThrottled(nowMs: Long) =
    lastOutcome == UploadOutcome.RATE_LIMITED && lastAttemptAtMs?.let { nowMs - it <= RATE_LIMIT_WINDOW_MS } == true

private fun UploadDiagnosticsSnapshot.acceptedWithin(
    windowMs: Long,
    nowMs: Long,
) = lastAcceptedAtMs?.let { nowMs - it <= windowMs } == true

/**
 * Contadores de envio so em memoria (zeram ao fechar o app), thread-safe. Alimentados pelo [HttpBatchUploader] e
 * pela [RetryQueue]; a tela de diagnostico le [snapshot].
 */
class UploadDiagnostics {
    private val lock = Any()
    private var state = UploadDiagnosticsSnapshot()

    fun record(
        outcome: UploadOutcome,
        nowMs: Long = System.currentTimeMillis(),
    ) = synchronized(lock) {
        val s = state.copy(lastAttemptAtMs = nowMs, lastOutcome = outcome)
        state =
            when (outcome) {
                UploadOutcome.ACCEPTED -> s.copy(accepted = s.accepted + 1, lastAcceptedAtMs = nowMs)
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
