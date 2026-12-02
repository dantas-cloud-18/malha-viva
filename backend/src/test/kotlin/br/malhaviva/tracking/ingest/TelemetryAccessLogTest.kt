package br.malhaviva.tracking.ingest

import br.malhaviva.tracking.live.LiveHub
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TelemetryAccessLogTest {
    private val now = 1_800_000_000_000L
    private val key = "chave-de-teste-com-32-bytes-ok!!".toByteArray()
    private val store = InMemoryTelemetryTokenStore()
    private val entries = mutableListOf<TelemetryAccessEntry>()

    private fun ApplicationTestBuilder.setup() {
        store.put(TelemetryToken("tok-1", key, "epoch-1", now + 600_000))
        val corridor = PolylineCorridor(listOf(-22.9 to -43.2, -22.9 to -43.1))
        val ingestor = BatchIngestor(store, corridor, LiveHub(clock = { now }), clock = { now })
        application {
            install(ContentNegotiation) { json() }
            routing { route("/v1") { ingestRoutes(ingestor, accessLog = { entries += it }) } }
        }
    }

    private suspend fun ApplicationTestBuilder.send(
        body: String,
        signature: String? = null,
    ): HttpResponse {
        val bytes = body.toByteArray()
        val nonce = "nonce-%016d".format(entries.size)
        return client.post("/v1/telemetry/batches") {
            header(HttpHeaders.Authorization, "Bearer tok-1")
            header("X-Timestamp", now.toString())
            header("X-Nonce", nonce)
            header("X-Signature", signature ?: BatchSecurity.sign(key, now, nonce, bytes))
            setBody(bytes)
        }
    }

    private fun validBatch(): String {
        val ts = Instant.ofEpochMilli(now - 10_000)
        val sample = """{"seq":1,"ts":"$ts","lat":-22.9,"lon":-43.19,"accuracy_m":5.0,"speed_mps":10.0}"""
        return """{"anon_epoch_id":"epoch-1","corridor":"RAMAL_SANTA_CRUZ","samples":[$sample]}"""
    }

    @Test
    fun `envio valido gera um log 2xx`() =
        testApplication {
            setup()
            assertEquals(HttpStatusCode.Accepted, send(validBatch()).status)
            val entry = entries.single()
            assertEquals(202, entry.status)
            assertEquals("POST /v1/telemetry/batches", entry.endpoint)
            assertNull(entry.reason)
            assertNotNull(entry.tokenRef)
            assertTrue(entry.latencyMs >= 0)
            assertEquals(BatchStats(samples = 1, accepted = 1, delayMs = 10_000), entry.batch)
        }

    @Test
    fun `campos do lote no log sao so contagens e ficam depois do reason`() {
        assertEquals(" samples=3 accepted=2 delay_ms=1500", BatchStats(3, 2, 1_500).toLogFields())
        assertEquals(" samples=2 accepted=0 delay_ms=-1", BatchStats(2, 0, null).toLogFields())
        assertEquals("", (null as BatchStats?).toLogFields())
    }

    @Test
    fun `429 da ingestao envia Retry-After`() =
        testApplication {
            store.put(TelemetryToken("tok-1", key, "epoch-1", now + 600_000))
            val corridor = PolylineCorridor(listOf(-22.9 to -43.2, -22.9 to -43.1))
            val tight = IngestLimiters(perToken = RateLimiter(1.0, 0.0001))
            val ingestor = BatchIngestor(store, corridor, LiveHub(clock = { now }), limiters = tight, clock = { now })
            application {
                install(ContentNegotiation) { json() }
                routing { route("/v1") { ingestRoutes(ingestor, accessLog = { entries += it }) } }
            }
            assertEquals(HttpStatusCode.Accepted, send(validBatch()).status)
            val limited = send(validBatch())
            assertEquals(HttpStatusCode.TooManyRequests, limited.status)
            assertEquals("5", limited.headers[HttpHeaders.RetryAfter])
        }

    @Test
    fun `lote recusado nao traz contagens de amostra`() =
        testApplication {
            setup()
            send("isto nao e json")
            assertNull(entries.single().batch)
        }

    @Test
    fun `payload invalido gera um log 4xx com o motivo`() =
        testApplication {
            setup()
            assertEquals(HttpStatusCode.BadRequest, send("isto nao e json").status)
            val entry = entries.single()
            assertEquals(400, entry.status)
            assertEquals("Malformed batch", entry.reason)
        }

    @Test
    fun `assinatura invalida registra 401 e o motivo`() =
        testApplication {
            setup()
            send(validBatch(), signature = "errada")
            assertEquals(401, entries.single().status)
            assertEquals("Invalid signature", entries.single().reason)
        }

    @Test
    fun `o log nao contem coordenadas nem o token`() =
        testApplication {
            setup()
            send(validBatch())
            send("isto nao e json")
            val text = entries.joinToString("\n") { it.toString() }
            assertEquals(2, entries.size)
            assertFalse(text.contains("-43"), "sem coordenadas")
            assertFalse(text.contains("-22.9"), "sem coordenadas")
            assertFalse(text.contains("tok-1"), "sem o token")
            assertEquals(8, entries.first().tokenRef!!.length)
        }
}
