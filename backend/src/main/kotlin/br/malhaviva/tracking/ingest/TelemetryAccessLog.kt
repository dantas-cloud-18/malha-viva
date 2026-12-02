package br.malhaviva.tracking.ingest

import org.slf4j.LoggerFactory
import java.security.MessageDigest
import java.time.Instant

private const val TOKEN_REF_LENGTH = 8
private const val SERVER_ERROR = 500
private const val NANOS_PER_MS = 1_000_000L

/**
 * Uma linha por requisicao aos POST de telemetria (lotes e tokens). Nunca carrega coordenadas, corpo, token ou
 * chave: a telemetria e anonima e nao tem device_id, entao [tokenRef] (prefixo do SHA-256 do bearer) so permite
 * agrupar as tentativas de um mesmo token efemero, sem reverter para ele.
 */
data class TelemetryAccessEntry(
    val timestamp: Instant,
    val endpoint: String,
    val status: Int,
    val latencyMs: Long,
    /** Titulo do Problem devolvido em 4xx/5xx; nulo em 2xx. */
    val reason: String?,
    val tokenRef: String?,
    /** So nos lotes (S-040): contagens, sem posicao. */
    val batch: BatchStats? = null,
)

fun interface TelemetryAccessLog {
    fun record(entry: TelemetryAccessEntry)
}

/** Padrao: SLF4J, logger `br.malhaviva.telemetry.access`, formato chave=valor; 5xx sobe para WARN. */
object Slf4jTelemetryAccessLog : TelemetryAccessLog {
    private val log = LoggerFactory.getLogger("br.malhaviva.telemetry.access")

    override fun record(entry: TelemetryAccessEntry) {
        // endpoint e reason vem de constantes do servidor (nunca de entrada do cliente): sem risco de injecao de linha
        val line =
            "ts=${entry.timestamp} endpoint=\"${entry.endpoint}\" status=${entry.status} " +
                "latency_ms=${entry.latencyMs} token_ref=${entry.tokenRef} reason=\"${entry.reason.orEmpty()}\"" +
                entry.batch.toLogFields()
        if (entry.status >= SERVER_ERROR) log.warn("{}", line) else log.info("{}", line)
    }
}

internal fun BatchStats?.toLogFields() =
    this?.let { " samples=$samples accepted=$accepted delay_ms=${delayMs ?: -1}" }.orEmpty()

/** Prefixo curto do SHA-256 do bearer; nao reversivel e nunca o token. */
internal fun tokenRef(bearer: String?): String? =
    bearer
        ?.takeIf { it.isNotBlank() }
        ?.let { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()) }
        ?.joinToString("") { "%02x".format(it) }
        ?.take(TOKEN_REF_LENGTH)

/** Mede a latencia desde a criacao e registra uma unica vez, mesmo se [done] for chamado de novo. */
internal class AccessTrace(
    private val sink: TelemetryAccessLog,
    private val endpoint: String,
    bearer: String?,
    private val now: () -> Instant = Instant::now,
) {
    private val startedNs = System.nanoTime()
    private val ref = tokenRef(bearer)
    private var recorded = false

    fun done(
        status: Int,
        reason: String? = null,
        batch: BatchStats? = null,
    ) {
        if (recorded) return
        recorded = true
        val latencyMs = (System.nanoTime() - startedNs) / NANOS_PER_MS
        sink.record(TelemetryAccessEntry(now(), endpoint, status, latencyMs, reason, ref, batch))
    }

    /** Para o `finally` da rota: se nada foi registrado ainda, houve erro inesperado (500, sem a mensagem). */
    fun failed() = done(SERVER_ERROR, "Internal error")
}
