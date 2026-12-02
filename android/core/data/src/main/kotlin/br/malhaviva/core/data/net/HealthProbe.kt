package br.malhaviva.core.data.net

import kotlinx.coroutines.CancellationException
import java.io.IOException

private const val HTTP_OK = 200

/** Resultado de um GET /v1/health: [httpStatus] nulo quando nem houve resposta ([failure] traz o tipo do erro). */
data class HealthStatus(
    val atMs: Long,
    val httpStatus: Int?,
    val failure: String?,
) {
    val ok: Boolean get() = httpStatus == HTTP_OK
}

/** Texto curto para a tela de diagnostico; [formatTime] converte o horario (epoch ms) em texto local. */
fun HealthStatus?.describe(formatTime: (Long) -> String): String =
    when {
        this == null -> "ainda não testado"
        httpStatus != null -> "$httpStatus${if (ok) " (OK)" else ""} às ${formatTime(atMs)}"
        else -> "sem resposta (${failure.orEmpty()}) às ${formatTime(atMs)}"
    }

/**
 * Testa o servidor em uso e guarda o ultimo resultado. Usa o transporte cru (sem redescoberta), para mostrar o que
 * o endereco atual realmente responde.
 */
class HealthProbe(
    private val transport: HttpTransport,
    private val baseUrl: () -> String,
    private val now: () -> Long = System::currentTimeMillis,
) {
    @Volatile
    var last: HealthStatus? = null
        private set

    suspend fun check(): HealthStatus {
        val status =
            try {
                val response = transport.execute(HttpRequest("GET", baseUrl().trimEnd('/') + "/v1/health"))
                HealthStatus(now(), response.status, null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                HealthStatus(now(), null, e.javaClass.simpleName)
            }
        last = status
        return status
    }
}
