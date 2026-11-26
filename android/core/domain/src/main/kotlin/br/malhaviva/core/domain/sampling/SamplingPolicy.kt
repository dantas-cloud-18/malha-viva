package br.malhaviva.core.domain.sampling

/** Intervalos de amostragem do GPS (como o PWA: 2 s perto de estacao ou lento, 5 s andando); PROPOSTOS. */
object SamplingPolicy {
    /** Ate esta velocidade (15 km/h) o trem conta como lento. */
    const val SLOW_SPEED_MS = 4.2

    /** Raio da estacao dentro do qual amostra mais. */
    const val NEAR_STATION_M = 500.0

    /** Periodo do envio de lotes durante a viagem (posicao quase em tempo real); o contrato descreve 5 s. */
    const val LIVE_UPLOAD_INTERVAL_MS = 5_000L
    const val NEAR_INTERVAL_MS = 2_000L
    const val FAST_INTERVAL_MS = 5_000L
    const val IDLE_INTERVAL_MS = 15_000L
}

/** Proximo intervalo: bateria baixa ou parado longe de estacao economiza; perto de estacao ou lento amostra mais. */
fun nextIntervalMs(
    speedMs: Double,
    stationary: Boolean,
    batteryLow: Boolean,
    nearStation: Boolean = false,
): Long =
    when {
        batteryLow -> SamplingPolicy.IDLE_INTERVAL_MS
        nearStation -> SamplingPolicy.NEAR_INTERVAL_MS
        stationary -> SamplingPolicy.IDLE_INTERVAL_MS
        speedMs <= SamplingPolicy.SLOW_SPEED_MS -> SamplingPolicy.NEAR_INTERVAL_MS
        else -> SamplingPolicy.FAST_INTERVAL_MS
    }
