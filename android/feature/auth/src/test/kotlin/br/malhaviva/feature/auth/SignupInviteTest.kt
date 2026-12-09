package br.malhaviva.feature.auth

import br.malhaviva.feature.auth.net.AuthApi
import br.malhaviva.feature.auth.net.NewAccount
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** S-015: o convite do piloto (injetado no build) vai no cadastro; vazio nao envia o campo. */
class SignupInviteTest {
    private val account = NewAccount("@ana", "senha-longa-1", ADULT_BIRTH)

    @Test
    fun `cadastro leva o convite do build`() =
        runTest {
            val t = FakeTransport().apply { on("POST /auth/accounts", json(201, ACCOUNT_JSON)) }
            AuthApi({ "http://host:8080/" }, t, "convite-123").createAccount(account)
            assertEquals("convite-123", t.bodyOf(t.requests.single()).getString("invite_code"))
        }

    @Test
    fun `sem convite no build o campo nao vai`() =
        runTest {
            val t = FakeTransport().apply { on("POST /auth/accounts", json(201, ACCOUNT_JSON)) }
            AuthApi({ "http://host:8080/" }, t).createAccount(account)
            assertFalse(t.bodyOf(t.requests.single()).has("invite_code"))
        }
}
