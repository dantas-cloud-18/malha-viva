package br.malhaviva.feature.auth

import org.junit.Assert.assertEquals
import org.junit.Test

/** D-061: o app 0.1.9 aceita a versao nova da politica; tem de ser a mesma do padrao do backend. */
class PolicyVersionTest {
    @Test
    fun `app sends the new policy version`() {
        assertEquals("beta-interno-0.2", POLICY_VERSION)
    }
}
