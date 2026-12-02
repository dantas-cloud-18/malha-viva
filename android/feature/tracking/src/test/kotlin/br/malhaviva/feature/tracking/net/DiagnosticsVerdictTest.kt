package br.malhaviva.feature.tracking.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class DiagnosticsVerdictTest {
    private val now = 1_800_000_000_000L

    private fun snap(
        queueSize: Int = 0,
        accepted: Int = 0,
        lastAccepted: Long? = null,
        lastAttempt: Long? = null,
        lastOutcome: UploadOutcome? = null,
    ) = UploadDiagnosticsSnapshot(
        accepted = accepted,
        queueSize = queueSize,
        lastAcceptedAtMs = lastAccepted,
        lastAttemptAtMs = lastAttempt,
        lastOutcome = lastOutcome,
    )

    private fun kind(s: UploadDiagnosticsSnapshot) = verdictOf(s, now).kind

    @Test
    fun `rule 1 unauthorized wins over everything`() {
        val s =
            snap(
                queueSize = 4,
                accepted = 3,
                lastAccepted = now,
                lastAttempt = now,
                lastOutcome = UploadOutcome.UNAUTHORIZED,
            )
        assertEquals(VerdictKind.UNAUTHORIZED, kind(s))
    }

    @Test
    fun `rule 2 network or server error means offline`() {
        assertEquals(
            VerdictKind.OFFLINE,
            kind(snap(lastAttempt = now, lastOutcome = UploadOutcome.NETWORK)),
        )
        assertEquals(VerdictKind.OFFLINE, kind(snap(lastAttempt = now, lastOutcome = UploadOutcome.SERVER_ERROR)))
    }

    @Test
    fun `offline expires when there are no new attempts`() {
        val edge = snap(lastAttempt = now - OFFLINE_WINDOW_MS, lastOutcome = UploadOutcome.NETWORK)
        assertEquals(VerdictKind.OFFLINE, kind(edge))
        // sem tentativa nova, o veredito deixa de afirmar "sem conexao" e cai nas regras seguintes
        val old = edge.copy(lastAttemptAtMs = now - OFFLINE_WINDOW_MS - 1, network = 3)
        assertEquals(VerdictKind.NONE_ACCEPTED, kind(old))
        val oldWithAccept = old.copy(lastAcceptedAtMs = now - 120_000)
        assertEquals(Verdict(VerdictKind.STALE, 120), verdictOf(oldWithAccept, now))
    }

    @Test
    fun `rule 3 recent rate limit asks for a pause, an old one does not`() {
        val recent =
            snap(queueSize = 2, lastAttempt = now - RATE_LIMIT_WINDOW_MS, lastOutcome = UploadOutcome.RATE_LIMITED)
        assertEquals(VerdictKind.RATE_LIMITED, kind(recent))
        val old = recent.copy(lastAttemptAtMs = now - RATE_LIMIT_WINDOW_MS - 1)
        assertEquals(VerdictKind.QUEUE_WAITING, kind(old))
    }

    @Test
    fun `rule 4 queue waiting carries the queue size`() {
        val v =
            verdictOf(snap(queueSize = 5, accepted = 1, lastAccepted = now, lastOutcome = UploadOutcome.ACCEPTED), now)
        assertEquals(Verdict(VerdictKind.QUEUE_WAITING, 5), v)
    }

    @Test
    fun `rule 5 fresh accept means sending normally up to the limit`() {
        val fresh =
            snap(
                accepted = 1,
                lastAccepted = now - FRESH_ACCEPT_MS,
                lastAttempt = now,
                lastOutcome = UploadOutcome.ACCEPTED,
            )
        assertEquals(VerdictKind.SENDING_OK, kind(fresh))
        assertEquals(VerdictKind.STALE, kind(fresh.copy(lastAcceptedAtMs = now - FRESH_ACCEPT_MS - 1)))
    }

    @Test
    fun `rule 6 no attempt yet`() {
        assertEquals(VerdictKind.NO_ATTEMPT, kind(snap()))
    }

    @Test
    fun `rule 7 stale reports the seconds since the last accepted`() {
        val s =
            snap(
                accepted = 1,
                lastAccepted = now - 42_000,
                lastAttempt = now,
                lastOutcome = UploadOutcome.REJECTED_OTHER,
            )
        assertEquals(Verdict(VerdictKind.STALE, 42), verdictOf(s, now))
    }

    @Test
    fun `attempts without any accepted batch are reported as none accepted`() {
        assertEquals(
            VerdictKind.NONE_ACCEPTED,
            kind(snap(lastAttempt = now, lastOutcome = UploadOutcome.REJECTED_OTHER).copy(rejectedOther = 1)),
        )
    }

    @Test
    fun `record updates last accepted only on accepted and reset clears everything`() {
        val d = UploadDiagnostics()
        d.record(UploadOutcome.RATE_LIMITED, nowMs = 1_000)
        assertNull(d.snapshot().lastAcceptedAtMs)
        assertEquals(1_000L, d.snapshot().lastAttemptAtMs)
        assertEquals(UploadOutcome.RATE_LIMITED, d.snapshot().lastOutcome)
        d.record(UploadOutcome.ACCEPTED, nowMs = 2_000)
        assertEquals(2_000L, d.snapshot().lastAcceptedAtMs)
        d.record(UploadOutcome.NETWORK, nowMs = 3_000)
        assertEquals(2_000L, d.snapshot().lastAcceptedAtMs)
        assertEquals(3_000L, d.snapshot().lastAttemptAtMs)
        d.reset()
        assertEquals(UploadDiagnosticsSnapshot(), d.snapshot())
    }

    @Test
    fun `text export is sanitized and carries the new fields`() {
        val d = UploadDiagnostics()
        d.record(UploadOutcome.ACCEPTED, nowMs = now - 7_000)
        d.record(UploadOutcome.NETWORK, nowMs = now - 1_000)
        val text = d.snapshot().toText(nowMs = now, zone = ZoneOffset.UTC)
        assertEquals(true, text.contains("ultimo envio aceito: ha 7 s"))
        assertEquals(true, text.contains("ultimo resultado: NETWORK"))
        assertEquals(true, text.contains("gerado as "))
        val forbidden =
            listOf(
                "uuid" to Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"),
                "e-mail" to Regex("[^\\s@]+@[^\\s@]+[.][a-z]{2,}"),
                "ipv4" to Regex("\\b[0-9]{1,3}([.][0-9]{1,3}){3}\\b"),
                "coordenada" to Regex("-?[0-9]{1,3}[.][0-9]{4,}"),
                "termos" to Regex("(?i)\\b(lat|lon|bearer|token|authorization)\\b"),
            )
        forbidden.forEach { (name, rx) -> assertFalse("o texto casou o padrao $name", rx.containsMatchIn(text)) }
    }
}
