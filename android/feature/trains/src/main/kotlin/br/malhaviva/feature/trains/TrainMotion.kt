package br.malhaviva.feature.trains

import kotlin.math.abs
import kotlin.math.exp

/** Constante de tempo da suavizacao: em [TAU_MS] o trem cobre ~63% da distancia ate o alvo. */
private const val TAU_MS = 900.0

/** Diferenca acima da qual a posicao exibida salta direto (dado novo muito diferente, ex.: reconexao). */
private const val SNAP_M = 300.0

/** Recuo menor que isso, contra o sentido da viagem, e ruido do sinal: o trem exibido nao volta. */
private const val BACKWARD_NOISE_M = 15.0

/**
 * Posicao exibida de cada trem no proximo quadro, em `along_m`. O alvo vem de [projectTrain] (ja extrapolado e
 * limitado pela proxima estacao); aqui so se tira o salto entre amostras, sem mudar onde o trem esta.
 *
 * Trem novo, salto maior que [SNAP_M] ou [reducedMotion] vao direto ao alvo. Trens fora de [targets] saem.
 */
fun smoothTrains(
    previous: Map<String, Double>,
    targets: List<TrainView>,
    direction: Direction,
    dtMs: Long,
    reducedMotion: Boolean = false,
): Map<String, Double> {
    val k = if (dtMs > 0) 1 - exp(-dtMs / TAU_MS) else 0.0
    return targets.associate { view ->
        val goal = view.alongM
        val shown = previous[view.id]
        val delta = if (shown == null) 0.0 else goal - shown
        val along =
            when {
                shown == null || reducedMotion || abs(delta) > SNAP_M -> goal
                direction.sign * delta < 0 && abs(delta) < BACKWARD_NOISE_M -> shown
                else -> shown + delta * k
            }
        view.id to along
    }
}
