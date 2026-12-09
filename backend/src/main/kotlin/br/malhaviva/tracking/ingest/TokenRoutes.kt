package br.malhaviva.tracking.ingest

import br.malhaviva.Problem
import br.malhaviva.platform.clientIp
import br.malhaviva.platform.readCapped
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.post
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val MAX_TOKEN_BODY_BYTES = 4 * 1024
private const val RETRY_AFTER_TOKEN_S = "60"
private const val ISSUE_CAPACITY = 5.0
private const val ISSUE_REFILL_PER_S = 1.0 / 60

// teto de tokens EMITIDOS por IP: 3 a cada 6 h (o app pede 1 a cada 6 h; sobra para reinstalar ou trocar de rede)
private const val GRANTED_CAPACITY = 3.0
private const val GRANTED_WINDOW_S = 6 * 3600.0
private const val RETRY_AFTER_GRANTED_S = "7200"

/** Limite estrito por IP: emitir token e barato para o cliente e caro de abusar. */
fun tokenIssueLimiter() = RateLimiter(ISSUE_CAPACITY, ISSUE_REFILL_PER_S)

/** Teto de tokens concedidos por IP: so cobra depois da atestacao valida, entao tentativa recusada nao gasta. */
fun tokenGrantLimiter() = RateLimiter(GRANTED_CAPACITY, GRANTED_CAPACITY / GRANTED_WINDOW_S)

@Serializable
private class TokenRequestDto(
    val platform: ClientPlatform,
    @SerialName("integrity_token") val integrityToken: String,
)

private val strictJson = Json { ignoreUnknownKeys = false }

private suspend fun RoutingCall.problem(
    status: HttpStatusCode,
    title: String,
) = respond(status, Problem("about:blank", title, status.value))

/** Corpo invalido (grande demais, JSON ruim, plataforma desconhecida) vira null. */
private fun parseRequest(body: ByteArray): TokenRequestDto? =
    if (body.size > MAX_TOKEN_BODY_BYTES) {
        null
    } else {
        runCatching { strictJson.decodeFromString<TokenRequestDto>(body.decodeToString()) }.getOrNull()
    }

// limitadores, relogio e log existem so para injecao em testes; agrupar quebraria quem ja chama
@Suppress("LongParameterList")
fun Route.tokenRoutes(
    issuer: TokenIssuer,
    verifier: IntegrityVerifier,
    limiter: RateLimiter = tokenIssueLimiter(),
    clock: () -> Long = System::currentTimeMillis,
    accessLog: TelemetryAccessLog = Slf4jTelemetryAccessLog,
    granted: RateLimiter = tokenGrantLimiter(),
) {
    post("/telemetry/tokens") {
        val trace = AccessTrace(accessLog, "POST /v1/telemetry/tokens", null)
        // limite por IP antes de ler o corpo; nunca registra corpo, token de integridade ou chave
        if (!limiter.tryAcquire("ip:${call.clientIp()}", clock())) {
            trace.done(HttpStatusCode.TooManyRequests.value, "Too many requests")
            call.response.header(HttpHeaders.RetryAfter, RETRY_AFTER_TOKEN_S)
            call.problem(HttpStatusCode.TooManyRequests, "Too many requests")
        } else {
            // le no maximo limite + 1 byte
            val req = parseRequest(call.readCapped(MAX_TOKEN_BODY_BYTES))
            when {
                req == null -> {
                    trace.done(HttpStatusCode.BadRequest.value, "Malformed request")
                    call.problem(HttpStatusCode.BadRequest, "Malformed request")
                }
                !verifier.verify(req.platform, req.integrityToken) -> {
                    trace.done(HttpStatusCode.Unauthorized.value, "Not attested")
                    call.problem(HttpStatusCode.Unauthorized, "Not attested")
                }
                !granted.tryAcquire("ip:${call.clientIp()}", clock()) -> {
                    trace.done(HttpStatusCode.TooManyRequests.value, "Token quota")
                    call.response.header(HttpHeaders.RetryAfter, RETRY_AFTER_GRANTED_S)
                    call.problem(HttpStatusCode.TooManyRequests, "Too many requests")
                }
                else -> {
                    trace.done(HttpStatusCode.Created.value)
                    call.respond(HttpStatusCode.Created, issuer.issue())
                }
            }
        }
    }
}
