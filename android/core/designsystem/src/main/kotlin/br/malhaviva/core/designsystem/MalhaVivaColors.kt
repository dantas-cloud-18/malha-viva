package br.malhaviva.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class StatusColors(
    val onTime: Color,
    val delayed: Color,
    val interrupted: Color,
    val noSignal: Color,
    val lowConfidence: Color,
)

@Immutable
data class MalhaVivaColors(
    val surface: Color,
    val primary: Color,
    val accent: Color,
    val text: Color,
    val textMuted: Color,
    val live: Color,
    val surfaceRaised: Color,
    val outline: Color,
    val outlineSoft: Color,
    val selected: Color,
    val onSelected: Color,
    val accentText: Color,
    val scrim: Color,
    val status: StatusColors,
) {
    /** Vidro (painel sobre o mapa): `surface` com o alfa do token `alpha.glass`. */
    fun glass(dark: Boolean): Color =
        surface.copy(alpha = if (dark) MalhaVivaAlpha.GLASS_DARK else MalhaVivaAlpha.GLASS_LIGHT)

    /** Borda do vidro: `outline` com o alfa do token `alpha.glassBorder`. */
    val glassBorder: Color get() = outline.copy(alpha = MalhaVivaAlpha.GLASS_BORDER)

    /** Escurecimento atras de folhas e dialogos: `scrim` com o alfa do token `alpha.scrim`. */
    fun scrimOverlay(dark: Boolean): Color =
        scrim.copy(alpha = if (dark) MalhaVivaAlpha.SCRIM_DARK else MalhaVivaAlpha.SCRIM_LIGHT)
}

val LightMalhaVivaColors =
    MalhaVivaColors(
        surface = Color(0xFFEEF4F0),
        primary = Color(0xFF0B2B22),
        accent = Color(0xFF2E7D4F),
        text = Color(0xFF0E1A15),
        textMuted = Color(0xFF3F584D),
        live = Color(0xFF2E7D4F),
        surfaceRaised = Color(0xFFFFFFFF),
        outline = Color(0xFF6F8A7D),
        outlineSoft = Color(0xFFB9CCC2),
        selected = Color(0xFFCFE5D8),
        onSelected = Color(0xFF0B2B22),
        accentText = Color(0xFF25693F),
        scrim = Color(0xFF0B2B22),
        status =
            StatusColors(
                onTime = Color(0xFF005F8A),
                delayed = Color(0xFF8A5300),
                interrupted = Color(0xFFC62828),
                noSignal = Color(0xFF56625D),
                lowConfidence = Color(0xFF6A4C9C),
            ),
    )

val DarkMalhaVivaColors =
    MalhaVivaColors(
        surface = Color(0xFF0F392D),
        primary = Color(0xFFE1E5E7),
        accent = Color(0xFF48D467),
        text = Color(0xFFF2F5F3),
        textMuted = Color(0xFF9FB3AA),
        live = Color(0xFF3BE666),
        surfaceRaised = Color(0xFF14473A),
        outline = Color(0xFF7E9A8D),
        outlineSoft = Color(0xFF2C5A4C),
        selected = Color(0xFF1E5A47),
        onSelected = Color(0xFFF2F5F3),
        accentText = Color(0xFF48D467),
        scrim = Color(0xFF000000),
        status =
            StatusColors(
                onTime = Color(0xFF5CC8FF),
                delayed = Color(0xFFFFB74D),
                interrupted = Color(0xFFFF8A80),
                noSignal = Color(0xFF9AA6A0),
                lowConfidence = Color(0xFFB39DDB),
            ),
    )

/** Alfas do `contracts/brand-tokens.json` (bloco `alpha`); `scripts/check_tokens.py` compara os valores. */
object MalhaVivaAlpha {
    const val GLASS_LIGHT = 0.92f
    const val GLASS_DARK = 0.90f
    const val GLASS_BORDER = 0.6f
    const val SCRIM_LIGHT = 0.4f
    const val SCRIM_DARK = 0.55f
}

val LocalMalhaVivaColors = staticCompositionLocalOf { LightMalhaVivaColors }
