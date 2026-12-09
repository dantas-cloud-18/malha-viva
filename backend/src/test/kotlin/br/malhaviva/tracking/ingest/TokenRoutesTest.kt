package br.malhaviva.tracking.ingest

import br.malhaviva.tracking.live.LiveHub
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TokenRoutesTest {
    private val now = 1_800_000_000_000L
    private val hub = LiveHub(clock = { now })
    private val store = InMemoryTelemetryTokenStore()
    private val corridor = PolylineCorridor(listOf(-22.9 to -43.2, -22.9 to -43.1))
    private val devBody = """{"platform":"android","integrity_token":"dev-integrity"}"""

    private fun ApplicationTestBuilder.setup(
        verifier: IntegrityVerifier = DevIntegrityVerifier,
        limiter: RateLimiter = tokenIssueLimiter(),
    ) {
        val ingestor = BatchIngestor(store, corridor, hub, clock = { now })
        application {
            install(ContentNegotiation) { json() }
            routing {
                route("/v1") {
                    ingestRoutes(ingestor)
                    tokenRoutes(TokenIssuer(store, { now }), verifier, limiter, { now })
                }
            }
        }
    }

    private suspend fun ApplicationTestBuilder.issue(body: String = devBody): HttpResponse =
        client.post("/v1/telemetry/tokens") {
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody(body)
        }

    private suspend fun HttpResponse.json() = Json.parseToJsonElement(bodyAsText()).jsonObject

    @Test
    fun `verificador dev emite token e lote assinado com a chave devolvida e aceito`() =
        testApplication {
            setup()
            val res = issue()
            assertEquals(HttpStatusCode.Created, res.status)
            val json = res.json()
            val key = Base64.getUrlDecoder().decode(json["signing_key"]!!.jsonPrimitive.content)
            assertEquals(32, key.size)
            assertEquals(
                Instant.ofEpochMilli(now + TOKEN_TTL_MS).toString(),
                json["expires_at"]!!.jsonPrimitive.content,
            )

            val epoch = json["anon_epoch_id"]!!.jsonPrimitive.content
            val ts = Instant.ofEpochMilli(now - 5_000)
            val sample = """{"seq":1,"ts":"$ts","lat":-22.9,"lon":-43.19,"accuracy_m":5.0,"speed_mps":10.0}"""
            val body = """{"anon_epoch_id":"$epoch","corridor":"RAMAL_SANTA_CRUZ","samples":[$sample]}""".toByteArray()
            val nonce = "nonce-0000000000001"
            val batch =
                client.post("/v1/telemetry/batches") {
                    header(HttpHeaders.Authorization, "Bearer ${json["token"]!!.jsonPrimitive.content}")
                    header("X-Timestamp", now.toString())
                    header("X-Nonce", nonce)
                    header("X-Signature", BatchSecurity.sign(key, now, nonce, body))
                    setBody(body)
                }
            assertEquals(HttpStatusCode.Accepted, batch.status)
        }

    @Test
    fun `reject-all responde 401`() =
        testApplication {
            setup(RejectAllIntegrityVerifier)
            assertEquals(HttpStatusCode.Unauthorized, issue().status)
        }

    @Test
    fun `dev recusa token de integridade diferente`() =
        testApplication {
            setup()
            assertEquals(HttpStatusCode.Unauthorized, issue(devBody.replace("dev-integrity", "outro")).status)
        }

    @Test
    fun `plataforma ou corpo invalidos respondem 400`() =
        testApplication {
            setup(limiter = RateLimiter(100.0, 0.0))
            val bad =
                listOf(
                    """{"platform":"windows","integrity_token":"dev-integrity"}""",
                    """{"platform":"android"}""",
                    """{"integrity_token":"dev-integrity"}""",
                    """{"platform":"ios","integrity_token":"dev-integrity","extra":1}""",
                    "nao e json",
                    "",
                    """{"platform":"android","integrity_token":"${"x".repeat(5_000)}"}""",
                )
            bad.forEach { assertEquals(HttpStatusCode.BadRequest, issue(it).status, it.take(40)) }
        }

    @Test
    fun `limite por IP responde 429`() =
        testApplication {
            setup(limiter = RateLimiter(2.0, 0.0))
            assertEquals(HttpStatusCode.Created, issue().status)
            assertEquals(HttpStatusCode.Created, issue().status)
            val limited = issue()
            assertEquals(HttpStatusCode.TooManyRequests, limited.status)
            assertEquals("60", limited.headers[HttpHeaders.RetryAfter])
        }

    @Test
    fun `dois tokens tem token e epoca diferentes e a resposta nao ecoa o token de integridade`() =
        testApplication {
            setup()
            val first = issue()
            val second = issue()
            val a = first.bodyAsText()
            val b = second.bodyAsText()
            assertFalse(a.contains("dev-integrity") || b.contains("dev-integrity"))
            val ja = Json.parseToJsonElement(a).jsonObject
            val jb = Json.parseToJsonElement(b).jsonObject
            listOf("token", "anon_epoch_id", "signing_key").forEach {
                assertNotEquals(ja[it]!!.jsonPrimitive.content, jb[it]!!.jsonPrimitive.content, it)
            }
            assertEquals(43, ja["token"]!!.jsonPrimitive.content.length)
        }

    @Test
    fun `verificador vem do ambiente e e recusa por padrao`() {
        fun env(vararg pairs: Pair<String, String>): (String) -> String? = mapOf(*pairs)::get
        assertTrue(integrityVerifierFromEnv(env()) === RejectAllIntegrityVerifier)
        assertTrue(integrityVerifierFromEnv(env("MALHAVIVA_DEV_INTEGRITY" to "false")) === RejectAllIntegrityVerifier)
        // literal de teste so com o servico preso ao proprio computador
        assertTrue(
            integrityVerifierFromEnv(env("MALHAVIVA_DEV_INTEGRITY" to "true", "HOST" to "127.0.0.1")) ===
                DevIntegrityVerifier,
        )
        assertTrue(
            integrityVerifierFromEnv(env("MALHAVIVA_DEV_INTEGRITY" to "true", "MALHAVIVA_BIND" to "127.0.0.1")) ===
                DevIntegrityVerifier,
        )
        assertTrue(integrityVerifierFromEnv(env("MALHAVIVA_DEV_INTEGRITY" to "true")) === RejectAllIntegrityVerifier)
        assertTrue(
            integrityVerifierFromEnv(env("MALHAVIVA_DEV_INTEGRITY" to "true", "MALHAVIVA_BIND" to "0.0.0.0")) ===
                RejectAllIntegrityVerifier,
        )
        // segredo do piloto tem prioridade; curto demais derruba a subida
        assertTrue(integrityVerifierFromEnv(env(PILOT_SECRET_ENV to secret)) is PilotIntegrityVerifier)
        assertFailsWith<IllegalArgumentException> { integrityVerifierFromEnv(env(PILOT_SECRET_ENV to "curto")) }
    }

    private val secret = "s".repeat(40)

    private fun pilotToken(
        tsSeconds: Long = now / 1000,
        nonce: String = "0123456789abcdef0123456789abcdef",
        key: String = secret,
        platform: String = "android",
    ): String {
        val mac =
            Mac.getInstance("HmacSHA256").run {
                init(SecretKeySpec(key.toByteArray(), "HmacSHA256"))
                doFinal(PilotAttestation.message(platform, tsSeconds, nonce).toByteArray())
            }
        return "pilot1.$tsSeconds.$nonce.${Base64.getUrlEncoder().withoutPadding().encodeToString(mac)}"
    }

    private fun pilotBody(token: String) = """{"platform":"android","integrity_token":"$token"}"""

    @Test
    fun `piloto aceita HMAC valido e recusa replay, carimbo velho, segredo errado e literal de teste`() =
        testApplication {
            setup(PilotIntegrityVerifier(secret, clock = { now }), limiter = RateLimiter(100.0, 0.0))
            assertEquals(HttpStatusCode.Created, issue(pilotBody(pilotToken())).status)
            // mesmo nonce de novo: replay
            assertEquals(HttpStatusCode.Unauthorized, issue(pilotBody(pilotToken())).status)
            val n2 = "1".repeat(32)
            assertEquals(HttpStatusCode.Unauthorized, issue(pilotBody(pilotToken(now / 1000 - 301, n2))).status)
            assertEquals(HttpStatusCode.Unauthorized, issue(pilotBody(pilotToken(now / 1000 + 301, n2))).status)
            val wrongKey = pilotToken(nonce = n2, key = "x".repeat(40))
            assertEquals(HttpStatusCode.Unauthorized, issue(pilotBody(wrongKey)).status)
            // assinado para outra plataforma
            val otherPlatform = pilotToken(nonce = n2, platform = "ios")
            assertEquals(HttpStatusCode.Unauthorized, issue(pilotBody(otherPlatform)).status)
            assertEquals(HttpStatusCode.Unauthorized, issue(devBody).status)
            assertEquals(HttpStatusCode.Unauthorized, issue(pilotBody("pilot1.x.y.z")).status)
            // dentro da janela e nonce novo passa
            assertEquals(HttpStatusCode.Created, issue(pilotBody(pilotToken(now / 1000 - 299, n2))).status)
        }

    @Test
    fun `teto de 3 tokens emitidos por IP e tentativa recusada nao gasta`() =
        testApplication {
            setup(limiter = RateLimiter(100.0, 0.0))
            repeat(5) { assertEquals(HttpStatusCode.Unauthorized, issue(devBody.replace("dev-integrity", "x")).status) }
            repeat(3) { assertEquals(HttpStatusCode.Created, issue().status) }
            val capped = issue()
            assertEquals(HttpStatusCode.TooManyRequests, capped.status)
            assertEquals("7200", capped.headers[HttpHeaders.RetryAfter])
        }
}
