package br.malhaviva.auth

import kotlin.test.Test
import kotlin.test.assertEquals

/** D-061: a versao vigente da politica sobe no 0.1.9; o app e o backend tem de concordar no valor. */
class PolicyVersionConfigTest {
    @Test
    fun `default policy version is beta-interno-0_2`() {
        assertEquals("beta-interno-0.2", DEFAULT_POLICY_VERSION)
        assertEquals("beta-interno-0.2", policyVersionFrom { null })
    }

    @Test
    fun `blank env falls back to the default and a set env wins`() {
        assertEquals(DEFAULT_POLICY_VERSION, policyVersionFrom { "  " })
        assertEquals("outra", policyVersionFrom { if (it == POLICY_VERSION_ENV) "outra" else null })
    }
}
