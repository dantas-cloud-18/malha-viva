package br.malhaviva.auth

import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** S-015: piloto fechado. Cadastro exige convite (tempo constante) e tem teto diario global. */
class SignupInviteTest {
    private val t = TestAuth()

    private fun components(gate: SignupGate) =
        AuthComponents(t.components.auth, t.sessions, t.access, clock = { t.now }, signupGate = gate)

    private fun body(
        handle: String,
        invite: String? = null,
    ): String {
        val code = invite?.let { ""","invite_code":"$it"""" }.orEmpty()
        return """{"handle":"$handle","password":"$STRONG_PASSWORD"$code}"""
    }

    @Test
    fun `sem convite ou com convite errado responde 403 e com o certo cria`() =
        authApp(components(SignupGate("convite-do-piloto-123", 10, { t.now }))) {
            val none = httpPost("/auth/accounts", body("@sem_convite"))
            assertEquals(HttpStatusCode.Forbidden, none.status)
            assertTrue(none.bodyAsText().contains("invite_required"))
            assertEquals(HttpStatusCode.Forbidden, httpPost("/auth/accounts", body("@errado", "outro")).status)
            val ok = httpPost("/auth/accounts", body("@certo", "convite-do-piloto-123"))
            assertEquals(HttpStatusCode.Created, ok.status)
        }

    @Test
    fun `teto diario global responde 429 e zera no dia seguinte`() =
        authApp(components(SignupGate(null, 2, { t.now }))) {
            assertEquals(HttpStatusCode.Created, httpPost("/auth/accounts", body("@primeiro")).status)
            assertEquals(HttpStatusCode.Created, httpPost("/auth/accounts", body("@segundo")).status)
            val capped = httpPost("/auth/accounts", body("@terceiro"))
            assertEquals(HttpStatusCode.TooManyRequests, capped.status)
            assertEquals("3600", capped.headers[HttpHeaders.RetryAfter])
            t.now += 86_400_000L
            assertEquals(HttpStatusCode.Created, httpPost("/auth/accounts", body("@terceiro")).status)
        }

    @Test
    fun `convite vem do ambiente e ausente nao exige`() {
        assertEquals(SignupGateResult.OK, SignupGate.fromEnv { null }.check(null))
        val gate = SignupGate.fromEnv(mapOf(INVITE_CODE_ENV to "abc-convite")::get)
        assertEquals(SignupGateResult.INVITE_REQUIRED, gate.check(null))
        assertEquals(SignupGateResult.INVITE_REQUIRED, gate.check(""))
        assertEquals(SignupGateResult.OK, gate.check("abc-convite"))
    }
}
