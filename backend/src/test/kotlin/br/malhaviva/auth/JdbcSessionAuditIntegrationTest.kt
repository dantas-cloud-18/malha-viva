package br.malhaviva.auth

import br.malhaviva.PostgresIntegrationTest
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Auditoria de refresh/restore gravada em session_audit, contra Postgres de verdade. */
class JdbcSessionAuditIntegrationTest : PostgresIntegrationTest() {
    private val sessionRepo get() = JdbcSessionRepository(ds)
    private val sessions
        get() = SessionService(sessionRepo, AccessTokenService(TEST_JWT_SECRET), audit = JdbcSessionAudit(ds))

    private data class Row(
        val event: String,
        val deviceId: UUID?,
        val result: String,
    )

    private fun rows(): List<Row> =
        ds.connection.use { c ->
            c.createStatement().use { st ->
                st.executeQuery("SELECT event, device_id, result FROM session_audit ORDER BY audit_id").use { rs ->
                    buildList { while (rs.next()) add(Row(rs.getString(1), rs.getObject(2) as UUID?, rs.getString(3))) }
                }
            }
        }

    @Test
    fun `refresh gera REFRESH OK, token desconhecido gera UNKNOWN e restore gera RESTORE`() {
        val account = JdbcAccountRepository(ds).create("@audit_jdbc", "hash")!!
        val first = sessions.startSession(account, "Pixel")
        val device = assertNotNull(sessionRepo.findToken(sha256Hex(first.refreshToken))).familyId

        val second = assertNotNull(sessions.refresh(first.refreshToken))
        assertNull(sessions.refresh("token-desconhecido"))
        assertNotNull(sessions.refresh(second.refreshToken, SessionAuditEvent.RESTORE))

        assertEquals(
            listOf(
                Row("REFRESH", device, "OK"),
                Row("REFRESH", null, "UNKNOWN"),
                Row("RESTORE", device, "OK"),
            ),
            rows(),
        )
    }

    @Test
    fun `reuso de refresh ja trocado registra REUSE com o dispositivo e nao grava token`() {
        val account = JdbcAccountRepository(ds).create("@audit_reuso", "hash")!!
        val first = sessions.startSession(account, null)
        val device = assertNotNull(sessionRepo.findToken(sha256Hex(first.refreshToken))).familyId
        assertNotNull(sessions.refresh(first.refreshToken))
        assertNull(sessions.refresh(first.refreshToken), "reuso")

        assertEquals(listOf(Row("REFRESH", device, "OK"), Row("REFRESH", device, "REUSE")), rows())
        val columns =
            scalars(
                "SELECT column_name FROM information_schema.columns WHERE table_name = 'session_audit' ORDER BY 1",
            )
        assertEquals(listOf("audit_id", "device_id", "event", "occurred_at", "result"), columns, "sem coluna de token")
    }
}
