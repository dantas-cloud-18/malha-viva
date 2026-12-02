package br.malhaviva.app

import br.malhaviva.core.data.net.UrlOrigin
import br.malhaviva.feature.tracking.net.UploadDiagnosticsSnapshot
import br.malhaviva.feature.tracking.net.VerdictKind

/** Tom do veredito: define cor e glifo na tela (o estado nunca vai so por cor). */
internal enum class Tone(
    val glyph: String,
) {
    OK("✓"),
    WARN("!"),
    ERROR("✕"),
    MUTED("○"),
}

internal fun verdictTone(kind: VerdictKind): Tone =
    when (kind) {
        VerdictKind.SENDING_OK -> Tone.OK
        VerdictKind.UNAUTHORIZED -> Tone.ERROR
        VerdictKind.OFFLINE -> Tone.ERROR
        VerdictKind.RATE_LIMITED, VerdictKind.QUEUE_WAITING, VerdictKind.STALE -> Tone.WARN
        VerdictKind.NO_ATTEMPT, VerdictKind.NONE_ACCEPTED -> Tone.MUTED
    }

/** O endereco da API nunca vai no texto exportado: so se e o padrao (descoberto ou embutido) ou um salvo a mao. */
internal fun addressKind(origin: UrlOrigin): String = if (origin == UrlOrigin.SALVA) "personalizado" else "padrão"

/** Cabecalho do texto exportado: lista fechada de campos (versao, tipo de endereco, origem, saude do servidor). */
internal fun diagnosticsHeader(
    versionName: String,
    versionCode: Int,
    origin: UrlOrigin,
    healthText: String,
): List<String> =
    listOf(
        "Diagnóstico do Malha Viva",
        "versão: $versionName (código $versionCode)",
        "endereço da API: ${addressKind(origin)}",
        "origem do endereço: ${origin.name}",
        "último /v1/health: $healthText",
    )

/**
 * Texto do "Copiar diagnostico" e do "Compartilhar": cabecalho (versao, endereco em uso, origem, saude do servidor)
 * mais os contadores. So texto e numeros: nunca token, coordenada, e-mail nem identificador de conta ou aparelho.
 */
internal fun diagnosticsReport(
    header: List<String>,
    snapshot: UploadDiagnosticsSnapshot,
    nowMs: Long,
): String = (header + "" + snapshot.toText(nowMs)).joinToString("\n")
