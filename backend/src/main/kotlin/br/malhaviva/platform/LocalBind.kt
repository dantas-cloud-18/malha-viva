package br.malhaviva.platform

/** Endereco em que o servico fica exposto: `MALHAVIVA_BIND` (porta publicada pelo Docker) ou, sem ele, `HOST`. */
const val BIND_ENV = "MALHAVIVA_BIND"

private val LOOPBACK = setOf("127.0.0.1", "localhost", "::1", "[::1]")

/**
 * True so quando o servico escuta apenas no proprio computador. Atalhos de desenvolvimento (integridade de teste,
 * OTP no log) exigem isto: num servidor exposto (tunel, nuvem, LAN) eles ficam proibidos.
 * Dentro do container o HOST e sempre 0.0.0.0, por isso o compose repassa o bind real em `MALHAVIVA_BIND`.
 */
fun isLocalBind(env: (String) -> String?): Boolean {
    val bind = env(BIND_ENV)?.takeIf { it.isNotBlank() } ?: env("HOST")?.takeIf { it.isNotBlank() } ?: "0.0.0.0"
    return bind.trim() in LOOPBACK
}
