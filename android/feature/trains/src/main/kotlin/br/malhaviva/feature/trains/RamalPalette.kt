package br.malhaviva.feature.trains

import kotlin.math.pow

/**
 * Cores de um ramal (S-051, docs/design/2026-12-04-iris-cores-seletor-ramais.md, secao 2).
 * - [base]: identidade (legendas, cabecalhos, lista); NAO serve de linha no mapa claro (abaixo de 3:1 em 5 ramais).
 * - [neon]: rastreio ativo, so sobre o mapa escuro ([RamalPalettes.DARK_MAP]).
 * - [muted]: sem rastreio, so sobre o mapa claro ([RamalPalettes.LIGHT_MAP]); nunca sobre o escuro.
 * Hex ESTIMADOS por amostragem; conferir contra a imagem oficial (pendente).
 */
internal data class RamalPalette(
    val corridor: String,
    val name: String,
    val base: String,
    val neon: String,
    val muted: String,
)

internal object RamalPalettes {
    /**
     * Fundo do mapa escuro; escurecer alem disso derruba o neon do Belford Roxo (3,20:1).
     *
     * Excecao aprovada pela IRIS: o mesmo #03221C tambem e o contorno de 9 px sob a linha neon de 4 px do ramal
     * rastreado ativo. O mapa e claro e o neon so rende sobre fundo escuro, entao o contorno recria esse fundo.
     * Fora do ativo (apagado) a linha vai sem contorno. Ver [addTrackedLine].
     */
    const val DARK_MAP = "#03221C"
    const val LIGHT_MAP = "#FFFFFF"

    /** Minimo WCAG para elementos graficos e texto grande. */
    const val MIN_CONTRAST = 3.0

    /** Ramal sem entrada na tabela: verde-azulado escuro (a regra proibe cinza). */
    const val FALLBACK_MUTED = "#1F5A4A"

    /** Unico ramal com rastreio ao vivo hoje (S-054 leva o rastreio aos demais). */
    const val TRACKED_CORRIDOR = "RAMAL_SANTA_CRUZ"

    val all: List<RamalPalette> =
        listOf(
            RamalPalette("RAMAL_DEODORO", "Deodoro", "#B82040", "#FF3D66", "#6F2031"),
            RamalPalette("RAMAL_SANTA_CRUZ", "Santa Cruz", "#60A848", "#6EFF3D", "#346F20"),
            RamalPalette("RAMAL_JAPERI", "Japeri", "#2098C8", "#3DC8FF", "#20586F"),
            RamalPalette("RAMAL_PARACAMBI", "Paracambi", "#70C0D8", "#3DD2FF", "#205D6F"),
            RamalPalette("RAMAL_BELFORD_ROXO", "Belford Roxo", "#503090", "#7E3DFF", "#3A206F"),
            RamalPalette("RAMAL_SARACURUNA", "Saracuruna", "#E08028", "#FF9A3D", "#6F4620"),
            RamalPalette("RAMAL_VILA_INHOMIRIM", "Vila Inhomirim", "#A8A040", "#FFF03D", "#6F6920"),
            RamalPalette("RAMAL_GUAPIMIRIM", "Guapimirim", "#F8D030", "#FFD83D", "#6F5F20"),
        )

    private val byCorridor = all.associateBy { it.corridor }

    fun of(corridor: String): RamalPalette? = byCorridor[corridor]

    /** Paleta do ramal rastreado (neon = linha ativa). */
    val tracked: RamalPalette get() = requireNotNull(of(TRACKED_CORRIDOR)) { "ramal rastreado sem paleta" }

    /** Cor da linha de um ramal NAO rastreado, sobre o mapa claro. */
    fun lineColor(corridor: String): String = of(corridor)?.muted ?: FALLBACK_MUTED
}

private const val CHANNEL_MAX = 255.0
private const val LINEAR_CUTOFF = 0.03928
private const val LINEAR_DIVISOR = 12.92
private const val GAMMA_OFFSET = 0.055
private const val GAMMA_SCALE = 1.055
private const val GAMMA = 2.4
private const val LUM_R = 0.2126
private const val LUM_G = 0.7152
private const val LUM_B = 0.0722
private const val LUM_FLARE = 0.05
private const val HEX_RADIX = 16
private const val HEX_LEN = 7
private const val R_AT = 1
private const val G_AT = 3
private const val B_AT = 5

private fun channel(
    hex: String,
    from: Int,
): Double {
    val c = hex.substring(from, from + 2).toInt(HEX_RADIX) / CHANNEL_MAX
    return if (c <= LINEAR_CUTOFF) c / LINEAR_DIVISOR else ((c + GAMMA_OFFSET) / GAMMA_SCALE).pow(GAMMA)
}

/** Luminancia relativa WCAG de um hex `#RRGGBB`. */
internal fun luminance(hex: String): Double {
    require(hex.length == HEX_LEN && hex[0] == '#') { "hex invalido: $hex" }
    return LUM_R * channel(hex, R_AT) + LUM_G * channel(hex, G_AT) + LUM_B * channel(hex, B_AT)
}

/** Razao de contraste WCAG entre duas cores `#RRGGBB` (de 1 a 21). */
internal fun contrastRatio(
    a: String,
    b: String,
): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (maxOf(la, lb) + LUM_FLARE) / (minOf(la, lb) + LUM_FLARE)
}
