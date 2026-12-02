package br.malhaviva.app

import br.malhaviva.core.data.net.UrlOrigin
import br.malhaviva.feature.tracking.net.UploadDiagnostics
import br.malhaviva.feature.tracking.net.UploadOutcome
import br.malhaviva.feature.tracking.net.VerdictKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** E8: o texto FINAL exportado (cabecalho + contadores) so tem campos da lista fechada. */
class DiagnosticsReportTest {
    private val now = 1_800_000_000_000L
    private val secretUrl = "https://sorriso-teste-tunel.trycloudflare.com"

    private fun finalText(origin: UrlOrigin = UrlOrigin.GIST): String {
        val d = UploadDiagnostics()
        d.record(UploadOutcome.ACCEPTED, nowMs = now - 7_000)
        d.record(UploadOutcome.RATE_LIMITED, nowMs = now - 2_000)
        d.record(UploadOutcome.NETWORK, nowMs = now - 1_000)
        val header = diagnosticsHeader("0.1.9", 10, origin, "200 (OK) às 09:10:11")
        return diagnosticsReport(header, d.snapshot(), now)
    }

    @Test
    fun `final text never carries the api url, only default or custom`() {
        val text = finalText()
        assertFalse(text.contains("http"))
        assertFalse(text.contains(secretUrl))
        assertTrue(text.contains("endereço da API: padrão"))
        assertTrue(finalText(UrlOrigin.SALVA).contains("endereço da API: personalizado"))
        assertEquals("padrão", addressKind(UrlOrigin.EMBUTIDA))
    }

    @Test
    fun `final text has none of the forbidden patterns`() {
        val text = finalText(UrlOrigin.SALVA)
        val forbidden =
            listOf(
                "uuid" to Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"),
                "e-mail" to Regex("[^\\s@]+@[^\\s@]+[.][a-z]{2,}"),
                "ipv4" to Regex("\\b[0-9]{1,3}([.][0-9]{1,3}){3}\\b"),
                "coordenada" to Regex("-?[0-9]{1,3}[.][0-9]{4,}"),
                "termos" to Regex("(?i)\\b(lat|lon|bearer|token|authorization|account_id|device_id)\\b"),
                "url" to Regex("(?i)https?://"),
            )
        forbidden.forEach { (name, rx) -> assertFalse("o texto final casou o padrao $name", rx.containsMatchIn(text)) }
    }

    @Test
    fun `verdict tones carry a glyph for every kind`() {
        VerdictKind.entries.forEach { assertTrue(verdictTone(it).glyph.isNotBlank()) }
        assertEquals(Tone.OK, verdictTone(VerdictKind.SENDING_OK))
        assertEquals(Tone.ERROR, verdictTone(VerdictKind.OFFLINE))
        assertEquals(Tone.WARN, verdictTone(VerdictKind.RATE_LIMITED))
    }
}
