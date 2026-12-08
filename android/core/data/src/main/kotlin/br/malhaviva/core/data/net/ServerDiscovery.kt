package br.malhaviva.core.data.net

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.net.URI

/** Hosts aceitos no config remoto: dominio proprio e tunel rapido. O ponto inicial barra "xmalhaviva.com.br". */
val SERVER_HOST_SUFFIXES = listOf(".malhaviva.com.br", ".trycloudflare.com")

/**
 * Descoberta dinamica do servidor: le `{"baseUrl":"https://..."}` de [configUrl] (um Gist publico) e guarda o
 * endereco no cache de [store]. Sempre https; o host precisa terminar em um dos [allowedHostSuffixes] (lista vazia
 * aceita qualquer host https), para um config adulterado nao desviar os dados dos usuarios para outro servidor.
 * Se a busca falhar, o ultimo endereco em cache continua valendo.
 */
class ServerDiscovery(
    private val store: BaseUrlSource,
    private val transport: HttpTransport,
    private val configUrl: String,
    private val allowedHostSuffixes: List<String>,
    private val now: () -> Long = System::currentTimeMillis,
    private val minIntervalMs: Long = MIN_INTERVAL_MS,
) {
    private val mutex = Mutex()
    private var lastFetchAt = 0L

    /** Busca o config e atualiza o cache. Nunca lanca (exceto cancelamento); devolve true se o endereco mudou. */
    suspend fun refresh(): Boolean =
        mutex.withLock {
            val before = store.current()
            val t = now()
            if (configUrl.isBlank() || (lastFetchAt != 0L && t - lastFetchAt < minIntervalMs)) return false
            lastFetchAt = t
            val candidate =
                try {
                    // t= evita o cache de borda do raw do Gist (~5 min)
                    val sep = if ('?' in configUrl) '&' else '?'
                    val response =
                        transport.execute(
                            HttpRequest("GET", "$configUrl${sep}t=$t", mapOf("Cache-Control" to "no-cache")),
                        )
                    if (response.status == HTTP_OK) parseBaseUrl(response.body) else null
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("SwallowedException") e: IOException,
                ) {
                    null
                }
            val accepted = candidate != null && hostAllowed(candidate) && store.save(candidate, UrlOrigin.GIST)
            accepted && store.current() != before
        }

    private fun parseBaseUrl(body: String): String? =
        BASE_URL_FIELD
            .find(body)
            ?.groupValues
            ?.get(1)
            ?.let { normalizeBaseUrl(it, allowHttp = false) }

    private fun hostAllowed(url: String): Boolean {
        val host = runCatching { URI(url).host }.getOrNull()?.lowercase()
        val matches = host != null && allowedHostSuffixes.any { host.endsWith(it.lowercase()) }
        return allowedHostSuffixes.isEmpty() || matches
    }

    private companion object {
        const val HTTP_OK = 200
        const val MIN_INTERVAL_MS = 5_000L
        val BASE_URL_FIELD = Regex(""""baseUrl"\s*:\s*"([^"]+)"""")
    }
}

/**
 * Repete a chamada uma vez com o endereco novo quando ela falha por rede/timeout ([IOException]) ou por 502/530
 * (tunel fora do ar). So repete se a descoberta trouxer um endereco diferente do usado na chamada.
 */
class DiscoveringTransport(
    private val inner: HttpTransport,
    private val store: BaseUrlSource,
    private val discovery: ServerDiscovery,
) : HttpTransport {
    override suspend fun execute(request: HttpRequest): HttpResponse {
        val base = store.current()
        val first =
            try {
                inner.execute(request)
            } catch (e: IOException) {
                return retryWithFreshUrl(request, base) ?: throw e
            }
        return if (first.status in RETRY_STATUS) retryWithFreshUrl(request, base) ?: first else first
    }

    private suspend fun retryWithFreshUrl(
        request: HttpRequest,
        base: String,
    ): HttpResponse? {
        discovery.refresh()
        val fresh = store.current()
        if (fresh == base || !request.url.startsWith(base)) return null
        val moved = HttpRequest(request.method, fresh + request.url.removePrefix(base), request.headers, request.body)
        return try {
            inner.execute(moved)
        } catch (
            @Suppress("SwallowedException") e: IOException,
        ) {
            null
        }
    }

    private companion object {
        val RETRY_STATUS = setOf(502, 530)
    }
}
