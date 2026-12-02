package br.malhaviva.core.designsystem

/** Elevacao em dp (`elevation` do `contracts/brand-tokens.json`); `scripts/check_tokens.py` compara os valores. */
object MalhaVivaElevation {
    const val CARD_DP = 2
    const val PANEL_DP = 6
}

/** Modo de alto contraste (`contrastMode` do contrato): vidro opaco, borda mais grossa, texto atenuado vira texto. */
object MalhaVivaContrastMode {
    const val GLASS_ALPHA = 1.0f
    const val BORDER_DP = 2
    const val MUTED_AS_TEXT = true
}

/** Tamanhos de `type.scale.minutesDisplay` (minutos grandes do trem): corpo e altura de linha em sp. */
object MalhaVivaMinutesDisplay {
    const val SIZE_SP = 34
    const val LINE_SP = 38
}
