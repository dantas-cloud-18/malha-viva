package br.malhaviva.core.data.net

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private const val CONFIG = "https://gist.example/raw/config.json"
private const val OLD = "https://old.trycloudflare.com"
private const val NEW = "https://new.trycloudflare.com"

private class FakeStore(
    var url: String,
) : BaseUrlSource {
    var origin = UrlOrigin.EMBUTIDA

    override fun current() = url

    override fun origin() = origin

    override fun save(
        input: String,
        origin: UrlOrigin,
    ): Boolean =
        normalizeBaseUrl(input, false)?.also {
            url = it
            this.origin = origin
        } != null
}

private class FakeTransport(
    private val handler: (HttpRequest) -> HttpResponse,
) : HttpTransport {
    val requests = mutableListOf<HttpRequest>()

    override suspend fun execute(request: HttpRequest): HttpResponse {
        requests += request
        return handler(request)
    }
}

private fun json(url: String) = HttpResponse(200, """{"baseUrl":"$url","updatedAt":"2026-12-01T00:00:00Z"}""")

class ServerDiscoveryTest {
    private fun discovery(
        store: FakeStore,
        transport: HttpTransport,
        suffixes: List<String> = SERVER_HOST_SUFFIXES,
    ) = ServerDiscovery(store, transport, CONFIG, suffixes, now = { 1_000_000L }, minIntervalMs = 0)

    @Test
    fun savesNewBaseUrl() =
        runBlocking {
            val store = FakeStore(OLD)
            assertTrue(discovery(store, FakeTransport { json(NEW) }).refresh())
            assertEquals(NEW, store.url)
            assertEquals("o que veio do Gist fica marcado como GIST", UrlOrigin.GIST, store.origin)
        }

    @Test
    fun sendsCacheBusterAndNoCacheHeader() =
        runBlocking {
            val transport = FakeTransport { json(NEW) }
            discovery(FakeStore(OLD), transport).refresh()
            assertEquals("$CONFIG?t=1000000", transport.requests.single().url)
        }

    @Test
    fun keepsCacheWhenConfigFails() =
        runBlocking {
            val store = FakeStore(OLD)
            assertFalse(discovery(store, FakeTransport { throw IOException("sem rede") }).refresh())
            assertFalse(discovery(store, FakeTransport { HttpResponse(404, "") }).refresh())
            assertFalse(discovery(store, FakeTransport { HttpResponse(200, "lixo") }).refresh())
            assertEquals(OLD, store.url)
        }

    @Test
    fun rejectsHttpAndForeignHosts() =
        runBlocking {
            val store = FakeStore(OLD)
            assertFalse(discovery(store, FakeTransport { json("http://new.trycloudflare.com") }).refresh())
            assertFalse(discovery(store, FakeTransport { json("https://evil.example.com") }).refresh())
            assertFalse(discovery(store, FakeTransport { json("https://eviltrycloudflare.com") }).refresh())
            assertEquals(OLD, store.url)
        }

    @Test
    fun acceptsOwnDomainAndQuickTunnelHosts() =
        runBlocking {
            listOf(
                "https://api.malhaviva.com.br",
                "https://API.MalhaViva.com.br",
                "https://staging.malhaviva.com.br",
                NEW,
            ).forEach { url ->
                val store = FakeStore(OLD)
                assertTrue(url, discovery(store, FakeTransport { json(url) }).refresh())
                assertEquals(url, store.url)
            }
        }

    @Test
    fun rejectsLookalikesOfOwnDomain() =
        runBlocking {
            listOf(
                "http://api.malhaviva.com.br",
                "https://malhaviva.com.br",
                "https://xmalhaviva.com.br",
                "https://malhaviva.com.br.evil.com",
                "https://api.malhaviva.com.br.evil.com",
                "https://api.malhaviva.com.br@evil.com",
                "https://evil.com/api.malhaviva.com.br",
                "https://evil.com?h=api.malhaviva.com.br",
            ).forEach { url ->
                val store = FakeStore(OLD)
                assertFalse(url, discovery(store, FakeTransport { json(url) }).refresh())
                assertEquals(OLD, store.url)
            }
        }

    @Test
    fun emptySuffixListAcceptsAnyHttpsHost() =
        runBlocking {
            val store = FakeStore(OLD)
            assertTrue(discovery(store, FakeTransport { json("https://api.malhaviva.example") }, emptyList()).refresh())
        }

    @Test
    fun retriesOnceWithNewUrlOnNetworkError() =
        runBlocking {
            val store = FakeStore(OLD)
            val transport =
                FakeTransport { req ->
                    when {
                        req.url.startsWith(CONFIG) -> json(NEW)
                        req.url.startsWith(OLD) -> throw IOException("timeout")
                        else -> HttpResponse(200, "ok")
                    }
                }
            val response =
                DiscoveringTransport(transport, store, discovery(store, transport))
                    .execute(HttpRequest("GET", "$OLD/v1/health"))
            assertEquals(200, response.status)
            val urls = transport.requests.map { it.url }
            assertEquals(listOf("$OLD/v1/health", "$CONFIG?t=1000000", "$NEW/v1/health"), urls)
        }

    @Test
    fun retriesOn530And502ButNotOtherStatus() =
        runBlocking {
            listOf(530, 502).forEach { status ->
                val store = FakeStore(OLD)
                val transport =
                    FakeTransport { req ->
                        when {
                            req.url.startsWith(CONFIG) -> json(NEW)
                            req.url.startsWith(OLD) -> HttpResponse(status, "")
                            else -> HttpResponse(200, "ok")
                        }
                    }
                val retried =
                    DiscoveringTransport(transport, store, discovery(store, transport))
                        .execute(HttpRequest("POST", "$OLD/v1/x", body = "b".toByteArray()))
                assertEquals(200, retried.status)
            }
            val store = FakeStore(OLD)
            val transport = FakeTransport { HttpResponse(500, "") }
            val response =
                DiscoveringTransport(transport, store, discovery(store, transport))
                    .execute(HttpRequest("GET", "$OLD/v1/x"))
            assertEquals(500, response.status)
            assertEquals(1, transport.requests.size)
        }

    @Test
    fun doesNotRetryWhenAddressUnchanged() {
        val store = FakeStore(OLD)
        val transport =
            FakeTransport { req -> if (req.url.startsWith(CONFIG)) json(OLD) else throw IOException("fora do ar") }
        assertThrows(IOException::class.java) {
            runBlocking {
                DiscoveringTransport(transport, store, discovery(store, transport))
                    .execute(HttpRequest("GET", "$OLD/v1/x"))
            }
        }
        assertEquals(2, transport.requests.size)
    }
}
