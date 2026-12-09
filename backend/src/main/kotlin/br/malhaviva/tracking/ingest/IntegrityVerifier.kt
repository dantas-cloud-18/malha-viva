package br.malhaviva.tracking.ingest

import br.malhaviva.platform.DEFAULT_MAX_KEYS
import br.malhaviva.platform.ExpiringMap
import br.malhaviva.platform.isLocalBind
import com.github.benmanes.caffeine.cache.Ticker
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory
import java.security.MessageDigest
import java.time.Duration
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

@Serializable
enum class ClientPlatform {
    @SerialName("android")
    ANDROID,

    @SerialName("ios")
    IOS,
}

/** Atesta que o cliente e um app genuino antes de emitir token anonimo. */
interface IntegrityVerifier {
    suspend fun verify(
        platform: ClientPlatform,
        integrityToken: String,
    ): Boolean
}

/**
 * Padrao seguro de producao: recusa tudo.
 *
 * A verificacao real (Play Integrity no Android, App Attest no iOS) exige credenciais do Google e da Apple
 * que ainda NAO existem neste projeto. Enquanto nao houver implementacao real, producao nunca emite token:
 * aceitar em silencio abriria a ingestao para qualquer cliente.
 */
object RejectAllIntegrityVerifier : IntegrityVerifier {
    override suspend fun verify(
        platform: ClientPlatform,
        integrityToken: String,
    ): Boolean = false
}

/** So para desenvolvimento local e testes: aceita apenas o literal [ACCEPTED_TOKEN]. Nunca e o padrao. */
object DevIntegrityVerifier : IntegrityVerifier {
    const val ACCEPTED_TOKEN = "dev-integrity"

    override suspend fun verify(
        platform: ClientPlatform,
        integrityToken: String,
    ): Boolean = integrityToken == ACCEPTED_TOKEN
}

/**
 * Atestacao do piloto (ate a Play Integrity): o app de piloto prova que conhece um segredo injetado no build.
 * Formato: `pilot1.<segundos-epoch>.<nonce-hex>.<hmac-base64url>`, com o HMAC-SHA256 do segredo sobre
 * [PilotAttestation.message]. Carimbo vale [PilotAttestation.WINDOW_S] para mais ou para menos e cada nonce so
 * vale uma vez (anti-replay). Limite conhecido: o segredo sai do APK para quem o desmontar; por isso a emissao de
 * token tambem tem teto por IP e o segredo e rotacionado quando o APK vaza ou um testador sai.
 */
class PilotIntegrityVerifier(
    secret: String,
    private val clock: () -> Long = System::currentTimeMillis,
    ticker: Ticker = Ticker.systemTicker(),
) : IntegrityVerifier {
    init {
        require(secret.length >= PilotAttestation.MIN_SECRET_CHARS) {
            "$PILOT_SECRET_ENV curto demais (minimo ${PilotAttestation.MIN_SECRET_CHARS} caracteres)"
        }
    }

    private val key = SecretKeySpec(secret.toByteArray(Charsets.UTF_8), PilotAttestation.ALGORITHM)

    // nonces vistos dentro da janela; o teto de chaves impede crescimento sem fim
    private val seen =
        ExpiringMap<String, Boolean>(DEFAULT_MAX_KEYS, Duration.ofSeconds(2 * PilotAttestation.WINDOW_S), ticker)

    override suspend fun verify(
        platform: ClientPlatform,
        integrityToken: String,
    ): Boolean {
        // pilot1.<ts>.<nonce>.<mac>
        val parts =
            integrityToken.split('.').takeIf { it.size == PilotAttestation.PARTS && it[0] == PilotAttestation.PREFIX }
        val ts = parts?.get(1)?.toLongOrNull()
        val nonce = parts?.get(2)?.takeIf { PilotAttestation.NONCE_PATTERN.matches(it) }
        val mac = parts?.last()?.let { runCatching { Base64.getUrlDecoder().decode(it) }.getOrNull() }
        if (ts == null || nonce == null || mac == null) return false
        val fresh = abs(clock() / MS_PER_S - ts) <= PilotAttestation.WINDOW_S
        val expected = hmac(PilotAttestation.message(platform.wire(), ts, nonce))
        // comparacao em tempo constante; o nonce so e gasto depois de o HMAC conferir
        return fresh && MessageDigest.isEqual(expected, mac) && seen.map.putIfAbsent(nonce, true) == null
    }

    private fun hmac(message: String): ByteArray =
        Mac.getInstance(PilotAttestation.ALGORITHM).run {
            init(key)
            doFinal(message.toByteArray(Charsets.UTF_8))
        }
}

/** Contrato da atestacao do piloto; o app (android/app/src/release) monta a mesma mensagem. */
object PilotAttestation {
    const val PREFIX = "pilot1"
    const val ALGORITHM = "HmacSHA256"
    const val WINDOW_S = 300L
    const val MIN_SECRET_CHARS = 32
    const val PARTS = 4
    val NONCE_PATTERN = Regex("[0-9a-f]{32}")

    fun message(
        platform: String,
        epochSeconds: Long,
        nonce: String,
    ): String = "malhaviva-pilot1|$platform|$epochSeconds|$nonce"
}

private fun ClientPlatform.wire(): String =
    when (this) {
        ClientPlatform.ANDROID -> "android"
        ClientPlatform.IOS -> "ios"
    }

private const val MS_PER_S = 1000L
const val PILOT_SECRET_ENV = "MALHAVIVA_PILOT_SECRET"
private const val DEV_INTEGRITY_ENV = "MALHAVIVA_DEV_INTEGRITY"

private val log = LoggerFactory.getLogger("br.malhaviva.tracking.ingest.IntegrityVerifier")

/**
 * Escolha do verificador:
 * 1. `MALHAVIVA_PILOT_SECRET` definido: [PilotIntegrityVerifier] (segredo curto derruba a subida);
 * 2. `MALHAVIVA_DEV_INTEGRITY=true` E servico so no proprio computador ([isLocalBind]): [DevIntegrityVerifier];
 * 3. qualquer outro caso: [RejectAllIntegrityVerifier]. O literal de teste nunca vale num servidor exposto.
 */
fun integrityVerifierFromEnv(env: (String) -> String? = System::getenv): IntegrityVerifier {
    val secret = env(PILOT_SECRET_ENV)?.takeIf { it.isNotBlank() }
    val devAsked = env(DEV_INTEGRITY_ENV) == "true"
    return when {
        secret != null -> PilotIntegrityVerifier(secret.trim())
        devAsked && isLocalBind(env) -> DevIntegrityVerifier
        devAsked -> {
            log.error("$DEV_INTEGRITY_ENV=true recusado: servidor nao esta so em 127.0.0.1; nenhum token sera emitido")
            RejectAllIntegrityVerifier
        }
        else -> RejectAllIntegrityVerifier
    }
}
