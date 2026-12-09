package br.malhaviva.auth

import org.slf4j.LoggerFactory
import java.security.MessageDigest

private val log = LoggerFactory.getLogger("br.malhaviva.auth.SignupGate")

const val INVITE_CODE_ENV = "MALHAVIVA_INVITE_CODE"
private const val SIGNUP_CEILING_ENV = "MALHAVIVA_SIGNUP_DAILY_CEILING"
private const val DEFAULT_SIGNUP_CEILING = 50
private const val MS_PER_DAY = 86_400_000L

/** Resultado do portao do cadastro. */
enum class SignupGateResult { OK, INVITE_REQUIRED, DAILY_CEILING }

/**
 * Portao do piloto fechado (S-015): convite comparado em tempo constante e teto diario global de cadastros
 * (dia UTC). Sem convite configurado, so o teto vale. shortcut: contador em memoria de um no.
 */
class SignupGate(
    inviteCode: String?,
    private val maxPerDay: Int,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val invite = inviteCode?.takeIf { it.isNotBlank() }?.trim()?.toByteArray(Charsets.UTF_8)
    private var day = -1L
    private var count = 0
    private var alerted = false

    fun check(code: String?): SignupGateResult =
        when {
            !inviteOk(code) -> SignupGateResult.INVITE_REQUIRED
            !consume() -> SignupGateResult.DAILY_CEILING
            else -> SignupGateResult.OK
        }

    private fun inviteOk(code: String?): Boolean {
        val expected = invite ?: return true
        // isEqual compara em tempo constante; codigo ausente compara com vazio para nao encurtar o caminho
        return MessageDigest.isEqual(expected, code.orEmpty().trim().toByteArray(Charsets.UTF_8))
    }

    @Synchronized
    private fun consume(): Boolean {
        val today = clock() / MS_PER_DAY
        if (today != day) {
            day = today
            count = 0
            alerted = false
        }
        val ok = count < maxPerDay
        if (ok) {
            count++
        } else if (!alerted) {
            alerted = true
            log.error("ALERTA teto diario de cadastros atingido, limite {}; cadastros bloqueados ate amanha", maxPerDay)
        }
        return ok
    }

    companion object {
        /** Sem limite e sem convite: padrao dos testes e de quem monta [AuthComponents] a mao. */
        val OPEN = SignupGate(null, Int.MAX_VALUE)

        fun fromEnv(env: (String) -> String?): SignupGate {
            val invite = env(INVITE_CODE_ENV)
            if (invite.isNullOrBlank()) log.warn("$INVITE_CODE_ENV ausente: cadastro sem convite (so o teto diario)")
            return SignupGate(invite, env(SIGNUP_CEILING_ENV)?.toIntOrNull() ?: DEFAULT_SIGNUP_CEILING)
        }
    }
}
