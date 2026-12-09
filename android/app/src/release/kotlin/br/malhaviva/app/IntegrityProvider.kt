package br.malhaviva.app

import br.malhaviva.feature.tracking.net.IntegrityTokenProvider
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Release ainda nao tem Play Integrity: devolve null, entao nenhum lote e enviado.
 * Excecao: build de piloto (-Pmalhaviva.pilot=true) atesta com HMAC-SHA256 do segredo do piloto, injetado no build
 * (MALHAVIVA_PILOT_SECRET no ambiente). Formato e mensagem iguais aos do servidor (PilotAttestation, S-014).
 * Custo: um HMAC por token (o app pede 1 a cada 6 h). Trocar pela Play Integrity API antes de publicar na loja.
 */
object UnavailableIntegrityTokenProvider : IntegrityTokenProvider {
    private val random = SecureRandom()

    override suspend fun token(): String? =
        if (BuildConfig.PILOT_INTEGRITY && BuildConfig.PILOT_SECRET.isNotEmpty()) {
            pilotAttestation(BuildConfig.PILOT_SECRET, System.currentTimeMillis() / MS_PER_S)
        } else {
            null
        }

    internal fun pilotAttestation(
        secret: String,
        epochSeconds: Long,
    ): String {
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes).joinToString("") { "%02x".format(it) }
        val mac =
            Mac.getInstance(ALGORITHM).run {
                init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), ALGORITHM))
                doFinal("malhaviva-pilot1|android|$epochSeconds|$nonce".toByteArray(Charsets.UTF_8))
            }
        return "pilot1.$epochSeconds.$nonce.${Base64.getUrlEncoder().withoutPadding().encodeToString(mac)}"
    }

    private const val ALGORITHM = "HmacSHA256"
    private const val NONCE_BYTES = 16
    private const val MS_PER_S = 1000L
}

fun integrityTokenProvider(): IntegrityTokenProvider = UnavailableIntegrityTokenProvider
