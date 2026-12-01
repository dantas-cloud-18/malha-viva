package br.malhaviva.auth

import org.slf4j.LoggerFactory
import java.sql.Timestamp
import java.sql.Types
import java.time.Instant
import java.util.UUID
import javax.sql.DataSource

private val log = LoggerFactory.getLogger("br.malhaviva.auth.SessionAudit")

/** RESTORE: o app reabriu e restaurou a sessao do refresh guardado; REFRESH: renovacao comum. */
enum class SessionAuditEvent { REFRESH, RESTORE }

/**
 * Resultado da renovacao: OK; UNKNOWN (refresh desconhecido), EXPIRED (vencido), REVOKED (revogado) e REUSE (ja
 * trocado: a familia inteira e revogada). FAIL fica reservado para falha sem causa mais especifica.
 */
enum class SessionAuditResult { OK, FAIL, REUSE, EXPIRED, REVOKED, UNKNOWN }

/** Auditoria de renovacao de sessao. Nunca recebe o token (nem hash dele), so o dispositivo e o resultado. */
fun interface SessionAudit {
    /** [deviceId] e nulo quando o refresh e desconhecido. Falha de gravacao nunca pode derrubar a renovacao. */
    fun record(
        event: SessionAuditEvent,
        deviceId: UUID?,
        result: SessionAuditResult,
        at: Instant,
    )

    companion object {
        val None = SessionAudit { _, _, _, _ -> }
    }
}

class JdbcSessionAudit(
    private val dataSource: DataSource,
) : SessionAudit {
    override fun record(
        event: SessionAuditEvent,
        deviceId: UUID?,
        result: SessionAuditResult,
        at: Instant,
    ) {
        runCatching {
            dataSource.read { c ->
                c.prepareStatement(INSERT).use { st ->
                    st.setString(1, event.name)
                    st.setObject(2, deviceId, Types.OTHER) // nulo quando o refresh e desconhecido
                    st.setString(RESULT_COLUMN, result.name)
                    st.setTimestamp(AT_COLUMN, Timestamp.from(at))
                    st.executeUpdate()
                }
            }
        }.onFailure { log.error("Auditoria de sessao nao gravada: {}", it.javaClass.simpleName) }
    }

    private companion object {
        const val RESULT_COLUMN = 3
        const val AT_COLUMN = 4
        const val INSERT = "INSERT INTO session_audit (event, device_id, result, occurred_at) VALUES (?, ?, ?, ?)"
    }
}
